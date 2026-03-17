# 羽毛球行业新闻系统

本项目是一个面向课程作业的羽毛球行业论坛系统，目标是完成微信小程序新闻端、Spring Boot 3 后台接口、Vue 3 后台管理平台三端协同。

## 1. 项目目标

围绕课程图片要求，系统需要覆盖以下主线能力：

1. 小程序端新闻浏览、查询、详情阅读
2. 评论、评论回复、新闻收藏、我的页面
3. 后台管理新闻、分类、评论、轮播图、用户
4. 使用 MySQL 8 保存业务数据
5. 使用 Redis 支撑热点缓存、详情缓存、阅读量聚合
6. AI 推荐与 AI 对话扩展接口

## 2. 当前技术路线

### 后端

1. Spring Boot 3
2. Java 17
3. Spring Security 6
4. JWT
5. MyBatis-Plus
6. MySQL 8
7. Redis
8. Hibernate Validator
9. Lombok
10. Knife4j 或 OpenAPI

### 管理台前端

1. Vue 3
2. Vue Router 4
3. Vuex 4 或 Pinia
4. Element Plus
5. Axios
6. 富文本编辑器

### 小程序端

1. 微信原生小程序
2. 可选 TDesign MiniProgram 或 WeUI
3. 统一对接 Spring Boot REST API

## 3. 分层架构

本项目后端统一采用经典三层结构说明，不按业务模块目录进行顶层拆分：

1. Controller：接口入口，区分 app 和 admin 两套 API
2. Service：业务逻辑层
3. Mapper：MyBatis-Plus 数据访问层
4. Entity：数据库实体
5. DTO：请求参数对象
6. VO：响应结果对象
7. Config/Common：公共配置与基础能力


## 4. 数据库初始化

1. [server/sql/init_news_system.sql](server/sql/init_news_system.sql)

默认管理员账号：

1. username: `admin`
2. password: `admin123`


## 5. 文件上传与 OSS 配置

如需切换到阿里云 OSS，请通过环境变量注入配置，不要把密钥写进仓库或提交到 GitHub：

1. `FILE_STORAGE_TYPE=oss`
2. `OSS_ENDPOINT=your-oss-endpoint`
3. `OSS_BUCKET=your-bucket-name`
4. `OSS_PUBLIC_BASE_URL=https://your-public-domain-or-bucket-url`
5. `OSS_ACCESS_KEY_ID=your-access-key-id`
6. `OSS_ACCESS_KEY_SECRET=your-access-key-secret`

安全说明：

1. 不要把真实 OSS 密钥写入 `application.properties`
2. 不要把包含密钥的 `.env`、脚本或截图提交到仓库
3. 如果密钥曾在聊天、截图或提交记录中暴露，应立即在云平台上执行轮换或吊销
