import request from './request'

/**
 * 认证接口封装。后端实现在 com.lab.cms.auth.login.controller.AuthController，
 * 登录态存 HttpSession（服务端），前端只保存姓名与权限用于展示与菜单过滤。
 */

/** 登录：{ username, password } -> LoginUserVO */
export function login(data) {
  return request.post('/api/auth/login', data)
}

/** 退出登录，服务端销毁会话 */
export function logout() {
  return request.post('/api/auth/logout')
}

/** 当前登录用户（未登录时返回 code=401） */
export function getMe() {
  return request.get('/api/auth/me')
}
