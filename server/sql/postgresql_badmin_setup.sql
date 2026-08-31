-- Active: 1776257464725@@localhost@5432@badmin
-- PostgreSQL initializer for Badminton-News-System
-- Usage:
--   1) CREATE DATABASE badmin;
--   2) connect to badmin
--   3) run this script


CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS users (
	id BIGSERIAL PRIMARY KEY,
	username VARCHAR(64) UNIQUE,
	real_name VARCHAR(64),
	password_hash VARCHAR(255),
	openid VARCHAR(64) UNIQUE,
	phone VARCHAR(32) UNIQUE,
	email VARCHAR(128) UNIQUE,
	role VARCHAR(32) NOT NULL DEFAULT 'USER',
	status SMALLINT NOT NULL DEFAULT 1,
	last_login_time TIMESTAMP,
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	update_time TIMESTAMP NOT NULL DEFAULT NOW(),
	deleted INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS user_profile (
	id BIGSERIAL PRIMARY KEY,
	user_id BIGINT NOT NULL UNIQUE,
	nickname VARCHAR(64) NOT NULL,
	avatar_url VARCHAR(512),
	bio VARCHAR(500),
	gender VARCHAR(16),
	age INTEGER,
	birthday DATE,
	play_years INTEGER,
	hometown VARCHAR(64),
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	update_time TIMESTAMP NOT NULL DEFAULT NOW(),
	deleted INTEGER NOT NULL DEFAULT 0,
	CONSTRAINT fk_user_profile_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS article_category (
	id BIGSERIAL PRIMARY KEY,
	name VARCHAR(64) NOT NULL,
	code VARCHAR(64) NOT NULL UNIQUE,
	sort_no INTEGER NOT NULL DEFAULT 0,
	status SMALLINT NOT NULL DEFAULT 1,
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	update_time TIMESTAMP NOT NULL DEFAULT NOW(),
	deleted INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS article_tags (
	id BIGSERIAL PRIMARY KEY,
	name VARCHAR(64) NOT NULL UNIQUE,
	sort_no INTEGER NOT NULL DEFAULT 0,
	status SMALLINT NOT NULL DEFAULT 1,
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	update_time TIMESTAMP NOT NULL DEFAULT NOW(),
	deleted INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS articles (
	id BIGSERIAL PRIMARY KEY,
	category_id BIGINT NOT NULL,
	author_user_id BIGINT,
	title VARCHAR(200) NOT NULL,
	cover VARCHAR(512),
	summary VARCHAR(500),
	tags VARCHAR(500),
	content TEXT,
	content_type SMALLINT NOT NULL DEFAULT 1,
	cover_type SMALLINT NOT NULL DEFAULT 1,
	author_name VARCHAR(64),
	source_name VARCHAR(64),
	status SMALLINT NOT NULL DEFAULT 0,
	audit_status SMALLINT NOT NULL DEFAULT 0,
	is_top SMALLINT NOT NULL DEFAULT 0,
	is_hot SMALLINT NOT NULL DEFAULT 0,
	publish_time TIMESTAMP,
	view_count BIGINT NOT NULL DEFAULT 0,
	like_count BIGINT NOT NULL DEFAULT 0,
	favorite_count BIGINT NOT NULL DEFAULT 0,
	comment_count BIGINT NOT NULL DEFAULT 0,
	share_count BIGINT NOT NULL DEFAULT 0,
	created_by BIGINT,
	updated_by BIGINT,
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	update_time TIMESTAMP NOT NULL DEFAULT NOW(),
	deleted INTEGER NOT NULL DEFAULT 0,
	CONSTRAINT fk_articles_category_id FOREIGN KEY (category_id) REFERENCES article_category(id) ON UPDATE CASCADE,
	CONSTRAINT fk_articles_author_user_id FOREIGN KEY (author_user_id) REFERENCES users(id) ON UPDATE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_articles_category_status_publish ON articles(category_id, status, publish_time DESC);
CREATE INDEX IF NOT EXISTS idx_articles_status_publish ON articles(status, publish_time DESC);
CREATE INDEX IF NOT EXISTS idx_articles_hot_top ON articles(is_hot, is_top);

CREATE TABLE IF NOT EXISTS article_content (
	id BIGINT PRIMARY KEY,
	article_id BIGINT NOT NULL UNIQUE,
	content_html TEXT,
	content_text TEXT,
	video_url VARCHAR(512),
	attachments_json TEXT,
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	update_time TIMESTAMP NOT NULL DEFAULT NOW(),
	deleted INTEGER NOT NULL DEFAULT 0,
	CONSTRAINT fk_article_content_article_id FOREIGN KEY (article_id) REFERENCES articles(id) ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS article_tag_rel (
	id BIGSERIAL PRIMARY KEY,
	article_id BIGINT NOT NULL,
	tag_id BIGINT NOT NULL,
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	UNIQUE(article_id, tag_id),
	CONSTRAINT fk_article_tag_rel_article_id FOREIGN KEY (article_id) REFERENCES articles(id) ON UPDATE CASCADE ON DELETE CASCADE,
	CONSTRAINT fk_article_tag_rel_tag_id FOREIGN KEY (tag_id) REFERENCES article_tags(id) ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS comment (
	id BIGSERIAL PRIMARY KEY,
	article_id BIGINT NOT NULL,
	user_id BIGINT NOT NULL,
	parent_id BIGINT,
	root_id BIGINT,
	reply_user_id BIGINT,
	content VARCHAR(1000) NOT NULL,
	media_json TEXT,
	like_count BIGINT NOT NULL DEFAULT 0,
	status SMALLINT NOT NULL DEFAULT 1,
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	update_time TIMESTAMP NOT NULL DEFAULT NOW(),
	deleted INTEGER NOT NULL DEFAULT 0,
	CONSTRAINT fk_comment_article_id FOREIGN KEY (article_id) REFERENCES articles(id) ON UPDATE CASCADE ON DELETE CASCADE,
	CONSTRAINT fk_comment_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON UPDATE CASCADE,
	CONSTRAINT fk_comment_parent_id FOREIGN KEY (parent_id) REFERENCES comment(id) ON UPDATE CASCADE ON DELETE SET NULL,
	CONSTRAINT fk_comment_root_id FOREIGN KEY (root_id) REFERENCES comment(id) ON UPDATE CASCADE ON DELETE SET NULL,
	CONSTRAINT fk_comment_reply_user_id FOREIGN KEY (reply_user_id) REFERENCES users(id) ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS article_favorite (
	id BIGSERIAL PRIMARY KEY,
	article_id BIGINT NOT NULL,
	user_id BIGINT NOT NULL,
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	UNIQUE(user_id, article_id),
	CONSTRAINT fk_article_favorite_article_id FOREIGN KEY (article_id) REFERENCES articles(id) ON UPDATE CASCADE ON DELETE CASCADE,
	CONSTRAINT fk_article_favorite_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS article_like (
	id BIGSERIAL PRIMARY KEY,
	article_id BIGINT NOT NULL,
	user_id BIGINT NOT NULL,
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	UNIQUE(user_id, article_id),
	CONSTRAINT fk_article_like_article_id FOREIGN KEY (article_id) REFERENCES articles(id) ON UPDATE CASCADE ON DELETE CASCADE,
	CONSTRAINT fk_article_like_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS comment_like (
	id BIGSERIAL PRIMARY KEY,
	comment_id BIGINT NOT NULL,
	user_id BIGINT NOT NULL,
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	UNIQUE(user_id, comment_id),
	CONSTRAINT fk_comment_like_comment_id FOREIGN KEY (comment_id) REFERENCES comment(id) ON UPDATE CASCADE ON DELETE CASCADE,
	CONSTRAINT fk_comment_like_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS cms_banner (
	id BIGSERIAL PRIMARY KEY,
	title VARCHAR(100) NOT NULL,
	image_url VARCHAR(512) NOT NULL,
	target_type VARCHAR(32) NOT NULL DEFAULT 'article',
	target_value VARCHAR(500),
	sort_no INTEGER NOT NULL DEFAULT 0,
	status SMALLINT NOT NULL DEFAULT 1,
	start_time TIMESTAMP,
	end_time TIMESTAMP,
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	update_time TIMESTAMP NOT NULL DEFAULT NOW(),
	deleted INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS upload_file (
	id BIGSERIAL PRIMARY KEY,
	biz_type VARCHAR(64) NOT NULL,
	file_name VARCHAR(255) NOT NULL,
	file_url VARCHAR(512) NOT NULL,
	file_type VARCHAR(64),
	storage_type VARCHAR(32) NOT NULL DEFAULT 'local',
	file_size BIGINT NOT NULL DEFAULT 0,
	uploader_id BIGINT,
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	update_time TIMESTAMP NOT NULL DEFAULT NOW(),
	deleted INTEGER NOT NULL DEFAULT 0,
	CONSTRAINT fk_upload_file_uploader_id FOREIGN KEY (uploader_id) REFERENCES users(id) ON UPDATE CASCADE ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS ai_conversation (
	id BIGSERIAL PRIMARY KEY,
	user_id BIGINT NOT NULL UNIQUE,
	title VARCHAR(100) NOT NULL DEFAULT '新会话',
	last_message VARCHAR(500),
	last_active_at TIMESTAMP,
	status SMALLINT NOT NULL DEFAULT 1,
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	update_time TIMESTAMP NOT NULL DEFAULT NOW(),
	deleted INTEGER NOT NULL DEFAULT 0,
	CONSTRAINT fk_ai_conversation_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS ai_knowledge_document (
	id BIGSERIAL PRIMARY KEY,
	title VARCHAR(200) NOT NULL,
	source_type VARCHAR(32) NOT NULL,
	source_uri VARCHAR(500),
	tags VARCHAR(500),
	content TEXT,
	chunk_size INTEGER NOT NULL DEFAULT 100,
	chunk_overlap INTEGER NOT NULL DEFAULT 20,
	embedding_model VARCHAR(128),
	vector_dimension INTEGER,
	status SMALLINT NOT NULL DEFAULT 1,
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	update_time TIMESTAMP NOT NULL DEFAULT NOW(),
	deleted INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS ai_knowledge_chunk (
	id BIGSERIAL PRIMARY KEY,
	document_id BIGINT NOT NULL,
	chunk_index INTEGER NOT NULL,
	content TEXT NOT NULL,
	keywords VARCHAR(500),
	embedding_json TEXT,
	embedding vector(1536),
	token_count INTEGER,
	status SMALLINT NOT NULL DEFAULT 1,
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	update_time TIMESTAMP NOT NULL DEFAULT NOW(),
	deleted INTEGER NOT NULL DEFAULT 0,
	UNIQUE(document_id, chunk_index),
	CONSTRAINT fk_ai_knowledge_chunk_document_id FOREIGN KEY (document_id) REFERENCES ai_knowledge_document(id) ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_ai_knowledge_chunk_embedding_cosine
	ON ai_knowledge_chunk USING hsnw (embedding vector_cosine_ops)
	WITH (lists = 100);

CREATE TABLE IF NOT EXISTS ai_message (
	id BIGSERIAL PRIMARY KEY,
	conversation_id BIGINT NOT NULL,
	user_id BIGINT,
	role VARCHAR(16) NOT NULL,
	message_type VARCHAR(32) NOT NULL DEFAULT 'text',
	content TEXT,
	references_json TEXT,
	tool_calls_json TEXT,
	tool_name VARCHAR(128),
	tool_args TEXT,
	tool_result TEXT,
	model_name VARCHAR(128),
	prompt_tokens INTEGER NOT NULL DEFAULT 0,
	completion_tokens INTEGER NOT NULL DEFAULT 0,
	total_tokens INTEGER NOT NULL DEFAULT 0,
	execute_status VARCHAR(32) NOT NULL DEFAULT 'success',
	error_message VARCHAR(1000),
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	update_time TIMESTAMP NOT NULL DEFAULT NOW(),
	deleted INTEGER NOT NULL DEFAULT 0,
	CONSTRAINT fk_ai_message_conversation_id FOREIGN KEY (conversation_id) REFERENCES ai_conversation(id) ON UPDATE CASCADE ON DELETE CASCADE,
	CONSTRAINT fk_ai_message_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON UPDATE CASCADE ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS mq_message (
	id BIGSERIAL PRIMARY KEY,
	message_key VARCHAR(100) NOT NULL UNIQUE,
	exchange_name VARCHAR(100) NOT NULL,
	routing_key VARCHAR(100) NOT NULL,
	payload_json TEXT NOT NULL,
	headers_json TEXT,
	status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
	retry_count INTEGER NOT NULL DEFAULT 0,
	max_retry_count INTEGER NOT NULL DEFAULT 16,
	next_retry_time TIMESTAMP,
	last_error VARCHAR(2000),
	consumed_at TIMESTAMP,
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	update_time TIMESTAMP NOT NULL DEFAULT NOW(),
	deleted INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS user_notify (
	id BIGSERIAL PRIMARY KEY,
	biz_type VARCHAR(64) NOT NULL,
	receiver_user_id BIGINT NOT NULL,
	actor_user_id BIGINT,
	article_id BIGINT,
	comment_id BIGINT,
	title VARCHAR(200) NOT NULL,
	content VARCHAR(1000),
	read_status SMALLINT NOT NULL DEFAULT 0,
	read_time TIMESTAMP,
	create_time TIMESTAMP NOT NULL DEFAULT NOW(),
	update_time TIMESTAMP NOT NULL DEFAULT NOW(),
	deleted INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS sys_operation_log (
	id BIGSERIAL PRIMARY KEY,
	admin_id BIGINT,
	module_name VARCHAR(64),
	operation_type VARCHAR(32),
	request_uri VARCHAR(255),
	request_method VARCHAR(16),
	ip_address VARCHAR(64),
	result_code INTEGER,
	create_time TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_user_notify_receiver_read ON user_notify(receiver_user_id, read_status);
CREATE INDEX IF NOT EXISTS idx_user_notify_receiver_create ON user_notify(receiver_user_id, create_time DESC);
CREATE INDEX IF NOT EXISTS idx_ai_message_conversation_create ON ai_message(conversation_id, create_time ASC);

INSERT INTO users (id, username, real_name, password_hash, role, status, deleted)
VALUES (1, 'admin', 'System Admin', '$2a$10$V0vzW4fVf9g4n3XWefQfQeRx3w5v4dQ0ruW2w8mW4l3nQnTn9YhH2', 'ADMIN', 1, 0)
ON CONFLICT (id) DO UPDATE SET
	username = EXCLUDED.username,
	real_name = EXCLUDED.real_name,
	password_hash = EXCLUDED.password_hash,
	role = EXCLUDED.role,
	status = EXCLUDED.status,
	deleted = EXCLUDED.deleted;

INSERT INTO article_category (id, name, code, sort_no, status, deleted)
VALUES
	(1, '赛事资讯', 'MATCH', 1, 1, 0),
	(2, '技术教学', 'SKILL', 2, 1, 0),
	(3, '装备评测', 'EQUIPMENT', 3, 1, 0),
	(4, '球星动态', 'PLAYER', 4, 1, 0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO article_tags (id, name, sort_no, status, deleted)
VALUES
	(1, '国羽', 1, 1, 0),
	(2, '全英公开赛', 2, 1, 0),
	(3, '训练技巧', 3, 1, 0),
	(4, '装备评测', 4, 1, 0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO users (id, username, real_name, openid, role, status, deleted)
VALUES (2001, 'demo_user_2001', '演示用户', 'demo-openid-2001', 'USER', 1, 0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO user_profile (id, user_id, nickname, avatar_url, bio, deleted)
VALUES (2001, 2001, '林场边的高远球', 'https://dummyimage.com/160x160/0f766e/ffffff&text=U', '羽毛球爱好者', 0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO articles (
	id, category_id, author_user_id, title, cover, summary, tags, content,
	content_type, cover_type, author_name, source_name,
	status, audit_status, is_top, is_hot, publish_time,
	view_count, like_count, favorite_count, comment_count, share_count,
	deleted
) VALUES (
	10001, 1, 2001,
	'苏杯前瞻：国羽男单状态回升，双打仍是关键',
	'https://dummyimage.com/1200x700/0f766e/ffffff&text=Badminton+News',
	'围绕苏迪曼杯赛前状态，分析国羽各单项的胜负手。',
	'国羽,全英公开赛',
	'苏杯临近，国羽在近期巡回赛中逐渐找回节奏。',
	1, 1, '林场边的高远球', '用户投稿',
	1, 1, 1, 1, NOW() - INTERVAL '1 day',
	328, 36, 18, 6, 12,
	0
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO article_content (id, article_id, content_html, content_text, deleted)
VALUES (
	10001,
	10001,
	'<p>苏杯临近，国羽在近期巡回赛中逐渐找回节奏。</p>',
	'苏杯临近，国羽在近期巡回赛中逐渐找回节奏。',
	0
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO article_tag_rel (article_id, tag_id)
VALUES (10001, 1), (10001, 2)
ON CONFLICT (article_id, tag_id) DO NOTHING;

SELECT setval('users_id_seq', GREATEST((SELECT COALESCE(MAX(id), 1) FROM users), 1));
SELECT setval('article_category_id_seq', GREATEST((SELECT COALESCE(MAX(id), 1) FROM article_category), 1));
SELECT setval('article_tags_id_seq', GREATEST((SELECT COALESCE(MAX(id), 1) FROM article_tags), 1));
SELECT setval('articles_id_seq', GREATEST((SELECT COALESCE(MAX(id), 1) FROM articles), 1));
SELECT setval('user_profile_id_seq', GREATEST((SELECT COALESCE(MAX(id), 1) FROM user_profile), 1));

-- Recommended Elasticsearch index mapping (run in Elasticsearch)
-- PUT /badminton_articles
-- {
--   "mappings": {
--     "properties": {
--       "id": { "type": "long" },
--       "categoryId": { "type": "long" },
--       "title": { "type": "text", "analyzer": "ik_max_word", "search_analyzer": "ik_smart" },
--       "summary": { "type": "text", "analyzer": "ik_max_word", "search_analyzer": "ik_smart" },
--       "content": { "type": "text", "analyzer": "ik_max_word", "search_analyzer": "ik_smart" },
--       "tags": { "type": "text", "analyzer": "ik_max_word", "search_analyzer": "ik_smart" },
--       "authorName": { "type": "keyword" },
--       "sourceName": { "type": "keyword" },
--       "status": { "type": "integer" },
--       "isTop": { "type": "integer" },
--       "isHot": { "type": "integer" },
--       "publishTime": { "type": "date" }
--     }
--   }
-- }
