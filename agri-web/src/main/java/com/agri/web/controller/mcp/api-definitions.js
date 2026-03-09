/**
 * API 定义汇总
 * 用于 MCP 服务器和前端代码生成
 */

const APIDefinitions = {
  // 用户管理
  user: {
    base: "/api/user",
    endpoints: [
      {
        name: "user_register",
        method: "POST",
        path: "/register",
        summary: "用户注册",
        requestBody: {
          username: "string",
          password: "string",
          nickname: "string",
          avatar: "string (optional)"
        },
        response: "string - 注册成功消息"
      },
      {
        name: "user_login",
        method: "POST",
        path: "/login",
        summary: "用户登录",
        requestBody: {
          username: "string",
          password: "string"
        },
        response: "UserVO - 用户信息"
      },
      {
        name: "user_sign_in",
        method: "POST",
        path: "/sign-in",
        summary: "每日签到",
        response: "integer - 获得的积分数"
      },
      {
        name: "user_get_collected_questions",
        method: "GET",
        path: "/my/collected-questions",
        summary: "获取收藏的问题",
        queryParams: {
          page: "integer (default: 1)",
          size: "integer (default: 10)"
        },
        response: "Page<QuestionVO>"
      },
      {
        name: "user_get_collected_articles",
        method: "GET",
        path: "/my/collected-Articles",
        summary: "获取收藏的文章",
        queryParams: {
          page: "integer (default: 1)",
          size: "integer (default: 10)"
        },
        response: "Page<ArticleVO>"
      },
      {
        name: "user_get_published_articles",
        method: "GET",
        path: "/my/Published-Articles",
        summary: "获取发布的文章",
        queryParams: {
          page: "integer (default: 1)",
          size: "integer (default: 10)"
        },
        response: "Page<ArticleVO>"
      },
      {
        name: "user_get_published_questions",
        method: "GET",
        path: "/my/Published-Questions",
        summary: "获取发布的问题",
        queryParams: {
          page: "integer (default: 1)",
          size: "integer (default: 10)"
        },
        response: "Page<QuestionVO>"
      }
    ]
  },
  
  // 文件管理
  file: {
    base: "/api/file",
    endpoints: [
      {
        name: "file_upload",
        method: "POST",
        path: "/upload",
        summary: "上传文件",
        contentType: "multipart/form-data",
        requestBody: {
          file: "File"
        },
        response: "string - 文件URL"
      },
      {
        name: "file_download",
        method: "GET",
        path: "/download/{filename}",
        summary: "下载文件",
        pathParams: {
          filename: "string"
        }
      }
    ]
  }
};

module.exports = { APIDefinitions };
