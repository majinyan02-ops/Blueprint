<template>
  <div class="requirement-input">
    <div class="input-section">
      <el-input
        v-model="inputText"
        type="textarea"
        :rows="10"
        placeholder="请输入您的需求描述，例如：&#10;&#10;我需要一个在线教育平台，包含以下功能：&#10;1. 学生可以注册登录、浏览课程、购买课程&#10;2. 教师可以创建课程、上传视频、管理学生&#10;3. 管理员可以管理用户、审核课程、查看统计数据&#10;4. 支持课程分类、搜索、评论、评分&#10;5. 支持支付宝和微信支付"
        resize="vertical"
        @input="handleInput"
      />
      <div class="input-footer">
        <span class="char-count">{{ inputText.length }} 字</span>
      </div>
    </div>

    <el-divider>
      <span class="divider-text">或者</span>
    </el-divider>

    <div class="upload-section">
      <el-upload
        class="upload-dragger"
        drag
        :auto-upload="false"
        :limit="1"
        accept=".txt,.doc,.docx,.pdf"
        :on-change="handleFileChange"
        :on-remove="handleFileRemove"
        :on-exceed="handleExceed"
      >
        <el-icon class="upload-icon"><UploadFilled /></el-icon>
        <div class="upload-text">将文件拖到此处，或 <em>点击上传</em></div>
        <template #tip>
          <div class="upload-tip">支持 .txt、.doc、.pdf 格式文件</div>
        </template>
      </el-upload>
    </div>

    <div class="submit-section">
      <el-button
        type="primary"
        size="large"
        :loading="loading"
        :disabled="!canSubmit"
        @click="handleSubmit"
        class="submit-btn"
      >
        <el-icon v-if="!loading"><Cpu /></el-icon>
        {{ loading ? '解析中...' : '开始解析' }}
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { UploadFilled, Cpu } from '@element-plus/icons-vue'

const props = defineProps({
  loading: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['submit-text', 'submit-file'])

const inputText = ref('')
const selectedFile = ref(null)

const canSubmit = computed(() => {
  return inputText.value.trim().length > 0 || selectedFile.value !== null
})

function handleInput() {
  // 文本输入处理
}

function handleFileChange(file) {
  selectedFile.value = file.raw
}

function handleFileRemove() {
  selectedFile.value = null
}

function handleExceed() {
  ElMessage.warning('只能上传一个文件，请先移除已上传的文件')
}

function handleSubmit() {
  if (selectedFile.value) {
    emit('submit-file', selectedFile.value)
  } else if (inputText.value.trim()) {
    emit('submit-text', inputText.value.trim())
  }
}
</script>

<style scoped>
.requirement-input {
  width: 100%;
}

.input-section {
  margin-bottom: 8px;
}

.input-footer {
  display: flex;
  justify-content: flex-end;
  margin-top: 8px;
}

.char-count {
  font-size: 12px;
  color: #909399;
}

.divider-text {
  color: #909399;
  font-size: 13px;
}

.upload-section {
  margin-bottom: 24px;
}

.upload-dragger {
  width: 100%;
}

.upload-dragger :deep(.el-upload-dragger) {
  width: 100%;
  padding: 30px;
}

.upload-icon {
  font-size: 48px;
  color: #c0c4cc;
  margin-bottom: 8px;
}

.upload-text {
  color: #606266;
  font-size: 14px;
}

.upload-text em {
  color: #409EFF;
  font-style: normal;
}

.upload-tip {
  color: #909399;
  font-size: 12px;
  margin-top: 8px;
}

.submit-section {
  display: flex;
  justify-content: center;
}

.submit-btn {
  min-width: 200px;
  font-size: 16px;
  height: 48px;
  border-radius: 8px;
}
</style>
