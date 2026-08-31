package com.example.server.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.server.entity.AiKnowledgeChunk;
import com.example.server.model.AiKnowledgeVectorHit;

public interface AiKnowledgeChunkMapper extends BaseMapper<AiKnowledgeChunk> {

	@Update("UPDATE ai_knowledge_chunk SET embedding = CAST(#{vectorLiteral} AS vector) WHERE id = #{chunkId}")
	int updatePgVector(@Param("chunkId") Long chunkId, @Param("vectorLiteral") String vectorLiteral);

	@Select("""
		SELECT
			c.document_id AS documentId,
			c.id AS chunkId,
			d.title AS title,
			d.source_uri AS sourceUri,
			c.content AS chunkContent,
			COALESCE(c.keywords::jsonb ->> 'tags', d.tags) AS tags,
			(c.keywords::jsonb ->> 'category') AS categoryName,
			NULLIF(c.keywords::jsonb ->> 'publishTime', '')::timestamp AS publishTime,
			(1 - (c.embedding <=> CAST(#{queryVectorLiteral} AS vector))) AS score
		FROM ai_knowledge_chunk c
		JOIN ai_knowledge_document d ON d.id = c.document_id AND d.deleted = 0
		WHERE c.deleted = 0
			AND c.status = 1
			AND d.status = 1
			AND c.embedding IS NOT NULL
		ORDER BY c.embedding <=> CAST(#{queryVectorLiteral} AS vector)
		LIMIT #{topK}
		""")
	List<AiKnowledgeVectorHit> searchTopKByPgvector(@Param("queryVectorLiteral") String queryVectorLiteral,
			@Param("topK") int topK);
}
