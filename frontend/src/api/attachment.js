import request from './request'

/**
 * 附件接口。
 * 上传使用 multipart/form-data；其余为普通 JSON 请求。
 */
export function uploadAttachment(file, bizType, bizId) {
  const form = new FormData()
  form.append('file', file)
  if (bizType) form.append('bizType', bizType)
  if (bizId !== undefined && bizId !== null) form.append('bizId', bizId)
  return request.post('/api/attachments', form, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function listAttachments(bizType, bizId) {
  return request.get('/api/attachments', { params: { bizType, bizId } })
}

export function deleteAttachment(id) {
  return request.delete(`/api/attachments/${id}`)
}

/** 下载/预览地址（同源，直接给 img:src 用） */
export function attachmentUrl(id) {
  return `/api/attachments/${id}/download`
}
