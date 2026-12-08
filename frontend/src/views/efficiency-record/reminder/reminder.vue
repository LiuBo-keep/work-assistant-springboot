<template>
  <div class="reminder-layout">

    <!-- ===== 左侧：分类 & 状态 ===== -->
    <div class="reminder-sidebar">

      <div class="sb-head">
        <span class="sb-title">
          <el-icon :size="14"><Bell /></el-icon>定时提醒
        </span>
        <el-tooltip content="新建提醒" placement="top">
          <button class="icon-btn-sm" @click="openAdd">
            <el-icon :size="14"><Plus /></el-icon>
          </button>
        </el-tooltip>
      </div>

      <!-- 通知权限状态 -->
      <div class="perm-card" :class="permClass">
        <el-icon :size="14"><Bell /></el-icon>
        <div class="perm-text">
          <span class="perm-title">{{ permTitle }}</span>
          <span class="perm-sub">{{ permSub }}</span>
        </div>
        <button v-if="notifyPermission === 'default'" class="perm-btn" @click="requestPermission">授权</button>
      </div>

      <!-- 分类筛选 -->
      <div class="filter-section">
        <div class="filter-label">分类</div>
        <div
          v-for="c in categoryFilters" :key="c.key"
          class="filter-item" :class="{ active: activeCategory === c.key }"
          @click="activeCategory = c.key"
        >
          <span class="filter-icon"><el-icon :size="12"><component :is="c.icon" /></el-icon></span>
          <span class="filter-name">{{ c.label }}</span>
          <span class="filter-count">{{ countByCategory(c.key) }}</span>
        </div>
      </div>

      <!-- 状态筛选 -->
      <div class="filter-section">
        <div class="filter-label">状态</div>
        <div
          v-for="s in statusFilters" :key="s.key"
          class="filter-item" :class="{ active: activeStatus === s.key }"
          @click="activeStatus = s.key"
        >
          <span class="filter-dot" :style="{ background: s.color }" />
          <span class="filter-name">{{ s.label }}</span>
          <span class="filter-count">{{ countByStatus(s.key) }}</span>
        </div>
      </div>

      <!-- 统计 -->
      <div class="sb-stats">
        <div class="stat-item">
          <span class="stat-num enabled">{{ reminders.filter(r => r.enabled).length }}</span>
          <span class="stat-lbl">已启用</span>
        </div>
        <div class="stat-divider" />
        <div class="stat-item">
          <span class="stat-num">{{ reminders.filter(r => !r.enabled).length }}</span>
          <span class="stat-lbl">已停用</span>
        </div>
      </div>

    </div>

    <!-- ===== 右侧：提醒列表 ===== -->
    <div class="reminder-main">

      <!-- 工具栏 -->
      <div class="main-toolbar">
        <span class="result-count">{{ filteredReminders.length }} 个提醒</span>
        <div class="toolbar-right">
          <el-button type="primary" size="small" :icon="Plus" @click="openAdd">新建提醒</el-button>
        </div>
      </div>

      <!-- 列表 -->
      <div class="reminder-list" v-if="filteredReminders.length">
        <div
          v-for="r in filteredReminders" :key="r.id"
          class="reminder-card" :class="{ disabled: !r.enabled }"
        >
          <!-- 开关 -->
          <div class="r-switch" :class="{ on: r.enabled }" @click="toggleEnabled(r)">
            <div class="r-switch-dot" />
          </div>

          <!-- 图标 -->
          <div class="r-icon"
               :style="{ background: getCategory(r.category).soft, color: getCategory(r.category).color }">
            <el-icon :size="16"><component :is="getCategory(r.category).icon" /></el-icon>
          </div>

          <!-- 主体 -->
          <div class="r-body">
            <div class="r-title-row">
              <span class="r-title" :class="{ disabled: !r.enabled }">{{ r.title }}</span>
              <span class="r-category-badge"
                    :style="{ background: getCategory(r.category).soft, color: getCategory(r.category).color }">{{ getCategory(r.category).label
                }}</span>
            </div>

            <div class="r-time-row">
              <!-- 一次性 -->
              <template v-if="r.repeatType === 'once'">
                <el-icon :size="11"><Clock /></el-icon>
                <span>{{ formatDateTime(r.nextFireAt) }}</span>
                <span v-if="r.enabled" class="countdown"
                      :class="{ soon: getCountdownMs(r) < 3600000 }">{{ formatCountdown(r) }}</span>
              </template>

              <!-- 每天 -->
              <template v-else-if="r.repeatType === 'daily'">
                <el-icon :size="11"><Refresh /></el-icon>
                <span>每天 {{ r.triggerTime }}</span>
                <span v-if="r.enabled" class="countdown">{{ formatCountdown(r) }}</span>
              </template>

              <!-- 每周 -->
              <template v-else-if="r.repeatType === 'weekly'">
                <el-icon :size="11"><Refresh /></el-icon>
                <span>{{ formatWeekdays(r.weekdays) }} {{ r.triggerTime }}</span>
                <span v-if="r.enabled" class="countdown">{{ formatCountdown(r) }}</span>
              </template>
            </div>

            <div class="r-desc" v-if="r.description">{{ r.description }}</div>
          </div>

          <!-- 操作 -->
          <div class="r-actions">
            <el-tooltip content="测试通知" placement="top">
              <button class="action-icon-btn" @click="testNotify(r)">
                <el-icon :size="13"><Bell /></el-icon>
              </button>
            </el-tooltip>
            <el-tooltip content="编辑" placement="top">
              <button class="action-icon-btn" @click="openEdit(r)">
                <el-icon :size="13"><Edit /></el-icon>
              </button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <button class="action-icon-btn danger" @click="removeReminder(r.id)">
                <el-icon :size="13"><Delete /></el-icon>
              </button>
            </el-tooltip>
          </div>
        </div>
      </div>

      <!-- 空状态 -->
      <div class="reminder-empty" v-else>
        <el-icon :size="56" class="empty-svg"><Bell /></el-icon>
        <p class="empty-title">{{ activeCategory !== 'all' || activeStatus !== 'all' ? '没有符合条件的提醒' : '还没有任何提醒'
          }}</p>
        <p class="empty-sub">{{ activeCategory !== 'all' || activeStatus !== 'all' ? '换个条件试试' : '点击右上角「新建提醒」开始'
          }}</p>
      </div>

    </div>

    <!-- ===== 新建/编辑 弹窗 ===== -->
    <el-dialog
      v-model="showForm"
      :title="editingId ? '编辑提醒' : '新建提醒'"
      width="520px"
      :close-on-click-modal="false"
      @closed="onDialogClosed"
    >
      <el-form label-position="top">
        <el-form-item label="提醒标题" required>
          <el-input v-model="form.title" placeholder="例如：喝水时间" maxlength="50" ref="titleInputRef" @keydown.enter="saveForm" />
        </el-form-item>

        <el-form-item label="分类">
          <div class="category-picker">
            <button
              v-for="c in categories" :key="c.key"
              class="category-btn" :class="{ active: form.category === c.key }"
              :style="form.category === c.key ? { background: c.soft, borderColor: c.color, color: c.color } : {}"
              @click="form.category = c.key"
            >
              <el-icon :size="13"><component :is="c.icon" /></el-icon> {{ c.label }}
            </button>
          </div>
        </el-form-item>

        <el-form-item label="重复方式">
          <div class="seg-ctrl">
            <button :class="{ active: form.repeatType === 'once' }" @click="form.repeatType = 'once'">仅一次</button>
            <button :class="{ active: form.repeatType === 'daily' }" @click="form.repeatType = 'daily'">每天</button>
            <button :class="{ active: form.repeatType === 'weekly' }" @click="form.repeatType = 'weekly'">每周</button>
          </div>
        </el-form-item>

        <!-- 仅一次：日期时间 -->
        <el-form-item v-if="form.repeatType === 'once'" label="提醒时间" required>
          <el-date-picker v-model="form.remindAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="选择日期时间" style="width:100%" />
        </el-form-item>

        <!-- 每天/每周：时间 -->
        <el-form-item v-else label="提醒时刻" required>
          <el-time-picker v-model="form.triggerTime" format="HH:mm" value-format="HH:mm" placeholder="选择时刻" style="width:140px" />
        </el-form-item>

        <!-- 每周：星期选择 -->
        <el-form-item v-if="form.repeatType === 'weekly'" label="重复星期" required>
          <div class="weekday-picker">
            <button
              v-for="(w, i) in weekdayNames" :key="i"
              class="weekday-btn" :class="{ active: form.weekdays.includes(i) }"
              @click="toggleWeekday(i)"
            >{{ w }}</button>
          </div>
        </el-form-item>

        <!-- 通知渠道 -->
        <el-form-item label="通知渠道">
          <div class="channel-picker">
            <button
              v-for="c in channelOptions" :key="c.key"
              class="channel-btn" :class="{ active: form.notifyChannel === c.key }"
              :disabled="c.disabled"
              @click="form.notifyChannel = c.key"
            >{{ c.label }}</button>
          </div>
        </el-form-item>

        <el-form-item label="备注">
          <el-input v-model="form.desc" type="textarea" :rows="2" placeholder="提醒内容（可选）..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showForm = false">取消</el-button>
        <el-button type="primary" :disabled="!canSave" @click="saveForm">
          {{ editingId ? '保存修改' : '创建提醒' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- ===== 弹出通知 Toast（权限被拒绝时的兜底） ===== -->
    <Transition name="toast">
      <div class="toast-notify" v-if="toastMsg">
        <el-icon :size="16"><Bell /></el-icon>
        <div class="toast-text">
          <strong>{{ toastMsg.title }}</strong>
          <span v-if="toastMsg.body">{{ toastMsg.body }}</span>
        </div>
      </div>
    </Transition>

  </div>
</template>

<script setup>
import { ref, computed, nextTick, onMounted, onBeforeUnmount } from 'vue'
import { Plus, Bell, Clock, Refresh, Edit, Delete, Briefcase, CoffeeCup, Calendar, Coffee, More, Grid } from '@element-plus/icons-vue'
import reminderService from '@/services/reminder/reminder.service.js'
import browser from '@/store/persistent/browser'

/* ============================================================
   常量
   ============================================================ */
const categories = [
  {
    key: 'work',
    label: '上班',
    color: 'var(--brand-primary)',
    soft: 'var(--brand-primary-fade)',
    icon: Briefcase
  },
  {
    key: 'water',
    label: '喝水',
    color: 'var(--color-info)',
    soft: 'var(--color-info-soft)',
    icon: CoffeeCup
  },
  {
    key: 'meeting',
    label: '开会',
    color: '#9b59b6',
    soft: 'rgba(155, 89, 182, 0.14)',
    icon: Calendar
  },
  {
    key: 'rest',
    label: '休息',
    color: 'var(--color-success)',
    soft: 'var(--color-success-soft)',
    icon: Coffee
  },
  {
    key: 'other',
    label: '其他',
    color: 'var(--color-text-secondary)',
    soft: 'var(--color-bg-hover)',
    icon: More
  }
]

const categoryFilters = [
  {
    key: 'all',
    label: '全部',
    icon: Grid
  },
  ...categories
]

const statusFilters = [
  { key: 'all', label: '全部', color: 'var(--color-text-secondary)' },
  { key: 'enabled', label: '已启用', color: 'var(--color-success)' },
  { key: 'disabled', label: '已停用', color: 'var(--color-text-secondary)' }
]

const weekdayNames = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

/* ============================================================
   State
   ============================================================ */
const reminders = ref([])
const loading = ref(false)
const activeCategory = ref('all')
const activeStatus = ref('all')

const showForm = ref(false)
const editingId = ref(null)
const titleInputRef = ref(null)
const toastMsg = ref(null)

const form = ref({
  title: '', category: 'work', repeatType: 'once',
  remindAt: '', triggerTime: '09:00', weekdays: [], desc: '',
  notifyChannel: 'WEB'
})

/* ============================================================
   通知渠道
   ============================================================ */
const channelOptions = [
  { key: 'WEB', label: '网页弹窗' },
  { key: 'DING_TALK', label: '钉钉机器人（预留）', disabled: true },
  { key: 'PUSH_PLUS', label: '微信推送（预留）', disabled: true }
]

/* ============================================================
   通知权限
   ============================================================ */
const notifyPermission = ref(typeof Notification !== 'undefined' ? Notification.permission : 'unsupported')

const permClass = computed(() => {
  if (notifyPermission.value === 'granted') return 'perm-granted'
  if (notifyPermission.value === 'denied') return 'perm-denied'
  return 'perm-default'
})
const permTitle = computed(() => {
  if (notifyPermission.value === 'granted') return '通知已授权'
  if (notifyPermission.value === 'denied') return '通知权限被拒绝'
  if (notifyPermission.value === 'unsupported') return '浏览器不支持通知'
  return '尚未授权通知'
})
const permSub = computed(() => {
  if (notifyPermission.value === 'granted') return '提醒将通过系统通知推送'
  if (notifyPermission.value === 'denied') return '将使用页面内弹窗作为备用提示'
  if (notifyPermission.value === 'unsupported') return '将使用页面内弹窗提示'
  return '点击授权以接收桌面通知'
})

async function requestPermission() {
  if (typeof Notification === 'undefined') return
  const result = await Notification.requestPermission()
  notifyPermission.value = result
}

/* ============================================================
   Computed
   ============================================================ */
function getCategory(key) {
  return categories.find(c => c.key === key) || categories[categories.length - 1]
}

const filteredReminders = computed(() => {
  let list = reminders.value
  if (activeCategory.value !== 'all') list = list.filter(r => r.category === activeCategory.value)
  if (activeStatus.value === 'enabled') list = list.filter(r => r.enabled)
  if (activeStatus.value === 'disabled') list = list.filter(r => !r.enabled)
  return list
})

function countByCategory(key) {
  if (key === 'all') return reminders.value.length
  return reminders.value.filter(r => r.category === key).length
}

function countByStatus(key) {
  if (key === 'all') return reminders.value.length
  if (key === 'enabled') return reminders.value.filter(r => r.enabled).length
  if (key === 'disabled') return reminders.value.filter(r => !r.enabled).length
  return 0
}

const canSave = computed(() => {
  if (!form.value.title.trim()) return false
  if (form.value.repeatType === 'once') return !!form.value.remindAt
  if (form.value.repeatType === 'daily') return !!form.value.triggerTime
  if (form.value.repeatType === 'weekly') return !!form.value.triggerTime && form.value.weekdays.length > 0
  return false
})

/* ============================================================
   数据加载
   ============================================================ */
async function loadReminders() {
  loading.value = true
  try {
    const res = await reminderService.list()
    reminders.value = res.data?.data ?? res.data ?? []
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

/* ============================================================
   下次触发时间（后端已计算 nextFireAt，直接展示倒计时）
   ============================================================ */
function getCountdownMs(r) {
  if (!r.nextFireAt) return Infinity
  return new Date(r.nextFireAt).getTime() - Date.now()
}

function formatCountdown(r) {
  const ms = getCountdownMs(r)
  if (ms === Infinity || ms < 0) return '已过期'
  const totalMin = Math.floor(ms / 60000)
  const days = Math.floor(totalMin / 1440)
  const hours = Math.floor((totalMin % 1440) / 60)
  const mins = totalMin % 60
  if (days > 0) return `${days}天后`
  if (hours > 0) return `${hours}小时${mins}分后`
  return `${mins}分钟后`
}

function formatDateTime(dt) {
  if (!dt) return ''
  const d = new Date(dt)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')} ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}

function formatWeekdays(days) {
  if (!days || days.length === 0) return ''
  if (days.length === 7) return '每天'
  if (days.length === 5 && [1, 2, 3, 4, 5].every(d => days.includes(d))) return '工作日'
  if (days.length === 2 && [0, 6].every(d => days.includes(d))) return '周末'
  return [...days].sort().map(d => weekdayNames[d].replace('周', '')).join('、')
}

/* ============================================================
   触发通知（由 SSE 消息触发）
   ============================================================ */
function fireReminder(payload) {
  const title = payload.title
  const body = payload.description || `${getCategory(payload.category).label} 提醒`

  if (notifyPermission.value === 'granted') {
    try {
      new Notification(title, {
        body,
        icon: '/favicon.ico',
        tag: payload.id
      })
    } catch {
      showToast(title, body)
    }
  } else {
    showToast(title, body)
  }
}

function showToast(title, body) {
  toastMsg.value = { title, body }
  setTimeout(() => {
    toastMsg.value = null
  }, 5000)
}

/* ============================================================
   SSE 实时推送
   ============================================================ */
let eventSource = null

function connectSse() {
  const token = browser.accessToken
  if (!token || eventSource) return

  eventSource = new EventSource(`/api/v1/reminder/stream?token=${encodeURIComponent(token)}`)

  eventSource.addEventListener('reminder', (e) => {
    try {
      const payload = JSON.parse(e.data)
      fireReminder(payload)
      // 提醒触发后刷新列表（状态可能已变化，如一次性提醒停用）
      loadReminders()
    } catch (err) {
      console.error('parse reminder event failed', err)
    }
  })

  eventSource.onerror = () => {
    // 连接中断，稍后自动重连（EventSource 自带重连，这里不主动关闭）
  }
}

function disconnectSse() {
  if (eventSource) {
    eventSource.close()
    eventSource = null
  }
}

/* ============================================================
   操作
   ============================================================ */
async function toggleEnabled(r) {
  try {
    const res = await reminderService.toggle(r.id)
    const updated = res.data?.data ?? res.data
    const idx = reminders.value.findIndex(x => x.id === r.id)
    if (idx >= 0) reminders.value[idx] = updated
  } catch (e) {
    console.error(e)
  }
}

async function removeReminder(id) {
  try {
    await reminderService.remove(id)
    reminders.value = reminders.value.filter(r => r.id !== id)
  } catch (e) {
    console.error(e)
  }
}

async function testNotify(r) {
  try {
    const res = await reminderService.test(r.id)
    // 后端直接返回 { success: true }，推送已由 SSE 链路完成，前端不再重复弹窗
    if (res.data?.success === true) {
      // 已由 SSE 链路推送，等待 EventSource 收到即可
    }
  } catch (e) {
    console.error(e)
    // 推送接口异常时，前端兜底本地弹窗
    fireReminder(r)
  }
}

/* ── 表单 ── */
function openAdd() {
  editingId.value = null
  const now = new Date()
  now.setMinutes(now.getMinutes() + 5)
  const pad = n => String(n).padStart(2, '0')
  form.value = {
    title: '', category: 'work', repeatType: 'once',
    remindAt: `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}T${pad(now.getHours())}:${pad(now.getMinutes())}:00`,
    triggerTime: '09:00', weekdays: [], desc: '',
    notifyChannel: 'WEB'
  }
  showForm.value = true
  nextTick(() => titleInputRef.value?.focus())
}

function openEdit(r) {
  editingId.value = r.id
  form.value = {
    title: r.title, category: r.category, repeatType: r.repeatType,
    remindAt: r.nextFireAt || '', triggerTime: r.triggerTime || '09:00',
    weekdays: [...(r.weekdays || [])], desc: r.description || '',
    notifyChannel: r.notifyChannel || 'WEB'
  }
  showForm.value = true
  nextTick(() => titleInputRef.value?.focus())
}

function closeForm() {
  showForm.value = false
  editingId.value = null
}

function onDialogClosed() {
  editingId.value = null
}

function toggleWeekday(day) {
  const idx = form.value.weekdays.indexOf(day)
  if (idx >= 0) form.value.weekdays.splice(idx, 1)
  else form.value.weekdays.push(day)
}

async function saveForm() {
  if (!canSave.value) return

  const payload = {
    id: editingId.value || null,
    title: form.value.title,
    description: form.value.desc,
    category: form.value.category,
    repeatType: form.value.repeatType,
    weekdays: form.value.weekdays,
    triggerTime: form.value.triggerTime,
    remindAt: form.value.remindAt,
    notifyChannel: form.value.notifyChannel
  }

  try {
    await reminderService.save(payload)
    closeForm()
    await loadReminders()
  } catch (e) {
    console.error(e)
  }
}

/* ============================================================
   生命周期
   ============================================================ */
onMounted(() => {
  loadReminders()
  connectSse()
})

onBeforeUnmount(() => {
  disconnectSse()
})
</script>

<style lang="scss" scoped>
/* ══ 整体布局 ══ */
.reminder-layout {
  display: flex;
  height: 100%;
  background: var(--color-bg-page);
  overflow: hidden;
  position: relative;
}

/* ══ 左侧侧边栏 ══ */
.reminder-sidebar {
  width: 220px;
  flex-shrink: 0;
  background: var(--color-bg-card);
  border-right: 1px solid var(--color-border-light);
  display: flex;
  flex-direction: column;
  overflow-y: auto;

  &::-webkit-scrollbar {
    width: 4px;
  }

  &::-webkit-scrollbar-thumb {
    background: rgba(0, 0, 0, .08);
    border-radius: 2px;
  }
}

.sb-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 14px 10px;
  flex-shrink: 0;
}

.sb-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 700;
  color: var(--color-text-primary);
}

.icon-btn-sm {
  width: 26px;
  height: 26px;
  border-radius: 6px;
  border: none;
  background: transparent;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-text-secondary);
  transition: all .15s;

  &:hover {
    background: var(--brand-primary-fade);
    color: var(--brand-primary);
  }
}

/* 权限卡片 */
.perm-card {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0 10px 10px;
  padding: 10px;
  border-radius: 9px;
  border: 1.5px solid;

  &.perm-granted {
    background: var(--color-success-soft);
    border-color: rgba(22, 163, 74, .3);
    color: var(--color-success);
  }

  &.perm-denied {
    background: var(--color-danger-soft);
    border-color: rgba(220, 38, 38, .3);
    color: var(--color-danger);
  }

  &.perm-default {
    background: var(--color-warning-soft);
    border-color: rgba(217, 119, 6, .3);
    color: var(--color-warning);
  }
}

.perm-text {
  display: flex;
  flex-direction: column;
  gap: 1px;
  flex: 1;
  min-width: 0;
}

.perm-title {
  font-size: 11px;
  font-weight: 700;
}

.perm-sub {
  font-size: 10px;
  opacity: .8;
  line-height: 1.4;
}

.perm-btn {
  flex-shrink: 0;
  padding: 4px 10px;
  border-radius: 6px;
  border: none;
  background: var(--color-warning);
  color: #fff;
  font-size: 11px;
  font-weight: 600;
  cursor: pointer;

  &:hover {
    background: var(--color-warning);
    filter: brightness(0.92);
  }
}

/* 筛选 */
.filter-section {
  padding: 8px 10px;
  border-bottom: 1px solid var(--color-border-light);
}

.filter-label {
  font-size: 10px;
  font-weight: 700;
  letter-spacing: .08em;
  text-transform: uppercase;
  color: var(--color-text-placeholder);
  margin-bottom: 4px;
  padding-left: 4px;
}

.filter-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 8px;
  border-radius: 7px;
  cursor: pointer;
  transition: background .12s;
  font-size: 12px;
  color: var(--color-text-regular);

  &:hover {
    background: var(--color-bg-hover);
  }

  &.active {
    background: var(--brand-primary-fade);
    color: var(--brand-primary);
    font-weight: 600;
  }
}

.filter-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  flex-shrink: 0;
}

.filter-icon {
  display: flex;
  align-items: center;
  flex-shrink: 0;
}

.filter-name {
  flex: 1;
}

.filter-count {
  font-size: 10px;
  font-family: monospace;
  font-weight: 700;
  padding: 1px 5px;
  border-radius: 8px;
  background: var(--color-bg-hover);
  color: var(--color-text-secondary);

  .active & {
    background: var(--brand-primary);
    color: #fff;
  }
}

/* 统计 */
.sb-stats {
  display: flex;
  align-items: center;
  justify-content: space-around;
  padding: 14px 10px;
  margin-top: auto;
  border-top: 1px solid var(--color-border-light);
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
}

.stat-num {
  font-size: 20px;
  font-weight: 700;
  font-family: monospace;
  color: var(--color-text-primary);

  &.enabled {
    color: var(--color-success);
  }
}

.stat-lbl {
  font-size: 10px;
  color: var(--color-text-placeholder);
}

.stat-divider {
  width: 1px;
  height: 28px;
  background: var(--color-border-light);
}

/* ══ 右侧主区域 ══ */
.reminder-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.main-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 20px;
  border-bottom: 1px solid var(--color-border-light);
  background: var(--color-bg-card);
  flex-shrink: 0;
}

.result-count {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.toolbar-btn {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 6px 14px;
  border-radius: 6px;
  border: 1px solid var(--color-border);
  background: transparent;
  font-size: 12px;
  color: var(--color-text-regular);
  cursor: pointer;

  &.primary {
    background: var(--brand-primary);
    border-color: var(--brand-primary);
    color: #fff;

    &:hover {
      background: var(--brand-primary-hover);
    }
  }
}

/* 列表 */
.reminder-list {
  flex: 1;
  overflow-y: auto;
  padding: 12px 16px;
  display: flex;
  flex-direction: column;
  gap: 8px;

  &::-webkit-scrollbar {
    width: 5px;
  }

  &::-webkit-scrollbar-thumb {
    background: rgba(0, 0, 0, .08);
    border-radius: 3px;
  }
}

/* 提醒卡片 */
.reminder-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  background: var(--color-bg-card);
  border-radius: 10px;
  border: 1.5px solid var(--color-border-light);
  transition: all .15s;
  flex-shrink: 0;

  &:hover {
    border-color: var(--brand-primary-soft);
    box-shadow: var(--shadow-sm);
  }

  &.disabled {
    opacity: .55;
  }
}

/* 开关 */
.r-switch {
  width: 36px;
  height: 20px;
  border-radius: 10px;
  background: var(--color-border);
  position: relative;
  cursor: pointer;
  transition: background .2s;
  flex-shrink: 0;

  &.on {
    background: var(--color-success);
  }
}

.r-switch-dot {
  position: absolute;
  top: 2px;
  left: 2px;
  width: 16px;
  height: 16px;
  border-radius: 50%;
  background: #fff;
  box-shadow: 0 1px 3px rgba(0, 0, 0, .2);
  transition: transform .2s;

  .r-switch.on & {
    transform: translateX(16px);
  }
}

/* 图标 */
.r-icon {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

/* 主体 */
.r-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.r-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.r-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-primary);

  &.disabled {
    color: var(--color-text-placeholder);
  }
}

.r-category-badge {
  font-size: 10px;
  font-weight: 600;
  padding: 1px 7px;
  border-radius: 6px;
}

.r-time-row {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--color-text-secondary);

  svg {
    flex-shrink: 0;
  }
}

.countdown {
  font-size: 10px;
  font-weight: 700;
  padding: 1px 7px;
  border-radius: 8px;
  background: var(--brand-primary-fade);
  color: var(--brand-primary);

  &.soon {
    background: var(--color-warning-soft);
    color: var(--color-warning);
  }
}

.r-desc {
  font-size: 11px;
  color: var(--color-text-placeholder);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 操作 */
.r-actions {
  display: flex;
  gap: 4px;
  flex-shrink: 0;
  opacity: 0;
  transition: opacity .15s;

  .reminder-card:hover & {
    opacity: 1;
  }
}

.action-icon-btn {
  width: 26px;
  height: 26px;
  border-radius: 6px;
  border: none;
  background: transparent;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-text-secondary);
  transition: all .15s;

  &:hover {
    background: var(--color-bg-hover);
    color: var(--color-text-primary);
  }

  &.danger:hover {
    background: var(--color-danger-soft);
    color: var(--color-danger);
  }
}

/* 空状态 */
.reminder-empty {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
}

.empty-svg {
  color: var(--color-border);
  opacity: .5;
}

.empty-title {
  margin: 0;
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-secondary);
}

.empty-sub {
  margin: 0;
  font-size: 12px;
  color: var(--color-text-placeholder);
}

/* ══ 弹窗表单 ══ */
.category-picker {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
}

.category-btn {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 6px 12px;
  border-radius: 7px;
  border: 1.5px solid var(--color-border);
  background: transparent;
  font-size: 12px;
  font-weight: 500;
  color: var(--color-text-regular);
  cursor: pointer;
  transition: all .15s;

  &:hover {
    border-color: var(--color-text-secondary);
  }

  &.active {
    font-weight: 700;
  }
}

/* 重复方式 */
.seg-ctrl {
  display: flex;
  border: 1.5px solid var(--color-border);
  border-radius: 7px;
  overflow: hidden;
  align-self: flex-start;

  button {
    padding: 6px 16px;
    border: none;
    background: transparent;
    font-size: 12px;
    font-weight: 500;
    color: var(--color-text-regular);
    cursor: pointer;
    transition: all .15s;
    border-right: 1px solid var(--color-border);

    &:last-child {
      border-right: none;
    }

    &:hover {
      background: var(--color-bg-hover);
    }

    &.active {
      background: var(--brand-primary);
      color: #fff;
    }
  }
}

/* 星期选择 */
.weekday-picker {
  display: flex;
  gap: 6px;
}
.weekday-btn {
  width: 42px;
  height: 36px;
  border-radius: 8px;
  border: 1.5px solid var(--color-border);
  background: transparent;
  font-size: 12px;
  font-weight: 600;
  color: var(--color-text-regular);
  cursor: pointer;
  transition: all .15s;

  &:hover {
    border-color: var(--brand-primary-soft);
  }

  &.active {
    background: var(--brand-primary);
    border-color: var(--brand-primary);
    color: #fff;
  }
}

/* 通知渠道选择 */
.channel-picker {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.channel-btn {
  padding: 6px 14px;
  border-radius: 8px;
  border: 1.5px solid var(--color-border);
  background: transparent;
  font-size: 12px;
  font-weight: 600;
  color: var(--color-text-regular);
  cursor: pointer;
  transition: all .15s;

  &:hover:not(:disabled) {
    border-color: var(--brand-primary-soft);
  }

  &:disabled {
    opacity: .45;
    cursor: not-allowed;
  }

  &.active {
    background: var(--brand-primary);
    border-color: var(--brand-primary);
    color: #fff;
  }
}

/* ══ Toast 通知 ══ */
.toast-notify {
  position: fixed;
  top: 20px;
  right: 20px;
  z-index: 10000;
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 14px 16px;
  max-width: 320px;
  background: var(--color-bg-card);
  border-radius: 10px;
  border: 1px solid var(--color-border-light);
  box-shadow: var(--shadow-lg);
  color: var(--brand-primary);
}

.toast-text {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.toast-text strong {
  font-size: 13px;
  color: var(--color-text-primary);
}

.toast-text span {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.toast-enter-active, .toast-leave-active {
  transition: all .25s ease;
}

.toast-enter-from, .toast-leave-to {
  opacity: 0;
  transform: translateX(20px);
}

/* ══ 移动端适配 ══ */
@media screen and (max-width: 768px) {
  .reminder-layout {
    flex-direction: column;
  }

  .reminder-sidebar {
    width: 100%;
    flex-shrink: 0;
    max-height: 200px;
    border-right: none;
    border-bottom: 1px solid var(--color-border-light);
    overflow-x: auto;
    overflow-y: hidden;
  }

  .reminder-main {
    flex: 1;
    min-height: 0;
  }

  .main-toolbar {
    padding: 10px 12px;
    flex-wrap: wrap;
    gap: 8px;
  }

  .reminder-list {
    padding: 10px;
  }

  .reminder-card {
    padding: 10px 12px;
  }
}
</style>