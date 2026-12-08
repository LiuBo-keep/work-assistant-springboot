import BaseService from '../baseservice'

/**
 * MonitorService — 系统运行监控服务
 * 对接后端 /api/v1/monitor/... 接口
 */
class MonitorService extends BaseService {

  /** 系统概览指标（CPU/内存/JVM/GC/线程） */
  overview() {
    return this.get('/api/v1/monitor/overview')
  }

  /** 指定指标的历史快照 */
  metricHistory(metricName, hours = 24) {
    return this.get('/api/v1/monitor/metric-history', {
      params: { metricName, hours }
    })
  }

  /** 定时任务执行记录 */
  taskRunLogs() {
    return this.get('/api/v1/monitor/tasks')
  }

  /** 线程监控明细（状态分布 + 线程列表 + 死锁检测） */
  threads() {
    return this.get('/api/v1/monitor/threads')
  }

  /** 数据库连接池监控（连接池指标 + 连通性探测） */
  database() {
    return this.get('/api/v1/monitor/database')
  }

  /** 接口调用统计（近 N 小时） */
  apiStats(hours = 24) {
    return this.get('/api/v1/monitor/apis/stats', {
      params: { hours }
    })
  }

  /** 接口调用明细（最近 100 条） */
  apiLogs() {
    return this.get('/api/v1/monitor/apis/logs')
  }

  /** 查询限流黑名单列表 */
  blockList() {
    return this.get('/api/v1/monitor/blocklist/list')
  }

  /** 自动检测异常目标（频繁触发限流的账户/IP） */
  abnormalList() {
    return this.get('/api/v1/monitor/blocklist/abnormal')
  }

  /** 清除异常检测统计 */
  abnormalClear() {
    return this.delete('/api/v1/monitor/blocklist/abnormal/clear')
  }

  /** 拉黑 / 解除拉黑（enabled=false 即解除） */
  blockSave(payload) {
    return this.post('/api/v1/monitor/blocklist/save', { data: payload })
  }

  /** 删除黑名单条目（等价解除拉黑） */
  blockDelete(id) {
    return this.delete(`/api/v1/monitor/blocklist/${id}`)
  }
}

export default new MonitorService()
