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

/**
 * 新增分类。
 *
 * @param {Object} data CategorySaveDTO { parentId, name, code, sort, status }
 * @returns {Promise<number>} 新分类 ID
 */
export function createCategory(data) {
  return request.post('/api/content/categories', data)
}

/**
 * 编辑分类。后端会校验：编码唯一、父级存在、不得形成环。
 *
 * @param {number|string} id 分类 ID
 * @param {Object} data CategorySaveDTO
 */
export function updateCategory(id, data) {
  return request.put(`/api/content/categories/${id}`, data)
}

/**
 * 删除分类。仍有子分类或分类下有文章时后端返回 409，前端只负责提示。
 *
 * @param {number|string} id 分类 ID
 */
export function deleteCategory(id) {
  return request.delete(`/api/content/categories/${id}`)
}
