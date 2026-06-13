<template>
  <div class="er-diagram-view">
    <div class="view-header">
      <h1 class="page-title">ER 图展示</h1>
      <p class="page-subtitle">数据库实体关系图 - 可缩放和拖拽查看</p>
    </div>

    <div class="diagram-wrapper app-card" v-if="store.hasErDiagram && mermaidDefinition">
      <ErDiagramRender :definition="mermaidDefinition" />
    </div>

    <div class="no-data app-card" v-else-if="!store.hasErDiagram">
      <el-empty description="ER 图尚未生成">
        <el-button type="primary" @click="handleGenerate">
          生成 ER 图
        </el-button>
      </el-empty>
    </div>

    <div class="no-data app-card" v-else>
      <el-empty description="ER 图数据格式异常，无法渲染">
        <el-button type="primary" @click="handleGenerate">
          重新生成
        </el-button>
      </el-empty>
      <div style="margin-top: 16px; text-align: left; padding: 0 40px;">
        <p style="color: #909399; font-size: 13px;">调试信息（请截图给我）：</p>
        <p style="color: #909399; font-size: 12px;">hasErDiagram: {{ store.hasErDiagram }}，mermaidDefinition 长度: {{ mermaidDefinition ? mermaidDefinition.length : 0 }}</p>
        <pre style="background: #f5f7fa; padding: 12px; border-radius: 4px; font-size: 11px; max-height: 200px; overflow: auto; white-space: pre-wrap; word-break: break-all;">{{ mermaidDefinition || '(空)' }}</pre>
      </div>
    </div>

    <div class="action-bar" v-if="store.hasErDiagram">
      <el-button @click="router.push('/result')">
        <el-icon><ArrowLeft /></el-icon>
        返回结果页
      </el-button>
      <el-button type="primary" @click="handleGenerateApiDoc" :loading="store.loading">
        <el-icon><Connection /></el-icon>
        生成接口文档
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
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useRequirementStore } from '@/stores/requirement'
import ErDiagramRender from '@/components/ErDiagramRender.vue'
import TaskProgress from '@/components/TaskProgress.vue'
import { ArrowLeft, Connection, Promotion } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const router = useRouter()
const store = useRequirementStore()

/**
 * 将后端的 nodes + edges 数据转换为 mermaid ER 图语法
 */
const mermaidDefinition = computed(() => {
  const data = store.erDiagramData
  if (!data || !data.nodes || data.nodes.length === 0) return ''

  // mermaid ER 图要求：表名必须是纯英文（不能有中文、空格、特殊字符）
  // 建立映射：node.id → 英文标识（edges 通过 source/target 引用 node.id）
  const nameMap = {}
  const usedNames = new Set()
  let counter = 0
  const safeNodes = data.nodes.map(node => {
    const nodeId = node.id || ''
    const label = node.label || nodeId
    // 提取英文/数字/下划线部分作为标识
    let safeName = label.replace(/[^a-zA-Z0-9_]/g, '')
    if (!safeName) {
      counter++
      safeName = 'TABLE_' + counter
    }
    // 处理重名冲突
    while (usedNames.has(safeName)) {
      counter++
      safeName = 'TABLE_' + counter
    }
    usedNames.add(safeName)
    nameMap[nodeId] = safeName
    return { ...node, safeName }
  })

  let definition = 'erDiagram\n'

  // 1. 生成关系（边）
  if (data.edges && data.edges.length) {
    for (const edge of data.edges) {
      const sourceName = nameMap[edge.source] || edge.source || ''
      const targetName = nameMap[edge.target] || edge.target || ''
      const relation = formatRelation(edge.relationType)
      const label = edge.label || ''

      if (sourceName && targetName) {
        definition += `  ${sourceName} ${relation} ${targetName} : "${label}"\n`
      }
    }
  }

  // 2. 生成实体（节点）
  for (const node of safeNodes) {
    definition += `  ${node.safeName} {\n`

    if (node.columns && node.columns.length) {
      for (const col of node.columns) {
        // column 是 Map<String, Object>，字段名可能是各种格式
        const colName = col.columnName || col.name || col.column_name || ''
        const colType = col.dataType || col.type || col.data_type || 'string'
        const isPk = col.isPrimaryKey || col.is_primary_key || col.primaryKey || false
        const isFk = col.isForeignKey || col.is_foreign_key || col.foreignKey || false
        const colComment = col.comment || col.remark || ''

        // mermaid 要求字段类型和名称都是英文
        const safeColName = colName.replace(/[^a-zA-Z0-9_]/g, '') || 'unknown'
        const safeColType = colType.replace(/[^a-zA-Z0-9_]/g, '') || 'string'
        const colKey = isPk ? ' PK' : (isFk ? ' FK' : '')

        definition += `    ${safeColType} ${safeColName}${colKey} "${colComment}"\n`
      }
    }

    definition += `  }\n`
  }

  return definition
})

/**
 * 将关系类型转换为 mermaid 语法
 * one-to-many → ||--o{
 * one-to-one   → ||--||
 * many-to-many }|--o{
 */
function formatRelation(relationType) {
  switch (relationType) {
    case 'one-to-many': return '||--o{'
    case 'one-to-one': return '||--||'
    case 'many-to-many': return '}|--o{'
    case 'many-to-one': return '}|--||'
    default: return '||--o{'
  }
}

async function handleGenerate() {
  if (!store.databaseDesign) {
    ElMessage.warning('请先生成数据库设计')
    router.push('/result')
    return
  }
  try {
    await store.submitErDiagramGeneration(store.databaseDesign)
  } catch {
    // 错误已在 store 中处理
  }
}

async function handleGenerateApiDoc() {
  try {
    await store.submitApiDocGeneration(store.parsedRequirement)
    router.push('/api-doc')
  } catch {
    // 错误已在 store 中处理
  }
}

async function handleGenerateCode() {
  try {
    await store.submitCodeGeneration({
      requirement: store.rawRequirement || store.parsedRequirement,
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
.er-diagram-view {
  max-width: 1200px;
  margin: 0 auto;
}

.view-header {
  text-align: center;
  margin-bottom: 24px;
}

.diagram-wrapper {
  padding: 20px;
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
}
</style>
