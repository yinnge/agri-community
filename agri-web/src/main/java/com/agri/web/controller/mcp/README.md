# MCP 配置说明

## 什么是 MCP?
MCP (Model Context Protocol) 是 Claude 等 AI 助手与外部工具通信的协议。

## 如何使用

### 1. 启动后端服务
确保你的 Spring Boot 服务运行在 `http://localhost:8080`

### 2. 安装 MCP 服务器
```bash
cd mcp
npm install
```

### 3. 运行 MCP 服务器
```bash
node server.js
```

### 4. 在 Cline/Claude 中使用
将 `cline_mcp_settings.json` 的内容添加到你的 Cline MCP 设置中。

## 可用的 API 工具

### 用户管理 (UserController)
- `user_register` - 用户注册
- `user_login` - 用户登录
- `user_sign_in` - 每日签到
- `user_get_collected_questions` - 获取收藏问题
- `user_get_collected_articles` - 获取收藏文章
- `user_get_published_articles` - 获取发布文章
- `user_get_published_questions` - 获取发布问题

### 文章管理 (ArticleController)
- `article_list` - 获取文章列表
- `article_detail` - 获取文章详情
- `article_create` - 创建文章
- `article_update` - 更新文章
- `article_delete` - 删除文章

### 问答管理 (QuestionController)
- `question_list` - 获取问题列表
- `question_detail` - 获取问题详情
- `question_create` - 创建问题
- `question_update` - 更新问题
- `question_delete` - 删除问题

### 回答管理 (AnswerController)
- `answer_list` - 获取回答列表
- `answer_create` - 创建回答
- `answer_accept` - 采纳回答

### 评论管理 (CommentController)
- `comment_list` - 获取评论列表
- `comment_create` - 创建评论
- `comment_delete` - 删除评论

### 排行榜 (RankController)
- `rank_points` - 积分排行榜
- `rank_contribution` - 贡献排行榜

### 通知管理 (NotificationController)
- `notification_list` - 获取通知列表
- `notification_mark_read` - 标记已读

### 文件管理 (FileController)
- `file_upload` - 上传文件
- `file_download` - 下载文件

### 管理员功能 (AdminController)
- `admin_dashboard` - 仪表盘数据
- `admin_user_list` - 用户列表
- `admin_content_manage` - 内容管理

## 前端代码生成示例

你可以在 Cline/Claude 中这样使用：

```
请根据后端 API 生成一个 Vue3 的用户登录页面，包含以下功能：
- 使用 user_login API
- 使用 user_register API  
- 表单验证
- 错误处理
- 登录成功后跳转到首页
```

AI 助手会自动调用 MCP 工具获取 API 定义，然后生成完整的前端代码。
