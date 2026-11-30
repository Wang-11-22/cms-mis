import request from './request'

/**
 * 标签接口封装。
 * 后端实现在 com.lab.cms.content.controller.TagController，
 * 前缀 /api/content/tags，返回体由 request.js 拦截器拆出 Result.data。
 *
 * 注意：标签的写操作与分类复用同一个权限点 category:manage
 * （标签与分类同属「内容元数据」，见 TagController 类注释）。
 */

/**
 * 标签列表，后端按引用次数降序、同名升序返回。
 *
 * @param {boolean} [onlyEnabled=false] 只返回启用标签
 * @returns {Promise<Array>} CmsTag 数组，字段含 id/name/color/useCount/status/createTime
 */
export function listTags(onlyEnabled = false) {
  return request.get('/api/content/tags', { params: { onlyEnabled } })
}

/**
 * 新增标签。
 *
 * @param {Object} data TagSaveDTO { name, color, status }
 * @returns {Promise<number>} 新标签 ID
 */
export function createTag(data) {
  return request.post('/api/content/tags', data)
}

/**
 * 编辑标签。后端用显式列更新，不会覆盖 useCount 冗余计数。
 *
 * @param {number|string} id 标签 ID
 * @param {Object} data TagSaveDTO { name, color, status }
 */
export function updateTag(id, data) {
  return request.put(`/api/content/tags/${id}`, data)
}

/**
 * 删除标签。仍被文章引用时后端返回 409，前端只负责提示。
 *
 * @param {number|string} id 标签 ID
 */
export function deleteTag(id) {
  return request.delete(`/api/content/tags/${id}`)
}

/**
 * 查询某篇文章已绑定的标签。
 *
 * @param {number|string} articleId 文章 ID
 * @returns {Promise<Array>} CmsTag 数组
 */
export function getTagsOfArticle(articleId) {
  return request.get(`/api/content/tags/article/${articleId}`)
}
