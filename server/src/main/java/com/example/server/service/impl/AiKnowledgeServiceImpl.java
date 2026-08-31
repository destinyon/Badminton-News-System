package com.example.server.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;

import org.springframework.ai.document.Document;
import org.springframework.ai.document.MetadataMode;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.server.config.AiProperties;
import com.example.server.entity.AiKnowledgeChunk;
import com.example.server.entity.AiKnowledgeDocument;
import com.example.server.entity.Article;
import com.example.server.entity.ArticleContent;
import com.example.server.entity.Category;
import com.example.server.mapper.AiKnowledgeChunkMapper;
import com.example.server.mapper.AiKnowledgeDocumentMapper;
import com.example.server.model.AiKnowledgeVectorHit;
import com.example.server.mapper.ArticleContentMapper;
import com.example.server.mapper.ArticleMapper;
import com.example.server.mapper.CategoryMapper;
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
	private final CategoryMapper categoryMapper;
	private final ObjectMapper objectMapper;
	private final AiProperties aiProperties;
	private final EmbeddingModel embeddingModel;
	private final VectorStore vectorStore;

	public AiKnowledgeServiceImpl(AiKnowledgeDocumentMapper documentMapper,
			AiKnowledgeChunkMapper chunkMapper,
			ArticleMapper articleMapper,
			ArticleContentMapper articleContentMapper,
			CategoryMapper categoryMapper,
			ObjectMapper objectMapper,
			AiProperties aiProperties,
			EmbeddingModel embeddingModel,
			VectorStore vectorStore) {
		this.documentMapper = documentMapper;
		this.chunkMapper = chunkMapper;
		this.articleMapper = articleMapper;
		this.articleContentMapper = articleContentMapper;
		this.categoryMapper = categoryMapper;
		this.objectMapper = objectMapper;
		this.aiProperties = aiProperties;
		this.embeddingModel = embeddingModel;
		this.vectorStore = vectorStore;
	}

	@Override
	@Transactional
	public void rebuildFromPublishedArticles() {
		chunkMapper.delete(new LambdaQueryWrapper<AiKnowledgeChunk>());
		documentMapper.delete(new LambdaQueryWrapper<AiKnowledgeDocument>());

		List<Article> articles = articleMapper.selectList(new LambdaQueryWrapper<Article>()
			.eq(Article::getStatus, ARTICLE_PUBLISHED)
			.orderByDesc(Article::getPublishTime, Article::getUpdatedAt));
		Map<Long, String> categoryMap = loadCategoryMap(articles);

		List<Document> documentsForVectorStore = new ArrayList<>();

		for (Article article : articles) {
			String categoryName = categoryMap.get(article.getCategoryId());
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
			document.setChunkSize(Math.max(100, aiProperties.getChunkSize()));
			document.setChunkOverlap(Math.max(20, aiProperties.getChunkOverlap()));
			document.setEmbeddingModel(aiProperties.isUseLocalEmbedding() ? "local-fallback" : "spring-ai-embedding");
			document.setStatus(1);
			documentMapper.insert(document);

			List<String> chunks = splitText(mergedContent, aiProperties.getChunkSize(), aiProperties.getChunkOverlap());
			for (int index = 0; index < chunks.size(); index += 1) {
				String chunkText = chunks.get(index);
				float[] vector = embedText(chunkText);
				
				// Create metadata for VectorStore
				Map<String, Object> metadata = new HashMap<>();
				metadata.put("documentId", document.getId());
				metadata.put("chunkIndex", index + 1);
				metadata.put("title", document.getTitle());
				metadata.put("sourceUri", document.getSourceUri());
				metadata.put("tags", article.getTags());
				metadata.put("category", categoryName);
				metadata.put("publishTime", article.getPublishTime() == null ? null : article.getPublishTime().toString());

				// Create Document for VectorStore with metadata
				String documentId = document.getId() + ":" + (index + 1);
				Document vsDocument = new Document(chunkText, metadata);
				documentsForVectorStore.add(vsDocument);

				// Also store in database for backwards compatibility
				AiKnowledgeChunk chunk = new AiKnowledgeChunk();
				chunk.setDocumentId(document.getId());
				chunk.setChunkIndex(index + 1);
				chunk.setContent(chunkText);
				chunk.setKeywords(buildMetadata(article, categoryName));
				chunk.setEmbeddingJson(toEmbeddingJson(vector));
				chunk.setTokenCount(Math.max(1, chunkText.length() / 4));
				chunk.setStatus(1);
				chunkMapper.insert(chunk);
				if (aiProperties.isEnablePgvector()) {
					try {
						chunkMapper.updatePgVector(chunk.getId(), toPgVectorLiteral(vector));
					} catch (Exception ignored) {
						// Keep JSON-embedding path available when pgvector column is absent.
					}
				}
			}
		}

		// Add all documents to VectorStore
		if (!documentsForVectorStore.isEmpty()) {
			vectorStore.add(documentsForVectorStore);
		}
	}

	@Override
	public List<AiKnowledgeHitVO> retrieveTopK(String query, int topK) {
		if (!StringUtils.hasText(query)) {
			return List.of();
		}
		int realTopK = topK > 0 ? topK : aiProperties.getRagTopK();
		double threshold = Math.min(0.95D, Math.max(0.10D, aiProperties.getRagScoreThreshold()));

		try {
			// Use VectorStore for similarity search
			SearchRequest searchRequest = SearchRequest.builder()
				.query(query)
				.topK(realTopK)
				.similarityThreshold(threshold)
				.build();
			
			List<Document> results = vectorStore.similaritySearch(searchRequest);
			
			return results.stream()
				.map(this::convertToHitVO)
				.toList();
		} catch (Exception exception) {
			// Fallback to empty list if vector search fails
			return List.of();
		}
	}

	private AiKnowledgeHitVO convertToHitVO(Document document) {
		Map<String, Object> metadata = document.getMetadata();
		
		return AiKnowledgeHitVO.builder()
			.documentId(((Number) metadata.getOrDefault("documentId", 0L)).longValue())
			.chunkId(0L) // VectorStore doesn't track individual chunk IDs
			.title((String) metadata.getOrDefault("title", "知识片段"))
			.sourceUri((String) metadata.getOrDefault("sourceUri", null))
			.chunkContent(document.getText())
			.tags((String) metadata.getOrDefault("tags", null))
			.categoryName((String) metadata.getOrDefault("category", null))
			.publishTime(parsePublishTime((String) metadata.get("publishTime")))
			.score(1.0) // VectorStore returns results already filtered by threshold
			.build();
	}

	private LocalDateTime parsePublishTime(String timeStr) {
		if (!StringUtils.hasText(timeStr)) {
			return null;
		}
		try {
			return LocalDateTime.parse(timeStr);
		} catch (Exception exception) {
			return null;
		}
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

	private Map<Long, String> loadCategoryMap(List<Article> articles) {
		List<Long> categoryIds = articles.stream()
			.map(Article::getCategoryId)
			.filter(Objects::nonNull)
			.distinct()
			.toList();
		if (categoryIds.isEmpty()) {
			return Map.of();
		}
		Map<Long, String> categoryMap = new HashMap<>();
		categoryMapper.selectBatchIds(categoryIds).forEach(category -> categoryMap.put(category.getId(), category.getName()));
		return categoryMap;
	}

	private String buildMetadata(Article article, String categoryName) {
		Map<String, Object> metadata = new HashMap<>();
		metadata.put("tags", article.getTags());
		metadata.put("category", categoryName);
		metadata.put("publishTime", article.getPublishTime() == null ? null : article.getPublishTime().toString());
		try {
			return objectMapper.writeValueAsString(metadata);
		} catch (Exception exception) {
			return "{}";
		}
	}

	private Metadata parseMetadata(String metadataJson) {
		if (!StringUtils.hasText(metadataJson)) {
			return new Metadata(null, null, null);
		}
		try {
			Map<String, Object> metadata = objectMapper.readValue(metadataJson, new TypeReference<Map<String, Object>>() {
			});
			String tags = asText(metadata.get("tags"));
			String category = asText(metadata.get("category"));
			String publishTimeRaw = asText(metadata.get("publishTime"));
			LocalDateTime publishTime = null;
			if (StringUtils.hasText(publishTimeRaw)) {
				publishTime = LocalDateTime.parse(publishTimeRaw);
			}
			return new Metadata(tags, category, publishTime);
		} catch (Exception exception) {
			return new Metadata(null, null, null);
		}
	}

	private String asText(Object value) {
		if (value == null) {
			return null;
		}
		String text = String.valueOf(value).trim();
		return text.isEmpty() ? null : text;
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
			return normalizeVectorDimension(fallbackEmbedding(text));
		}
		try {
			return normalizeVectorDimension(embeddingModel.embed(text));
		} catch (Exception exception) {
			return normalizeVectorDimension(fallbackEmbedding(text));
		}
	}

	private float[] fallbackEmbedding(String text) {
		float[] vector = new float[resolveVectorDimension()];
		char[] chars = text.toCharArray();
		for (int index = 0; index < chars.length; index += 1) {
			int bucket = (chars[index] + index) % vector.length;
			vector[bucket] += 1F;
		}
		return vector;
	}

	private int resolveVectorDimension() {
		return Math.max(128, Math.min(3072, aiProperties.getVectorDimension()));
	}

	private float[] normalizeVectorDimension(float[] vector) {
		int targetSize = resolveVectorDimension();
		if (vector == null || vector.length == 0) {
			return new float[targetSize];
		}
		if (vector.length == targetSize) {
			return vector;
		}
		float[] normalized = new float[targetSize];
		System.arraycopy(vector, 0, normalized, 0, Math.min(vector.length, targetSize));
		return normalized;
	}

	private String toPgVectorLiteral(float[] vector) {
		StringJoiner joiner = new StringJoiner(",", "[", "]");
		for (float item : vector) {
			joiner.add(Float.toString(item));
		}
		return joiner.toString();
	}

	private record Metadata(String tags, String categoryName, LocalDateTime publishTime) {
	}
}
