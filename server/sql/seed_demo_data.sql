USE news_system;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 1) 演示用户
INSERT INTO users (username, real_name, openid, role, status, deleted)
VALUES ('demo_user_2001', '演示用户', 'demo-openid-2001', 'USER', 1, 0)
ON DUPLICATE KEY UPDATE status = 1, deleted = 0;

INSERT INTO user_profile (user_id, nickname, avatar_url, bio, deleted)
SELECT u.id,
       '林场边的高远球',
       'https://dummyimage.com/160x160/0f766e/ffffff&text=U',
       '羽毛球爱好者，欢迎交流技术与赛事观点。',
       0
FROM users u
WHERE u.openid = 'demo-openid-2001'
  AND NOT EXISTS (
    SELECT 1 FROM user_profile p WHERE p.user_id = u.id AND p.deleted = 0
  );

-- 2) 分类/标签（补齐基础字典）
INSERT IGNORE INTO article_category (id, name, code, sort_no, status, deleted)
VALUES (1, '赛事资讯', 'MATCH', 1, 1, 0),
       (2, '技术教学', 'SKILL', 2, 1, 0),
       (3, '装备评测', 'EQUIPMENT', 3, 1, 0);

INSERT IGNORE INTO article_tags (id, name, sort_no, status, deleted)
VALUES (1, '全英公开赛', 1, 1, 0),
       (2, '国羽', 2, 1, 0),
       (3, '训练技巧', 3, 1, 0),
       (4, '装备评测', 4, 1, 0);

-- 3) 首页/详情可见文章
INSERT INTO articles (
  id, category_id, author_user_id, title, cover, summary, tags, content,
  content_type, cover_type, author_name, source_name,
  status, audit_status, is_top, is_hot, publish_time,
  view_count, like_count, favorite_count, comment_count, share_count,
  deleted
)
SELECT 10001,
       1,
       u.id,
       '苏杯前瞻：国羽男单状态回升，双打仍是关键',
       'https://dummyimage.com/1200x700/0f766e/ffffff&text=Badminton+News',
       '围绕苏迪曼杯赛前状态，分析国羽各单项的胜负手。',
       '全英公开赛,国羽',
       '苏杯临近，国羽在近期巡回赛中逐渐找回节奏。男单方面体能储备明显改善，女双稳定性依旧是最大优势。',
       1,
       1,
       '林场边的高远球',
       '用户投稿',
       1,
       1,
       1,
       1,
       NOW() - INTERVAL 1 DAY,
       328,
       36,
       18,
       6,
       12,
       0
FROM users u
WHERE u.openid = 'demo-openid-2001'
  AND NOT EXISTS (SELECT 1 FROM articles a WHERE a.id = 10001);

INSERT INTO articles (
  id, category_id, author_user_id, title, cover, summary, tags, content,
  content_type, cover_type, author_name, source_name,
  status, audit_status, is_top, is_hot, publish_time,
  view_count, like_count, favorite_count, comment_count, share_count,
  deleted
)
SELECT 10002,
       2,
       u.id,
       '双打轮转教学：后场重杀后的三拍衔接',
       'https://dummyimage.com/1200x700/1e293b/ffffff&text=Skill+Training',
       '从站位、击球点和节奏切换，拆解实战中的轮转衔接。',
       '训练技巧',
       '在双打中，后场重杀后最常见失误是盲目前冲导致后场空档。建议固定一人前压一人补位，形成稳定三拍节奏。',
       1,
       1,
       '林场边的高远球',
       '用户投稿',
       1,
       1,
       0,
       0,
       NOW() - INTERVAL 3 DAY,
       205,
       21,
       9,
       3,
       4,
       0
FROM users u
WHERE u.openid = 'demo-openid-2001'
  AND NOT EXISTS (SELECT 1 FROM articles a WHERE a.id = 10002);

INSERT INTO article_content (article_id, content_html, content_text, deleted)
SELECT 10001,
       '<p>苏杯临近，国羽在近期巡回赛中逐渐找回节奏。</p><p>男单方面体能储备明显改善，女双稳定性依旧是最大优势。</p>',
       '苏杯临近，国羽在近期巡回赛中逐渐找回节奏。男单方面体能储备明显改善，女双稳定性依旧是最大优势。',
       0
WHERE NOT EXISTS (SELECT 1 FROM article_content ac WHERE ac.article_id = 10001 AND ac.deleted = 0);

INSERT INTO article_content (article_id, content_html, content_text, deleted)
SELECT 10002,
       '<p>在双打中，后场重杀后最常见失误是盲目前冲导致后场空档。</p><p>建议固定一人前压一人补位，形成稳定三拍节奏。</p>',
       '在双打中，后场重杀后最常见失误是盲目前冲导致后场空档。建议固定一人前压一人补位，形成稳定三拍节奏。',
       0
WHERE NOT EXISTS (SELECT 1 FROM article_content ac WHERE ac.article_id = 10002 AND ac.deleted = 0);

INSERT IGNORE INTO article_tag_rel (article_id, tag_id)
VALUES (10001, 1), (10001, 2), (10002, 3);

-- 4) 评论示例
INSERT INTO comment (article_id, user_id, parent_id, root_id, reply_user_id, content, media_json, like_count, status, deleted)
SELECT 10001, u.id, 0, 0, NULL, '这篇前瞻很有参考价值，期待团体赛发挥！', JSON_ARRAY(), 2, 1, 0
FROM users u
WHERE u.openid = 'demo-openid-2001'
  AND NOT EXISTS (
    SELECT 1 FROM comment c WHERE c.article_id = 10001 AND c.content = '这篇前瞻很有参考价值，期待团体赛发挥！' AND c.deleted = 0
  );

-- 5) 轮播图示例
INSERT INTO cms_banner (title, image_url, target_type, target_value, sort_no, status, deleted)
SELECT '苏杯前瞻专题',
       'https://dummyimage.com/1240x400/0f766e/ffffff&text=Sudirman+Cup',
       'article',
       '10001',
       1,
       1,
       0
WHERE NOT EXISTS (
  SELECT 1 FROM cms_banner b WHERE b.target_type = 'article' AND b.target_value = '10001' AND b.deleted = 0
);

-- 6) 消息盒子示例（若 user_notify 表存在）
CREATE TABLE IF NOT EXISTS user_notify (
    id BIGINT NOT NULL AUTO_INCREMENT,
    biz_type VARCHAR(64) NOT NULL,
    receiver_user_id BIGINT NOT NULL,
    actor_user_id BIGINT NULL,
    article_id BIGINT NULL,
    comment_id BIGINT NULL,
    title VARCHAR(200) NOT NULL,
    content VARCHAR(1000) NULL,
    read_status TINYINT NOT NULL DEFAULT 0,
    read_time DATETIME NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_user_notify_receiver_read (receiver_user_id, read_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO user_notify (biz_type, receiver_user_id, actor_user_id, article_id, comment_id, title, content, read_status, deleted)
SELECT 'article_comment', u.id, u.id, 10001, NULL,
       '文章收到新评论',
       '你的文章《苏杯前瞻：国羽男单状态回升，双打仍是关键》有新评论',
       0,
       0
FROM users u
WHERE u.openid = 'demo-openid-2001'
  AND NOT EXISTS (
    SELECT 1 FROM user_notify n
    WHERE n.receiver_user_id = u.id
      AND n.title = '文章收到新评论'
      AND n.deleted = 0
  );

SET FOREIGN_KEY_CHECKS = 1;
