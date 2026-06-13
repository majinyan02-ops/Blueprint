import { defineStore } from 'pinia'
import { ref, computed, watch } from 'vue'
import { parseRequirement, uploadRequirement, designDatabase, generateApiDoc, generateApiDocAsync, generateOpenApiDoc, generateOpenApiDocAsync, generateErDiagram, generateBackendCode, generateBackendCodeAsync, generateFrontendCodeAsync, getTaskStatus } from '@/api'

export const useRequirementStore = defineStore('requirement', () => {
  // 全局状态（从 sessionStorage 恢复，刷新不丢失，关闭浏览器自动清除）
  const rawRequirement = ref(JSON.parse(sessionStorage.getItem('vibecoding_rawRequirement') || 'null'))
  const parsedRequirement = ref(JSON.parse(sessionStorage.getItem('vibecoding_parsedRequirement') || 'null'))
  const databaseDesign = ref(JSON.parse(sessionStorage.getItem('vibecoding_databaseDesign') || 'null'))
  const apiDocument = ref(JSON.parse(sessionStorage.getItem('vibecoding_apiDocument') || 'null'))
  const openApiDocument = ref(JSON.parse(sessionStorage.getItem('vibecoding_openApiDocument') || 'null'))
  const erDiagramData = ref(JSON.parse(sessionStorage.getItem('vibecoding_erDiagramData') || 'null'))
  const generatedCode = ref(JSON.parse(sessionStorage.getItem('vibecoding_generatedCode') || 'null'))
  const generatedFrontendCode = ref(JSON.parse(sessionStorage.getItem('vibecoding_generatedFrontendCode') || 'null'))
  const loading = ref(false)
  const currentStep = ref(parseInt(sessionStorage.getItem('vibecoding_currentStep') || '0'))
  const taskId = ref(null)
  const taskProgress = ref(0)
  const taskStatus = ref('')
  const errorMessage = ref('')
  let pollTimer = null  // 轮询定时器，用于取消

  // 计算属性
  const hasParsedResult = computed(() => !!parsedRequirement.value)
  const hasDatabaseDesign = computed(() => !!databaseDesign.value)
  const hasApiDocument = computed(() => !!apiDocument.value)
  const hasOpenApiDocument = computed(() => !!openApiDocument.value)
  const hasErDiagram = computed(() => !!erDiagramData.value)
  const hasGeneratedCode = computed(() => !!generatedCode.value)
  const hasGeneratedFrontendCode = computed(() => !!generatedFrontendCode.value)

  // 持久化：保存到 sessionStorage（刷新不丢失，关闭浏览器自动清除）
  function persist(key, value) {
    sessionStorage.setItem('vibecoding_' + key, JSON.stringify(value))
  }

  // 监听数据变化，自动持久化
  watch(rawRequirement, (val) => persist('rawRequirement', val))
  watch(parsedRequirement, (val) => persist('parsedRequirement', val))
  watch(databaseDesign, (val) => persist('databaseDesign', val))
  watch(apiDocument, (val) => persist('apiDocument', val))
  watch(openApiDocument, (val) => persist('openApiDocument', val))
  watch(erDiagramData, (val) => persist('erDiagramData', val))
  watch(generatedCode, (val) => persist('generatedCode', val))
  watch(generatedFrontendCode, (val) => persist('generatedFrontendCode', val))
  watch(currentStep, (val) => persist('currentStep', val))

  // 步骤名称映射
  const stepNames = ['需求输入', '解析结果', '数据库设计', '接口文档', 'ER图', '代码生成']

  // 重置状态
  function resetAll() {
    // 停止轮询
    if (pollTimer) {
      clearTimeout(pollTimer)
      pollTimer = null
    }
    rawRequirement.value = ''
    parsedRequirement.value = null
    databaseDesign.value = null
    apiDocument.value = null
    openApiDocument.value = null
    erDiagramData.value = null
    generatedCode.value = null
    generatedFrontendCode.value = null
    loading.value = false
    currentStep.value = 0
    taskId.value = null
    taskProgress.value = 0
    taskStatus.value = ''
    errorMessage.value = ''
    // 清除 sessionStorage 中所有持久化数据
    const keys = ['rawRequirement', 'parsedRequirement', 'databaseDesign', 'apiDocument', 'openApiDocument', 'erDiagramData', 'generatedCode', 'generatedFrontendCode', 'currentStep']
    keys.forEach(key => sessionStorage.removeItem('vibecoding_' + key))
  }

  // 解析需求（文本）
  async function submitRequirement(text) {
    loading.value = true
    errorMessage.value = ''
    try {
      const res = await parseRequirement({ requirement: text })
      parsedRequirement.value = res.data
      currentStep.value = 1
      return res.data
    } catch (err) {
      errorMessage.value = err.response?.data?.message || '需求解析失败，请重试'
      throw err
    } finally {
      loading.value = false
    }
  }

  // 上传文件解析需求
  async function uploadFile(file) {
    loading.value = true
    errorMessage.value = ''
    try {
      const formData = new FormData()
      formData.append('file', file)
      const res = await uploadRequirement(formData)
      parsedRequirement.value = res.data
      currentStep.value = 1
      return res.data
    } catch (err) {
      errorMessage.value = err.response?.data?.message || '文件上传解析失败，请重试'
      throw err
    } finally {
      loading.value = false
    }
  }

  // 设计数据库
  async function submitDatabaseDesign(data) {
    loading.value = true
    errorMessage.value = ''
    try {
      const res = await designDatabase(data)
      databaseDesign.value = res.data
      currentStep.value = 2
      return res.data
    } catch (err) {
      errorMessage.value = err.response?.data?.message || '数据库设计失败，请重试'
      throw err
    } finally {
      loading.value = false
    }
  }

  // 生成接口文档（同步）
  async function submitApiDocGeneration(data) {
    loading.value = true
    errorMessage.value = ''
    try {
      const res = await generateApiDoc(data)
      apiDocument.value = res.data
      currentStep.value = 3
      return res.data
    } catch (err) {
      errorMessage.value = err.response?.data?.message || '接口文档生成失败，请重试'
      throw err
    } finally {
      loading.value = false
    }
  }

  // 生成接口文档（异步）
  async function submitApiDocGenerationAsync(data) {
    loading.value = true
    errorMessage.value = ''
    try {
      const res = await generateApiDocAsync(data)
      const taskId = res.data
      // 开始轮询任务状态
      pollTaskStatus(taskId)
      return taskId
    } catch (err) {
      errorMessage.value = err.response?.data?.message || '接口文档生成任务提交失败，请重试'
      loading.value = false
      throw err
    }
  }

  // 生成 OpenAPI 3.0 文档（同步）
  async function submitOpenApiDocGeneration(data) {
    loading.value = true
    errorMessage.value = ''
    try {
      const res = await generateOpenApiDoc(data)
      openApiDocument.value = res.data
      return res.data
    } catch (err) {
      errorMessage.value = err.response?.data?.message || 'OpenAPI 文档生成失败，请重试'
      throw err
    } finally {
      loading.value = false
    }
  }

  // 生成 OpenAPI 3.0 文档（异步）
  async function submitOpenApiDocGenerationAsync(data) {
    loading.value = true
    errorMessage.value = ''
    try {
      const res = await generateOpenApiDocAsync(data)
      const taskId = res.data
      // 开始轮询任务状态
      pollTaskStatus(taskId)
      return taskId
    } catch (err) {
      errorMessage.value = err.response?.data?.message || 'OpenAPI 文档生成任务提交失败，请重试'
      loading.value = false
      throw err
    }
  }

  // 生成 ER 图
  async function submitErDiagramGeneration(data) {
    if (!data) {
      errorMessage.value = '数据库设计数据为空，请先生成数据库设计'
      return
    }
    loading.value = true
    errorMessage.value = ''
    try {
      const res = await generateErDiagram(data)
      erDiagramData.value = res.data
      currentStep.value = 4
      return res.data
    } catch (err) {
      errorMessage.value = err.response?.data?.message || 'ER图生成失败，请重试'
      throw err
    } finally {
      loading.value = false
    }
  }

  // 生成代码（异步 + 轮询）
  async function submitCodeGeneration(data) {
    loading.value = true
    errorMessage.value = ''
    try {
      const res = await generateBackendCodeAsync(data)
      const taskId = res.data
      pollTaskStatus(taskId)
      return taskId
    } catch (err) {
      errorMessage.value = err.response?.data?.message || '代码生成任务提交失败，请重试'
      loading.value = false
      throw err
    }
  }

  // 生成前端代码（异步 + 轮询）
  async function submitFrontendCodeGeneration(data) {
    loading.value = true
    errorMessage.value = ''
    try {
      const res = await generateFrontendCodeAsync(data)
      const taskId = res.data
      pollTaskStatus(taskId)
      return taskId
    } catch (err) {
      errorMessage.value = err.response?.data?.message || '前端代码生成任务提交失败，请重试'
      loading.value = false
      throw err
    }
  }

  // 轮询任务状态
  async function pollTaskStatus(id) {
    // 取消之前的轮询
    if (pollTimer) {
      clearTimeout(pollTimer)
      pollTimer = null
    }

    taskId.value = id
    try {
      const poll = async () => {
        const res = await getTaskStatus(id)
        const data = res.data
        taskStatus.value = data.status
        taskProgress.value = data.progress || 0

        if (data.status === 'COMPLETED') {
          loading.value = false
          taskId.value = null
          taskProgress.value = 100
          pollTimer = null
          // 根据任务类型自动更新对应数据
          if (data.result) {
            if (data.type === 'PARSE') {
              parsedRequirement.value = data.result
              currentStep.value = 1
            } else if (data.type === 'DATABASE') {
              databaseDesign.value = data.result
              currentStep.value = 2
            } else if (data.type === 'APIDOC') {
              apiDocument.value = data.result
              currentStep.value = 3
            } else if (data.type === 'OPENAPI') {
              openApiDocument.value = data.result
            } else if (data.type === 'ERDIAGRAM') {
              erDiagramData.value = data.result
              currentStep.value = 4
            } else if (data.type === 'CODEGEN') {
              generatedCode.value = data.result
              currentStep.value = 5
            } else if (data.type === 'CODEGEN_FRONTEND') {
              generatedFrontendCode.value = data.result
              currentStep.value = 5
            }
          }
          return
        }

        if (data.status === 'FAILED') {
          loading.value = false
          taskId.value = null
          pollTimer = null
          errorMessage.value = data.message || '任务执行失败'
          return
        }

        // 继续轮询
        pollTimer = setTimeout(poll, 2000)
      }
      poll()
    } catch (err) {
      errorMessage.value = '获取任务状态失败'
    }
  }

  return {
    rawRequirement,
    parsedRequirement,
    databaseDesign,
    apiDocument,
    openApiDocument,
    erDiagramData,
    generatedCode,
    generatedFrontendCode,
    loading,
    currentStep,
    taskId,
    taskProgress,
    taskStatus,
    errorMessage,
    stepNames,
    hasParsedResult,
    hasDatabaseDesign,
    hasApiDocument,
    hasOpenApiDocument,
    hasErDiagram,
    hasGeneratedCode,
    hasGeneratedFrontendCode,
    resetAll,
    submitRequirement,
    uploadFile,
    submitDatabaseDesign,
    submitApiDocGeneration,
    submitApiDocGenerationAsync,
    submitOpenApiDocGeneration,
    submitOpenApiDocGenerationAsync,
    submitErDiagramGeneration,
    submitCodeGeneration,
    submitFrontendCodeGeneration,
    pollTaskStatus
  }
})
