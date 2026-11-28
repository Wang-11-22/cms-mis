import request from './request'
import { approveArticle, offlineArticle, pageArticles } from './article'

/**
 * 审核模块接口封装。
 *
 * 审核的查询/通过/下架复用 content/ArticleController 的既有接口，
 * 本文件做审核视角的薄封装（固定 status=1 待审）。
 *
 * 驳回与审核历史走 ArticleController 的：
 *   POST /api/content/articles/{id}/reject   body { remark }（可选，≤300 字）
 *   GET  /api/content/articles/{id}/audits   → List<AuditRecordRow>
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
 * 驳回文章：待审 → 已退回，并写入审核历史。
 *
 * @param {number|string} id 文章 ID
 * @param {string} [remark] 驳回意见，后端限制 300 字
 */
export function rejectReview(id, remark) {
  const text = (remark || '').trim()
  return request.post(`/api/content/articles/${id}/reject`, text ? { remark: text } : {})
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
 * 审核历史时间线。
 *
 * @param {number|string} id 文章 ID
 * @returns {Promise<Array>} AuditRecordRow：actionText、fromStatusText→toStatusText、
 *                           auditorName、remark、createTime
 */
export function getAuditTimeline(id) {
  return request.get(`/api/content/articles/${id}/audits`)
}
