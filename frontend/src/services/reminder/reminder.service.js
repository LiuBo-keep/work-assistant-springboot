import BaseService from '../baseservice'

/**
 * ReminderService — 定时提醒服务端存储版
 *
 * 数据由服务端落库（PostgreSQL reminder 表），支持：
 * 1. 查询 / 新增 / 编辑 / 删除 / 启停
 * 2. 测试推送（触发一次 SSE 实时消息）
 * 3. 实时推送通过 SSE（/api/v1/reminder/stream）由组件自行连接
 */
class ReminderService extends BaseService {

  /** 查询当前用户全部提醒 */
  list() {
    return this.get('/api/v1/reminder/list')
  }

  /** 新增 / 编辑（id 为空则新增） */
  save(data) {
    return this.post('/api/v1/reminder/save', {
      data: data
    })
  }

  /** 删除 */
  remove(id) {
    return this.delete(`/api/v1/reminder/${id}`)
  }

  /** 切换启用状态 */
  toggle(id) {
    return this.post(`/api/v1/reminder/${id}/toggle`)
  }

  /** 测试推送 */
  test(id) {
    return this.post(`/api/v1/reminder/${id}/test`)
  }
}

export default new ReminderService()
