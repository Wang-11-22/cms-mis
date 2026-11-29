import request from './request'

/** 用户管理接口封装（后端 com.lab.cms.auth.user.controller.UserController） */

export function pageUsers(params) {
  return request.get('/api/users', { params })
}

export function getUser(id) {
  return request.get(`/api/users/${id}`)
}

export function createUser(data) {
  return request.post('/api/users', data)
}

export function updateUser(id, data) {
  return request.put(`/api/users/${id}`, data)
}

export function changeUserStatus(id, status) {
  return request.put(`/api/users/${id}/status`, null, { params: { status } })
}

export function resetUserPassword(id, newPassword) {
  return request.put(`/api/users/${id}/password`, { newPassword })
}

export function disableUser(id) {
  return request.delete(`/api/users/${id}`)
}
