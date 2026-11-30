/**
 * 前端纯逻辑测试的运行器。
 *
 * 为什么不用 vitest / jest：项目前端未配置任何测试框架，为几个纯函数
 * 引入整套依赖（体积大、需要额外配置）不划算。这些测试只依赖 node:assert，
 * 本文件负责逐个执行并汇总结果。
 *
 * 使用：
 *   npm test            （在 frontend 目录下）
 *   node test/run-all.mjs
 *
 * 退出码：全部通过为 0，任一失败为 1，便于接入 CI。
 */

import { spawnSync } from 'node:child_process'
import { readdirSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const here = dirname(fileURLToPath(import.meta.url))

// 收集本目录下所有 *.test.mjs，排除运行器自身
const files = readdirSync(here)
  .filter((f) => f.endsWith('.test.mjs'))
  .sort()

if (files.length === 0) {
  console.error('未找到任何测试文件')
  process.exit(1)
}

let failedFiles = 0

for (const file of files) {
  console.log(`\n=== ${file} ===`)
  const result = spawnSync(process.execPath, [join(here, file)], {
    stdio: 'inherit'
  })
  if (result.status !== 0) {
    failedFiles++
    console.error(`  ${file} 未通过`)
  }
}

console.log('\n────────────────────────────────')
if (failedFiles === 0) {
  console.log(`全部 ${files.length} 个测试文件通过`)
  process.exit(0)
} else {
  console.error(`${failedFiles} / ${files.length} 个测试文件失败`)
  process.exit(1)
}
