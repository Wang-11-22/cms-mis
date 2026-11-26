import { approveArticle, offlineArticle, pageArticles } from './article'

/**
 * 审核模块接口封装。
 *
 * 说明：审核的"查询/通过/下架"复用 content/ArticleController 的既有接口，
 * 本文件只做审核视角的薄封装（固定 status=1 待审），不重复实现请求细节。
 *
 * 待接口就绪（马孜彧 feat/auth-login 上已写好、尚未合入 main）：
 *   POST /api/content/articles/{id}/reject   body { remark }   驳回并记录意见
 *   GET  /api/content/articles/{id}/audits   → 审核历史时间线
 * 这两个接口合并进 main 后，把下面两个 void 函数换成真实请求即可。
 */

/** 文章状态：0 草稿 / 1 待审 / 2 已发布 / 3 已下架 */
export const ARTICLE_STATUS = {
  DRAFT: 0,
  PENDING: 1,
  PUBLISHED: 2,
  OFFLINE: 3
}

/**
 * 待审文章分页列表（固定 status=1）。
 *
 * @param {Object} params { pageNo, pageSize, categoryId, authorId, keyword }
 */
export function pagePendingArticles(params = {}) {
  return pageArticles({ ...params, status: ARTICLE_STATUS.PENDING })
}

/**
 * 审核通过：待审 → 已发布。
 *
 * @param {number|string} id 文章 ID
 */
export function approveReview(id) {
  return approveArticle(id)
}

/**
 * 下架文章：已发布 → 已下架。
 *
 * @param {number|string} id 文章 ID
 */
export function offlineReview(id) {
  return offlineArticle(id)
}

/**
 * 驳回文章（待接口就绪）。
 *
 * @param {number|string} id 文章 ID
 * @param {string} remark 驳回意见
 * @throws {Error} 接口未合并前直接抛错，避免调用方拿到 404 后误判为网络问题
 */
export function rejectReview(id, remark) {
  // TODO 等 POST /api/content/articles/{id}/reject 合入 main 后改为：
  //   return request.post(`/api/content/articles/${id}/reject`, { remark })
  throw new Error('驳回接口尚未合并到 main（POST /{id}/reject），当前不可用')
}

/**
 * 审核历史时间线（待接口就绪）。
 *
 * @param {number|string} id 文章 ID
 * @throws {Error} 接口未合并前直接抛错
 */
export function getAuditTimeline(id) {
  // TODO 等 GET /api/content/articles/{id}/audits 合入 main 后改为：
  //   return request.get(`/api/content/articles/${id}/audits`)
  throw new Error('审核历史接口尚未合并到 main（GET /{id}/audits），当前不可用')
}
