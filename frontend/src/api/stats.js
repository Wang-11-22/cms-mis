import request from './request'

/**
 * 工作台统计接口。
 * 返回：articleTotal / pendingCount / userCount / todayPublished / userCountVisible
 * 注意：userCount 仅对拥有 user:manage 的角色返回，其余为 null。
 */
export function getStatsOverview() {
  return request.get('/api/stats/overview')
}
