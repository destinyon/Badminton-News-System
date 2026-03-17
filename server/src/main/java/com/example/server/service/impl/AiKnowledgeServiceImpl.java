package com.example.server.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.server.config.AiProperties;
import com.example.server.entity.AiKnowledgeChunk;
import com.example.server.entity.AiKnowledgeDocument;
import com.example.server.entity.Article;
import com.example.server.entity.ArticleContent;
import com.example.server.mapper.AiKnowledgeChunkMapper;
import com.example.server.mapper.AiKnowledgeDocumentMapper;
import com.example.server.mapper.ArticleContentMapper;
import com.example.server.mapper.ArticleMapper;
import com.example.server.service.AiKnowledgeService;
import com.example.server.vo.AiKnowledgeHitVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class AiKnowledgeServiceImpl implements AiKnowledgeService {

	private static final int ARTICLE_PUBLISHED = 1;

	private final AiKnowledgeDocumentMapper documentMapper;
	private final AiKnowledgeChunkMapper chunkMapper;
	private final ArticleMapper articleMapper;
	private final ArticleContentMapper articleContentMapper;
	private final ObjectMapper objectMapper;
	private final AiProperties aiProperties;
	private final EmbeddingModel embeddingModel;

	public AiKnowledgeServiceImpl(AiKnowledgeDocumentMapper documentMapper,
			AiKnowledgeChunkMapper chunkMapper,
			ArticleMapper articleMapper,
			ArticleContentMapper articleContentMapper,
			ObjectMapper objectMapper,
			AiProperties aiProperties,
			EmbeddingModel embeddingModel) {
		this.documentMapper = documentMapper;
		this.chunkMapper = chunkMapper;
		this.articleMapper = articleMapper;
		this.articleContentMapper = articleContentMapper;
		this.objectMapper = objectMapper;
		this.aiProperties = aiProperties;
		this.embeddingModel = embeddingModel;
	}

	@Override
	@Transactional
	public void rebuildFromPublishedArticles() {
		chunkMapper.delete(new LambdaQueryWrapper<AiKnowledgeChunk>());
		documentMapper.delete(new LambdaQueryWrapper<AiKnowledgeDocument>());

		List<Article> articles = articleMapper.selectList(new LambdaQueryWrapper<Article>()
			.eq(Article::getStatus, ARTICLE_PUBLISHED)
			.orderByDesc(Article::getPublishTime, Article::getUpdatedAt));

		for (Article article : articles) {
			ArticleContent content = articleContentMapper.selectById(article.getId());
			String mergedContent = buildDocumentContent(article, content);
			if (!StringUtils.hasText(mergedContent)) {
				continue;
			}

			AiKnowledgeDocument document = new AiKnowledgeDocument();
			document.setTitle(article.getTitle());
			document.setSourceType("article");
			document.setSourceUri("/pages/detail/index?id=" + article.getId());
			document.setTags(article.getTags());
			document.setContent(mergedContent);
			document.setStatus(1);
			documentMapper.insert(document);

			List<String> chunks = splitText(mergedContent, aiProperties.getChunkSize(), aiProperties.getChunkOverlap());
			for (int index = 0; index < chunks.size(); index += 1) {
				String chunkText = chunks.get(index);
				float[] vector = embedText(chunkText);
				AiKnowledgeChunk chunk = new AiKnowledgeChunk();
				chunk.setDocumentId(document.getId());
				chunk.setChunkIndex(index + 1);
				chunk.setContent(chunkText);
				chunk.setKeywords(buildKeywords(article, chunkText));
				chunk.setEmbeddingJson(toEmbeddingJson(vector));
				chunk.setStatus(1);
				chunkMapper.insert(chunk);
			}
		}
	}

	@Override
	public List<AiKnowledgeHitVO> retrieveTopK(String query, int topK) {
		if (!StringUtils.hasText(query)) {
			return List.of();
		}
		int realTopK = topK > 0 ? topK : aiProperties.getRagTopK();
		List<AiKnowledgeChunk> chunks = chunkMapper.selectList(new LambdaQueryWrapper<AiKnowledgeChunk>()
			.eq(AiKnowledgeChunk::getStatus, 1)
			.orderByAsc(AiKnowledgeChunk::getDocumentId, AiKnowledgeChunk::getChunkIndex));
		if (chunks.isEmpty()) {
			rebuildFromPublishedArticles();
			chunks = chunkMapper.selectList(new LambdaQueryWrapper<AiKnowledgeChunk>()
				.eq(AiKnowledgeChunk::getStatus, 1)
				.orderByAsc(AiKnowledgeChunk::getDocumentId, AiKnowledgeChunk::getChunkIndex));
			if (chunks.isEmpty()) {
				return retrieveByKeywordFallback(query, realTopK);
			}
		}

		float[] queryVector = embedText(query);
		List<Long> docIds = chunks.stream().map(AiKnowledgeChunk::getDocumentId).distinct().toList();
		Map<Long, AiKnowledgeDocument> docMap = new HashMap<>();
		if (!docIds.isEmpty()) {
			documentMapper.selectBatchIds(docIds).forEach(document -> docMap.put(document.getId(), document));
		}

		List<AiKnowledgeHitVO> ranked = new ArrayList<>();
		for (AiKnowledgeChunk chunk : chunks) {
			float[] chunkVector = parseEmbedding(chunk.getEmbeddingJson());
			double score = cosineSimilarity(queryVector, chunkVector);
			if (score <= 0) {
				continue;
			}
			AiKnowledgeDocument document = docMap.get(chunk.getDocumentId());
			ranked.add(AiKnowledgeHitVO.builder()
				.documentId(chunk.getDocumentId())
				.chunkId(chunk.getId())
				.title(document != null ? document.getTitle() : "知识片段")
				.sourceUri(document != null ? document.getSourceUri() : null)
				.chunkContent(chunk.getContent())
				.score(score)
				.build());
		}

		List<AiKnowledgeHitVO> result = ranked.stream()
			.sorted(Comparator.comparing(AiKnowledgeHitVO::getScore, Comparator.reverseOrder()))
			.limit(realTopK)
			.toList();
		if (result.isEmpty()) {
			return retrieveByKeywordFallback(query, realTopK);
		}
		return result;
	}

	private List<AiKnowledgeHitVO> retrieveByKeywordFallback(String query, int topK) {
		List<Article> articles = articleMapper.selectList(new LambdaQueryWrapper<Article>()
			.eq(Article::getStatus, ARTICLE_PUBLISHED)
			.and(wrapper -> wrapper
				.like(Article::getTitle, query)
				.or()
				.like(Article::getSummary, query)
				.or()
				.like(Article::getTags, query))
			.orderByDesc(Article::getPublishTime, Article::getUpdatedAt)
			.last("limit " + Math.max(1, topK)));

		List<AiKnowledgeHitVO> hits = new ArrayList<>();
		for (int index = 0; index < articles.size(); index += 1) {
			Article article = articles.get(index);
			ArticleContent content = articleContentMapper.selectById(article.getId());
			StringBuilder chunk = new StringBuilder();
			append(chunk, article.getSummary());
			if (content != null) {
				append(chunk, content.getContentText());
			}
			String chunkContent = chunk.toString();
			if (chunkContent.length() > 280) {
				chunkContent = chunkContent.substring(0, 280);
			}
			hits.add(AiKnowledgeHitVO.builder()
				.documentId(article.getId())
				.chunkId(article.getId())
				.title(article.getTitle())
				.sourceUri("/pages/detail/index?id=" + article.getId())
				.chunkContent(chunkContent)
				.score(1D - (index * 0.01D))
				.build());
		}
		return hits;
	}

	private String buildDocumentContent(Article article, ArticleContent content) {
		StringBuilder builder = new StringBuilder();
		append(builder, article.getTitle());
		append(builder, article.getSummary());
		append(builder, article.getTags());
		if (content != null) {
			append(builder, content.getContentText());
		}
		return builder.toString().trim();
	}

	private void append(StringBuilder builder, String text) {
		if (!StringUtils.hasText(text)) {
			return;
		}
		if (!builder.isEmpty()) {
			builder.append('\n');
		}
		builder.append(text.trim());
	}

	private List<String> splitText(String text, int chunkSize, int overlap) {
		if (!StringUtils.hasText(text)) {
			return List.of();
		}
		int safeChunkSize = Math.max(200, chunkSize);
		int safeOverlap = Math.max(0, Math.min(overlap, safeChunkSize / 2));
		List<String> chunks = new ArrayList<>();
		int cursor = 0;
		while (cursor < text.length()) {
			int end = Math.min(text.length(), cursor + safeChunkSize);
			chunks.add(text.substring(cursor, end));
			if (end >= text.length()) {
				break;
			}
			cursor = Math.max(0, end - safeOverlap);
		}
		return chunks;
	}

	private String buildKeywords(Article article, String chunkText) {
		String tags = article.getTags();
		if (StringUtils.hasText(tags)) {
			return tags;
		}
		return chunkText.length() > 80 ? chunkText.substring(0, 80) : chunkText;
	}

	private String toEmbeddingJson(float[] vector) {
		try {
			return objectMapper.writeValueAsString(vector);
		} catch (Exception exception) {
			return "[]";
		}
	}

	private float[] parseEmbedding(String json) {
		if (!StringUtils.hasText(json)) {
			return new float[0];
		}
		try {
			List<Double> list = objectMapper.readValue(json, new TypeReference<List<Double>>() {
			});
			float[] vector = new float[list.size()];
			for (int index = 0; index < list.size(); index += 1) {
				vector[index] = list.get(index).floatValue();
			}
			return vector;
		} catch (Exception exception) {
			return new float[0];
		}
	}

	private float[] embedText(String text) {
		if (!StringUtils.hasText(text)) {
			return new float[0];
		}
		if (aiProperties.isUseLocalEmbedding()) {
			return fallbackEmbedding(text);
		}
		try {
			return embeddingModel.embed(text);
		} catch (Exception exception) {
			return fallbackEmbedding(text);
		}
	}

	private float[] fallbackEmbedding(String text) {
		float[] vector = new float[256];
		char[] chars = text.toCharArray();
		for (int index = 0; index < chars.length; index += 1) {
			int bucket = (chars[index] + index) % vector.length;
			vector[bucket] += 1F;
		}
		return vector;
	}

	private double cosineSimilarity(float[] a, float[] b) {
		if (a.length == 0 || b.length == 0 || a.length != b.length) {
			return 0D;
		}
		double dot = 0D;
		double normA = 0D;
		double normB = 0D;
		for (int index = 0; index < a.length; index += 1) {
			dot += a[index] * b[index];
			normA += a[index] * a[index];
			normB += b[index] * b[index];
		}
		if (Objects.equals(normA, 0D) || Objects.equals(normB, 0D)) {
			return 0D;
		}
		return dot / (Math.sqrt(normA) * Math.sqrt(normB));
	}
}
