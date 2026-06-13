<template>
  <div class="home-view">
    <div class="hero-section">
      <div class="hero-content">
        <h1 class="hero-title">Blueprint</h1>
        <p class="hero-subtitle">AI 驱动的全栈应用生成器</p>
        <p class="hero-desc">
          只需描述您的需求，AI 将自动完成角色分析、模块设计、数据库建模、接口文档生成和代码编写，让您专注于业务逻辑本身。
        </p>
      </div>
    </div>

    <div class="features-section">
      <el-row :gutter="20">
        <el-col :xs="24" :sm="12" :md="6" v-for="(feature, index) in features" :key="index">
          <div class="feature-card app-card">
            <el-icon :size="36" :color="feature.color" class="feature-icon">
              <component :is="feature.icon" />
            </el-icon>
            <h4 class="feature-title">{{ feature.title }}</h4>
            <p class="feature-desc">{{ feature.desc }}</p>
          </div>
        </el-col>
      </el-row>
    </div>

    <div class="input-section app-card">
      <RequirementInput
        :loading="store.loading"
        @submit-text="handleTextSubmit"
        @submit-file="handleFileSubmit"
      />
    </div>

    <TaskProgress
      :visible="store.loading && !!store.taskId"
      :progress="store.taskProgress"
      :status="store.taskStatus"
    />
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useRequirementStore } from '@/stores/requirement'
import RequirementInput from '@/components/RequirementInput.vue'
import TaskProgress from '@/components/TaskProgress.vue'
import { UserFilled, Grid, Coin, Document, Connection, Monitor } from '@element-plus/icons-vue'

const router = useRouter()
const store = useRequirementStore()

const features = [
  {
    icon: UserFilled,
    title: '角色分析',
    desc: '自动识别系统中的用户角色及其权限',
    color: '#409EFF'
  },
  {
    icon: Grid,
    title: '模块设计',
    desc: '智能拆分功能模块，梳理业务流程',
    color: '#67c23a'
  },
  {
    icon: Coin,
    title: '数据库建模',
    desc: '自动设计数据库表结构，生成建表 SQL',
    color: '#e6a23c'
  },
  {
    icon: Document,
    title: '代码生成',
    desc: '一键生成前后端代码，开箱即用',
    color: '#f56c6c'
  }
]

async function handleTextSubmit(text) {
  try {
    store.rawRequirement = text
    await store.submitRequirement(text)
    router.push('/result')
  } catch {
    // 错误已在 store 中处理
  }
}

async function handleFileSubmit(file) {
  try {
    await store.uploadFile(file)
    router.push('/result')
  } catch {
    // 错误已在 store 中处理
  }
}
</script>

<style scoped>
.home-view {
  max-width: 900px;
  margin: 0 auto;
}

.hero-section {
  text-align: center;
  padding: 40px 0 30px;
}

.hero-content {
  max-width: 700px;
  margin: 0 auto;
}

.hero-title {
  font-size: 42px;
  font-weight: 700;
  background: linear-gradient(135deg, #409EFF, #66b1ff, #79bbff);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  margin-bottom: 12px;
  letter-spacing: 2px;
}

.hero-subtitle {
  font-size: 20px;
  color: #606266;
  margin-bottom: 16px;
  font-weight: 500;
}

.hero-desc {
  font-size: 15px;
  color: #909399;
  line-height: 1.8;
}

.input-section {
  padding: 32px;
}

.features-section {
  margin-top: 20px;
  margin-bottom: 30px;
}

.feature-card {
  text-align: center;
  padding: 28px 20px;
  cursor: default;
}

.feature-icon {
  margin-bottom: 16px;
}

.feature-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
}

.feature-desc {
  font-size: 13px;
  color: #909399;
  line-height: 1.6;
}

@media (max-width: 768px) {
  .hero-title {
    font-size: 28px;
  }

  .hero-subtitle {
    font-size: 16px;
  }

  .input-section {
    padding: 20px;
  }
}
</style>
