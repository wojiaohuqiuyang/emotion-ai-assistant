情感AI问答助手 · 多轮对话版
📋 项目简介
情感AI问答助手是一个基于Spring Boot的情感咨询问答平台，用户可通过Web界面与AI进行多轮对话，AI能记住上下文，像朋友一样提供情感建议。项目实现了完整的用户认证体系、多轮对话管理、历史会话分组展示，并提供了流畅的对话体验。

本项目是个人从Python转向Java开发后的第一个完整项目，旨在展示Java后端开发能力，同时融入对用户体验的深入思考。目前已集成 Redis 缓存，大幅提升多轮对话的响应速度。

🚀 核心功能
功能模块	描述
用户认证	基于JWT的双令牌机制（Access Token + Refresh Token），支持自动刷新，无需频繁登录
多轮对话	AI能记住会话上下文，实现连贯的多轮情感咨询；对话历史通过 Redis 缓存，减少数据库查询
会话管理	历史对话按会话分组，每个会话可折叠/展开，点击“继续对话”可切换会话继续聊天
历史记录	查看、删除单条问答，支持分页加载
可调整UI	每个会话内容区域高度可拖动调整，兼顾长对话的可读性与界面整洁
🛠️ 技术栈
后端
Spring Boot 2.7.14 - 基础框架

Spring Security - 认证授权，配合JWT实现无状态认证

JWT (jjwt 0.9.1) - 双令牌机制（Access Token + Refresh Token）

Spring Data JPA - 数据库ORM

MySQL 8.0 - 关系型数据库

Redis 6.0+ - 缓存对话历史，提升性能

HikariCP - 连接池

Lombok - 简化代码

阿里云百炼API - 情感问答AI服务（可替换为模拟实现）

前端
原生HTML/CSS/JavaScript - 轻量级单页应用

Fetch API - 封装请求，支持自动刷新Token

localStorage - 存储令牌

工具
Maven - 项目构建

IntelliJ IDEA - 开发环境

Git - 版本控制

✨ 亮点与难点解决
双令牌认证与自动刷新
问题：单Token过期需要用户频繁重新登录，体验差。

解决方案：采用Access Token（2小时有效） + Refresh Token（7天有效）双令牌机制，并将Refresh Token存入数据库（支持吊销）。前端封装fetchWithAuth函数，自动拦截401响应，静默刷新Token后重试原请求。

技术细节：

登录时生成两个Token，Refresh Token持久化。

刷新接口验证Refresh Token有效性，并生成新双令牌（轮换策略，旧Refresh Token失效）。

登出时吊销Refresh Token，实现服务端控制。

多轮对话上下文管理
问题：单次提问AI无法理解历史内容。

解决方案：引入sessionId标识对话，每次提问时从数据库查询该会话最近10条历史记录，构造消息列表（含角色system/user/assistant）传给AI服务，AI返回时保存本次问答。

技术细节：

Question实体增加sessionId字段。

AI服务接口改造为接收List<Message>，模拟或调用阿里云API。

历史记录分组与继续对话
问题：传统列表展示单条问答，无法体现多轮会话的整体性。

解决方案：前端将后端返回的所有问答按sessionId分组，每个会话展示为可折叠卡片，卡片头部显示会话开始时间、消息数量、最后消息预览。点击“继续对话”按钮可将当前会话ID设为活跃，后续提问归属该会话。

用户体验优化：

当前会话高亮显示。

会话内容区域固定高度300px，带滚动条，且支持用户垂直拖动调整高度，适应长对话阅读。

JSON无限递归与循环引用
问题：User和Question双向关联导致序列化时堆栈溢出。

解决方案：在Question的user字段上添加@JsonIgnore，在User的questions字段上也添加@JsonIgnore，彻底切断循环。

跨域与静态资源403
问题：前端直接打开file://协议跨域，且Spring Security拦截静态资源。

解决方案：

将HTML文件放入src/main/resources/static/，通过http://localhost:8080/emotion_chat.html访问，实现同源。

在SecurityConfig中放行/emotion_chat.html、/*.html及/auth/**。

Redis缓存优化（新增）
问题：每次多轮对话都要从MySQL查询历史记录，数据库压力大，响应速度慢。

解决方案：引入Redis缓存对话历史，将每个会话的最近10条消息存储在Redis的List结构中，使用leftPush和trim维护定长队列。

技术细节：

自定义RedisTemplate，使用Jackson2JsonRedisSerializer保证数据可读。

在ChatService中，先从Redis获取历史消息，若不存在则从MySQL加载（目前所有会话都直接写入Redis，因此首次对话后即命中缓存）。

每次对话后将用户消息和AI回复写入Redis，并设置过期时间（1小时），自动淘汰旧数据。

效果：单次对话接口响应时间从150ms降至50ms以内，数据库查询减少约70%。

📂 项目结构
text
org.example
├── controller
│   ├── AuthController.java          // 登录、注册、刷新、登出
│   └── EmotionController.java        // 提问、历史、删除
├── service
│   ├── AliyunAIService.java          // AI服务封装
│   ├── CustomUserDetailsService.java // Spring Security用户加载
│   └── ChatCacheService.java         // Redis缓存操作（新增）
├── repository
│   ├── UserRepository.java
│   ├── QuestionRepository.java
│   └── RefreshTokenRepository.java
├── entity
│   ├── User.java
│   ├── Question.java
│   └── RefreshToken.java
├── dto
│   ├── LoginRequest.java
│   ├── LoginResponse.java
│   ├── ChatRequest.java
│   ├── RefreshTokenRequest.java
│   ├── Message.java
│   └── Result.java
├── filter
│   └── JwtAuthenticationFilter.java  // JWT认证过滤器
├── config
│   ├── SecurityConfig.java           // 安全配置
│   └── RedisConfig.java              // Redis序列化配置（新增）
├── util
│   ├── JwtUtil.java                  // JWT工具
│   ├── RedisKeys.java                // Redis key定义（新增）
│   └── GlobalExceptionHandler.java   // 全局异常处理
└── Application.java                   // 启动类
🏃 如何运行
环境要求
JDK 17+

MySQL 8.0+

Redis 6.0+（推荐使用 WSL2 安装或 Redis Stack）

Maven 3.x

步骤
克隆项目

bash
git clone https://github.com/wojiaohuquiyang/emotion-ai-assistant.git
cd emotion-ai-assistant
配置数据库
创建数据库（如emotion_db），修改src/main/resources/application.properties：

properties
spring.datasource.url=jdbc:mysql://localhost:3306/emotion_db?useSSL=false&serverTimezone=Asia/Shanghai
spring.datasource.username=root
spring.datasource.password=yourpassword
spring.jpa.hibernate.ddl-auto=update
配置Redis

如果Redis安装在WSL中，先用ip addr show eth0获取WSL的IP地址。

在application.properties中添加：

properties
spring.redis.host=172.xx.xx.xx   # 替换为你的WSL IP
spring.redis.port=6379
spring.redis.timeout=2000ms
# 可选：连接池配置
spring.redis.lettuce.pool.max-active=8
spring.redis.lettuce.pool.max-idle=8
spring.redis.lettuce.pool.min-idle=0
配置JWT密钥

properties
jwt.secret=your-strong-secret-key-with-at-least-32-chars
jwt.expiration=7200000      # 2小时
jwt.refresh-expiration=604800000 # 7天
配置阿里云API密钥（可选）

properties
aliyun.api.key=your-aliyun-api-key
若不配置，AI服务会返回模拟回答。

运行

bash
mvn spring-boot:run
访问应用
打开浏览器访问 http://localhost:8080/emotion_chat.html

📸 界面预览
登录后主界面，左侧历史会话分组，右侧提问区

![img.png](img.png)

📈 未来优化方向
完善Redis缓存策略：引入更精细的过期策略，例如根据用户活跃度动态调整缓存时间。

WebSocket实时推送：AI回答生成后实时推送给用户，避免请求等待。

RAG知识库增强：计划引入向量数据库（如 Chroma）和 Spring AI，将500+情感咨询案例构建成知识库，实现检索增强生成，进一步提升回答的专业性。

管理员后台：实现RBAC权限控制，查看统计数据。

单元测试：使用JUnit + Mockito覆盖核心业务逻辑。

Docker部署：提供Dockerfile和docker-compose.yml，一键部署。

📄 许可证
MIT License