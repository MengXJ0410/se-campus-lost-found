import axios from 'axios'
import { ElMessage } from 'element-plus'

const http = axios.create({
  baseURL: '/api',
  timeout: 15000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('tt_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 200) {
        return body.data
      }
      const error = new Error(body.message || '请求失败')
      error.status = body.code
      if (!response.config?.silent) {
        ElMessage.error({ message: error.message, grouping: true })
      }
      return Promise.reject(error)
    }
    return body
  },
  (error) => {
    const status = error.response?.status
    const config = error.config || {}
    const message =
      error.response?.data?.message ||
      (status ? '请求失败，请稍后重试' : '无法连接服务器，请确认后端服务已启动')

    if (status === 401 && !config.skipAuthHandler) {
      window.dispatchEvent(new CustomEvent('auth-expired'))
      const authError = new Error(message)
      authError.status = 401
      return Promise.reject(authError)
    }

    if (!config.silent) {
      ElMessage.error({ message, grouping: true })
    }
    const wrapped = new Error(message)
    wrapped.status = status
    wrapped.response = error.response
    return Promise.reject(wrapped)
  }
)

export default http
