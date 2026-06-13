<template>
  <div class="task-progress" v-if="visible">
    <div class="progress-header">
      <el-icon class="loading-icon" v-if="status === 'RUNNING'"><Loading /></el-icon>
      <el-icon class="success-icon" v-else-if="status === 'COMPLETED'"><CircleCheck /></el-icon>
      <el-icon class="error-icon" v-else-if="status === 'FAILED'"><CircleClose /></el-icon>
      <span class="status-text">{{ statusText }}</span>
    </div>
    <el-progress
      :percentage="progress"
      :status="progressStatus"
      :stroke-width="10"
      :show-text="true"
      class="progress-bar"
    />
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { Loading, CircleCheck, CircleClose } from '@element-plus/icons-vue'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  progress: {
    type: Number,
    default: 0
  },
  status: {
    type: String,
    default: '' // RUNNING, COMPLETED, FAILED
  }
})

const statusText = computed(() => {
  const map = {
    'RUNNING': '任务执行中...',
    'COMPLETED': '任务已完成',
    'FAILED': '任务执行失败'
  }
  return map[props.status] || '等待中...'
})

const progressStatus = computed(() => {
  const map = {
    'RUNNING': undefined,
    'COMPLETED': 'success',
    'FAILED': 'exception'
  }
  return map[props.status] || undefined
})
</script>

<style scoped>
.task-progress {
  padding: 20px;
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  margin-bottom: 20px;
}

.progress-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.loading-icon {
  color: #409EFF;
  animation: rotate 1.5s linear infinite;
}

.success-icon {
  color: #67c23a;
  font-size: 18px;
}

.error-icon {
  color: #f56c6c;
  font-size: 18px;
}

.status-text {
  font-size: 15px;
  font-weight: 500;
  color: #303133;
}

.progress-bar {
  margin-top: 8px;
}

@keyframes rotate {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}
</style>
