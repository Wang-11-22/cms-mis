import request from './request'

/**
 * 评论管理接口封装。
 * 后端实现在 com.lab.cms.web.CommentController，统一前缀 /api/comment。
 *
 * 注意分页参数是 page / size（与文章接口的 pageNo / pageSize 不同，
 * 因为评论的查询条件对象是 CommentQuery，按 Spring 默认绑定）。
 */

/** 评论状态：0 待审 / 1 通过 / 2 拒绝 */
export const COMMENT_STATUS = {
  PENDING: 0,
  APPROVED: 1,
  REJECTED: 2
}

/**
 * 分页查询评论（后台）。
 *
 * @param {Object} params { page, size, articleId, status, userId, keyword }
 * @returns {Promise<{records: Array, total: number, page: number, size: number, pages: number}>}
 */
export function pageComments(params = {}) {
  return request.get('/api/comment/page', { params })
}

/**
 * 评论详情。
 *
 * @param {number|string} id 评论 ID
 */
export function getCommentDetail(id) {
  return request.get(`/api/comment/${id}`)
}

/**
 * 某篇文章的评论树（只含已通过，前台视图）。
 *
 * @param {number|string} articleId 文章 ID
 */
export function getCommentTree(articleId) {
  return request.get('/api/comment/tree', { params: { articleId } })
}

/**
 * 审核评论：只允许 待审 → 通过 / 拒绝，已审核的再调用会返回 409。
 *
 * @param {number|string} id 评论 ID
 * @param {number} status 1 通过 / 2 拒绝
 */
export function auditComment(id, status) {
  return request.put(`/api/comment/${id}/audit`, { status })
}

/**
 * 删除评论（其子评论级联删除）。
 *
 * @param {number|string} id 评论 ID
 */
export function deleteComment(id) {
  return request.delete(`/api/comment/${id}`)
}

/**
 * 某篇文章已通过的评论数。
 *
 * @param {number|string} articleId 文章 ID
 */
export function countComments(articleId) {
  return request.get('/api/comment/count', { params: { articleId } })
}
