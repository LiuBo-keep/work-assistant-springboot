/**
 * NotesService — 工作笔记服务端存储服务
 * 数据由服务端落库（PostgreSQL note 表），按当前登录用户隔离
 */
import BaseService from '../../baseservice'

const genId = () => Date.now().toString(36) + Math.random().toString(36).slice(2, 7)
const now = () => new Date().toISOString()

function formatDate(iso) {
  const d = new Date(iso)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

function relativeTime(iso) {
  const diff = Date.now() - new Date(iso).getTime()
  const min = Math.floor(diff / 60000)
  const hour = Math.floor(diff / 3600000)
  const day = Math.floor(diff / 86400000)
  if (min < 1) return '刚刚'
  if (min < 60) return `${min} 分钟前`
  if (hour < 24) return `${hour} 小时前`
  if (day === 1) return '昨天'
  if (day < 7) return `${day} 天前`
  return formatDate(iso).slice(5)  // 超过 7 天显示 MM-DD
}

class NotesService extends BaseService {

  /** 获取全部，按更新时间倒序 */
  async getAll() {
    const res = await this.get('/api/v1/note/list')
    if (res.code !== 200) return []
    const list = res.data || []
    return list.sort((a, b) => new Date(b.updatedAt) - new Date(a.updatedAt))
  }

  /** 搜索：标题 + 内容 + 分类 */
  async search({ keyword = '', category = '' } = {}) {
    const all = await this.getAll()
    const kw = keyword.trim().toLowerCase()
    return all.filter(item => {
      const matchKw = !kw || item.title.toLowerCase().includes(kw) ||
        (item.content || '').toLowerCase().includes(kw)
      const matchCat = !category || item.category === category
      return matchKw && matchCat
    })
  }

  /** 新增 */
  async add(data) {
    const res = await this.post('/api/v1/note/save', {
      data: {
        title: data.title || '无标题',
        content: data.content || '',
        category: data.category || '其他'
      }
    })
    if (res.code !== 200) return { code: res.code, error: res.error || '新建失败' }
    return { code: 200, data: res.data }
  }

  /** 更新 */
  async update(id, data) {
    const res = await this.post('/api/v1/note/save', {
      data: {
        id,
        title: data.title,
        content: data.content,
        category: data.category
      }
    })
    if (res.code !== 200) return { code: res.code, error: res.error || '保存失败' }
    return { code: 200, data: res.data }
  }

  /** 删除 */
  async remove(id) {
    const res = await this.delete(`/api/v1/note/${id}`)
    return { code: res.code, error: res.error }
  }

  /** 统计字数（去除 Markdown 标记） */
  static wordCount(content) {
    return (content || '')
      .replace(/```[\s\S]*?```/g, '')   // 代码块
      .replace(/`[^`]+`/g, '')          // 行内代码
      .replace(/#{1,6}\s/g, '')         // 标题
      .replace(/[*_~>\[\]!#\-]/g, '')   // 特殊字符
      .replace(/\s+/g, '')              // 空白
      .length
  }

  /** 工具：相对时间 */
  static relativeTime(iso) {
    return relativeTime(iso)
  }

  /** 工具：格式化日期 */
  static formatDate(iso) {
    return formatDate(iso)
  }

  /** 内容预览（取正文前 50 字，去掉 Markdown 符号） */
  static preview(content) {
    return (content || '')
      .replace(/```[\s\S]*?```/g, '[代码]')
      .replace(/#{1,6}\s/g, '')
      .replace(/[*_~>`\[\]!]/g, '')
      .replace(/\n+/g, ' ')
      .trim()
      .slice(0, 50)
  }
}

export default new NotesService()
