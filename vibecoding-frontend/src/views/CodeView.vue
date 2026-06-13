<template>
  <div class="code-view">
    <div class="view-header">
      <h1 class="page-title">生成代码</h1>
      <p class="page-subtitle">自动生成的后端代码 - 支持单个下载和批量打包</p>
      <div class="code-actions">
        <el-select v-model="activeGroup" placeholder="选择文件类型" class="group-select">
          <el-option
            v-for="group in codeGroups"
            :key="group.name"
            :label="`${group.name} (${group.files.length})`"
            :value="group.name"
          />
        </el-select>
        <el-button type="primary" @click="handleDownloadAll" :disabled="!store.hasGeneratedCode">
          <el-icon><Download /></el-icon>
          批量下载全部
        </el-button>
      </div>
    </div>

    <div v-if="store.hasGeneratedCode">
      <div v-for="group in codeGroups" :key="group.name" class="code-group">
        <div class="group-header app-card" @click="toggleGroup(group.name)">
          <div class="group-info">
            <el-icon :size="20" class="group-icon"><Folder /></el-icon>
            <h3>{{ group.name }}</h3>
            <el-tag size="small" type="info" effect="plain">{{ group.files.length }} 个文件</el-tag>
          </div>
          <el-icon class="toggle-icon" :class="{ expanded: expandedGroups[group.name] }">
            <ArrowDown />
          </el-icon>
        </div>
        <transition name="slide">
          <div v-show="expandedGroups[group.name]" class="group-content">
            <CodeBlock
              v-for="file in group.files"
              :key="file.name"
              :code="file.content"
              :file-name="file.name"
              :language="getLanguage(file.name)"
            />
          </div>
        </transition>
      </div>
    </div>

    <div class="no-data app-card" v-else>
      <el-empty description="代码尚未生成">
        <el-button type="primary" @click="handleGenerate">
          生成代码
        </el-button>
      </el-empty>
    </div>

    <div class="action-bar" v-if="store.hasGeneratedCode">
      <el-button @click="router.push('/result')">
        <el-icon><ArrowLeft /></el-icon>
        返回结果页
      </el-button>
      <el-button type="primary" @click="router.push('/api-doc')">
        <el-icon><Connection /></el-icon>
        查看接口文档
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
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useRequirementStore } from '@/stores/requirement'
import CodeBlock from '@/components/CodeBlock.vue'
import TaskProgress from '@/components/TaskProgress.vue'
import { Folder, ArrowDown, ArrowLeft, Connection, Download } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const router = useRouter()
const store = useRequirementStore()

const activeGroup = ref('Entity')
const expandedGroups = reactive({
  'Entity': true,
  'Mapper': false,
  'Service': false,
  'Controller': false,
  'Config': false,
  'Other': false
})

const codeGroups = computed(() => {
  if (!store.generatedCode?.files) return []
  const groupMap = {}
  store.generatedCode.files.forEach((file) => {
    const group = getGroup(file.name, file.path)
    if (!groupMap[group]) {
      groupMap[group] = { name: group, files: [] }
    }
    groupMap[group].files.push(file)
  })
  return Object.values(groupMap)
})

function getGroup(fileName, filePath) {
  // 优先根据文件路径分组
  const path = (filePath || '').toLowerCase()
  if (path.includes('/entity/') || path.includes('/entities/')) return 'Entity'
  if (path.includes('/mapper/') || path.includes('/mappers/') || fileName.endsWith('.xml')) return 'Mapper'
  if (path.includes('/service/') || path.includes('/services/')) return 'Service'
  if (path.includes('/controller/') || path.includes('/controllers/')) return 'Controller'
  if (path.includes('/config/') || path.includes('/configuration/')) return 'Config'
  if (path.includes('/dto/') || path.includes('/vo/')) return 'DTO'
  // 兜底：根据文件名关键词
  if (fileName.includes('Entity') || fileName.includes('entity')) return 'Entity'
  if (fileName.includes('Mapper') || fileName.includes('mapper')) return 'Mapper'
  if (fileName.includes('Service') || fileName.includes('service')) return 'Service'
  if (fileName.includes('Controller') || fileName.includes('controller')) return 'Controller'
  if (fileName.includes('Config') || fileName.includes('Application')) return 'Config'
  return 'Other'
}

function getLanguage(fileName) {
  const ext = fileName.split('.').pop().toLowerCase()
  const map = {
    'java': 'java',
    'xml': 'xml',
    'html': 'html',
    'js': 'javascript',
    'ts': 'typescript',
    'vue': 'vue',
    'json': 'json',
    'sql': 'sql',
    'yaml': 'yaml',
    'yml': 'yaml',
    'properties': 'yaml'
  }
  return map[ext] || 'java'
}

function toggleGroup(name) {
  expandedGroups[name] = !expandedGroups[name]
}

async function handleGenerate() {
  try {
    await store.submitCodeGeneration({
      parsedRequirement: store.rawRequirement || store.parsedRequirement,
      databaseDesign: store.databaseDesign,
      apiDocument: store.apiDocument
    })
  } catch {
    // 错误已在 store 中处理
  }
}

function handleDownloadAll() {
  if (!store.generatedCode?.files) return
  // 逐个下载所有文件
  store.generatedCode.files.forEach((file) => {
    const blob = new Blob([file.content], { type: 'text/plain;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = file.name
    link.click()
    URL.revokeObjectURL(url)
  })
  ElMessage.success(`正在下载 ${store.generatedCode.files.length} 个文件...`)
}

onMounted(() => {
  // 默认展开第一个分组
  if (codeGroups.value.length > 0) {
    const firstName = codeGroups.value[0].name
    expandedGroups[firstName] = true
    activeGroup.value = firstName
  }
})
</script>

<style scoped>
.code-view {
  max-width: 1200px;
  margin: 0 auto;
}

.view-header {
  text-align: center;
  margin-bottom: 24px;
}

.code-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 16px;
  flex-wrap: wrap;
}

.group-select {
  width: 200px;
}

.code-group {
  margin-bottom: 16px;
}

.group-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 24px;
  cursor: pointer;
  transition: background 0.3s ease;
}

.group-header:hover {
  background: #f5f7fa;
}

.group-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.group-info h3 {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin: 0;
}

.group-icon {
  color: #409EFF;
}

.toggle-icon {
  transition: transform 0.3s ease;
  color: #909399;
}

.toggle-icon.expanded {
  transform: rotate(180deg);
}

.group-content {
  padding: 0 0 16px 0;
}

.slide-enter-active,
.slide-leave-active {
  transition: all 0.3s ease;
  max-height: 10000px;
  overflow: hidden;
}

.slide-enter-from,
.slide-leave-to {
  max-height: 0;
  opacity: 0;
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
