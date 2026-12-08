/**
 * TodoService — 待办任务服务端存储服务
 * 数据由服务端落库（PostgreSQL todo 表），按当前登录用户隔离
 */
import BaseService from '../../baseservice'

class TodoService extends BaseService {

  /** 获取全部，按创建时间倒序 */
  async getAll() {
    const res = await this.get('/api/v1/todo/list')
    if (res.code !== 200) return []
    return res.data || []
  }

  /** 新增 */
  async add(data) {
    const res = await this.post('/api/v1/todo/save', { data })
    if (res.code !== 200) return { code: res.code, error: res.error || '新建失败' }
    return { code: 200, data: res.data }
  }

  /** 更新 */
  async update(id, data) {
    const res = await this.post('/api/v1/todo/save', { data: { id, ...data } })
    if (res.code !== 200) return { code: res.code, error: res.error || '保存失败' }
    return { code: 200, data: res.data }
  }

  /** 切换完成状态 */
  async toggle(id) {
    const res = await this.post(`/api/v1/todo/${id}/toggle`)
    if (res.code !== 200) return { code: res.code, error: res.error || '操作失败' }
    return { code: 200, data: res.data }
  }

  /** 删除 */
  async remove(id) {
    const res = await this.delete(`/api/v1/todo/${id}`)
    return { code: res.code, error: res.error }
  }

  /** 清除已完成 */
  async clearDone() {
    const res = await this.delete('/api/v1/todo/done')
    return { code: res.code, error: res.error }
  }
}

export default new TodoService()
