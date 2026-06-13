import axios from 'axios'
import { ElMessage } from 'element-plus'

const BASE_URL = 'http://localhost:8080/api'

// 创建 Axios 实例
const service = axios.create({
  baseURL: BASE_URL,
  timeout: 60000,
  headers: {
    'Content-Type': 'application/json'
  }
})

// 请求拦截器
service.interceptors.request.use(
  (config) => {
    return config
  },
  (error) => {
    console.error('请求错误:', error)
    return Promise.reject(error)
  }
)

// 响应拦截器
service.interceptors.response.use(
  (response) => {
    return response.data
  },
  (error) => {
    const message = error.response?.data?.message || error.message || '请求失败'
    ElMessage.error(message)
    return Promise.reject(error)
  }
)

// ==================== 需求解析 ====================
export const parseRequirement = (data) => service.post('/requirement/parse', data)

export const uploadRequirement = (formData) =>
  service.post('/requirement/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })

// ==================== 数据库设计 ====================
export const designDatabase = (data) => service.post('/database/design', data)

// ==================== 接口文档 ====================
export const generateApiDoc = (data) => service.post('/apidoc/generate', data)

export const generateApiDocAsync = (data) => service.post('/apidoc/generate/async', data)

export const generateOpenApiDoc = (data) => service.post('/apidoc/generate/openapi', data)

export const generateOpenApiDocAsync = (data) => service.post('/apidoc/generate/openapi/async', data)

// ==================== ER图 ====================
export const generateErDiagram = (data) => service.post('/erdiagram/generate', data)

// ==================== 代码生成 ====================
export const generateBackendCode = (data) => service.post('/codegen/backend', data, { timeout: 300000 })

export const generateBackendCodeAsync = (data) => service.post('/codegen/backend/async', data)

export const generateFrontendCode = (data) => service.post('/codegen/frontend', data, { timeout: 300000 })

export const generateFrontendCodeAsync = (data) => service.post('/codegen/frontend/async', data)

// ==================== 异步任务 ====================
export const getTaskStatus = (taskId) => service.get(`/task/${taskId}`)

export default service
