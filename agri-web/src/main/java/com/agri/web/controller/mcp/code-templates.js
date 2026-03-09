const { APIDefinitions } = require('./api-definitions');

/**
 * 前端代码生成模板
 */
const Templates = {
  // Vue3 + TypeScript 模板
  vue3: {
    // API 服务生成
    apiService: (apiName, endpoints) => {
      const imports = endpoints.map(e => e.name).join(', ');
      const methods = endpoints.map(e => {
        const paramsStr = e.requestBody ? 
          Object.keys(e.requestBody).join(', ') : '';
        const queryStr = e.queryParams ?
          `params: { ${Object.keys(e.queryParams).join(', ')} }` : '';
        
        return `
  // ${e.summary}
  export const ${e.name} = (${paramsStr}${queryStr ? ', ' + queryStr : ''}) => {
    return request.${e.method.toLowerCase()}('${e.path}'${e.requestBody ? ', { ' + paramsStr + ' }' : ''}${queryStr ? ', { ' + queryStr + ' }' : ''});
  };`;
      }).join('\n');

      return `import request from '@/utils/request';
${methods}
`;
    },

    // 页面组件生成
    pageComponent: (pageName, apis) => {
      return `<template>
  <div class="${pageName}-page">
    <h1>${pageName} 页面</h1>
    <!-- 根据 API 生成的页面内容 -->
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue';
${apis.map(api => `import { ${api} } from '@/api/${pageName}';`).join('\n')}

// 页面逻辑
</script>

<style scoped>
.${pageName}-page {
  padding: 20px;
}
</style>
`;
    },

    // 表单组件生成
    formComponent: (formName, fields) => {
      const formItems = fields.map(field => `
    <el-form-item label="${field.label}" prop="${field.name}">
      <el-input v-model="form.${field.name}" placeholder="请输入${field.label}" />
    </el-form-item>`).join('\n');

      return `<template>
  <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
${formItems}
    <el-form-item>
      <el-button type="primary" @click="handleSubmit">提交</el-button>
      <el-button @click="handleReset">重置</el-button>
    </el-form-item>
  </el-form>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue';
import { ElMessage } from 'element-plus';

const formRef = ref();
const form = reactive({
${fields.map(f => `  ${f.name}: ''`).join(',\n')}
});

const rules = {
${fields.map(f => `  ${f.name}: [{ required: true, message: '请输入${f.label}', trigger: 'blur' }]`).join(',\n')}
};

const handleSubmit = async () => {
  await formRef.value.validate();
  // 提交逻辑
};

const handleReset = () => {
  formRef.value.resetFields();
};
</script>
`;
    }
  },

  // React 模板
  react: {
    apiService: (apiName, endpoints) => {
      const methods = endpoints.map(e => {
        const paramsStr = e.requestBody ? 
          Object.keys(e.requestBody).join(', ') : '';
        return `
// ${e.summary}
export const ${e.name} = async (${paramsStr}) => {
  return request.${e.method.toLowerCase()}('${e.path}'${e.requestBody ? ', { ' + paramsStr + ' }' : ''});
};`;
      }).join('\n');

      return `import request from '@/utils/request';
${methods}
`;
    }
  }
};

/**
 * 根据 API 定义生成前端代码
 * @param {string} framework - 框架类型: vue3, react
 * @param {string} module - 模块名称
 * @returns {string} 生成的代码
 */
function generateFrontendCode(framework = 'vue3', module = 'user') {
  const apiDef = APIDefinitions[module];
  if (!apiDef) {
    return `未找到模块: ${module}`;
  }

  const template = Templates[framework];
  if (!template) {
    return `不支持的框架: ${framework}`;
  }

  return template.apiService(module, apiDef.endpoints);
}

module.exports = {
  Templates,
  generateFrontendCode
};
