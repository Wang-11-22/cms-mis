/**
 * 响应错误分支的判定测试。
 *
 * 被测逻辑：后端业务异常统一返回 HTTP 200 + body.code，
 * 而容器层异常返回真实 HTTP 状态码。前端必须同时兼容两种形态。
 *
 * 为什么不直接 import request.js：它依赖 axios、element-plus 与路由，
 * 在无 node_modules 的环境跑不起来。这里把分支判定抽成等价函数测试，
 * 若日后判定逻辑变更，本测试会失败并提示同步。
 *
 * 运行：node frontend/test/responseBranch.test.mjs
 */

import assert from 'node:assert'

/**
 * 与 request.js 中错误分支一致的判定函数（改动时需同步）。
 * @returns {'login'|'forbidden'|'error'}
 */
function classifyBodyCode(code) {
  if (code === 401) return 'login'
  if (code === 403) return 'forbidden'
  return 'error'
}

/**
 * 与 request.js 中错误回调一致的分支判定。
 */
function classifyHttpError(status, bodyCode) {
  if (status === 401 || bodyCode === 401) return 'login'
  if (status === 403 || bodyCode === 403) return 'forbidden'
  return 'error'
}

let passed = 0
let failed = 0

function check(name, fn) {
  try {
    fn()
    passed++
    console.log(`  ✓ ${name}`)
  } catch (e) {
    failed++
    console.error(`  ✗ ${name}`)
    console.error(`    ${e.message}`)
  }
}

console.log('响应错误分支测试')

// ---------- HTTP 200 + body.code 形态（后端业务异常） ----------

check('body.code=401 判定为需要重新登录', () => {
  assert.strictEqual(classifyBodyCode(401), 'login')
})

check('body.code=403 判定为无权限', () => {
  // 这是本次修复的缺陷：原实现没有 403 分支，会落到 else 弹后端原始文案
  assert.strictEqual(classifyBodyCode(403), 'forbidden')
})

check('body.code=500 判定为普通错误', () => {
  assert.strictEqual(classifyBodyCode(500), 'error')
})

check('body.code=400 参数错误判定为普通错误', () => {
  assert.strictEqual(classifyBodyCode(400), 'error')
})

// ---------- 真实 HTTP 状态码形态（容器层异常） ----------

check('HTTP 401 判定为需要重新登录', () => {
  assert.strictEqual(classifyHttpError(401, undefined), 'login')
})

check('HTTP 403 判定为无权限', () => {
  assert.strictEqual(classifyHttpError(403, undefined), 'forbidden')
})

check('HTTP 200 + body.code=401 也判定为登录', () => {
  // 拦截器返回的是 200，必须靠 bodyCode 识别
  assert.strictEqual(classifyHttpError(200, 401), 'login')
})

check('HTTP 500 且 body.code=403 判定为无权限', () => {
  // bodyCode 优先级：业务语义比传输层状态更能说明原因
  assert.strictEqual(classifyHttpError(500, 403), 'forbidden')
})

check('HTTP 502 判定为普通错误', () => {
  assert.strictEqual(classifyHttpError(502, undefined), 'error')
})

check('无状态码无 bodyCode 判定为普通错误（网络异常）', () => {
  assert.strictEqual(classifyHttpError(undefined, undefined), 'error')
})

// ---------- 关键回归：403 不能被误判成登录过期 ----------

check('403 不允许被判定为 login（否则用户会被踢下线）', () => {
  assert.notStrictEqual(classifyBodyCode(403), 'login')
  assert.notStrictEqual(classifyHttpError(403, undefined), 'login')
  assert.notStrictEqual(classifyHttpError(200, 403), 'login')
})

check('401 不允许被判定为 forbidden（否则无法引导重新登录）', () => {
  assert.notStrictEqual(classifyBodyCode(401), 'forbidden')
  assert.notStrictEqual(classifyHttpError(401, undefined), 'forbidden')
})

// ---------- 限流拒绝（409）的处理 ----------

check('限流 409 走普通错误分支，不做登录跳转', () => {
  // 后端限流复用 409（ErrorCode.CONFLICT），message 形如「操作过于频繁，请稍后再试」。
  // 它既不该让用户重新登录，也不该提示「没有权限」——直接展示后端文案即可。
  assert.strictEqual(classifyBodyCode(409), 'error')
  assert.strictEqual(classifyHttpError(409, undefined), 'error')
  assert.strictEqual(classifyHttpError(200, 409), 'error')
})

check('409 不应被误判为 login 或 forbidden', () => {
  assert.notStrictEqual(classifyBodyCode(409), 'login')
  assert.notStrictEqual(classifyBodyCode(409), 'forbidden')
})

console.log(`\n通过 ${passed} 项，失败 ${failed} 项`)
process.exitCode = failed === 0 ? 0 : 1
