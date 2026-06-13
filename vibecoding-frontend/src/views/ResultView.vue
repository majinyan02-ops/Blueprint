<template>
  <div class="result-view">
    <div class="result-header">
      <h1 class="page-title">{{ systemName }}</h1>
      <p class="page-subtitle">需求解析结果 - 角色、模块与数据库设计</p>

      <!-- 步骤条 -->
      <el-steps :active="store.currentStep" finish-status="success" align-center class="step-bar">
        <el-step
          v-for="(name, index) in store.stepNames"
          :key="index"
          :title="name"
        />
      </el-steps>
    </div>

    <!-- Tab 切换区域 -->
    <div class="result-content app-card" v-if="store.hasParsedResult">
      <el-tabs v-model="activeTab" type="border-card">
        <!-- 角色列表 Tab -->
        <el-tab-pane label="角色列表" name="roles">
          <template #label>
            <span class="tab-label">
              <el-icon><User /></el-icon>
              角色列表
            </span>
          </template>
          <div class="roles-grid" v-if="roles.length">
            <RoleCard
              v-for="(role, index) in roles"
              :key="index"
              :role="role"
            />
          </div>
          <el-empty v-else description="暂无角色数据" />
        </el-tab-pane>

        <!-- 功能模块 Tab -->
        <el-tab-pane label="功能模块" name="modules">
          <template #label>
            <span class="tab-label">
              <el-icon><Grid /></el-icon>
              功能模块
            </span>
          </template>
          <ModuleTable :modules="modules" v-if="modules.length" />
          <el-empty v-else description="暂无模块数据" />
        </el-tab-pane>

        <!-- 数据库设计 Tab -->
        <el-tab-pane label="数据库设计" name="database">
          <template #label>
            <span class="tab-label">
              <el-icon><Coin /></el-icon>
              数据库设计
            </span>
          </template>
          <div v-if="store.hasDatabaseDesign">
            <DatabaseTable :tables="databaseTables" />
            <SqlPreview :sql-content="sqlContent" />
          </div>
          <div v-else class="no-design">
            <el-empty description="数据库设计尚未生成">
              <el-button type="primary" @click="handleDesignDatabase">
                生成数据库设计
              </el-button>
            </el-empty>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 无数据提示 -->
    <div class="no-data app-card" v-else>
      <el-empty description="暂无解析结果，请先输入需求">
        <el-button type="primary" @click="router.push('/')">返回首页</el-button>
      </el-empty>
    </div>

    <!-- 操作按钮 -->
    <div class="action-bar" v-if="store.hasParsedResult">
      <el-button type="primary" @click="handleGenerateApiDoc" :loading="store.loading">
        <el-icon><Connection /></el-icon>
        生成接口文档
      </el-button>
      <el-button type="success" @click="handleGenerateErDiagram" :loading="store.loading">
        <el-icon><Share /></el-icon>
        查看ER图
      </el-button>
      <el-dropdown @command="handleCodeCommand" :loading="store.loading">
        <el-button type="warning">
          <el-icon><Promotion /></el-icon>
          生成代码
          <el-icon class="el-icon--right"><ArrowDown /></el-icon>
        </el-button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="backend">生成后端代码</el-dropdown-item>
            <el-dropdown-item command="frontend">生成前端代码</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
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
import RoleCard from '@/components/RoleCard.vue'
import ModuleTable from '@/components/ModuleTable.vue'
import DatabaseTable from '@/components/DatabaseTable.vue'
import SqlPreview from '@/components/SqlPreview.vue'
import TaskProgress from '@/components/TaskProgress.vue'
import { User, Grid, Coin, Connection, Share, Promotion, ArrowDown } from '@element-plus/icons-vue'

const router = useRouter()
const store = useRequirementStore()

const activeTab = ref('roles')

const systemName = computed(() => store.parsedRequirement?.systemName || '系统设计')

const roles = computed(() => store.parsedRequirement?.roles || [])

const modules = computed(() => store.parsedRequirement?.modules || [])

const databaseTables = computed(() => store.databaseDesign?.tables || [])

const sqlContent = computed(() => store.databaseDesign?.createSQL || '')

async function handleDesignDatabase() {
  try {
    await store.submitDatabaseDesign({
      requirement: store.rawRequirement || store.parsedRequirement
    })
  } catch {
    // 错误已在 store 中处理
  }
}

async function handleGenerateApiDoc() {
  try {
    await store.submitApiDocGenerationAsync(store.parsedRequirement)
    // 异步任务已提交，等待轮询完成后自动跳转
  } catch {
    // 错误已在 store 中处理
  }
}

async function handleGenerateErDiagram() {
  try {
    await store.submitErDiagramGeneration(store.databaseDesign)
    router.push('/er-diagram')
  } catch {
    // 错误已在 store 中处理
  }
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

async function handleCodeCommand(command) {
  const data = {
    parsedRequirement: store.parsedRequirement,
    databaseDesign: store.databaseDesign
  }
  
  try {
    if (command === 'backend') {
      await store.submitCodeGeneration(data)
    } else {
      await store.submitFrontendCodeGeneration(data)
    }
    router.push('/code')
  } catch {
    // 错误已在 store 中处理
  }
}
</script>

<style scoped>
.result-view {
  max-width: 1200px;
  margin: 0 auto;
}

.result-header {
  text-align: center;
  margin-bottom: 24px;
}

.step-bar {
  margin-top: 24px;
  max-width: 800px;
  margin-left: auto;
  margin-right: auto;
}

.result-content {
  padding: 0;
  overflow: hidden;
}

.result-content :deep(.el-tabs__content) {
  padding: 20px;
}

.tab-label {
  display: flex;
  align-items: center;
  gap: 4px;
}

.roles-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 16px;
}

.no-design {
  padding: 40px 0;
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

@media (max-width: 768px) {
  .roles-grid {
    grid-template-columns: 1fr;
  }
}
</style>
