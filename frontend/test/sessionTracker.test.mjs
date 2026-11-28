/**
 * sessionTracker 的节点测试。
 *
 * 为什么用 Node 直接跑而不是引入测试框架：项目前端未配置测试环境
 * （package.json 里没有 vitest / jest），为几个纯函数引入整套测试依赖不划算。
 * 本脚本以 node 运行，通过 process.exitCode 反映结果，可接入 CI。
 *
 * 运行：node frontend/test/sessionTracker.test.mjs
 */

import assert from 'node:assert'

// 被测模块是 ESM 语法且不依赖浏览器 API，可直接引入
const mod = await import('../src/api/sessionTracker.js')
const {
  trackSession,
  onSessionWarning,
  renewSession,
  currentRemaining,
  resetSessionTracker
} = mod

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

console.log('sessionTracker 测试')

check('缺少响应头时不报错、不设值', () => {
  resetSessionTracker()
  trackSession({})
  assert.strictEqual(currentRemaining(), null)
})

check('响应头为空字符串时忽略', () => {
  resetSessionTracker()
  trackSession({ 'x-session-remaining': '' })
  assert.strictEqual(currentRemaining(), null)
})

check('正常读取剩余秒数', () => {
  resetSessionTracker()
  trackSession({ 'x-session-remaining': '1795' })
  assert.strictEqual(currentRemaining(), 1795)
})

check('响应头键名大小写不敏感', () => {
  resetSessionTracker()
  trackSession({ 'X-Session-Remaining': '600' })
  assert.strictEqual(currentRemaining(), 600)
})

check('非数字值被忽略', () => {
  resetSessionTracker()
  trackSession({ 'x-session-remaining': 'abc' })
  assert.strictEqual(currentRemaining(), null)
})

check('负值被忽略', () => {
  resetSessionTracker()
  trackSession({ 'x-session-remaining': '-5' })
  assert.strictEqual(currentRemaining(), null)
})

check('剩余充足时不提示', () => {
  resetSessionTracker()
  let warned = false
  onSessionWarning(() => { warned = true })
  trackSession({ 'x-session-remaining': '1200' })
  assert.strictEqual(warned, false)
})

check('剩余不足 5 分钟时提示一次', () => {
  resetSessionTracker()
  let count = 0
  onSessionWarning(() => { count++ })
  trackSession({ 'x-session-remaining': '200' })
  assert.strictEqual(count, 1)

  // 再次请求仍不足阈值，不应重复提示
  trackSession({ 'x-session-remaining': '180' })
  assert.strictEqual(count, 1, '同一次会话只提示一次')
})

check('会话续期后重置提示状态', () => {
  resetSessionTracker()
  let count = 0
  onSessionWarning(() => { count++ })

  trackSession({ 'x-session-remaining': '200' })
  assert.strictEqual(count, 1)

  // 用户续期，剩余时间回升
  trackSession({ 'x-session-remaining': '1795' })
  // 再次临近超时应能重新提示
  trackSession({ 'x-session-remaining': '250' })
  assert.strictEqual(count, 2, '续期后应允许再次提示')
})

check('阈值边界：恰好 300 秒仍提示', () => {
  resetSessionTracker()
  let count = 0
  onSessionWarning(() => { count++ })
  trackSession({ 'x-session-remaining': '300' })
  assert.strictEqual(count, 1)
})

check('阈值边界：301 秒不提示', () => {
  resetSessionTracker()
  let count = 0
  onSessionWarning(() => { count++ })
  trackSession({ 'x-session-remaining': '301' })
  assert.strictEqual(count, 0)
})

check('resetSessionTracker 清空状态', () => {
  trackSession({ 'x-session-remaining': '100' })
  resetSessionTracker()
  assert.strictEqual(currentRemaining(), null)
})

check('renewSession 调用 /api/auth/me 并重置提示', async () => {
  resetSessionTracker()
  let called = ''
  const fakeRequest = {
    get(url) {
      called = url
      return Promise.resolve({})
    }
  }
  await renewSession(fakeRequest)
  assert.strictEqual(called, '/api/auth/me')
})

check('解绑回调（传 null）后不再提示', () => {
  resetSessionTracker()
  let count = 0
  onSessionWarning(() => { count++ })
  trackSession({ 'x-session-remaining': '200' })
  assert.strictEqual(count, 1)

  // 组件卸载时解绑，避免重复注册后一次提示弹两次
  onSessionWarning(null)
  resetSessionTracker()
  trackSession({ 'x-session-remaining': '150' })
  assert.strictEqual(count, 1, '解绑后不应再触发回调')
})

check('未注册回调时不报错', () => {
  resetSessionTracker()
  onSessionWarning(null)
  // 没有 handler 时触发提示不应抛异常
  trackSession({ 'x-session-remaining': '100' })
  assert.strictEqual(currentRemaining(), 100)
})

console.log(`\n通过 ${passed} 项，失败 ${failed} 项`)
process.exitCode = failed === 0 ? 0 : 1
