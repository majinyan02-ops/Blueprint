<template>
  <div class="code-view">
    <div class="view-header">
      <h1 class="page-title">生成代码</h1>
      <p class="page-subtitle">{{ codeType === 'backend' ? '自动生成的后端代码' : '自动生成的前端代码' }} - 支持单个下载和批量打包</p>
      
      <div class="code-type-switch">
        <el-radio-group v-model="codeType" @change="handleCodeTypeChange">
          <el-radio-button value="backend">后端代码</el-radio-button>
          <el-radio-button value="frontend">前端代码</el-radio-button>
        </el-radio-group>
      </div>

      <div class="code-actions">
        <el-select v-model="activeGroup" placeholder="选择文件类型" class="group-select">
          <el-option
            v-for="group in codeGroups"
            :key="group.name"
            :label="`${group.name} (${group.files.length})`"
            :value="group.name"
          />
        </el-select>
        <el-button type="primary" @click="handleDownloadAll" :disabled="!currentCodeData?.files">
          <el-icon><Download /></el-icon>
          批量下载全部
        </el-button>
      </div>
    </div>

    <div v-if="currentCodeData?.files">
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
      <el-empty :description="codeType === 'backend' ? '后端代码尚未生成' : '前端代码尚未生成'">
        <el-button type="primary" @click="handleGenerate" :loading="store.loading && store.taskStatus === 'RUNNING'">
          {{ codeType === 'backend' ? '生成后端代码' : '生成前端代码' }}
        </el-button>
      </el-empty>
    </div>

    <div class="action-bar" v-if="currentCodeData?.files">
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
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useRequirementStore } from '@/stores/requirement'
import CodeBlock from '@/components/CodeBlock.vue'
import TaskProgress from '@/components/TaskProgress.vue'
import { Folder, ArrowDown, ArrowLeft, Connection, Download } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const router = useRouter()
const store = useRequirementStore()

const codeType = ref(store.hasGeneratedCode ? 'backend' : 'frontend')
const activeGroup = ref('')
const expandedGroups = reactive({})

// 当前显示的代码数据
const currentCodeData = computed(() => {
  return codeType.value === 'backend' ? store.generatedCode : store.generatedFrontendCode
})

const codeGroups = computed(() => {
  if (!currentCodeData.value?.files) return []
  const groupMap = {}
  currentCodeData.value.files.forEach((file) => {
    const group = getGroup(file.name, file.path)
    if (!groupMap[group]) {
      groupMap[group] = { name: group, files: [] }
    }
    groupMap[group].files.push(file)
  })
  return Object.values(groupMap)
})

function getGroup(fileName, filePath) {
  const path = (filePath || '').toLowerCase()
  const name = fileName.toLowerCase()

  if (codeType.value === 'frontend') {
    // 前端文件分组
    if (path.includes('/views/') || path.includes('/pages/')) return 'Views'
    if (path.includes('/components/')) return 'Components'
    if (path.includes('/router/')) return 'Router'
    if (path.includes('/stores/') || path.includes('/store/')) return 'Store'
    if (path.includes('/api/')) return 'Api'
    if (path.includes('/types/') || path.includes('/typings/')) return 'Types'
    if (path.includes('/styles/') || path.includes('/css/')) return 'Styles'
    if (path.includes('/assets/')) return 'Assets'
    if (name === 'package.json') return 'Config'
    if (name.endsWith('.config.ts') || name.endsWith('.config.js')) return 'Config'
    if (name === 'vite.config.ts' || name === 'tsconfig.json') return 'Config'
    if (name === 'main.ts' || name === 'main.js' || name === 'app.vue') return 'Entry'
  } else {
    // 后端文件分组
    if (path.includes('/entity/') || path.includes('/entities/')) return 'Entity'
    if (path.includes('/mapper/') || path.includes('/mappers/') || fileName.endsWith('.xml')) return 'Mapper'
    if (path.includes('/service/') || path.includes('/services/')) return 'Service'
    if (path.includes('/controller/') || path.includes('/controllers/')) return 'Controller'
    if (path.includes('/config/') || path.includes('/configuration/')) return 'Config'
    if (path.includes('/dto/') || path.includes('/vo/')) return 'DTO'
  }

  // 兜底分组
  if (name.includes('entity')) return 'Entity'
  if (name.includes('mapper')) return 'Mapper'
  if (name.includes('service')) return 'Service'
  if (name.includes('controller')) return 'Controller'
  if (name.includes('config') || name.includes('application')) return 'Config'
  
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
    'css': 'css',
    'scss': 'scss',
    'properties': 'yaml'
  }
  return map[ext] || 'text'
}

function toggleGroup(name) {
  expandedGroups[name] = !expandedGroups[name]
}

function handleCodeTypeChange() {
  activeGroup.value = ''
  Object.keys(expandedGroups).forEach(key => {
    expandedGroups[key] = false
  })
  if (codeGroups.value.length > 0) {
    const firstName = codeGroups.value[0].name
    expandedGroups[firstName] = true
    activeGroup.value = firstName
  }
}

async function handleGenerate() {
  const data = {
    parsedRequirement: store.parsedRequirement,
    databaseDesign: store.databaseDesign
  }
  
  try {
    if (codeType.value === 'backend') {
      await store.submitCodeGeneration(data)
    } else {
      await store.submitFrontendCodeGeneration(data)
    }
  } catch {
    // 错误已在 store 中处理
  }
}

function handleDownloadAll() {
  if (!currentCodeData.value?.files) return
  currentCodeData.value.files.forEach((file) => {
    const blob = new Blob([file.content], { type: 'text/plain;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = file.name
    link.click()
    URL.revokeObjectURL(url)
  })
  ElMessage.success(`正在下载 ${currentCodeData.value.files.length} 个文件...`)
}

onMounted(() => {
  if (codeGroups.value.length > 0) {
    const firstName = codeGroups.value[0].name
    expandedGroups[firstName] = true
    activeGroup.value = firstName
  }
})

watch(() => currentCodeData.value, () => {
  if (codeGroups.value.length > 0 && !activeGroup.value) {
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

.code-type-switch {
  margin: 16px 0;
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
