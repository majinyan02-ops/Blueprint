<template>
  <header class="app-header">
    <div class="header-inner">
      <div class="header-left">
        <router-link to="/" class="logo-link">
          <el-icon :size="28" class="logo-icon"><Monitor /></el-icon>
          <span class="logo-text">Blueprint</span>
        </router-link>
      </div>
      <nav class="header-nav">
        <router-link to="/" class="nav-item" active-class="nav-active">
          <el-icon><HomeFilled /></el-icon>
          <span>首页</span>
        </router-link>
        <router-link to="/result" class="nav-item" active-class="nav-active" :class="{ 'nav-disabled': !store.hasParsedResult }" :title="store.hasParsedResult ? '' : '请先完成需求解析'">
          <el-icon><Document /></el-icon>
          <span>解析结果</span>
        </router-link>
        <router-link to="/er-diagram" class="nav-item" active-class="nav-active" :class="{ 'nav-disabled': !store.hasErDiagram }" :title="store.hasErDiagram ? '' : '请先生成ER图'">
          <el-icon><Share /></el-icon>
          <span>ER图</span>
        </router-link>
        <router-link to="/api-doc" class="nav-item" active-class="nav-active" :class="{ 'nav-disabled': !store.hasApiDocument }" :title="store.hasApiDocument ? '' : '请先生成接口文档'">
          <el-icon><Connection /></el-icon>
          <span>接口文档</span>
        </router-link>
        <router-link to="/code" class="nav-item" active-class="nav-active" :class="{ 'nav-disabled': !store.hasGeneratedCode }" :title="store.hasGeneratedCode ? '' : '请先生成代码'">
          <el-icon><Promotion /></el-icon>
          <span>代码生成</span>
        </router-link>
      </nav>
      <div class="header-right">
        <el-button type="warning" size="small" @click="handleReset">
          <el-icon><SwitchButton /></el-icon>
          新建项目
        </el-button>
      </div>
    </div>
  </header>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useRequirementStore } from '@/stores/requirement'
import { Monitor, HomeFilled, Document, Share, Connection, Promotion, SwitchButton } from '@element-plus/icons-vue'
import { ElMessageBox } from 'element-plus'

const router = useRouter()
const store = useRequirementStore()

async function handleReset() {
  try {
    await ElMessageBox.confirm(
      '将清除所有已生成的数据（需求解析、数据库设计、接口文档、ER图、代码），确定要新建项目吗？',
      '新建项目',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
    store.resetAll()
    router.push('/')
  } catch {
    // 用户取消
  }
}
</script>

<style scoped>
.app-header {
  background: linear-gradient(135deg, #1a1a2e 0%, #16213e 50%, #0f3460 100%);
  color: #ffffff;
  padding: 0 24px;
  position: sticky;
  top: 0;
  z-index: 1000;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

.header-inner {
  max-width: 1400px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 60px;
}

.header-left {
  display: flex;
  align-items: center;
}

.logo-link {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #ffffff;
  text-decoration: none;
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 1px;
}

.logo-icon {
  color: #409EFF;
}

.header-nav {
  display: flex;
  gap: 4px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 8px 14px;
  border-radius: 6px;
  color: rgba(255, 255, 255, 0.7);
  text-decoration: none;
  font-size: 14px;
  transition: all 0.3s ease;
}

.nav-item:hover {
  color: #ffffff;
  background: rgba(255, 255, 255, 0.1);
}

.nav-item.nav-active {
  color: #ffffff;
  background: rgba(64, 158, 255, 0.3);
}

.nav-item.nav-disabled {
  opacity: 0.4;
  cursor: not-allowed;
  pointer-events: none;
}

.header-right {
  display: flex;
  align-items: center;
}

@media (max-width: 768px) {
  .header-inner {
    flex-wrap: wrap;
    height: auto;
    padding: 10px 0;
  }

  .header-nav {
    order: 3;
    width: 100%;
    justify-content: center;
    padding-top: 8px;
    border-top: 1px solid rgba(255, 255, 255, 0.1);
  }

  .nav-item span {
    display: none;
  }
}
</style>
