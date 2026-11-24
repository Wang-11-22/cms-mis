import request from './request'

/**
 * 分类接口封装。
 * 后端实现在 com.lab.cms.content.controller.CategoryController，
 * 前缀 /api/content/categories。文章列表页的分类筛选下拉用 tree 接口。
 */

/**
 * 分类树（多级），供筛选下拉与级联选择使用。
 *
 * @returns {Promise<Array>} CategoryTreeVO 数组，节点含 children
 */
export function getCategoryTree() {
  return request.get('/api/content/categories/tree')
}

/**
 * 分类详情。
 *
 * @param {number|string} id 分类 ID
 */
export function getCategory(id) {
  return request.get(`/api/content/categories/${id}`)
}
