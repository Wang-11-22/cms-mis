import request from './request'

/**
 * 文章接口封装。
 * 后端实现在 com.lab.cms.content.controller.ArticleController，
 * 统一前缀 /api/content/articles，返回体由 request.js 拦截器拆出 Result。
 *
 * 分页参数名是 pageNo / pageSize（不是 page / size），务必与后端一致。
 */

/**
 * 分页多条件检索文章。
 *
 * @param {Object} params { pageNo, pageSize, status, categoryId, authorId, keyword }
 * @returns {Promise<{records: Array, total: number, page: number, size: number, pages: number}>}
 */
export function pageArticles(params) {
  return request.get('/api/content/articles', { params })
}

/**
 * 文章详情。
 *
 * @param {number|string} id 文章 ID
 */
export function getArticleDetail(id) {
  return request.get(`/api/content/articles/${id}`)
}

/**
 * 新增文章（作者由后端从登录态取，前端不传）。
 *
 * @param {Object} data ArticleSaveDTO
 */
export function createArticle(data) {
  return request.post('/api/content/articles', data)
}

/**
 * 编辑文章。
 *
 * @param {number|string} id 文章 ID
 * @param {Object} data ArticleSaveDTO
 */
export function updateArticle(id, data) {
  return request.put(`/api/content/articles/${id}`, data)
}

/**
 * 删除文章。
 *
 * @param {number|string} id 文章 ID
 */
export function deleteArticle(id) {
  return request.delete(`/api/content/articles/${id}`)
}

/**
 * 提交审核（草稿 → 待审）。
 *
 * @param {number|string} id 文章 ID
 */
export function submitArticle(id) {
  return request.post(`/api/content/articles/${id}/submit`)
}

/**
 * 审核通过（待审 → 已发布）。
 *
 * @param {number|string} id 文章 ID
 */
export function approveArticle(id) {
  return request.post(`/api/content/articles/${id}/approve`)
}

/**
 * 下架（已发布 → 已下架）。
 *
 * @param {number|string} id 文章 ID
 */
export function offlineArticle(id) {
  return request.post(`/api/content/articles/${id}/offline`)
}

/**
 * 查询文章绑定的标签。
 *
 * @param {number|string} id 文章 ID
 */
export function getArticleTags(id) {
  return request.get(`/api/content/articles/${id}/tags`)
}

/**
 * 覆盖式替换文章标签。
 * 后端签名是 @RequestBody List<Long>，请求体必须是**裸数组**；
 * 包成 { tagIds: [...] } 会因类型不匹配直接 500（联调实测确认）。
 *
 * @param {number|string} id 文章 ID
 * @param {Array<number>} tagIds 标签 ID 列表，传 [] 表示清空
 */
export function replaceArticleTags(id, tagIds) {
  return request.put(`/api/content/articles/${id}/tags`, tagIds || [])
}
