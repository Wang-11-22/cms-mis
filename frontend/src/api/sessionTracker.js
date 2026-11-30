/**
 * 会话续期提示：读取后端响应头 X-Session-Remaining，在临近超时时提醒用户。
 *
 * 后端在 /api/auth/me 等接口的响应头里带上「会话剩余秒数」，本模块负责：
 *   1. 拦截每次响应，更新本地剩余时间；
 *   2. 低于阈值时弹一次「继续操作」提示；
 *   3. 用户点击「继续」即发起一次任意请求，服务端会把会话活跃时间后延。
 *
 * 为什么不在前端算超时：会话真实存活时间由服务端 HttpSession 决定，
 * 前端只管倒计时只能算「大概」，一旦服务端提前失效（如重启）前端仍显示"还有时间"。
 * 以上游响应头为准才是可信的。
 */

/** 剩余时间低于该秒数时提示（与后端 SessionPolicy.WARN_BEFORE_EXPIRE_SECONDS 一致） */
const WARN_THRESHOLD_SECONDS = 5 * 60

/** 同一次会话内只提示一次，避免每个请求都弹窗 */
let warned = false

/** 当前已知的剩余秒数，供界面展示 */
let remainingSeconds = null

let handler = null

/**
 * 注册提示回调。
 * @param {Function} fn 收到提示时调用，参数为剩余秒数
 */
export function onSessionWarning(fn) {
  handler = fn
}

/**
 * 从响应头更新剩余时间，必要时触发提示。
 * 应在 axios 响应拦截器里调用。
 * @param {Object} headers axios 响应头对象（键名大小写不敏感）
 */
export function trackSession(headers) {
  if (!headers) return
  const raw = headers['x-session-remaining'] ?? headers['X-Session-Remaining']
  if (raw === undefined || raw === null || raw === '') {
    // 没有该头说明当前无登录会话，或后端未启用；不视为异常
    return
  }
  const seconds = Number(raw)
  if (!Number.isFinite(seconds) || seconds < 0) return

  remainingSeconds = seconds

  // 剩余时间回升说明会话已续期（用户有新操作），允许再次提示
  if (seconds > WARN_THRESHOLD_SECONDS) {
    warned = false
    return
  }
  if (seconds <= WARN_THRESHOLD_SECONDS && !warned) {
    warned = true
    if (typeof handler === 'function') {
      handler(seconds)
    }
  }
}

/**
 * 手动触发一次续期：调用任意接口即可刷新服务端会话活跃时间。
 * @param {Object} request axios 实例
 * @returns {Promise}
 */
export function renewSession(request) {
  // /api/auth/me 是最轻量的接口，且必然刷新会话活跃时间
  return request.get('/api/auth/me').then((data) => {
    warned = false
    // 关键：把本地记录的剩余时间一并清掉。
    // 响应头经 axios 拦截器已调用 trackSession 更新过一次；但如果服务端某种原因
    // 未返回该头（如反向代理丢弃自定义头），remainingSeconds 仍是旧的「200 秒」，
    // 用户续期后一刷新页面又会看到「即将过期」，误以为续期没生效。
    // 置为 null 表示「未知」，后续请求会重新从响应头取值。
    if (remainingSeconds !== null && remainingSeconds <= WARN_THRESHOLD_SECONDS) {
      remainingSeconds = null
    }
    return true
  })
}

/** 当前剩余秒数，未获取到时为 null */
export function currentRemaining() {
  return remainingSeconds
}

/** 退出登录或跳转登录页时重置状态，避免下次登录仍处于"已提示"状态 */
export function resetSessionTracker() {
  warned = false
  remainingSeconds = null
}
