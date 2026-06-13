<template>
  <div class="code-block">
    <div class="code-header">
      <div class="code-info">
        <el-icon><Document /></el-icon>
        <span class="file-name">{{ fileName }}</span>
        <el-tag size="small" type="info" effect="plain">{{ language }}</el-tag>
      </div>
      <div class="code-actions">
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
    <div class="code-body">
      <pre><code ref="codeRef" :class="`language-${language}`" v-html="highlightedCode"></code></pre>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import hljs from 'highlight.js/lib/core'
import java from 'highlight.js/lib/languages/java'
import javascript from 'highlight.js/lib/languages/javascript'
import xml from 'highlight.js/lib/languages/xml'
import sql from 'highlight.js/lib/languages/sql'
import json from 'highlight.js/lib/languages/json'
import yaml from 'highlight.js/lib/languages/yaml'
import typescript from 'highlight.js/lib/languages/typescript'
import { ElMessage } from 'element-plus'
import { Document, CopyDocument, Download } from '@element-plus/icons-vue'

// 注册语言
hljs.registerLanguage('java', java)
hljs.registerLanguage('javascript', javascript)
hljs.registerLanguage('xml', xml)
hljs.registerLanguage('html', xml)
hljs.registerLanguage('sql', sql)
hljs.registerLanguage('json', json)
hljs.registerLanguage('yaml', yaml)
hljs.registerLanguage('typescript', typescript)
hljs.registerLanguage('vue', xml)

const props = defineProps({
  code: {
    type: String,
    default: ''
  },
  fileName: {
    type: String,
    default: 'untitled'
  },
  language: {
    type: String,
    default: 'java'
  }
})

const codeRef = ref(null)

const highlightedCode = computed(() => {
  if (!props.code) return ''
  try {
    return hljs.highlight(props.code, { language: props.language }).value
  } catch {
    return props.code
  }
})

function handleCopy() {
  navigator.clipboard.writeText(props.code).then(() => {
    ElMessage.success('代码已复制到剪贴板')
  }).catch(() => {
    ElMessage.error('复制失败，请手动选择复制')
  })
}

function handleDownload() {
  const blob = new Blob([props.code], { type: 'text/plain;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = props.fileName
  link.click()
  URL.revokeObjectURL(url)
  ElMessage.success(`${props.fileName} 下载中...`)
}
</script>

<style scoped>
.code-block {
  background: #1e1e1e;
  border-radius: 8px;
  overflow: hidden;
  margin-bottom: 16px;
}

.code-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 16px;
  background: #2d2d2d;
  color: #cccccc;
}

.code-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.file-name {
  font-size: 13px;
  font-weight: 500;
}

.code-actions {
  display: flex;
  gap: 4px;
}

.code-body {
  padding: 16px;
  overflow-x: auto;
  max-height: 600px;
  overflow-y: auto;
}

.code-body pre {
  margin: 0;
}

.code-body code {
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 13px;
  line-height: 1.6;
  color: #d4d4d4;
  white-space: pre;
}

/* highlight.js 主题覆盖 */
.code-body code .hljs-keyword { color: #569cd6; }
.code-body code .hljs-string { color: #ce9178; }
.code-body code .hljs-number { color: #b5cea8; }
.code-body code .hljs-comment { color: #6a9955; font-style: italic; }
.code-body code .hljs-function { color: #dcdcaa; }
.code-body code .hljs-class { color: #4ec9b0; }
.code-body code .hljs-variable { color: #9cdcfe; }
.code-body code .hljs-type { color: #4ec9b0; }
.code-body code .hljs-attr { color: #9cdcfe; }
.code-body code .hljs-tag { color: #569cd6; }
.code-body code .hljs-name { color: #569cd6; }
.code-body code .hljs-attribute { color: #9cdcfe; }
.code-body code .hljs-built_in { color: #4ec9b0; }
.code-body code .hljs-params { color: #9cdcfe; }
.code-body code .hljs-title { color: #dcdcaa; }
.code-body code .hljs-selector-class { color: #d7ba7d; }
</style>
