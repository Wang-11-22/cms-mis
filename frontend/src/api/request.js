import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

/**
 * 统一 axios 实例。
 * 后端所有接口返回 { code, message, data }，code=200 视为成功。
 */
const request = axios.create({
  baseURL: '',
  timeout: 15000,
  withCredentials: true
})

request.interceptors.request.use((config) => {
  // 预留 token 位置：当前使用 session，鉴权交给后端拦截器
  const token = localStorage.getItem('cms_token')
  if (token) {
    config.headers.Authorization = token
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body.code !== 'undefined' && body.code !== 200) {
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    // 统一解包：调用方直接拿到 data，不必再判 code
    return body.data
  },
  (error) => {
    const status = error.response?.status
    if (status === 401) {
      ElMessage.warning('登录已过期，请重新登录')
      localStorage.removeItem('cms_token')
      router.push('/login')
    } else if (status === 403) {
      ElMessage.error('没有权限执行该操作')
    } else {
      ElMessage.error(error.response?.data?.message || '网络异常，请稍后重试')
    }
    return Promise.reject(error)
  }
)

export default request