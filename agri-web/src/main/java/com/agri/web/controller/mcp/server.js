const { Server } = require('@modelcontextprotocol/sdk/server/index.js');
const { StdioServerTransport } = require('@modelcontextprotocol/sdk/server/stdio.js');
const { APIDefinitions } = require('./api-definitions');
const { generateFrontendCode } = require('./code-templates');

/**
 * MCP Server for Agri Community API
 * 提供 API 查询和前端代码生成工具
 */

const server = new Server({
  name: 'agri-api-server',
  version: '1.0.0',
}, {
  capabilities: {
    tools: {},
  },
});

// 工具定义
const tools = [
  {
    name: 'list_apis',
    description: '列出所有可用的 API 端点',
    inputSchema: {
      type: 'object',
      properties: {
        module: {
          type: 'string',
          description: '模块名称 (user, file, article, question, answer, comment, rank, notification, admin)',
        },
      },
    },
  },
  {
    name: 'get_api_detail',
    description: '获取特定 API 的详细信息',
    inputSchema: {
      type: 'object',
      properties: {
        apiName: {
          type: 'string',
          description: 'API 名称，例如: user_login, article_list',
        },
      },
      required: ['apiName'],
    },
  },
  {
    name: 'generate_frontend_code',
    description: '根据 API 生成前端代码',
    inputSchema: {
      type: 'object',
      properties: {
        framework: {
          type: 'string',
          description: '前端框架: vue3, react',
          enum: ['vue3', 'react'],
        },
        module: {
          type: 'string',
          description: '模块名称',
        },
        componentType: {
          type: 'string',
          description: '组件类型: api (API 服务), page (页面), form (表单)',
          enum: ['api', 'page', 'form'],
        },
      },
      required: ['framework', 'module', 'componentType'],
    },
  },
  {
    name: 'generate_complete_page',
    description: '生成完整的页面代码（包含 API 调用和 UI）',
    inputSchema: {
      type: 'object',
      properties: {
        framework: {
          type: 'string',
          description: '前端框架: vue3, react',
          enum: ['vue3', 'react'],
        },
        pageName: {
          type: 'string',
          description: '页面名称，例如: login, register, article-list',
        },
        features: {
          type: 'array',
          description: '需要的功能列表',
          items: {
            type: 'string',
          },
        },
      },
      required: ['framework', 'pageName'],
    },
  },
];

// 处理工具列表请求
server.setRequestHandler('tools/list', async () => {
  return { tools };
});

// 处理工具调用
server.setRequestHandler('tools/call', async (request) => {
  const { name, arguments: args } = request.params;

  switch (name) {
    case 'list_apis': {
      const { module } = args;
      if (module && APIDefinitions[module]) {
        return {
          content: [
            {
              type: 'text',
              text: JSON.stringify(APIDefinitions[module], null, 2),
            },
          ],
        };
      }
      
      // 返回所有模块
      const allModules = Object.keys(APIDefinitions).map(key => ({
        module: key,
        base: APIDefinitions[key].base,
        endpointCount: APIDefinitions[key].endpoints.length,
      }));
      
      return {
        content: [
          {
            type: 'text',
            text: JSON.stringify(allModules, null, 2),
          },
        ],
      };
    }

    case 'get_api_detail': {
      const { apiName } = args;
      let found = null;
      
      for (const module of Object.values(APIDefinitions)) {
        const endpoint = module.endpoints.find(e => e.name === apiName);
        if (endpoint) {
          found = endpoint;
          break;
        }
      }
      
      if (found) {
        return {
          content: [
            {
              type: 'text',
              text: JSON.stringify(found, null, 2),
            },
          ],
        };
      }
      
      return {
        content: [
          {
            type: 'text',
            text: `未找到 API: ${apiName}`,
          },
        ],
        isError: true,
      };
    }

    case 'generate_frontend_code': {
      const { framework, module, componentType } = args;
      const code = generateFrontendCode(framework, module);
      
      return {
        content: [
          {
            type: 'text',
            text: `// 生成的 ${framework} ${componentType} 代码\n\n${code}`,
          },
        ],
      };
    }

    case 'generate_complete_page': {
      const { framework, pageName, features = [] } = args;
      
      // 根据页面名称推断需要的 API
      let module = 'user';
      if (pageName.includes('article')) module = 'article';
      if (pageName.includes('question')) module = 'question';
      if (pageName.includes('file')) module = 'file';
      
      const apiCode = generateFrontendCode(framework, module);
      
      return {
        content: [
          {
            type: 'text',
            text: `# ${pageName} 页面代码

## 1. API 服务 (${module}.ts)\n\n${apiCode}

## 2. 页面组件

请根据以上 API 服务，使用 ${framework} 框架实现 ${pageName} 页面。

功能需求: ${features.join(', ') || '基础 CRUD 操作'}
`,
          },
        ],
      };
    }

    default:
      return {
        content: [
          {
            type: 'text',
            text: `未知工具: ${name}`,
          },
        ],
        isError: true,
      };
  }
});

// 启动服务器
async function main() {
  const transport = new StdioServerTransport();
  await server.connect(transport);
  console.error('MCP Server running on stdio');
}

main().catch(console.error);
