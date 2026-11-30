import request from './request'

/**
 * 操作日志接口封装。
 *
 * 后端实现在 com.lab.cms.log.controller.OperLogController（王傲天，feat/base）。
 * 注意：该模块尚未合入 main，接口签名取自其源码，合并后若字段有变动只需改本文件。
 *
 *   GET /api/logs?pageNo&pageSize&module&username&start&end
 *   GET /api/logs/modules
 */

/** 操作结果：1 成功 / 0 失败 */
export const LOG_SUCCESS = {
  OK: 1,
  FAIL: 0
}

/**
 * 分页查询操作日志。
 *
 * @param {Object} params { pageNo, pageSize, module, username, start, end }
 *        start / end 为时间字符串，格式与后端 LocalDateTime 解析一致（yyyy-MM-dd HH:mm:ss）
 * @returns {Promise<{records: Array, total: number, page: number, size: number, pages: number}>}
 */
export function pageLogs(params = {}) {
  return request.get('/api/logs', { params })
}

/**
 * 查询日志里出现过的模块列表，供筛选下拉使用。
 *
 * @returns {Promise<Array<string>>}
 */
export function getLogModules() {
  return request.get('/api/logs/modules')
}
