DROP DATABASE IF EXISTS news_system;

CREATE DATABASE IF NOT EXISTS news_system
DEFAULT CHARACTER SET utf8mb4
DEFAULT COLLATE utf8mb4_unicode_ci;

USE news_system;

CREATE TABLE IF NOT EXISTS sys_admin_user (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    username VARCHAR(64) NOT NULL COMMENT 'Admin username',
    password_hash VARCHAR(255) NOT NULL COMMENT 'BCrypt password hash',
    real_name VARCHAR(64) NOT NULL COMMENT 'Admin display name',
    role_code VARCHAR(32) NOT NULL DEFAULT 'ADMIN' COMMENT 'Role code',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1 enabled 0 disabled',
    last_login_time DATETIME NULL COMMENT 'Last login time',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'Logical delete flag',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_admin_user_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Admin user table';

CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    openid VARCHAR(64) DEFAULT NULL COMMENT 'Wechat openid',
    nickname VARCHAR(64) NOT NULL COMMENT 'User nickname',
    avatar VARCHAR(255) DEFAULT NULL COMMENT 'Avatar url',
    phone VARCHAR(32) DEFAULT NULL COMMENT 'Phone number',
    gender VARCHAR(16) DEFAULT NULL COMMENT 'Gender',
    age INT DEFAULT NULL COMMENT 'Age',
    play_years INT DEFAULT NULL COMMENT 'Years of playing badminton',
    hometown VARCHAR(64) DEFAULT NULL COMMENT 'Native place',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1 enabled 0 disabled',
    last_login_time DATETIME NULL COMMENT 'Last login time',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'Logical delete flag',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_user_openid (openid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Mini program user table';

CREATE TABLE IF NOT EXISTS news_category (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    name VARCHAR(64) NOT NULL COMMENT 'Category name',
    code VARCHAR(64) NOT NULL COMMENT 'Category code',
    sort_no INT NOT NULL DEFAULT 0 COMMENT 'Sort order',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1 enabled 0 disabled',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'Logical delete flag',
    PRIMARY KEY (id),
    UNIQUE KEY uk_news_category_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='News category table';

CREATE TABLE IF NOT EXISTS news_article (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    category_id BIGINT NOT NULL COMMENT 'Category id',
    title VARCHAR(200) NOT NULL COMMENT 'Article title',
    summary VARCHAR(500) DEFAULT NULL COMMENT 'Article summary',
    tags VARCHAR(500) DEFAULT NULL COMMENT 'Article tags csv',
    cover_type TINYINT NOT NULL DEFAULT 1 COMMENT '1 single cover 2 multi cover 3 no cover',
    cover_url VARCHAR(500) DEFAULT NULL COMMENT 'Article cover url',
    author_name VARCHAR(64) DEFAULT NULL COMMENT 'Article author',
    source_name VARCHAR(64) DEFAULT NULL COMMENT 'Article source',
    content_type TINYINT NOT NULL DEFAULT 1 COMMENT '1 rich text 2 video',
    status TINYINT NOT NULL DEFAULT 0 COMMENT '0 draft 1 published 2 offline',
    is_top TINYINT NOT NULL DEFAULT 0 COMMENT 'Top flag',
    is_hot TINYINT NOT NULL DEFAULT 0 COMMENT 'Hot flag',
    view_count BIGINT NOT NULL DEFAULT 0 COMMENT 'View count',
    favorite_count BIGINT NOT NULL DEFAULT 0 COMMENT 'Favorite count',
    like_count BIGINT NOT NULL DEFAULT 0 COMMENT 'Like count',
    share_count BIGINT NOT NULL DEFAULT 0 COMMENT 'Share count',
    comment_count BIGINT NOT NULL DEFAULT 0 COMMENT 'Comment count',
    publish_time DATETIME DEFAULT NULL COMMENT 'Publish time',
    created_by BIGINT DEFAULT NULL COMMENT 'Creator admin id',
    updated_by BIGINT DEFAULT NULL COMMENT 'Updater admin id',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'Logical delete flag',
    PRIMARY KEY (id),
    KEY idx_news_article_category_id (category_id),
    KEY idx_news_article_status_publish_time (status, publish_time),
    KEY idx_news_article_hot_top (is_hot, is_top)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='News article main table';

SET @like_count_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'news_article'
      AND COLUMN_NAME = 'like_count'
);
SET @like_count_ddl := IF(
    @like_count_exists = 0,
    'ALTER TABLE news_article ADD COLUMN like_count BIGINT NOT NULL DEFAULT 0 COMMENT ''Like count'' AFTER favorite_count',
    'SELECT 1'
);
PREPARE stmt_like_count FROM @like_count_ddl;
EXECUTE stmt_like_count;
DEALLOCATE PREPARE stmt_like_count;

SET @tags_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'news_article'
      AND COLUMN_NAME = 'tags'
);
SET @tags_ddl := IF(
    @tags_exists = 0,
    'ALTER TABLE news_article ADD COLUMN tags VARCHAR(500) DEFAULT NULL COMMENT ''Article tags csv'' AFTER summary',
    'SELECT 1'
);
PREPARE stmt_tags FROM @tags_ddl;
EXECUTE stmt_tags;
DEALLOCATE PREPARE stmt_tags;

SET @share_count_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'news_article'
      AND COLUMN_NAME = 'share_count'
);
SET @share_count_ddl := IF(
    @share_count_exists = 0,
    'ALTER TABLE news_article ADD COLUMN share_count BIGINT NOT NULL DEFAULT 0 COMMENT ''Share count'' AFTER like_count',
    'SELECT 1'
);
PREPARE stmt_share_count FROM @share_count_ddl;
EXECUTE stmt_share_count;
DEALLOCATE PREPARE stmt_share_count;

CREATE TABLE IF NOT EXISTS news_article_content (
    article_id BIGINT NOT NULL COMMENT 'Article id',
    content_html LONGTEXT COMMENT 'Rich text html',
    content_text LONGTEXT COMMENT 'Plain text content',
    video_url VARCHAR(500) DEFAULT NULL COMMENT 'Video url',
    attachments_json JSON DEFAULT NULL COMMENT 'Attachment metadata',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    PRIMARY KEY (article_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='News article content extension table';

CREATE TABLE IF NOT EXISTS news_comment (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    article_id BIGINT NOT NULL COMMENT 'Article id',
    user_id BIGINT NOT NULL COMMENT 'User id',
    parent_id BIGINT DEFAULT 0 COMMENT 'Parent comment id',
    root_id BIGINT DEFAULT 0 COMMENT 'Root comment id',
    content VARCHAR(1000) NOT NULL COMMENT 'Comment content',
    media_json JSON DEFAULT NULL COMMENT 'Comment media items',
    like_count BIGINT NOT NULL DEFAULT 0 COMMENT 'Like count',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '0 pending 1 approved 2 rejected',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'Logical delete flag',
    PRIMARY KEY (id),
    KEY idx_news_comment_article_id (article_id),
    KEY idx_news_comment_user_id (user_id),
    KEY idx_news_comment_root_id (root_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='News comment table';

CREATE TABLE IF NOT EXISTS news_favorite (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    article_id BIGINT NOT NULL COMMENT 'Article id',
    user_id BIGINT NOT NULL COMMENT 'User id',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    PRIMARY KEY (id),
    UNIQUE KEY uk_news_favorite_user_article (user_id, article_id),
    KEY idx_news_favorite_article_id (article_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='News favorite table';

CREATE TABLE IF NOT EXISTS news_comment_like (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    comment_id BIGINT NOT NULL COMMENT 'Comment id',
    user_id BIGINT NOT NULL COMMENT 'User id',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    PRIMARY KEY (id),
    UNIQUE KEY uk_news_comment_like_user_comment (user_id, comment_id),
    KEY idx_news_comment_like_comment_id (comment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Comment like relation table';

CREATE TABLE IF NOT EXISTS news_submission (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    category_id BIGINT NOT NULL COMMENT 'Category id',
    user_id BIGINT NOT NULL COMMENT 'Submitter user id',
    article_id BIGINT DEFAULT NULL COMMENT 'Linked article id',
    title VARCHAR(200) NOT NULL COMMENT 'Submission title',
    summary VARCHAR(500) DEFAULT NULL COMMENT 'Submission summary',
    tags VARCHAR(500) DEFAULT NULL COMMENT 'Submission tags csv',
    content_text LONGTEXT NOT NULL COMMENT 'Submission content text',
    cover_url VARCHAR(500) DEFAULT NULL COMMENT 'Submission cover url',
    video_url VARCHAR(500) DEFAULT NULL COMMENT 'Submission video url',
    media_json JSON DEFAULT NULL COMMENT 'Submission media items',
    status TINYINT NOT NULL DEFAULT 0 COMMENT '0 pending 1 approved 2 rejected',
    audit_remark VARCHAR(255) DEFAULT NULL COMMENT 'Audit remark',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'Logical delete flag',
    PRIMARY KEY (id),
    KEY idx_news_submission_user_id (user_id),
    KEY idx_news_submission_article_id (article_id),
    KEY idx_news_submission_category_id (category_id),
    KEY idx_news_submission_status_created_at (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='User news submission table';

SET @submission_article_id_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'news_submission'
      AND COLUMN_NAME = 'article_id'
);
SET @submission_article_id_ddl := IF(
    @submission_article_id_exists = 0,
    'ALTER TABLE news_submission ADD COLUMN article_id BIGINT DEFAULT NULL COMMENT ''Linked article id'' AFTER user_id',
    'SELECT 1'
);
PREPARE stmt_submission_article_id FROM @submission_article_id_ddl;
EXECUTE stmt_submission_article_id;
DEALLOCATE PREPARE stmt_submission_article_id;

SET @submission_tags_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'news_submission'
      AND COLUMN_NAME = 'tags'
);
SET @submission_tags_ddl := IF(
    @submission_tags_exists = 0,
    'ALTER TABLE news_submission ADD COLUMN tags VARCHAR(500) DEFAULT NULL COMMENT ''Submission tags csv'' AFTER summary',
    'SELECT 1'
);
PREPARE stmt_submission_tags FROM @submission_tags_ddl;
EXECUTE stmt_submission_tags;
DEALLOCATE PREPARE stmt_submission_tags;

INSERT INTO news_article (
    category_id,
    title,
    summary,
    tags,
    cover_type,
    cover_url,
    author_name,
    source_name,
    content_type,
    status,
    is_top,
    is_hot,
    view_count,
    favorite_count,
    like_count,
    share_count,
    comment_count,
    publish_time,
    created_at,
    updated_at,
    deleted
)
SELECT
    s.category_id,
    s.title,
    s.summary,
    s.tags,
    CASE WHEN s.cover_url IS NULL OR s.cover_url = '' THEN 3 ELSE 1 END,
    s.cover_url,
    COALESCE(u.nickname, '投稿用户'),
    '用户投稿',
    1,
    1,
    0,
    0,
    0,
    0,
    0,
    0,
    0,
    s.created_at,
    s.created_at,
    s.updated_at,
    s.deleted
FROM news_submission s
LEFT JOIN sys_user u ON u.id = s.user_id
LEFT JOIN news_article a ON a.id = s.article_id
WHERE s.deleted = 0
  AND (s.article_id IS NULL OR a.id IS NULL);

UPDATE news_submission s
JOIN sys_user u ON u.id = s.user_id
JOIN news_article a ON a.title = s.title
    AND a.publish_time = s.created_at
    AND a.author_name = COALESCE(u.nickname, '投稿用户')
SET s.article_id = a.id
WHERE s.article_id IS NULL;

INSERT INTO news_article_content (
    article_id,
    content_html,
    content_text,
    video_url,
    attachments_json,
    created_at,
    updated_at
)
SELECT
    s.article_id,
    NULL,
    s.content_text,
    s.video_url,
    s.media_json,
    s.created_at,
    s.updated_at
FROM news_submission s
LEFT JOIN news_article_content c ON c.article_id = s.article_id
WHERE s.article_id IS NOT NULL
  AND c.article_id IS NULL;

CREATE TABLE IF NOT EXISTS cms_banner (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    title VARCHAR(100) NOT NULL COMMENT 'Banner title',
    image_url VARCHAR(500) NOT NULL COMMENT 'Banner image url',
    target_type VARCHAR(32) NOT NULL DEFAULT 'ARTICLE' COMMENT 'Target type',
    target_value VARCHAR(128) DEFAULT NULL COMMENT 'Target value',
    sort_no INT NOT NULL DEFAULT 0 COMMENT 'Sort order',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1 enabled 0 disabled',
    start_time DATETIME DEFAULT NULL COMMENT 'Start time',
    end_time DATETIME DEFAULT NULL COMMENT 'End time',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'Logical delete flag',
    PRIMARY KEY (id),
    KEY idx_cms_banner_status_sort (status, sort_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Home banner table';

CREATE TABLE IF NOT EXISTS sys_upload_file (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    biz_type VARCHAR(64) NOT NULL COMMENT 'Business type',
    file_name VARCHAR(255) NOT NULL COMMENT 'Original file name',
    file_url VARCHAR(500) NOT NULL COMMENT 'File url',
    file_type VARCHAR(64) DEFAULT NULL COMMENT 'File type',
    file_size BIGINT DEFAULT 0 COMMENT 'File size in bytes',
    uploader_id BIGINT DEFAULT NULL COMMENT 'Uploader admin id',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Uploaded file table';

CREATE TABLE IF NOT EXISTS sys_operation_log (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    admin_id BIGINT DEFAULT NULL COMMENT 'Operator admin id',
    module_name VARCHAR(64) NOT NULL COMMENT 'Module name',
    operation_type VARCHAR(32) NOT NULL COMMENT 'Operation type',
    request_uri VARCHAR(255) DEFAULT NULL COMMENT 'Request uri',
    request_method VARCHAR(16) DEFAULT NULL COMMENT 'HTTP method',
    ip_address VARCHAR(64) DEFAULT NULL COMMENT 'IP address',
    result_code INT DEFAULT NULL COMMENT 'Result code',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    PRIMARY KEY (id),
    KEY idx_sys_operation_log_admin_id (admin_id),
    KEY idx_sys_operation_log_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Operation log table';

CREATE TABLE IF NOT EXISTS user_browse_history (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    user_id BIGINT NOT NULL COMMENT 'User id',
    article_id BIGINT NOT NULL COMMENT 'Article id',
    viewed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Viewed time',
    PRIMARY KEY (id),
    KEY idx_user_browse_history_user_id (user_id),
    KEY idx_user_browse_history_article_id (article_id),
    KEY idx_user_browse_history_viewed_at (viewed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Browse history table';

CREATE TABLE IF NOT EXISTS ai_conversation (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    user_id BIGINT NOT NULL COMMENT 'Mini program user id',
    title VARCHAR(120) DEFAULT NULL COMMENT 'Conversation title',
    last_message VARCHAR(500) DEFAULT NULL COMMENT 'Latest assistant message summary',
    last_active_at DATETIME DEFAULT NULL COMMENT 'Latest active time',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'Logical delete flag',
    PRIMARY KEY (id),
    UNIQUE KEY uk_ai_conversation_user_id (user_id),
    KEY idx_ai_conversation_user_active (user_id, last_active_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI chat conversation table';

DELETE c1 FROM ai_conversation c1
JOIN ai_conversation c2
  ON c1.user_id = c2.user_id
 AND c1.id < c2.id;

SET @ai_conversation_uk_exists := (
    SELECT COUNT(*)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'ai_conversation'
      AND INDEX_NAME = 'uk_ai_conversation_user_id'
);
SET @ai_conversation_uk_ddl := IF(
    @ai_conversation_uk_exists = 0,
    'ALTER TABLE ai_conversation ADD UNIQUE KEY uk_ai_conversation_user_id (user_id)',
    'SELECT 1'
);
PREPARE stmt_ai_conversation_uk FROM @ai_conversation_uk_ddl;
EXECUTE stmt_ai_conversation_uk;
DEALLOCATE PREPARE stmt_ai_conversation_uk;

CREATE TABLE IF NOT EXISTS ai_message (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    conversation_id BIGINT NOT NULL COMMENT 'Conversation id',
    user_id BIGINT NOT NULL COMMENT 'Mini program user id',
    role VARCHAR(20) NOT NULL COMMENT 'user/assistant/system',
    content LONGTEXT NOT NULL COMMENT 'Message content',
    references_json JSON DEFAULT NULL COMMENT 'RAG references metadata',
    tool_calls_json JSON DEFAULT NULL COMMENT 'Tool call metadata',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'Logical delete flag',
    PRIMARY KEY (id),
    KEY idx_ai_message_conversation_created (conversation_id, created_at),
    KEY idx_ai_message_user_created (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI chat message table';

CREATE TABLE IF NOT EXISTS ai_knowledge_document (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    title VARCHAR(255) NOT NULL COMMENT 'Document title',
    source_type VARCHAR(32) NOT NULL DEFAULT 'article' COMMENT 'Source type',
    source_uri VARCHAR(500) DEFAULT NULL COMMENT 'Source uri path',
    tags VARCHAR(500) DEFAULT NULL COMMENT 'Tags csv',
    content LONGTEXT NOT NULL COMMENT 'Document full content',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1 enabled 0 disabled',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'Logical delete flag',
    PRIMARY KEY (id),
    KEY idx_ai_knowledge_document_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI knowledge base document table';

CREATE TABLE IF NOT EXISTS ai_knowledge_chunk (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    document_id BIGINT NOT NULL COMMENT 'Document id',
    chunk_index INT NOT NULL DEFAULT 1 COMMENT 'Chunk order in source document',
    content TEXT NOT NULL COMMENT 'Chunk content',
    keywords VARCHAR(500) DEFAULT NULL COMMENT 'Chunk keywords',
    embedding_json LONGTEXT COMMENT 'Embedding vector serialized as JSON array',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1 enabled 0 disabled',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'Logical delete flag',
    PRIMARY KEY (id),
    KEY idx_ai_knowledge_chunk_document (document_id),
    KEY idx_ai_knowledge_chunk_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI knowledge base chunk(vector) table';

INSERT INTO sys_admin_user (
    username,
    password_hash,
    real_name,
    role_code,
    status,
    deleted
) VALUES (
    'admin',
    '$2a$10$F5LkFHL6F56oVSguBsXc6u4OYtofOMUED5nmc7A5KpcrV8X6eqCQq',
    'System Admin',
    'ADMIN',
    1,
    0
) ON DUPLICATE KEY UPDATE
    password_hash = VALUES(password_hash),
    real_name = VALUES(real_name),
    role_code = VALUES(role_code),
    status = VALUES(status),
    deleted = VALUES(deleted);

INSERT INTO news_category (name, code, sort_no, status, deleted)
VALUES
    ('赛事资讯', 'MATCH_NEWS', 1, 1, 0),
    ('球星动态', 'PLAYER_NEWS', 2, 1, 0),
    ('装备评测', 'EQUIPMENT_REVIEW', 3, 1, 0),
    ('训练教学', 'TRAINING_GUIDE', 4, 1, 0),
    ('俱乐部活动', 'CLUB_EVENTS', 5, 1, 0),
    ('行业观察', 'INDUSTRY_INSIGHT', 6, 1, 0)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    sort_no = VALUES(sort_no),
    status = VALUES(status),
    deleted = VALUES(deleted);

INSERT INTO sys_user (id, openid, nickname, avatar, phone, status, last_login_time, deleted)
VALUES
    (2001, 'demo-openid-2001', '林场边的高远球', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/1.jpg', '13800000001', 1, '2026-03-09 08:30:00', 0),
    (2002, 'demo-openid-2002', '前场封网手', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/2.jpg', '13800000002', 1, '2026-03-09 09:10:00', 0),
    (2003, 'demo-openid-2003', '羽球情报官', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/3.png', '13800000003', 1, '2026-03-09 10:05:00', 0),
    (2004, 'demo-openid-2004', '耐力拉吊型选手', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/4.jpg', '13800000004', 1, '2026-03-09 10:40:00', 0),
    (2005, 'demo-openid-2005', '俱乐部管理员小周', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/5.jpg', '13800000005', 1, '2026-03-09 11:20:00', 0)
ON DUPLICATE KEY UPDATE
    nickname = VALUES(nickname),
    avatar = VALUES(avatar),
    phone = VALUES(phone),
    status = VALUES(status),
    last_login_time = VALUES(last_login_time),
    deleted = VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
)
SELECT 1001, id, '全英公开赛国羽男双重回四强，攻防节奏明显提速', '国羽男双组合在关键分处理上更坚决，前三拍质量提升明显，赛后教练组重点强调了轮转和接发质量。', '全英赛,国羽,男双,发接发', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-1.jpg', '陈知羽', '羽球前线',
       1, 1, 1, 1, 3280, 3, 26, 18, 3, '2026-03-08 19:30:00', 1, 1, 0
FROM news_category WHERE code = 'MATCH_NEWS'
ON DUPLICATE KEY UPDATE
    category_id = VALUES(category_id),
    title = VALUES(title),
    summary = VALUES(summary),
    tags = VALUES(tags),
    cover_url = VALUES(cover_url),
    author_name = VALUES(author_name),
    source_name = VALUES(source_name),
    status = VALUES(status),
    is_top = VALUES(is_top),
    is_hot = VALUES(is_hot),
    view_count = VALUES(view_count),
    favorite_count = VALUES(favorite_count),
    like_count = VALUES(like_count),
    share_count = VALUES(share_count),
    comment_count = VALUES(comment_count),
    publish_time = VALUES(publish_time),
    deleted = VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
)
SELECT 1002, id, '安赛龙恢复训练后首次公开合练，团队仍以强度控制为主', '丹麦队公开训练视频显示，安赛龙恢复情况稳定，但对膝部和腰背负荷控制仍然谨慎，近期会继续以技术训练为主。', '安赛龙,丹麦队,训练恢复,公开合练', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-2.jpg', '黄子航', '世界羽联观察',
       1, 1, 0, 1, 2510, 2, 15, 9, 2, '2026-03-08 15:20:00', 1, 1, 0
FROM news_category WHERE code = 'PLAYER_NEWS'
ON DUPLICATE KEY UPDATE
    category_id = VALUES(category_id),
    title = VALUES(title),
    summary = VALUES(summary),
    tags = VALUES(tags),
    cover_url = VALUES(cover_url),
    author_name = VALUES(author_name),
    source_name = VALUES(source_name),
    status = VALUES(status),
    is_top = VALUES(is_top),
    is_hot = VALUES(is_hot),
    view_count = VALUES(view_count),
    favorite_count = VALUES(favorite_count),
    like_count = VALUES(like_count),
    share_count = VALUES(share_count),
    comment_count = VALUES(comment_count),
    publish_time = VALUES(publish_time),
    deleted = VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
)
SELECT 1003, id, '三款高端进攻拍横向体验：中杆弹性与连贯性成最大差异', '实测对比显示，中杆恢复速度和拍框稳定性直接影响后场连续杀球的效率，适合重杀型和全能型选手的选择逻辑并不相同。', 'YONEX,进攻拍,装备评测,中杆弹性', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-3.webp', '装备实验室', '羽球装备评测',
       1, 1, 0, 0, 1896, 1, 11, 6, 1, '2026-03-07 21:10:00', 1, 1, 0
FROM news_category WHERE code = 'EQUIPMENT_REVIEW'
ON DUPLICATE KEY UPDATE
    category_id = VALUES(category_id),
    title = VALUES(title),
    summary = VALUES(summary),
    tags = VALUES(tags),
    cover_url = VALUES(cover_url),
    author_name = VALUES(author_name),
    source_name = VALUES(source_name),
    status = VALUES(status),
    is_top = VALUES(is_top),
    is_hot = VALUES(is_hot),
    view_count = VALUES(view_count),
    favorite_count = VALUES(favorite_count),
    like_count = VALUES(like_count),
    share_count = VALUES(share_count),
    comment_count = VALUES(comment_count),
    publish_time = VALUES(publish_time),
    deleted = VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
)
SELECT 1004, id, '业余球友提升后场出球质量的 4 个训练细节', '从准备姿态、击球点、腰腹发力到落地衔接，后场高远球和突击球的稳定性可以通过四组固定训练手段明显改善。', '后场发力,步伐训练,业余提升,训练细节', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-4.webp', '教练赵川', '训练教学室',
       1, 1, 0, 1, 2760, 4, 23, 14, 4, '2026-03-09 09:00:00', 1, 1, 0
FROM news_category WHERE code = 'TRAINING_GUIDE'
ON DUPLICATE KEY UPDATE
    category_id = VALUES(category_id),
    title = VALUES(title),
    summary = VALUES(summary),
    tags = VALUES(tags),
    cover_url = VALUES(cover_url),
    author_name = VALUES(author_name),
    source_name = VALUES(source_name),
    status = VALUES(status),
    is_top = VALUES(is_top),
    is_hot = VALUES(is_hot),
    view_count = VALUES(view_count),
    favorite_count = VALUES(favorite_count),
    like_count = VALUES(like_count),
    share_count = VALUES(share_count),
    comment_count = VALUES(comment_count),
    publish_time = VALUES(publish_time),
    deleted = VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
)
SELECT 1005, id, '周末双打对抗赛报名开启，社区俱乐部将尝试分级编排', '为了让新手和进阶球友都能获得更平衡的比赛体验，本次活动将按分级和近三次参与记录进行动态分组。', '双打对抗赛,俱乐部活动,报名,分级编排', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-5.webp', '俱乐部运营组', '城北羽球社',
       1, 1, 0, 0, 980, 1, 8, 3, 1, '2026-03-09 12:30:00', 1, 1, 0
FROM news_category WHERE code = 'CLUB_EVENTS'
ON DUPLICATE KEY UPDATE
    category_id = VALUES(category_id),
    title = VALUES(title),
    summary = VALUES(summary),
    tags = VALUES(tags),
    cover_url = VALUES(cover_url),
    author_name = VALUES(author_name),
    source_name = VALUES(source_name),
    status = VALUES(status),
    is_top = VALUES(is_top),
    is_hot = VALUES(is_hot),
    view_count = VALUES(view_count),
    favorite_count = VALUES(favorite_count),
    like_count = VALUES(like_count),
    share_count = VALUES(share_count),
    comment_count = VALUES(comment_count),
    publish_time = VALUES(publish_time),
    deleted = VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
)
SELECT 1006, id, '羽毛球培训市场进入精细化运营阶段，家长更关注持续反馈', '行业调研显示，家长报名逻辑正从“名师驱动”转向“可视化进步”和“课后反馈效率”，机构运营模式正在同步调整。', '羽毛球培训,家长反馈,行业观察,精细化运营', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-6.webp', '行业研究员顾宁', '羽球商业观察',
       1, 1, 0, 0, 1432, 2, 9, 4, 0, '2026-03-08 11:00:00', 1, 1, 0
FROM news_category WHERE code = 'INDUSTRY_INSIGHT'
ON DUPLICATE KEY UPDATE
    category_id = VALUES(category_id),
    title = VALUES(title),
    summary = VALUES(summary),
    tags = VALUES(tags),
    cover_url = VALUES(cover_url),
    author_name = VALUES(author_name),
    source_name = VALUES(source_name),
    status = VALUES(status),
    is_top = VALUES(is_top),
    is_hot = VALUES(is_hot),
    view_count = VALUES(view_count),
    favorite_count = VALUES(favorite_count),
    like_count = VALUES(like_count),
    share_count = VALUES(share_count),
    comment_count = VALUES(comment_count),
    publish_time = VALUES(publish_time),
    deleted = VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
)
SELECT 1007, id, '混双轮转速度成为近期国际赛场关键胜负手', '越来越多高水平混双组合在前三拍后迅速完成前后场轮转，发接发和半场封网的速度要求进一步提高。', '混双,轮转速度,技战术,封网', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-7.png', '宋辰', '技战术周报',
       1, 1, 0, 1, 2218, 2, 17, 10, 2, '2026-03-07 18:10:00', 1, 1, 0
FROM news_category WHERE code = 'MATCH_NEWS'
ON DUPLICATE KEY UPDATE
    category_id = VALUES(category_id),
    title = VALUES(title),
    summary = VALUES(summary),
    tags = VALUES(tags),
    cover_url = VALUES(cover_url),
    author_name = VALUES(author_name),
    source_name = VALUES(source_name),
    status = VALUES(status),
    is_top = VALUES(is_top),
    is_hot = VALUES(is_hot),
    view_count = VALUES(view_count),
    favorite_count = VALUES(favorite_count),
    like_count = VALUES(like_count),
    share_count = VALUES(share_count),
    comment_count = VALUES(comment_count),
    publish_time = VALUES(publish_time),
    deleted = VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
)
SELECT 1008, id, '青少年训练营报名升温，基础脚步和协调性课程最受关注', '春季训练营在报名环节中，家长更倾向选择脚步、协调与基础球感课程，说明大众对长期培养路径的认知正在提升。', '青少年训练营,基础脚步,协调性,专项培养', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-8.webp', '青训观察员', '训练教学室',
       1, 1, 0, 0, 1206, 1, 7, 2, 0, '2026-03-06 17:00:00', 1, 1, 0
FROM news_category WHERE code = 'TRAINING_GUIDE'
ON DUPLICATE KEY UPDATE
    category_id = VALUES(category_id),
    title = VALUES(title),
    summary = VALUES(summary),
    tags = VALUES(tags),
    cover_url = VALUES(cover_url),
    author_name = VALUES(author_name),
    source_name = VALUES(source_name),
    status = VALUES(status),
    is_top = VALUES(is_top),
    is_hot = VALUES(is_hot),
    view_count = VALUES(view_count),
    favorite_count = VALUES(favorite_count),
    like_count = VALUES(like_count),
    share_count = VALUES(share_count),
    comment_count = VALUES(comment_count),
    publish_time = VALUES(publish_time),
    deleted = VALUES(deleted);

INSERT INTO news_article_content (article_id, content_html, content_text, video_url, attachments_json)
VALUES
    (1001, '<p>全英公开赛进入关键轮次，国羽男双在发接发和前三拍衔接上明显提升。</p><p>教练组在赛后复盘中提到，轮转速度和连续进攻质量是本场取胜重点。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-1.jpg" alt="全英公开赛图1" /></p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-9.jpg" alt="全英公开赛图2" /></p>', '全英公开赛进入关键轮次，国羽男双在发接发和前三拍衔接上明显提升。\n\n教练组在赛后复盘中提到，轮转速度和连续进攻质量是本场取胜重点。比赛中两位队员在平抽挡后迅速转入下压，减少了中后场被动拉吊次数，整场节奏控制得更主动。', NULL, NULL),
    (1002, '<p>丹麦队公开训练显示，安赛龙当前恢复稳定，但整体训练量仍偏保守。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-2.jpg" alt="安赛龙训练图" /></p>', '丹麦队公开训练显示，安赛龙当前恢复稳定，但整体训练量仍偏保守。团队更关注膝部和腰背负荷控制，因此近期仍以技术、步伐和半场对抗为主，全面恢复高强度比赛节奏还需要时间。', NULL, NULL),
    (1003, '<p>高端进攻拍的差异不只在中杆硬度，更体现在拍框回弹和连续出球的稳定性。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-3.webp" alt="装备评测图" /></p>', '高端进攻拍的差异不只在中杆硬度，更体现在拍框回弹和连续出球的稳定性。测试中，头重型球拍在单点杀球威力上占优，但连贯处理和二次启动并不一定更轻松。', NULL, NULL),
    (1004, '<p>后场出球质量提升，重点不是盲目加力量，而是优化动作的发力顺序。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-4.webp" alt="训练教学图" /></p>', '后场出球质量提升，重点不是盲目加力量，而是优化动作的发力顺序。准备姿态、持拍放松、髋部带动、触球点提前，这四个环节如果稳定下来，业余球友的高远球质量会提升得非常明显。', NULL, NULL),
    (1005, '<p>本周末社区俱乐部将举办双打对抗赛，报名通道已开放。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-5.webp" alt="俱乐部活动图" /></p>', '本周末社区俱乐部将举办双打对抗赛，报名通道已开放。为了兼顾竞技性和参与感，运营团队会结合报名者近期表现进行分级编排，并安排热身交流环节降低新成员的融入门槛。', NULL, NULL),
    (1006, '<p>羽毛球培训行业正在从规模扩张转向精细化运营。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-6.webp" alt="行业观察图" /></p>', '羽毛球培训行业正在从规模扩张转向精细化运营。多数家长不再只关注教练名气，而是更在乎每节课后的反馈、孩子阶段性进步是否可视化，以及训练计划是否长期可持续。', NULL, NULL),
    (1007, '<p>混双比赛中，轮转速度已成为决定上限的重要指标。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-7.png" alt="混双战术图" /></p>', '混双比赛中，轮转速度已成为决定上限的重要指标。高水平组合不仅要求网前封压到位，还要求后场抢攻后的二次回位迅速，防止被对手通过连续点压打乱站位。', NULL, NULL),
    (1008, '<p>青少年训练营报名升温，基础脚步课程最受关注。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-8.webp" alt="青训营地图片" /></p>', '青少年训练营报名升温，基础脚步课程最受关注。家长越来越认可“先打底、再专项”的思路，希望孩子先建立身体协调与专项节奏，再逐渐过渡到技战术提升。', NULL, NULL)
ON DUPLICATE KEY UPDATE
    content_html = VALUES(content_html),
    content_text = VALUES(content_text),
    video_url = VALUES(video_url),
    attachments_json = VALUES(attachments_json);

INSERT INTO cms_banner (id, title, image_url, target_type, target_value, sort_no, status, start_time, end_time, deleted)
VALUES
    (3001, '全英公开赛焦点观察', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-1.jpg', 'ARTICLE', '1001', 1, 1, '2026-03-01 00:00:00', '2026-04-01 00:00:00', 0),
    (3002, '训练教学精选专题', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-4.webp', 'ARTICLE', '1004', 2, 1, '2026-03-01 00:00:00', '2026-04-01 00:00:00', 0),
    (3003, '行业趋势周观察', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-6.webp', 'ARTICLE', '1006', 3, 1, '2026-03-01 00:00:00', '2026-04-01 00:00:00', 0)
ON DUPLICATE KEY UPDATE
    title = VALUES(title),
    image_url = VALUES(image_url),
    target_type = VALUES(target_type),
    target_value = VALUES(target_value),
    sort_no = VALUES(sort_no),
    status = VALUES(status),
    start_time = VALUES(start_time),
    end_time = VALUES(end_time),
    deleted = VALUES(deleted);

INSERT INTO news_comment (id, article_id, user_id, parent_id, root_id, content, media_json, like_count, status, created_at, deleted)
VALUES
    (5001, 1001, 2001, 0, 0, '这一场男双前三拍的处理明显更坚决，尤其是接发后直接压后场那几拍，读起来和看比赛时的感觉一致。', NULL, 8, 1, '2026-03-08 20:05:00', 0),
    (5002, 1001, 2002, 5001, 5001, '我也注意到他们防守转进攻的速度更快了，之前几站经常是守住了但转不出去。', NULL, 3, 1, '2026-03-08 20:18:00', 0),
    (5003, 1001, 2003, 0, 0, '希望后面对欧洲组合时还能保持这个主动性，领先后别突然保守就行。', NULL, 5, 1, '2026-03-08 21:02:00', 0),
    (5004, 1002, 2004, 0, 0, '安赛龙恢复训练后节奏感还是在线，但高强度连续比赛能不能顶住，还得再观察一两站。', NULL, 4, 1, '2026-03-08 16:10:00', 0),
    (5005, 1002, 2005, 5004, 5004, '公开训练的视频参考价值有限，真正看状态还是得看第三局后半段那种疲劳场景。', NULL, 2, 1, '2026-03-08 16:40:00', 0),
    (5006, 1004, 2001, 0, 0, '这篇训练细节挺接地气的，我最近就是后场高远球一到第三组就开始掉质量。', NULL, 6, 1, '2026-03-09 09:20:00', 0),
    (5007, 1004, 2003, 5006, 5006, '可以先把引拍和击球点稳定下来，很多业余球友不是没力量，而是出手点总在变。', NULL, 4, 1, '2026-03-09 09:33:00', 0),
    (5008, 1005, 2005, 0, 0, '如果报名页能增加一个最近常打搭档的选项，现场编排双打可能会更顺。', NULL, 1, 1, '2026-03-09 13:05:00', 0),
    (5009, 1007, 2002, 0, 0, '混双现在是真的快，网前封压慢半拍就会被连续追身，观感和前几年完全不一样。', NULL, 3, 1, '2026-03-07 18:35:00', 0),
    (5010, 1007, 2004, 5009, 5009, '所以很多组合发接发阶段就开始抢节奏，宁愿冒点风险也不愿意让对手舒服起球。', NULL, 2, 1, '2026-03-07 18:55:00', 0)
ON DUPLICATE KEY UPDATE
    article_id = VALUES(article_id),
    user_id = VALUES(user_id),
    parent_id = VALUES(parent_id),
    root_id = VALUES(root_id),
    content = VALUES(content),
    media_json = VALUES(media_json),
    like_count = VALUES(like_count),
    status = VALUES(status),
    created_at = VALUES(created_at),
    deleted = VALUES(deleted);

-- ==========================================
-- Additional randomized data for other sections (20-30 rows each)
-- ==========================================

-- 1) news_submission: 25 records
INSERT INTO news_submission (
    id, category_id, user_id, title, summary, tags, content_text,
    cover_url, video_url, media_json, status, audit_remark, created_at, deleted
)
SELECT
    8100 + n.no,
    (
        SELECT id FROM news_category WHERE code =
            CASE (n.no % 6)
                WHEN 0 THEN 'MATCH_NEWS'
                WHEN 1 THEN 'PLAYER_NEWS'
                WHEN 2 THEN 'EQUIPMENT_REVIEW'
                WHEN 3 THEN 'TRAINING_GUIDE'
                WHEN 4 THEN 'CLUB_EVENTS'
                ELSE 'INDUSTRY_INSIGHT'
            END
        LIMIT 1
    ) AS category_id,
    2001 + (n.no % 25) AS user_id,
    CONCAT('用户投稿示例-', LPAD(n.no, 2, '0'), '：羽球训练与赛事观察') AS title,
    CONCAT('第', n.no, '条投稿摘要，覆盖技战术、训练和赛事观点。') AS summary,
    CASE (n.no % 8)
        WHEN 0 THEN '全英公开赛,石宇奇,男单'
        WHEN 1 THEN '训练技巧,步伐训练,后场发力'
        WHEN 2 THEN '装备评测,YONEX,球拍'
        WHEN 3 THEN '俱乐部活动,双打战术,网前技术'
        WHEN 4 THEN '女单,陈雨菲,国羽'
        WHEN 5 THEN '行业观察,青少年培训,教练'
        WHEN 6 THEN '混双,发接发,战术'
        ELSE '男双,赛事分析,体能恢复'
    END AS tags,
    CONCAT('这是第', n.no, '条完整投稿内容。内容包含训练安排、比赛复盘与个人改进计划，适合前端列表及详情页展示。') AS content_text,
    CASE (n.no % 10)
        WHEN 0 THEN 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-1.jpg'
        WHEN 1 THEN 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-2.jpg'
        WHEN 2 THEN 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-3.webp'
        WHEN 3 THEN 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-4.webp'
        WHEN 4 THEN 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-5.webp'
        WHEN 5 THEN 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-6.webp'
        WHEN 6 THEN 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-7.png'
        WHEN 7 THEN 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-8.webp'
        WHEN 8 THEN 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-9.jpg'
        ELSE 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-10.jpg'
    END AS cover_url,
    NULL AS video_url,
    NULL AS media_json,
    CASE (n.no % 5)
        WHEN 0 THEN 2
        WHEN 1 THEN 1
        ELSE 0
    END AS status,
    CASE (n.no % 5)
        WHEN 0 THEN '内容偏离主题'
        WHEN 1 THEN '审核通过'
        ELSE NULL
    END AS audit_remark,
    DATE_SUB('2026-03-14 12:00:00', INTERVAL n.no HOUR) AS created_at,
    0 AS deleted
FROM (
    SELECT 1 AS no UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5
    UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10
    UNION ALL SELECT 11 UNION ALL SELECT 12 UNION ALL SELECT 13 UNION ALL SELECT 14 UNION ALL SELECT 15
    UNION ALL SELECT 16 UNION ALL SELECT 17 UNION ALL SELECT 18 UNION ALL SELECT 19 UNION ALL SELECT 20
    UNION ALL SELECT 21 UNION ALL SELECT 22 UNION ALL SELECT 23 UNION ALL SELECT 24 UNION ALL SELECT 25
) n
ON DUPLICATE KEY UPDATE
    category_id = VALUES(category_id),
    user_id = VALUES(user_id),
    title = VALUES(title),
    summary = VALUES(summary),
    tags = VALUES(tags),
    content_text = VALUES(content_text),
    cover_url = VALUES(cover_url),
    status = VALUES(status),
    audit_remark = VALUES(audit_remark),
    created_at = VALUES(created_at),
    deleted = VALUES(deleted);

-- 2) news_favorite: 25 records
INSERT IGNORE INTO news_favorite (id, article_id, user_id, created_at)
SELECT
    6100 + n.no,
    1001 + (n.no % 30) AS article_id,
    2001 + ((n.no * 3) % 25) AS user_id,
    DATE_SUB('2026-03-14 12:00:00', INTERVAL (n.no * 2) HOUR) AS created_at
FROM (
    SELECT 1 AS no UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5
    UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10
    UNION ALL SELECT 11 UNION ALL SELECT 12 UNION ALL SELECT 13 UNION ALL SELECT 14 UNION ALL SELECT 15
    UNION ALL SELECT 16 UNION ALL SELECT 17 UNION ALL SELECT 18 UNION ALL SELECT 19 UNION ALL SELECT 20
    UNION ALL SELECT 21 UNION ALL SELECT 22 UNION ALL SELECT 23 UNION ALL SELECT 24 UNION ALL SELECT 25
) n;

-- 3) user_browse_history: 25 records
INSERT INTO user_browse_history (id, user_id, article_id, viewed_at)
SELECT
    7200 + n.no,
    2001 + ((n.no * 5) % 25) AS user_id,
    1001 + ((n.no * 7) % 30) AS article_id,
    DATE_SUB('2026-03-14 12:00:00', INTERVAL (n.no * 45) MINUTE) AS viewed_at
FROM (
    SELECT 1 AS no UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5
    UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10
    UNION ALL SELECT 11 UNION ALL SELECT 12 UNION ALL SELECT 13 UNION ALL SELECT 14 UNION ALL SELECT 15
    UNION ALL SELECT 16 UNION ALL SELECT 17 UNION ALL SELECT 18 UNION ALL SELECT 19 UNION ALL SELECT 20
    UNION ALL SELECT 21 UNION ALL SELECT 22 UNION ALL SELECT 23 UNION ALL SELECT 24 UNION ALL SELECT 25
) n
ON DUPLICATE KEY UPDATE
    user_id = VALUES(user_id),
    article_id = VALUES(article_id),
    viewed_at = VALUES(viewed_at);

-- 4) cms_banner: 20 records
INSERT INTO cms_banner (id, title, image_url, target_type, target_value, sort_no, status, start_time, end_time, deleted)
SELECT
    3200 + n.no,
    CONCAT('推荐专题轮播-', LPAD(n.no, 2, '0')),
    CASE (n.no % 10)
        WHEN 0 THEN 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-1.jpg'
        WHEN 1 THEN 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-2.jpg'
        WHEN 2 THEN 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-3.webp'
        WHEN 3 THEN 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-4.webp'
        WHEN 4 THEN 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-5.webp'
        WHEN 5 THEN 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-6.webp'
        WHEN 6 THEN 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-7.png'
        WHEN 7 THEN 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-8.webp'
        WHEN 8 THEN 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-9.jpg'
        ELSE 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-10.jpg'
    END AS image_url,
    'ARTICLE' AS target_type,
    CAST(1001 + (n.no % 30) AS CHAR) AS target_value,
    n.no AS sort_no,
    CASE WHEN n.no % 7 = 0 THEN 0 ELSE 1 END AS status,
    '2026-03-01 00:00:00' AS start_time,
    '2026-05-01 00:00:00' AS end_time,
    0 AS deleted
FROM (
    SELECT 1 AS no UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5
    UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10
    UNION ALL SELECT 11 UNION ALL SELECT 12 UNION ALL SELECT 13 UNION ALL SELECT 14 UNION ALL SELECT 15
    UNION ALL SELECT 16 UNION ALL SELECT 17 UNION ALL SELECT 18 UNION ALL SELECT 19 UNION ALL SELECT 20
) n
ON DUPLICATE KEY UPDATE
    title = VALUES(title),
    image_url = VALUES(image_url),
    target_type = VALUES(target_type),
    target_value = VALUES(target_value),
    sort_no = VALUES(sort_no),
    status = VALUES(status),
    start_time = VALUES(start_time),
    end_time = VALUES(end_time),
    deleted = VALUES(deleted);

-- 5) sys_operation_log: 20 records
INSERT INTO sys_operation_log (
    id, admin_id, module_name, operation_type, request_uri, request_method, ip_address, result_code, created_at
)
SELECT
    9100 + n.no,
    1,
    CASE (n.no % 5)
        WHEN 0 THEN '文章管理'
        WHEN 1 THEN '评论管理'
        WHEN 2 THEN '用户管理'
        WHEN 3 THEN '标签管理'
        ELSE '轮播管理'
    END AS module_name,
    CASE (n.no % 4)
        WHEN 0 THEN 'CREATE'
        WHEN 1 THEN 'UPDATE'
        WHEN 2 THEN 'DELETE'
        ELSE 'QUERY'
    END AS operation_type,
    CASE (n.no % 5)
        WHEN 0 THEN '/api/admin/articles'
        WHEN 1 THEN '/api/admin/comments'
        WHEN 2 THEN '/api/admin/users'
        WHEN 3 THEN '/api/admin/tags'
        ELSE '/api/admin/banners'
    END AS request_uri,
    CASE (n.no % 4)
        WHEN 0 THEN 'POST'
        WHEN 1 THEN 'PUT'
        WHEN 2 THEN 'DELETE'
        ELSE 'GET'
    END AS request_method,
    CONCAT('10.27.248.', 10 + n.no) AS ip_address,
    200 AS result_code,
    DATE_SUB('2026-03-14 12:00:00', INTERVAL (n.no * 30) MINUTE) AS created_at
FROM (
    SELECT 1 AS no UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5
    UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10
    UNION ALL SELECT 11 UNION ALL SELECT 12 UNION ALL SELECT 13 UNION ALL SELECT 14 UNION ALL SELECT 15
    UNION ALL SELECT 16 UNION ALL SELECT 17 UNION ALL SELECT 18 UNION ALL SELECT 19 UNION ALL SELECT 20
) n
ON DUPLICATE KEY UPDATE
    module_name = VALUES(module_name),
    operation_type = VALUES(operation_type),
    request_uri = VALUES(request_uri),
    request_method = VALUES(request_method),
    ip_address = VALUES(ip_address),
    result_code = VALUES(result_code),
    created_at = VALUES(created_at);

INSERT INTO news_submission (
    id, category_id, user_id, title, summary, content_text, cover_url, video_url, media_json, status, audit_remark, created_at, deleted
)
SELECT 8001, id, 2001, '社区混双交流赛现场速递', '今晚俱乐部交流赛氛围很好，现场组织和分组都比以前更成熟。',
       '今晚参加了社区混双交流赛，现场分组更细，热身区也安排得更合理。比赛中间还安排了初学者体验环节，整体参与感很强。后续如果能把候补和签到流程线上化，体验会再顺一层。',
       '',
       NULL,
       NULL,
       1,
       NULL,
       '2026-03-09 20:15:00',
       0
FROM news_category WHERE code = 'CLUB_EVENTS'
ON DUPLICATE KEY UPDATE
    category_id = VALUES(category_id),
    user_id = VALUES(user_id),
    title = VALUES(title),
    summary = VALUES(summary),
    content_text = VALUES(content_text),
    cover_url = VALUES(cover_url),
    video_url = VALUES(video_url),
    media_json = VALUES(media_json),
    status = VALUES(status),
    audit_remark = VALUES(audit_remark),
    created_at = VALUES(created_at),
    deleted = VALUES(deleted);

INSERT INTO news_submission (
    id, category_id, user_id, title, summary, content_text, cover_url, video_url, media_json, status, audit_remark, created_at, deleted
)
SELECT 8002, id, 2003, '训练营第三周打卡：后场高远球稳定度提升明显', '连续三周练习后，后场高远球的出球弧线和落点稳定度都有改善。',
       '教练安排的多球和步伐结合练习很有效，第三周开始明显感觉高远球更省力，落点也更靠后。准备下周继续补网前启动和二次上网，也想把自己的每周训练小结坚持写下来。',
       '',
       NULL,
       NULL,
       1,
       NULL,
       '2026-03-08 18:05:00',
       0
FROM news_category WHERE code = 'TRAINING_GUIDE'
ON DUPLICATE KEY UPDATE
    category_id = VALUES(category_id),
    user_id = VALUES(user_id),
    title = VALUES(title),
    summary = VALUES(summary),
    content_text = VALUES(content_text),
    cover_url = VALUES(cover_url),
    video_url = VALUES(video_url),
    media_json = VALUES(media_json),
    status = VALUES(status),
    audit_remark = VALUES(audit_remark),
    created_at = VALUES(created_at),
    deleted = VALUES(deleted);

INSERT INTO news_submission (
    id, category_id, user_id, title, summary, content_text, cover_url, video_url, media_json, status, audit_remark, created_at, deleted
)
SELECT 8003, id, 2004, '俱乐部晨练组开始试行双周复盘', '我们把晨练组最近两周的训练安排和到场情况做了一次简单复盘。',
       '这周晨练组第一次尝试了双周复盘，主要记录每次到场人数、训练主题和结束后的自由对抗反馈。虽然只是很轻量的记录方式，但对于后面安排分层训练和临时补位很有帮助。',
       '',
       NULL,
       NULL,
       1,
       NULL,
       '2026-03-09 07:40:00',
       0
FROM news_category WHERE code = 'CLUB_EVENTS'
ON DUPLICATE KEY UPDATE
    category_id = VALUES(category_id),
    user_id = VALUES(user_id),
    title = VALUES(title),
    summary = VALUES(summary),
    content_text = VALUES(content_text),
    cover_url = VALUES(cover_url),
    video_url = VALUES(video_url),
    media_json = VALUES(media_json),
    status = VALUES(status),
    audit_remark = VALUES(audit_remark),
    created_at = VALUES(created_at),
    deleted = VALUES(deleted);

INSERT INTO news_favorite (id, article_id, user_id, created_at)
VALUES
    (6001, 1001, 2001, '2026-03-08 20:15:00'),
    (6002, 1004, 2001, '2026-03-09 09:30:00'),
    (6003, 1004, 2003, '2026-03-09 09:45:00'),
    (6004, 1002, 2004, '2026-03-08 16:20:00'),
    (6005, 1006, 2005, '2026-03-08 11:30:00')
ON DUPLICATE KEY UPDATE
    created_at = VALUES(created_at);

INSERT INTO user_browse_history (id, user_id, article_id, viewed_at)
VALUES
    (7001, 2001, 1001, '2026-03-08 20:04:00'),
    (7002, 2001, 1004, '2026-03-09 09:18:00'),
    (7003, 2002, 1007, '2026-03-07 18:30:00'),
    (7004, 2003, 1006, '2026-03-08 11:10:00'),
    (7005, 2004, 1002, '2026-03-08 16:08:00')
ON DUPLICATE KEY UPDATE
    viewed_at = VALUES(viewed_at);

-- ==========================================
-- news_tag table
-- ==========================================
CREATE TABLE IF NOT EXISTS news_tag (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    name VARCHAR(64) NOT NULL COMMENT 'Tag name',
    sort_no INT NOT NULL DEFAULT 0 COMMENT 'Sort order',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1 enabled 0 disabled',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'Logical delete flag',
    PRIMARY KEY (id),
    UNIQUE KEY uk_news_tag_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='News tag table';

INSERT INTO news_tag (name, sort_no, status, deleted) VALUES
    ('全英公开赛', 1, 1, 0),
    ('石宇奇', 2, 1, 0),
    ('安赛龙', 3, 1, 0),
    ('陈雨菲', 4, 1, 0),
    ('国羽', 5, 1, 0),
    ('世锦赛', 6, 1, 0),
    ('汤尤杯', 7, 1, 0),
    ('奥运会', 8, 1, 0),
    ('男单', 9, 1, 0),
    ('女单', 10, 1, 0),
    ('男双', 11, 1, 0),
    ('女双', 12, 1, 0),
    ('混双', 13, 1, 0),
    ('印尼公开赛', 14, 1, 0),
    ('马来西亚公开赛', 15, 1, 0),
    ('丹麦公开赛', 16, 1, 0),
    ('中国公开赛', 17, 1, 0),
    ('YONEX', 18, 1, 0),
    ('Victor', 19, 1, 0),
    ('Li-Ning', 20, 1, 0),
    ('装备评测', 21, 1, 0),
    ('训练技巧', 22, 1, 0),
    ('步伐训练', 23, 1, 0),
    ('双打战术', 24, 1, 0),
    ('发接发', 25, 1, 0),
    ('网前技术', 26, 1, 0),
    ('后场发力', 27, 1, 0),
    ('俱乐部活动', 28, 1, 0),
    ('青少年培训', 29, 1, 0),
    ('行业观察', 30, 1, 0)
ON DUPLICATE KEY UPDATE
    sort_no = VALUES(sort_no),
    status = VALUES(status),
    deleted = VALUES(deleted);

-- ==========================================
-- Additional sys_user records (2006-2025)
-- ==========================================
INSERT INTO sys_user (id, openid, nickname, avatar, phone, gender, age, play_years, hometown, status, last_login_time, deleted)
VALUES
    (2006, 'demo-openid-2006', '后场高球王', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/6.jpg', '13800000006', '男', 28, 6, '北京', 1, '2026-03-10 08:20:00', 0),
    (2007, 'demo-openid-2007', '网前小妖精', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/7.jpg', '13800000007', '女', 24, 3, '上海', 1, '2026-03-10 09:15:00', 0),
    (2008, 'demo-openid-2008', '杀球机器人', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/8.jpg', '13800000008', '男', 32, 10, '广州', 1, '2026-03-09 19:40:00', 0),
    (2009, 'demo-openid-2009', '羽毛球爱好者小林', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/9.jpg', '13800000009', '男', 21, 2, '南京', 1, '2026-03-10 07:55:00', 0),
    (2010, 'demo-openid-2010', '混双搭档求组队', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/10.jpg', '13800000010', '女', 26, 4, '武汉', 1, '2026-03-09 22:30:00', 0),
    (2011, 'demo-openid-2011', '高远球职业户', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/1.jpg', '13800000011', '男', 35, 15, '成都', 1, '2026-03-08 18:10:00', 0),
    (2012, 'demo-openid-2012', '平抽挡控球手', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/2.jpg', '13800000012', '女', 29, 7, '杭州', 1, '2026-03-10 10:05:00', 0),
    (2013, 'demo-openid-2013', '连续进攻流派', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/3.png', '13800000013', '男', 27, 8, '深圳', 1, '2026-03-10 08:45:00', 0),
    (2014, 'demo-openid-2014', '防守反击专家', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/4.jpg', '13800000014', '男', 31, 12, '重庆', 1, '2026-03-07 20:00:00', 0),
    (2015, 'demo-openid-2015', '羽球新人报道', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/5.jpg', '13800000015', '女', 19, 1, '西安', 1, '2026-03-10 11:20:00', 0),
    (2016, 'demo-openid-2016', '发球局研究者', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/6.jpg', '13800000016', '男', 33, 11, '天津', 1, '2026-03-09 15:35:00', 0),
    (2017, 'demo-openid-2017', '双打配合控场', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/7.jpg', '13800000017', '男', 25, 5, '沈阳', 1, '2026-03-10 09:00:00', 0),
    (2018, 'demo-openid-2018', '女双底线硬拉', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/8.jpg', '13800000018', '女', 23, 4, '长沙', 1, '2026-03-09 17:20:00', 0),
    (2019, 'demo-openid-2019', '羽球装备控', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/9.jpg', '13800000019', '男', 30, 9, '济南', 1, '2026-03-08 12:00:00', 0),
    (2020, 'demo-openid-2020', '全面型选手小赵', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/10.jpg', '13800000020', '男', 28, 7, '郑州', 1, '2026-03-10 07:30:00', 0),
    (2021, 'demo-openid-2021', '早起打球的人', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/1.jpg', '13800000021', '女', 34, 8, '哈尔滨', 1, '2026-03-09 07:10:00', 0),
    (2022, 'demo-openid-2022', '扣杀不停歇', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/2.jpg', '13800000022', '男', 22, 3, '昆明', 1, '2026-03-10 20:40:00', 0),
    (2023, 'demo-openid-2023', '业余段位冲击者', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/3.png', '13800000023', '男', 26, 6, '合肥', 1, '2026-03-09 21:05:00', 0),
    (2024, 'demo-openid-2024', '训练营老学员', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/4.jpg', '13800000024', '女', 20, 2, '福州', 1, '2026-03-08 16:30:00', 0),
    (2025, 'demo-openid-2025', '羽球社区推广员', 'https://celeste-news.oss-cn-beijing.aliyuncs.com/avatar/5.jpg', '13800000025', '男', 37, 16, '宁波', 1, '2026-03-10 13:50:00', 0)
ON DUPLICATE KEY UPDATE
    nickname = VALUES(nickname),
    avatar = VALUES(avatar),
    phone = VALUES(phone),
    gender = VALUES(gender),
    age = VALUES(age),
    play_years = VALUES(play_years),
    hometown = VALUES(hometown),
    status = VALUES(status),
    last_login_time = VALUES(last_login_time),
    deleted = VALUES(deleted);

-- ==========================================
-- Additional news_article records (1009-1030)
-- ==========================================
INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1009, id, '石宇奇备战全英赛：脚步调整进入收官阶段，技术储备基本到位', '石宇奇团队透露，本次全英赛前的备战以战术复盘和步伐精调为主，主动攻击端的选择逻辑有专项训练支撑。', '石宇奇,全英公开赛,男单,备战', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-9.jpg', '体育编辑部', '羽球前线', 1, 1, 0, 1, 2890, 3, 21, 12, 4, '2026-03-10 10:00:00', 1, 1, 0 FROM news_category WHERE code = 'PLAYER_NEWS'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1010, id, '陈雨菲赛前状态分析：体能和落点执行是本场决定性因素', '陈雨菲近期参赛表现显示，当体能储备充足时，其后场压制和网前封网的节奏明显更主动，是本轮晋级关键。', '陈雨菲,女单,国羽,赛前分析', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-10.jpg', '林晓薇', '世界羽联观察', 1, 1, 0, 1, 2340, 2, 18, 9, 3, '2026-03-09 16:00:00', 1, 1, 0 FROM news_category WHERE code = 'PLAYER_NEWS'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1011, id, '全英赛首轮综述：国羽四单全胜，女双大比分告捷', '国羽首轮整体发挥稳定，四位单打选手均直落两局晋级，女双组合在防守转进攻的节奏控制上也有明显改善。', '全英公开赛,国羽,首轮综述,女双', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-1.jpg', '陈知羽', '羽球前线', 1, 1, 1, 1, 3560, 5, 31, 20, 8, '2026-03-11 08:30:00', 1, 1, 0 FROM news_category WHERE code = 'MATCH_NEWS'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1012, id, 'YONEX最新弓箭系列上手实测：速度感提升但甜区宽容度略降', '新版弓箭系列中杆弹性有进步，过顶球和劈杀的手感反馈清晰，但甜区偏小，对于非职业选手需要适应期。', 'YONEX,装备评测,弓箭系列,球拍测评', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-3.webp', '装备实验室', '羽球装备评测', 1, 1, 0, 1, 2150, 3, 16, 8, 2, '2026-03-08 20:00:00', 1, 1, 0 FROM news_category WHERE code = 'EQUIPMENT_REVIEW'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1013, id, 'Victor驱动9系列实测：控球型选手的高性价比替代方案', 'Victor驱动9定位均衡偏控球，中杆回弹均匀，平抽挡和拉吊转换感较好，整体性价比在同档位球拍中处于前列。', 'Victor,装备评测,驱动9,控球球拍', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-5.webp', '装备实验室', '羽球装备评测', 1, 1, 0, 0, 1620, 2, 12, 5, 1, '2026-03-07 14:30:00', 1, 1, 0 FROM news_category WHERE code = 'EQUIPMENT_REVIEW'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1014, id, '网前技术5个常见失误及针对性修正方法', '网前推扑和挡短球失误多出现在启动时机和握拍松紧度上，通过重复模式训练，大多数业余球友两到三周可以看到明显改善。', '网前技术,训练技巧,扑球,挡短球', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-4.webp', '教练赵川', '训练教学室', 1, 1, 0, 1, 3120, 4, 28, 16, 5, '2026-03-10 09:30:00', 1, 1, 0 FROM news_category WHERE code = 'TRAINING_GUIDE'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1015, id, '步伐训练体系重构：从随机落点到专项强化的过渡路径', '多数业余球友步伐训练从随机落点多球开始，但缺乏从随机到专项的逐步过渡计划，导致技术稳定性长期不足。', '步伐训练,训练技巧,专项强化,多球训练', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-8.webp', '陈志强教练', '训练教学室', 1, 1, 0, 0, 1780, 2, 14, 7, 2, '2026-03-06 10:00:00', 1, 1, 0 FROM news_category WHERE code = 'TRAINING_GUIDE'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1016, id, '双打战术课：前场封压节奏与后场连续攻击的配合建立', '双打训练核心不是各自发挥，而是前后场信号建立和位置感的形成，本文拆解了高水平业余组合的默契构建过程。', '双打战术,网前技术,训练技巧,配合默契', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-7.png', '教练赵川', '训练教学室', 1, 1, 0, 1, 2460, 3, 22, 11, 3, '2026-03-09 14:00:00', 1, 1, 0 FROM news_category WHERE code = 'TRAINING_GUIDE'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1017, id, '汤尤杯选拔赛名单公示，多位年轻选手首次入围国家队大名单', '本次汤尤杯选拔赛名单中，三位90后新秀首次进入国家队候选阵容，预计将在混双和男单位置上形成竞争格局。', '汤尤杯,国羽,选拔赛,青年选手', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-2.jpg', '体育编辑部', '羽球前线', 1, 1, 0, 1, 3210, 4, 27, 15, 6, '2026-03-10 11:00:00', 1, 1, 0 FROM news_category WHERE code = 'MATCH_NEWS'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1018, id, '女双组合战术升级：交叉轮转频次明显提高，被动防守减少', '国羽女双近期在前场协作和后场换位上做出了针对性调整，整体被动拉吊局面大幅减少，主动压制比例提升显著。', '女双,国羽,战术升级,轮转', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-6.webp', '宋辰', '技战术周报', 1, 1, 0, 0, 1430, 2, 11, 6, 2, '2026-03-08 13:00:00', 1, 1, 0 FROM news_category WHERE code = 'MATCH_NEWS'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1019, id, '羽毛球馆运营数字化趋势：会员管理和场地预约系统加速迭代', '越来越多中小型羽毛球馆开始引入数字化管理工具，主要集中在会员积分、场地预约和教练排课三个方向。', '行业观察,数字化运营,场地预约,会员管理', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-9.jpg', '顾宁', '羽球商业观察', 1, 1, 0, 0, 1180, 1, 8, 3, 1, '2026-03-07 16:00:00', 1, 1, 0 FROM news_category WHERE code = 'INDUSTRY_INSIGHT'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1020, id, '城市羽毛球联赛走向常态化，参赛人数突破历史新高', '多个城市的业余联赛已从年度赛事转型为按季运营，参赛人数在2025年底突破历史记录，商业冠名也持续活跃。', '俱乐部活动,行业观察,城市联赛,业余赛事', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-10.jpg', '行业研究员顾宁', '羽球商业观察', 1, 1, 0, 0, 1350, 2, 10, 5, 1, '2026-03-06 09:00:00', 1, 1, 0 FROM news_category WHERE code = 'INDUSTRY_INSIGHT'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1021, id, '社区球馆开放夜间专属赛道，吸引上班族群体参与', '多家社区球馆将夜间时段（21:00后）定价下调30%，并推出自由对抗、混搭组队等形式，参与粘性大幅提升。', '俱乐部活动,场地预约,上班族,夜间场', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-5.webp', '俱乐部运营组', '城北羽球社', 1, 1, 0, 0, 892, 1, 7, 3, 1, '2026-03-09 22:00:00', 1, 1, 0 FROM news_category WHERE code = 'CLUB_EVENTS'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1022, id, 'Li-Ning N90四代入门评测：攻守出色但碳纤材质略偏软', 'Li-Ning N90四代在价格带内综合表现不俗，高远球和突击的手感都比较清晰，但碳纤维材质略偏软，连续防守后会影响回球质量。', 'Li-Ning,装备评测,N90,球拍推荐', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-3.webp', '装备实验室', '羽球装备评测', 1, 1, 0, 0, 1890, 2, 15, 7, 2, '2026-03-05 11:00:00', 1, 1, 0 FROM news_category WHERE code = 'EQUIPMENT_REVIEW'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1023, id, '发接发专项训练：缩短我方被动时间的三个关键动作', '发接发的质量往往决定前三拍的主动权，本文从接发位置站位、接发挥拍时机和回球方向选择三个维度拆解了提升路径。', '发接发,训练技巧,步伐训练,前三拍', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-4.webp', '教练赵川', '训练教学室', 1, 1, 0, 0, 2250, 3, 19, 10, 3, '2026-03-08 10:30:00', 1, 1, 0 FROM news_category WHERE code = 'TRAINING_GUIDE'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1024, id, '马来西亚公开赛签表分析：国羽男单上半区竞争最为激烈', '马来西亚公开赛抽签结果出炉，国羽男单主力集中于上半区，预计四强战将提前上演对决，为全英赛热身。', '马来西亚公开赛,男单,国羽,签表分析', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-1.jpg', '陈知羽', '羽球前线', 1, 1, 0, 1, 2680, 3, 23, 13, 4, '2026-03-04 19:00:00', 1, 1, 0 FROM news_category WHERE code = 'MATCH_NEWS'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1025, id, '企业羽球队组建热潮：团队赛事正成为新的员工活动标配', '不少中型企业开始组建内部羽球队参加城市联赛，这一趋势不仅提升员工活动参与度，也推动了企业包场馆数量攀升。', '俱乐部活动,企业羽球,城市联赛,行业观察', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-6.webp', '顾宁', '羽球商业观察', 1, 1, 0, 0, 1050, 1, 9, 4, 1, '2026-03-03 15:00:00', 1, 1, 0 FROM news_category WHERE code = 'CLUB_EVENTS'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1026, id, '奥运选拔积分制调整后的格局变化：混双竞争格局重塑', '奥运积分规则调整后，多支组合的出赛策略产生变化，部分混双组合选择放弃部分低级别赛事，专注世界顶级超级系列赛。', '奥运会,混双,积分制,战略选择', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-7.png', '宋辰', '技战术周报', 1, 1, 0, 1, 2910, 3, 25, 14, 5, '2026-03-02 10:00:00', 1, 1, 0 FROM news_category WHERE code = 'MATCH_NEWS'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1027, id, '球拍穿线张力选择指南：进攻型和防守型拉线逻辑完全不同', '穿线磅数不是越高越好，进攻型选手更看重弹性和反馈，防守型更在乎控制感，本文给出了不同风格选手的参考张力范围。', 'YONEX,Victor,装备评测,穿线磅数', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-3.webp', '装备实验室', '羽球装备评测', 1, 1, 0, 0, 2040, 3, 17, 9, 2, '2026-03-01 12:00:00', 1, 1, 0 FROM news_category WHERE code = 'EQUIPMENT_REVIEW'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1028, id, '丹麦公开赛展望：欧洲球员主场优势明显，国羽需早做应对', '丹麦公开赛历来是欧洲选手的强项赛段，场地条件和观众气氛对欧洲球员明显有利，国羽历来需要更好的心态管理才能稳定发挥。', '丹麦公开赛,国羽,欧洲球员,赛前预测', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-2.jpg', '黄子航', '世界羽联观察', 1, 1, 0, 0, 1760, 2, 13, 7, 2, '2026-02-28 17:00:00', 1, 1, 0 FROM news_category WHERE code = 'MATCH_NEWS'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1029, id, '后场发力训练：髋部带动与引拍时机的系统训练方法', '多数业余球友后场力量不足的根源在于引拍和髋部发力顺序错误，通过拆解动作并配合多球专项训练可在短期内见效。', '后场发力,训练技巧,步伐训练,髋部带动', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-8.webp', '陈志强教练', '训练教学室', 1, 1, 0, 0, 2130, 3, 18, 10, 3, '2026-02-27 09:30:00', 1, 1, 0 FROM news_category WHERE code = 'TRAINING_GUIDE'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

INSERT INTO news_article (
    id, category_id, title, summary, tags, cover_type, cover_url, author_name, source_name,
    content_type, status, is_top, is_hot, view_count, favorite_count, like_count, share_count, comment_count,
    publish_time, created_by, updated_by, deleted
) SELECT 1030, id, '青少年培训结构性问题：训练量超载与体能恢复管理失衡', '多地青少年训练营对体能恢复重视程度不足，导致部分学员进阶期后出现训练疲惫和伤病集中现象，值得业界讨论。', '青少年培训,训练技巧,体能恢复,行业观察', 1, 'https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-8.webp', '青训观察员', '训练教学室', 1, 1, 0, 0, 1540, 2, 12, 6, 2, '2026-02-25 14:00:00', 1, 1, 0 FROM news_category WHERE code = 'TRAINING_GUIDE'
ON DUPLICATE KEY UPDATE category_id=VALUES(category_id), title=VALUES(title), summary=VALUES(summary), tags=VALUES(tags), cover_url=VALUES(cover_url), author_name=VALUES(author_name), status=VALUES(status), is_top=VALUES(is_top), is_hot=VALUES(is_hot), view_count=VALUES(view_count), favorite_count=VALUES(favorite_count), like_count=VALUES(like_count), share_count=VALUES(share_count), comment_count=VALUES(comment_count), publish_time=VALUES(publish_time), deleted=VALUES(deleted);

-- article_content for new articles
INSERT INTO news_article_content (article_id, content_html, content_text, video_url, attachments_json)
VALUES
    (1009, '<p>石宇奇团队在全英赛前训练营的最后阶段，主要工作集中在脚步微调和重点战术场景复盘。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-9.jpg" /></p><p>从公开信息来看，石宇奇对本次全英赛的上半区签运较为利好，首轮可能遇到排名靠后的欧洲新秀。</p>', '石宇奇团队在全英赛前训练营的最后阶段，主要工作集中在脚步微调和重点战术场景复盘。从公开信息来看，石宇奇对本次全英赛的上半区签运较为利好，首轮可能遇到排名靠后的欧洲新秀。', NULL, NULL),
    (1010, '<p>陈雨菲近期多站赛事表现呈现出明显的体能关联性，体力充沛局面的落点执行精度和被动局面的节奏控制都更出色。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-10.jpg" /></p>', '陈雨菲近期多站赛事表现呈现出明显的体能关联性，体力充沛局面的落点执行精度和被动局面的节奏控制都更出色。本次备战数据显示她的体能组均保持在最佳区间。', NULL, NULL),
    (1011, '<p>全英赛首轮，国羽在单打和女双项目上均取得开门红。</p><p>男单和女单主力选手均以直落两局晋级，发挥稳健。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-1.jpg" /></p>', '全英赛首轮，国羽在单打和女双项目上均取得开门红。男单和女单主力选手均以直落两局晋级，发挥稳健。女双组合在防守一端减少了被动拉吊失误，技战术执行获教练组赛后肯定。', NULL, NULL),
    (1012, '<p>YONEX弓箭最新系列的手感升级体现在中杆弹性的提升和过顶球的回弹节奏上。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-3.webp" /></p><p>甜区收窄是本次版本迭代的主要取舍点，对于水平参差的业余球友需要特别注意适应时间。</p>', 'YONEX弓箭最新系列的手感升级体现在中杆弹性的提升和过顶球的回弹节奏上。甜区收窄是本次版本迭代的主要取舍点，对于水平参差的业余球友需要特别注意适应时间。', NULL, NULL),
    (1013, '<p>Victor驱动9系列在同价位的控球型球拍中属于均衡性出众的选择。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-5.webp" /></p>', 'Victor驱动9系列在同价位的控球型球拍中属于均衡性出众的选择，平抽挡手感细腻，拉吊转换的响应速度符合大多数业余球友的使用习惯。', NULL, NULL),
    (1014, '<p>网前推扑失误的核心原因不是力量不足，而是启动时机和握拍松紧度的配合问题。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-4.webp" /></p>', '网前推扑失误的核心原因不是力量不足，而是启动时机和握拍松紧度的配合问题。通过重复模式训练，大多数业余球友两到三周可以看到明显改善。', NULL, NULL),
    (1015, '<p>步伐训练的常见误区是过早引入随机多球，导致基础启动动作还没稳定就开始追求覆盖范围。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-8.webp" /></p>', '步伐训练的常见误区是过早引入随机多球，导致基础启动动作还没稳定就开始追求覆盖范围。建议先专项后随机，循序渐进地建立稳定的步伐启动习惯。', NULL, NULL),
    (1016, '<p>双打训练中，很多业余组合的问题不在于个人技术，而是在于缺乏清晰的位置分工和信号体系。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-7.png" /></p>', '双打训练中，很多业余组合的问题不在于个人技术，而是在于缺乏清晰的位置分工和信号体系。本文拆解了高水平业余组合的默契构建过程。', NULL, NULL),
    (1017, '<p>汤尤杯选拔名单公布，多位90后新秀首度进入国家队大视野。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-2.jpg" /></p>', '汤尤杯选拔名单公布，多位90后新秀首度进入国家队大视野。混双项目的竞争最为激烈，老将与新锐的排名差距正在快速缩小。', NULL, NULL),
    (1018, '<p>国羽女双近期在技战术层面做出了针对性调整，交叉轮转频次和节奏的改变最为显著。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-6.webp" /></p>', '国羽女双近期在技战术层面做出了针对性调整，交叉轮转频次和节奏的改变最为显著，主动压制比例的提升也为后续大赛积累了信心。', NULL, NULL),
    (1019, '<p>数字化工具正在改变中小型羽毛球馆的运营方式，尤其是在会员管理和场地预约两个高频场景上。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-9.jpg" /></p>', '数字化工具正在改变中小型羽毛球馆的运营方式，尤其是在会员管理和场地预约两个高频场景上，投入回报周期通常在半年内就能显现。', NULL, NULL),
    (1020, '<p>城市业余羽球联赛正在从一年一度的大赛模式，逐渐演化为按季常态化运营的赛事品牌。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-10.jpg" /></p>', '城市业余羽球联赛正在从一年一度的大赛模式，逐渐演化为按季常态化运营的赛事品牌。参赛人数的持续增长，带动了相关冠名和场地赞助市场的同步扩张。', NULL, NULL),
    (1021, '<p>社区球馆将夜间时段定位为差异化运营的核心场景，目标受众主要是工作繁忙的上班族群体。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-5.webp" /></p>', '社区球馆将夜间时段定位为差异化运营的核心场景，目标受众主要是工作繁忙的上班族群体，混搭组队和自由对抗赛制大幅降低了参与门槛。', NULL, NULL),
    (1022, '<p>Li-Ning N90四代在碳纤维材质和中杆硬度方面有所取舍，整体适合喜欢清晰手感反馈的进攻偏全能型选手。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-3.webp" /></p>', 'Li-Ning N90四代在碳纤维材质和中杆硬度方面有所取舍，整体适合喜欢清晰手感反馈的进攻偏全能型选手，防守型球友在连续被动时需要更多发力补偿。', NULL, NULL),
    (1023, '<p>发接发是现代羽毛球的关键技术，而接发技术的提升不是靠练力量，而是靠反应位置和挥拍时机的精准化。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-4.webp" /></p>', '发接发是现代羽毛球的关键技术，而接发技术的提升不是靠练力量，而是靠反应位置和挥拍时机的精准化。本文从位置站位、接发挥拍时机和回球方向三个维度详细解析。', NULL, NULL),
    (1024, '<p>马来西亚公开赛的签表分析显示，国羽男单主力选手在签运上较为集中，预计半决赛前便会有焦点对决。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-1.jpg" /></p>', '马来西亚公开赛的签表分析显示，国羽男单主力选手在签运上较为集中，预计半决赛前便会有焦点对决，这也为全英赛热身提供了极佳的练兵机会。', NULL, NULL),
    (1025, '<p>越来越多的企业将组建羽球队参加城市联赛，纳入员工福利和团建计划的一部分。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-6.webp" /></p>', '越来越多的企业将组建羽球队参加城市联赛，纳入员工福利和团建计划的一部分。这一趋势直接拉动了企业包场和定制赛事服务的需求增长。', NULL, NULL),
    (1026, '<p>奥运选拔积分规则在本赛季调整后，多支混双组合开始重新规划年度参赛策略。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-7.png" /></p>', '奥运选拔积分规则在本赛季调整后，多支混双组合开始重新规划年度参赛策略。部分组合选择放弃低级别赛事，将精力集中在世界超级系列赛的积分争夺上。', NULL, NULL),
    (1027, '<p>穿线张力选择是很多业余球友容易忽视的装备细节，其实对球感和出球质量的影响不亚于球拍型号本身。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-3.webp" /></p>', '穿线张力选择是很多业余球友容易忽视的装备细节，其实对球感和出球质量的影响不亚于球拍型号本身。不同打法风格、不同气候环境下的最优磅数范围各有不同。', NULL, NULL),
    (1028, '<p>丹麦公开赛是欧洲赛季的重要节点，历史数据显示国羽在此赛场的胜率相较主场有明显下降。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-2.jpg" /></p>', '丹麦公开赛是欧洲赛季的重要节点，历史数据显示国羽在此赛场的胜率相较主场有明显下降。如何应对客场气氛、调整赛前状态管理是关键课题。', NULL, NULL),
    (1029, '<p>后场发力的核心是引拍时机和髋部主动带动的有机结合，而非单纯的手臂挥动加速。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-8.webp" /></p>', '后场发力的核心是引拍时机和髋部主动带动的有机结合，而非单纯的手臂挥动加速。通过拆解动作并配合多球专项训练，多数业余球友在集中训练两周后即可感受到明显变化。', NULL, NULL),
    (1030, '<p>青少年训练营体能超载的问题，近年来受到越来越多专项研究人员的关注。</p><p><img src="https://celeste-news.oss-cn-beijing.aliyuncs.com/image/Badminton_Images/badminton-8.webp" /></p>', '青少年训练营体能超载的问题，近年来受到越来越多专项研究人员的关注。合理的恢复周期不仅能降低伤病率，还能提升技术动作在高强度训练后的保留质量。', NULL, NULL)
ON DUPLICATE KEY UPDATE
    content_html = VALUES(content_html),
    content_text = VALUES(content_text),
    video_url = VALUES(video_url),
    attachments_json = VALUES(attachments_json);

-- ==========================================
-- Additional news_comment records (5011-5040)
-- ==========================================
INSERT INTO news_comment (id, article_id, user_id, parent_id, root_id, content, media_json, like_count, status, created_at, deleted)
VALUES
    (5011, 1009, 2006, 0, 0, '石宇奇这次备战细节很扎实，脚步专项调整在上次马来西亚赛失误后就该有的，期待首轮发挥。', NULL, 5, 1, '2026-03-10 10:30:00', 0),
    (5012, 1009, 2007, 5011, 5011, '脚步稳了之后后场攻击点也更稳，期待这次全英能打进前四。', NULL, 3, 1, '2026-03-10 10:45:00', 0),
    (5013, 1011, 2008, 0, 0, '首轮四单全胜开局很好，但欧洲选手的主场优势在后几轮才会体现出来，不能大意。', NULL, 7, 1, '2026-03-11 09:00:00', 0),
    (5014, 1011, 2009, 5013, 5013, '说得对，女双能在第一轮控制住节奏已经很不容易，后续对欧洲组合难度会上来。', NULL, 4, 1, '2026-03-11 09:20:00', 0),
    (5015, 1011, 2010, 0, 0, '今年全英国羽整体状态不错，期待混双也能一路走稳，拿一个好成绩。', NULL, 6, 1, '2026-03-11 10:05:00', 0),
    (5016, 1012, 2019, 0, 0, '弓箭新系列甜区变小让很多业余球友不适应，建议先在网前轻球做适应，再慢慢上后场强度。', NULL, 8, 1, '2026-03-09 08:15:00', 0),
    (5017, 1012, 2011, 5016, 5016, '同感，之前用旧版的甜区大得多，这次换了版本失误率明显上升，考虑换回去。', NULL, 3, 1, '2026-03-09 08:40:00', 0),
    (5018, 1014, 2013, 0, 0, '网前扑球失误一直是我的老问题，这篇说到了握拍松紧度，我之前根本没意识到这个变量。', NULL, 9, 1, '2026-03-10 10:00:00', 0),
    (5019, 1014, 2015, 5018, 5018, '握拍松紧度确实很关键，上网前放松、触球瞬间收紧是基本要领，多练几次会变成肌肉记忆。', NULL, 5, 1, '2026-03-10 10:25:00', 0),
    (5020, 1014, 2017, 0, 0, '赵川教练这系列文章我都存了，网前技术的几个关键点讲得非常系统。', NULL, 4, 1, '2026-03-10 11:00:00', 0),
    (5021, 1016, 2012, 0, 0, '双打信号体系这篇很有用，我和搭档平时就因为前后场换位漏洞吃了很多分。', NULL, 6, 1, '2026-03-09 14:30:00', 0),
    (5022, 1016, 2020, 5021, 5021, '固定几个口令暗号其实效率很高，"我上"、"退"这两个在业余双打里就够用了。', NULL, 4, 1, '2026-03-09 14:50:00', 0),
    (5023, 1017, 2022, 0, 0, '新人进汤尤杯大名单是个好信号，老队员的传帮带对这些年轻选手的快速成长很重要。', NULL, 5, 1, '2026-03-10 11:30:00', 0),
    (5024, 1017, 2023, 5023, 5023, '混双项目积分差距小说明实力均衡，这对整体战绩其实是利好，不容易被对手重点针对。', NULL, 3, 1, '2026-03-10 11:45:00', 0),
    (5025, 1019, 2016, 0, 0, '我们球馆用的是本地小软件，功能有限，但比纸质签到强多了，期待有更成熟的解决方案。', NULL, 2, 1, '2026-03-07 17:00:00', 0),
    (5026, 1021, 2010, 0, 0, '夜间场折扣+自由组队这个模式对上班族太友好了，希望我们这边的球馆也可以推行。', NULL, 7, 1, '2026-03-09 22:30:00', 0),
    (5027, 1021, 2015, 5026, 5026, '关键是要有稳定的场次保证，不然约到一半发现场地满了很扫兴。', NULL, 4, 1, '2026-03-09 22:45:00', 0),
    (5028, 1023, 2018, 0, 0, '发接发站位这个细节真的很多人忽视，半场偏后站位导致接发到位率差了很多。', NULL, 6, 1, '2026-03-08 11:00:00', 0),
    (5029, 1023, 2021, 5028, 5028, '判断落点那一下如果犹豫的话，滑步出发的时机就全错了，要先建立准确判断再练步伐。', NULL, 4, 1, '2026-03-08 11:20:00', 0),
    (5030, 1024, 2014, 0, 0, '马来西亚签表出来确实上半区很热，多位主力碰面几率大，这站比赛会很精彩。', NULL, 5, 1, '2026-03-04 19:30:00', 0),
    (5031, 1026, 2008, 0, 0, '积分制调整后混双赛程变得更有战略性了，不是每一站都值得全力冲，而是要看积分产出比。', NULL, 7, 1, '2026-03-02 10:30:00', 0),
    (5032, 1026, 2013, 5031, 5031, '这也导致部分低级别赛事观赏性下降，顶级组合缺席太多会影响赛事整体水平。', NULL, 3, 1, '2026-03-02 10:50:00', 0),
    (5033, 1027, 2019, 0, 0, '磅数我一直纠结，现在打的是26磅，感觉控球还好但爆发感稍弱，要不要试试28磅？', NULL, 4, 1, '2026-03-01 12:30:00', 0),
    (5034, 1027, 2011, 5033, 5033, '看你的打法类型，进攻为主可以考虑提高一到两磅，控球为主就别动了，体感差异很大。', NULL, 5, 1, '2026-03-01 12:50:00', 0),
    (5035, 1028, 2006, 0, 0, '丹麦赛场的气氛确实对安赛龙这些欧洲球员有很大加成，赛场内的助威声对专注力影响不小。', NULL, 5, 1, '2026-02-28 17:30:00', 0),
    (5036, 1029, 2009, 0, 0, '髋部发力那部分讲得很好，我之前全靠手臂甩，高远球总是不够穿透力，现在开始专注核心带动。', NULL, 8, 1, '2026-02-27 10:00:00', 0),
    (5037, 1029, 2007, 5036, 5036, '建议配合深蹲和仰卧起坐把核心力量练起来，单靠技术动作改变的效果会慢一些。', NULL, 5, 1, '2026-02-27 10:20:00', 0),
    (5038, 1013, 2020, 0, 0, 'Victor驱动9的性价比确实高，我用了半年，拉吊和平抽挡手感都挺好，推荐给新手入坑。', NULL, 6, 1, '2026-03-07 15:00:00', 0),
    (5039, 1015, 2022, 0, 0, '步伐体系这个思路很正确，很多初学者一上来就要打比赛用随机多球，基础动作还没稳就开始错。', NULL, 4, 1, '2026-03-06 10:30:00', 0),
    (5040, 1010, 2024, 0, 0, '陈雨菲的体能恢复管理一直是她相比其他顶尖选手的明显优势，赛程密集时这个差距会被放大。', NULL, 3, 1, '2026-03-09 16:30:00', 0)
ON DUPLICATE KEY UPDATE
    article_id = VALUES(article_id),
    user_id = VALUES(user_id),
    parent_id = VALUES(parent_id),
    root_id = VALUES(root_id),
    content = VALUES(content),
    media_json = VALUES(media_json),
    like_count = VALUES(like_count),
    status = VALUES(status),
    created_at = VALUES(created_at),
    deleted = VALUES(deleted);
