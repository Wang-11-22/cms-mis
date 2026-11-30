import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
import { clearLoginState } from '@/api/session'
import { resetSessionTracker, trackSession } from '@/api/sessionTracker'

/**
 * 统一 axios 实例。
 * 后端所有接口返回 { code, message, data }，code=200 视为成功。
 * 注意：登录拦截器未登录时返回的是 HTTP 200 + code=401，所以两处都要处理。
 */
const request = axios.create({
  baseURL: '',
  timeout: 15000,
  withCredentials: true
})

let redirecting = false

/** 未登录：清缓存并跳登录页，避免多请求同时弹多条提示 */
function gotoLogin(message) {
  clearLoginState()
  // 会话已失效，重置续期跟踪，避免下次登录前仍处于"已提示"状态
  resetSessionTracker()
  if (redirecting) return
  redirecting = true
  ElMessage.warning(message || '请先登录')
  const current = router.currentRoute.value
  const redirect = current && !current.meta?.public ? current.fullPath : '/dashboard'
  router.replace({ path: '/login', query: { redirect } }).finally(() => {
    redirecting = false
  })
}

request.interceptors.response.use(
  (response) => {
    // 先看会话剩余时间：后端在响应头里带 X-Session-Remaining
    trackSession(response.headers)
    const body = response.data
    if (body && typeof body.code !== 'undefined' && body.code !== 200) {
      if (body.code === 401) {
        gotoLogin(body.message)
      } else if (body.code === 403) {
        // 后端业务异常统一返回 HTTP 200 + body.code，
        // 403 必须在这里处理，否则会落到下面的 else 弹后端原始文案。
        // 这一段之前是缺失的：无权限时提示不统一，且无法区分「没权限」与「其他失败」。
        ElMessage.error(body.message || '没有权限执行该操作')
      } else {
        // 限流拒绝返回 409，消息里已说明「过于频繁」，直接展示后端文案即可。
        // 不再单独分支：限流与其他业务冲突（如数据冲突）共用 409，
        // 但两者的 message 都是面向用户可读的，无需前端区分。
        ElMessage.error(body.message || '请求失败')
      }
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    // 统一解包：调用方直接拿到 data，不必再判 code
    return body.data
  },
  (error) => {
    const status = error.response?.status
    const bodyCode = error.response?.data?.code
    // 两种形态都要兼容：拦截器返回 HTTP 200+code=401，容器层异常返回真实 HTTP 状态码
    if (status === 401 || bodyCode === 401) {
      gotoLogin('登录已过期，请重新登录')
    } else if (status === 403 || bodyCode === 403) {
      ElMessage.error('没有权限执行该操作')
    } else {
      ElMessage.error(error.response?.data?.message || '网络异常，请稍后重试')
    }
    return Promise.reject(error)
  }
)

export default request
