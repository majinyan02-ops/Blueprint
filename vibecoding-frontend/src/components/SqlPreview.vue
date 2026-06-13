<template>
  <div class="sql-preview">
    <div class="sql-header">
      <h4 class="sql-title">
        <el-icon><Document /></el-icon>
        SQL 建表语句
      </h4>
      <div class="sql-actions">
        <el-button type="primary" text size="small" @click="handleCopy">
          <el-icon><CopyDocument /></el-icon>
          复制
        </el-button>
        <el-button type="success" text size="small" @click="handleDownload">
          <el-icon><Download /></el-icon>
          下载
        </el-button>
      </div>
    </div>
    <div class="sql-content">
      <pre><code>{{ sqlContent }}</code></pre>
    </div>
  </div>
</template>

<script setup>
import { ElMessage } from 'element-plus'
import { Document, CopyDocument, Download } from '@element-plus/icons-vue'

defineProps({
  sqlContent: {
    type: String,
    default: ''
  }
})

function handleCopy() {
  // 通过 props 获取内容，这里使用 event 方式
  const codeElement = document.querySelector('.sql-content code')
  if (codeElement) {
    navigator.clipboard.writeText(codeElement.textContent).then(() => {
      ElMessage.success('SQL 已复制到剪贴板')
    }).catch(() => {
      ElMessage.error('复制失败，请手动选择复制')
    })
  }
}

function handleDownload() {
  const codeElement = document.querySelector('.sql-content code')
  if (codeElement) {
    const blob = new Blob([codeElement.textContent], { type: 'text/sql;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = 'database.sql'
    link.click()
    URL.revokeObjectURL(url)
    ElMessage.success('SQL 文件下载中...')
  }
}
</script>

<style scoped>
.sql-preview {
  background: #1e1e1e;
  border-radius: 8px;
  overflow: hidden;
  margin-top: 16px;
}

.sql-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 16px;
  background: #2d2d2d;
  color: #cccccc;
}

.sql-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  font-weight: 500;
  margin: 0;
}

.sql-actions {
  display: flex;
  gap: 4px;
}

.sql-content {
  padding: 16px;
  overflow-x: auto;
  max-height: 500px;
  overflow-y: auto;
}

.sql-content pre {
  margin: 0;
}

.sql-content code {
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 13px;
  line-height: 1.6;
  color: #d4d4d4;
  white-space: pre;
}
</style>
