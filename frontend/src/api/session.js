/**
 * 登录态在前端的存法（真正的会话在服务端 HttpSession）。
 * 这里只存展示用信息与权限码，用于顶栏姓名和菜单过滤。
 */

const KEY_USER = 'cms_user'
const KEY_PERMS = 'cms_perms'
const KEY_ROLE = 'cms_role'
const KEY_TOKEN = 'cms_token'

/** 保存登录成功后返回的 LoginUserVO */
export function saveLoginState(vo) {
  localStorage.setItem(KEY_USER, vo.realName || vo.username || '')
  localStorage.setItem(KEY_ROLE, vo.roleCode || '')
  localStorage.setItem(KEY_PERMS, JSON.stringify(vo.permissions || []))
  // 仅作为“已登录”标记；服务端会话过期后，接口会返回 code=401
  localStorage.setItem(KEY_TOKEN, 'session')
}

export function clearLoginState() {
  localStorage.removeItem(KEY_USER)
  localStorage.removeItem(KEY_ROLE)
  localStorage.removeItem(KEY_PERMS)
  localStorage.removeItem(KEY_TOKEN)
}

export function isLoggedIn() {
  return Boolean(localStorage.getItem(KEY_TOKEN))
}

export function currentUserName() {
  return localStorage.getItem(KEY_USER) || ''
}

export function currentRole() {
  return localStorage.getItem(KEY_ROLE) || ''
}

/** 权限码数组，解析失败返回空数组 */
export function currentPermissions() {
  try {
    const raw = localStorage.getItem(KEY_PERMS)
    const list = raw ? JSON.parse(raw) : []
    return Array.isArray(list) ? list : []
  } catch {
    return []
  }
}

/** 是否拥有某个权限码；不传权限码视为公开菜单 */
export function hasPermission(code) {
  if (!code) return true
  return currentPermissions().includes(code)
}
