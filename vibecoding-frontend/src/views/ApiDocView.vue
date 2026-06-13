<template>
  <div class="api-doc-view">
    <div class="view-header">
      <h1 class="page-title">接口文档</h1>
      <p class="page-subtitle">自动生成的 RESTful API 接口文档</p>

      <!-- 格式选择和操作按钮 -->
      <div class="doc-actions" v-if="store.hasApiDocument || formattedOpenApi">
        <el-radio-group v-model="currentFormat" size="large">
          <el-radio-button label="custom">JSON 格式</el-radio-button>
          <el-radio-button label="openapi">OpenAPI 3.0</el-radio-button>
        </el-radio-group>

        <div class="action-buttons">
          <el-button type="primary" @click="handleCopy" :disabled="!currentDoc">
            <el-icon><CopyDocument /></el-icon>
            {{ currentFormat === 'openapi' ? '复制 OpenAPI' : '复制 JSON' }}
          </el-button>
          <el-button type="success" @click="handleDownload" :disabled="!currentDoc">
            <el-icon><Download /></el-icon>
            {{ currentFormat === 'openapi' ? '下载 OpenAPI 文件' : '下载 JSON 文件' }}
          </el-button>
        </div>
      </div>
    </div>

    <!-- JSON 格式显示 -->
    <div v-if="currentFormat === 'custom' && store.hasApiDocument">
      <ApiTable :api-groups="apiGroups" />
    </div>

    <!-- OpenAPI 格式显示 -->
    <div v-else-if="currentFormat === 'openapi' && formattedOpenApi" class="openapi-preview">
      <el-alert
        type="success"
        :closable="false"
        show-icon
      >
        <template #title>
          OpenAPI 3.0 文档已生成（从 JSON 格式自动转换），可直接导入 ApiFox、Postman 等工具
        </template>
      </el-alert>
      <pre class="json-preview"><code>{{ formattedOpenApi }}</code></pre>
    </div>

    <!-- OpenAPI 无数据 -->
    <div v-else-if="currentFormat === 'openapi' && !formattedOpenApi" class="no-data app-card">
      <el-empty description="请先生成 JSON 格式的接口文档">
        <el-button type="primary" @click="currentFormat = 'custom'; handleGenerate()">
          生成接口文档
        </el-button>
      </el-empty>
    </div>

    <!-- JSON 格式未生成 -->
    <div class="no-data app-card" v-else-if="!store.hasApiDocument">
      <el-empty description="接口文档尚未生成">
        <el-button type="primary" @click="handleGenerate" :loading="store.loading">
          生成接口文档
        </el-button>
      </el-empty>
    </div>

    <div class="action-bar" v-if="store.hasApiDocument || formattedOpenApi">
      <el-button @click="router.push('/result')">
        <el-icon><ArrowLeft /></el-icon>
        返回结果页
      </el-button>
      <el-button type="success" @click="handleViewErDiagram" :disabled="!store.hasErDiagram">
        <el-icon><Share /></el-icon>
        查看ER图
      </el-button>
      <el-button type="warning" @click="handleGenerateCode" :loading="store.loading">
        <el-icon><Promotion /></el-icon>
        生成代码
      </el-button>
    </div>

    <TaskProgress
      :visible="store.loading && !!store.taskId"
      :progress="store.taskProgress"
      :status="store.taskStatus"
    />
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useRequirementStore } from '@/stores/requirement'
import ApiTable from '@/components/ApiTable.vue'
import TaskProgress from '@/components/TaskProgress.vue'
import { CopyDocument, Download, ArrowLeft, Share, Promotion } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const router = useRouter()
const store = useRequirementStore()

const currentFormat = ref('custom')

const apiGroups = computed(() => store.apiDocument?.modules || [])

/**
 * 将 JSON 格式的 ApiDocument 转换为 OpenAPI 3.0 格式
 * 不需要调用 AI，直接在前端转换
 */
function convertToOpenApi(apiDoc) {
  if (!apiDoc || !apiDoc.modules) return null

  const openapi = {
    openapi: '3.0.0',
    info: {
      title: (apiDoc.systemName || 'API') + ' 接口文档',
      version: '1.0.0',
      description: apiDoc.description || ''
    },
    paths: {},
    components: {
      schemas: {}
    }
  }

  const schemas = openapi.components.schemas

  for (const module of apiDoc.modules) {
    for (const api of (module.apis || [])) {
      const path = api.path || '/unknown'
      const method = (api.method || 'get').toLowerCase()
      const pathItem = openapi.paths[path] || {}

      const operation = {
        summary: api.name || '',
        description: api.remark || api.description || '',
        operationId: method + path.replace(/\//g, '').replace(/-/g, '_'),
        parameters: [],
        responses: {
          '200': {
            description: '成功',
            content: {
              'application/json': {
                schema: { type: 'object', properties: { code: { type: 'integer' }, message: { type: 'string' }, data: api.responseBody || {} } }
              }
            }
          }
        }
      }

      if (api.requestParams && api.requestParams.length) {
        operation.parameters = api.requestParams.map(p => ({
          name: p.name,
          in: p.location || 'query',
          required: p.required || false,
          schema: { type: mapType(p.type) },
          description: p.description || ''
        }))
      }

      if (api.requestBody) {
        const bodyProps = api.requestBody.properties || {}
        const required = api.requestBody.required || []
        const schemaName = capitalize(api.name || 'Body') + 'Request'

        schemas[schemaName] = {
          type: 'object',
          properties: Object.fromEntries(
            Object.entries(bodyProps).map(([key, val]) => [key, { type: mapType(val.type || 'String'), description: val.description || '' }])
          ),
          required: required
        }

        operation.requestBody = {
          required: true,
          content: {
            'application/json': {
              schema: { $ref: '#/components/schemas/' + schemaName }
            }
          }
        }
      }

      pathItem[method] = operation
      openapi.paths[path] = pathItem
    }
  }

  return openapi
}

function mapType(javaType) {
  const map = {
    'Long': 'integer', 'Integer': 'integer', 'int': 'integer',
    'String': 'string', 'Boolean': 'boolean',
    'Double': 'number', 'Float': 'number', 'BigDecimal': 'number',
    'LocalDateTime': 'string', 'Date': 'string', 'LocalDate': 'string',
    'List': 'array', 'Object': 'object'
  }
  return map[javaType] || 'string'
}

function capitalize(str) {
  if (!str) return ''
  return str.charAt(0).toUpperCase() + str.slice(1)
}

const currentDoc = computed(() => {
  if (currentFormat.value === 'openapi') {
    return store.openApiDocument || convertToOpenApi(store.apiDocument)
  }
  return store.apiDocument
})

const formattedOpenApi = computed(() => {
  const doc = store.openApiDocument || convertToOpenApi(store.apiDocument)
  if (doc) {
    return JSON.stringify(doc, null, 2)
  }
  return ''
})

async function handleGenerate() {
  try {
    await store.submitApiDocGeneration(store.parsedRequirement)
  } catch {
    // 错误已在 store 中处理
  }
}

function handleCopy() {
  const docText = currentFormat.value === 'openapi'
    ? formattedOpenApi.value
    : JSON.stringify(currentDoc.value, null, 2)
  navigator.clipboard.writeText(docText).then(() => {
    ElMessage.success('文档已复制到剪贴板')
  }).catch(() => {
    ElMessage.error('复制失败')
  })
}

function handleDownload() {
  const systemName = store.parsedRequirement?.systemName || 'api'
  let docText, fileName

  if (currentFormat.value === 'openapi') {
    docText = formattedOpenApi.value
    fileName = `${systemName}-openapi.json`
  } else {
    docText = JSON.stringify(currentDoc.value, null, 2)
    fileName = `${systemName}-api-doc.json`
  }

  const blob = new Blob([docText], { type: 'application/json' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)

  ElMessage.success(`文档已下载: ${fileName}`)
}

function handleViewErDiagram() {
  router.push('/er-diagram')
}

async function handleGenerateCode() {
  try {
    await store.submitCodeGeneration({
      parsedRequirement: store.rawRequirement || store.parsedRequirement,
      databaseDesign: store.databaseDesign,
      apiDocument: store.apiDocument
    })
    router.push('/code')
  } catch {
    // 错误已在 store 中处理
  }
}
</script>

<style scoped>
.api-doc-view {
  max-width: 1200px;
  margin: 0 auto;
}

.view-header {
  text-align: center;
  margin-bottom: 24px;
}

.doc-actions {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
}

.action-buttons {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  justify-content: center;
}

.openapi-preview {
  margin-top: 20px;
}

.json-preview {
  background: #1e1e2e;
  color: #cdd6f4;
  border: 1px solid #45475a;
  border-radius: 8px;
  padding: 20px;
  margin-top: 16px;
  overflow-x: auto;
  font-family: 'JetBrains Mono', 'Fira Code', 'Courier New', monospace;
  font-size: 13px;
  line-height: 1.8;
  max-height: 600px;
  overflow-y: auto;
  white-space: pre;
  tab-size: 2;
}

.json-preview code {
  color: inherit;
  font-family: inherit;
}

.no-data {
  text-align: center;
  padding: 60px 20px;
}

.action-bar {
  display: flex;
  justify-content: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 24px;
}
</style>
