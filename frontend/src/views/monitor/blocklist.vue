<template>
  <div class="monitor-page">
    <!-- ===== 顶部标题栏 ===== -->
    <div class="page-header">
      <div class="header-left">
        <div class="header-icon">
          <el-icon :size="20"><CircleCloseFilled /></el-icon>
        </div>
        <div>
          <h2 class="header-title">异常账户 / IP</h2>
          <p class="header-sub">自动检测频繁触发限流的异常目标，或手动拉黑/解除账户与 IP</p>
        </div>
      </div>
      <div class="header-right">
        <el-button type="primary" :icon="Plus" @click="openAdd">新增拉黑</el-button>
        <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
      </div>
    </div>

    <!-- ===== 异常检测（自动检测频繁触发限流的账户/IP） ===== -->
    <div class="panel">
      <div class="panel-head">
        <div class="panel-head-left">
          <span class="panel-title">异常检测（{{ abnormal.length }}）</span>
          <span class="panel-tip">基于限流计数器自动识别频繁触发限流的账户 / IP</span>
        </div>
        <div class="panel-head-right">
          <el-button link type="primary" :icon="Refresh" :loading="abnormalLoading" @click="loadAbnormal">
            刷新检测
          </el-button>
          <el-button
            v-if="abnormal.length"
            link
            type="warning"
            :icon="Delete"
            @click="clearAbnormal"
          >
            清除统计
          </el-button>
        </div>
      </div>

      <el-table :data="abnormal" size="small" border v-loading="abnormalLoading" max-height="360">
        <el-table-column label="类型" min-width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.targetType === 'USER' ? 'warning' : 'danger'" size="small" effect="plain">
              {{ row.targetType === 'USER' ? '账户' : 'IP' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="targetValue" label="目标值" min-width="180" show-overflow-tooltip />
        <el-table-column label="触发限流次数" min-width="130" align="center">
          <template #default="{ row }">
            <span class="violation-count">{{ row.violationCount }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="lastPath" label="最后触发接口" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">{{ row.lastPath || '—' }}</template>
        </el-table-column>
        <el-table-column label="最后触发时间" min-width="165">
          <template #default="{ row }">{{ formatEpoch(row.lastViolationTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" min-width="130" align="center" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="!row.blocked"
              link
              type="danger"
              size="small"
              @click="quickBlock(row)"
            >
              一键拉黑
            </el-button>
            <el-tag v-else type="info" size="small">已拉黑</el-tag>
          </template>
        </el-table-column>
      </el-table>
      <el-empty
        v-if="!abnormalLoading && !abnormal.length"
        description="暂无异常目标，限流未触发或尚未积累"
        :image-size="80"
      />
    </div>

    <!-- ===== 黑名单列表 ===== -->
    <div class="panel">
      <div class="panel-head">
        <span class="panel-title">黑名单列表（{{ list.length }}）</span>
      </div>
      <el-table :data="list" size="small" border v-loading="loading" max-height="560">
        <el-table-column label="类型" min-width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.targetType === 'USER' ? 'warning' : 'danger'" size="small" effect="plain">
              {{ row.targetType === 'USER' ? '账户' : 'IP' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="targetValue" label="目标值" min-width="180" show-overflow-tooltip />
        <el-table-column prop="reason" label="拉黑原因" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">{{ row.reason || '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" min-width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.enabled ? 'danger' : 'info'" size="small">
              {{ row.enabled ? '已拉黑' : '已解除' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="operator" label="操作人" min-width="110" show-overflow-tooltip>
          <template #default="{ row }">{{ row.operator || '—' }}</template>
        </el-table-column>
        <el-table-column label="创建时间" min-width="165">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" min-width="160" align="center" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.enabled" link type="success" size="small" @click="unblock(row)">
              解除拉黑
            </el-button>
            <el-button v-else link type="danger" size="small" @click="reblock(row)">
              重新拉黑
            </el-button>
            <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && !list.length" description="暂无黑名单" :image-size="80" />
    </div>

    <!-- ===== 新增/编辑弹窗 ===== -->
    <el-dialog v-model="dialogVisible" :title="dialogMode === 'add' ? '新增拉黑' : '编辑拉黑'" width="460px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="类型" required>
          <el-radio-group v-model="form.targetType" :disabled="dialogMode === 'edit'">
            <el-radio value="USER">账户</el-radio>
            <el-radio value="IP">IP 地址</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="form.targetType === 'USER' ? '账户名' : 'IP 地址'" required>
          <el-input
            v-model="form.targetValue"
            :disabled="dialogMode === 'edit'"
            :placeholder="form.targetType === 'USER' ? '输入要拉黑的账户名' : '输入要拉黑的 IP 地址'"
            clearable
          />
        </el-form-item>
        <el-form-item label="拉黑原因">
          <el-input v-model="form.reason" type="textarea" :rows="2" placeholder="可选，说明拉黑原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { CircleCloseFilled, Plus, Refresh, Delete } from '@element-plus/icons-vue'
import monitorService from '@/services/monitor/monitor.service'
import { formatTime } from './common'

/* ---- 状态 ---- */
const loading = ref(false)
const saving = ref(false)
const list = ref([])
const abnormal = ref([])
const abnormalLoading = ref(false)
const dialogVisible = ref(false)
const dialogMode = ref('add')
const form = reactive({
  id: null,
  targetType: 'USER',
  targetValue: '',
  reason: ''
})

/* ---- 数据加载 ---- */
async function load() {
  loading.value = true
  try {
    const res = await monitorService.blockList()
    if (res.code === 200) {
      list.value = res.data?.data ?? res.data ?? []
    }
  } finally {
    loading.value = false
  }
}

/* ---- 异常检测加载 ---- */
async function loadAbnormal() {
  abnormalLoading.value = true
  try {
    const res = await monitorService.abnormalList()
    if (res.code === 200) {
      abnormal.value = res.data?.data ?? res.data ?? []
    }
  } catch (e) {
    ElMessage.error(e?.error || '加载异常检测失败')
  } finally {
    abnormalLoading.value = false
  }
}

/* ---- 一键拉黑异常目标 ---- */
async function quickBlock(row) {
  try {
    const res = await monitorService.blockSave({
      targetType: row.targetType,
      targetValue: row.targetValue,
      reason: `自动检测：触发限流 ${row.violationCount} 次`,
      enabled: true
    })
    if (res.code === 200) {
      ElMessage.success(`已拉黑「${row.targetValue}」`)
      load()
      loadAbnormal()
    } else {
      ElMessage.error(res.error || '拉黑失败')
    }
  } catch (e) {
    ElMessage.error(e?.error || '拉黑失败')
  }
}

/* ---- 清除异常统计 ---- */
function clearAbnormal() {
  ElMessageBox.confirm('确定清除全部异常检测统计？清除后违规计数将归零。', '提示', { type: 'warning' })
    .then(async () => {
      try {
        const res = await monitorService.abnormalClear()
        if (res.code === 200) {
          ElMessage.success('已清除统计')
          loadAbnormal()
        } else {
          ElMessage.error(res.error || '清除失败')
        }
      } catch (e) {
        ElMessage.error(e?.error || '清除失败')
      }
    })
    .catch(() => {})
}

/* ---- 时间戳格式化（epoch 毫秒） ---- */
function formatEpoch(ts) {
  if (!ts) return '—'
  const d = new Date(ts)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

/* ---- 新增/编辑 ---- */
function openAdd() {
  dialogMode.value = 'add'
  form.id = null
  form.targetType = 'USER'
  form.targetValue = ''
  form.reason = ''
  dialogVisible.value = true
}

async function submit() {
  if (!form.targetValue.trim()) {
    ElMessage.warning(form.targetType === 'USER' ? '请输入账户名' : '请输入 IP 地址')
    return
  }
  saving.value = true
  try {
    const res = await monitorService.blockSave({
      id: form.id,
      targetType: form.targetType,
      targetValue: form.targetValue.trim(),
      reason: form.reason,
      enabled: true
    })
    if (res.code === 200) {
      ElMessage.success('操作成功')
      dialogVisible.value = false
      load()
    } else {
      ElMessage.error(res.error || '操作失败')
    }
  } catch (e) {
    ElMessage.error(e?.error || '操作失败')
  } finally {
    saving.value = false
  }
}

/* ---- 解除 / 重新拉黑 / 删除 ---- */
async function toggleBlock(row, enabled) {
  try {
    const res = await monitorService.blockSave({
      id: row.id,
      targetType: row.targetType,
      targetValue: row.targetValue,
      reason: row.reason,
      enabled
    })
    if (res.code === 200) {
      ElMessage.success(enabled ? '已重新拉黑' : '已解除拉黑')
      load()
    } else {
      ElMessage.error(res.error || '操作失败')
    }
  } catch (e) {
    ElMessage.error(e?.error || '操作失败')
  }
}

function unblock(row) {
  ElMessageBox.confirm(`确定解除对「${row.targetValue}」的拉黑？`, '提示', { type: 'warning' })
    .then(() => toggleBlock(row, false))
    .catch(() => {})
}

function reblock(row) {
  toggleBlock(row, true)
}

function remove(row) {
  ElMessageBox.confirm(`确定删除「${row.targetValue}」的黑名单记录？`, '提示', { type: 'warning' })
    .then(async () => {
      try {
        const res = await monitorService.blockDelete(row.id)
        if (res.code === 200) {
          ElMessage.success('已删除')
          load()
        } else {
          ElMessage.error(res.error || '删除失败')
        }
      } catch (e) {
        ElMessage.error(e?.error || '删除失败')
      }
    })
    .catch(() => {})
}

onMounted(() => {
  load()
  loadAbnormal()
})
</script>

<style lang="scss" scoped>
.monitor-page {
  padding: 20px 24px 32px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;

  .header-left {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .header-icon {
    width: 42px;
    height: 42px;
    border-radius: 10px;
    background: var(--brand-primary-soft);
    color: var(--brand-primary);
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
  }

  .header-title {
    font-size: 18px;
    font-weight: 600;
    color: var(--color-text-primary);
    margin: 0;
  }

  .header-sub {
    font-size: 13px;
    color: var(--color-text-secondary);
    margin: 2px 0 0;
  }

  .header-right {
    display: flex;
    align-items: center;
    gap: 10px;
  }
}

.panel {
  background: var(--color-bg-card);
  border-radius: var(--radius-lg);
  padding: 16px 18px;

  .panel-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 12px;

    .panel-head-left {
      display: flex;
      align-items: baseline;
      gap: 10px;
    }

    .panel-head-right {
      display: flex;
      align-items: center;
      gap: 4px;
    }

    .panel-title {
      font-size: 14px;
      font-weight: 600;
      color: var(--color-text-primary);
    }

    .panel-tip {
      font-size: 12px;
      color: var(--color-text-secondary);
    }
  }

  .violation-count {
    font-weight: 600;
    color: var(--el-color-danger);
  }
}

@media screen and (max-width: 768px) {
  .monitor-page {
    padding: 12px 12px 24px;
    gap: 12px;
  }

  .page-header {
    flex-wrap: wrap;

    .header-sub { display: none; }
    .header-title { font-size: 15px; }
  }
}
</style>
