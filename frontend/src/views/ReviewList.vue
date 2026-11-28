<template>
  <el-card shadow="never" class="page-card">
    <template #header>
      <div class="card-header">
        <span class="title">审核管理</span>
        <el-tag type="warning" effect="plain">仅显示待审文章</el-tag>
      </div>
    </template>

    <el-table v-loading="loading" :data="rows" border stripe style="width: 100%">
      <el-table-column prop="title" label="标题" min-width="240" show-overflow-tooltip />
      <el-table-column prop="summary" label="摘要" min-width="220" show-overflow-tooltip />
      <el-table-column prop="categoryName" label="分类" width="130" align="center" />
      <el-table-column prop="authorName" label="作者" width="110" align="center" />
      <el-table-column label="提交时间" width="165" align="center">
        <template #default="{ row }">{{ row.createTime || '—' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>

      <el-table-column label="操作" width="260" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="success" @click="onApprove(row)">通过</el-button>
          <el-button link type="danger" @click="onReject(row)">驳回</el-button>
          <el-button link type="warning" @click="onOffline(row)">下架</el-button>
          <el-button link type="primary" @click="onHistory(row)">历史</el-button>
        </template>
      </el-table-column>

      <template #empty>
        <el-empty description="暂无待审文章" />
      </template>
    </el-table>

    <div class="pager">
      <el-pagination
        v-model:current-page="pageNo"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        background
        @current-change="loadPending"
        @size-change="onSizeChange"
      />
    </div>
  </el-card>

  <el-drawer v-model="historyVisible" :title="historyTitle" size="520px">
    <div v-loading="historyLoading">
      <el-timeline v-if="historyRows.length">
        <el-timeline-item
          v-for="item in historyRows"
          :key="item.id"
          :timestamp="item.createTime"
          placement="top"
          :type="timelineType(item.action)"
        >
          <div class="history-head">
            <strong>{{ item.actionText }}</strong>
            <span class="flow">
              {{ item.fromStatusText }} <span class="arrow">→</span> {{ item.toStatusText }}
            </span>
          </div>
          <div class="history-meta">审核人：{{ item.auditorName || '—' }}</div>
          <div v-if="item.remark" class="history-remark">意见：{{ item.remark }}</div>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else description="暂无审核记录" />
    </div>
  </el-drawer>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { approveReview, getAuditTimeline, offlineReview, pagePendingArticles, rejectReview } from '@/api/review'

/** 状态字典与后端 CmsArticle 保持一致：0 草稿 / 1 待审 / 2 已发布 / 3 已下架 */
const STATUS_MAP = {
  0: { text: '草稿', type: 'info' },
  1: { text: '待审', type: 'warning' },
  2: { text: '已发布', type: 'success' },
  3: { text: '已下架', type: 'danger' }
}

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const pageNo = ref(1)
const pageSize = ref(10)

function statusText(status) {
  return STATUS_MAP[status]?.text || '未知'
}

function statusTagType(status) {
  return STATUS_MAP[status]?.type || 'info'
}

async function loadPending() {
  loading.value = true
  try {
    const data = await pagePendingArticles({ pageNo: pageNo.value, pageSize: pageSize.value })
    rows.value = data?.records || []
    total.value = data?.total || 0
  } catch {
    // 拦截器已弹提示，这里只保证表格回到空态
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function onSizeChange() {
  pageNo.value = 1
  loadPending()
}

/** 审核通过：待审 → 已发布 */
async function onApprove(row) {
  try {
    await ElMessageBox.confirm(`确认通过「${row.title}」？通过后立即发布。`, '审核通过', { type: 'success' })
  } catch {
    return
  }
  try {
    await approveReview(row.id)
    ElMessage.success('已通过并发布')
    await loadPending()
  } catch {
    // 拦截器已提示
  }
}

/** 驳回：需要填写意见。接口（POST /{id}/reject）尚未合入 main，这里会收到明确提示 */
async function onReject(row) {
  let remark
  try {
    const res = await ElMessageBox.prompt('请填写驳回意见（将记入审核历史）', `驳回「${row.title}」`, {
      inputType: 'textarea',
      inputValidator: (v) => (v && v.trim() ? true : '驳回意见不能为空')
    })
    remark = res.value
  } catch {
    return
  }
  try {
    await rejectReview(row.id, remark)
    ElMessage.success('已驳回')
    await loadPending()
  } catch (e) {
    ElMessage.warning(e.message)
  }
}

/** 下架：已发布 → 已下架 */
async function onOffline(row) {
  try {
    await ElMessageBox.confirm(`确认下架「${row.title}」？`, '下架确认', { type: 'warning' })
  } catch {
    return
  }
  try {
    await offlineReview(row.id)
    ElMessage.success('已下架')
    await loadPending()
  } catch {
    // 拦截器已提示
  }
}

/* ===== 审核历史抽屉 ===== */
const historyVisible = ref(false)
const historyLoading = ref(false)
const historyRows = ref([])
const historyTitle = ref('审核历史')

/** 时间线节点配色：1 提交/2 通过/3 驳回/4 下架（action 由后端 AuditActionMapping 定义） */
function timelineType(action) {
  if (action === 2) return 'success'
  if (action === 3) return 'danger'
  if (action === 4) return 'warning'
  return 'primary'
}

async function onHistory(row) {
  historyTitle.value = `审核历史 · ${row.title}`
  historyRows.value = []
  historyVisible.value = true
  historyLoading.value = true
  try {
    const list = await getAuditTimeline(row.id)
    historyRows.value = Array.isArray(list) ? list : []
  } catch {
    historyRows.value = []
  } finally {
    historyLoading.value = false
  }
}

onMounted(loadPending)
</script>

<style scoped>
.page-card {
  border-radius: 8px;
}
.card-header {
  display: flex;
  align-items: center;
  gap: 12px;
}
.card-header .title {
  font-size: 16px;
  font-weight: 600;
}
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
.history-head {
  display: flex;
  align-items: center;
  gap: 10px;
}
.history-head .flow {
  color: #909399;
  font-size: 13px;
}
.history-head .arrow {
  color: #409eff;
  margin: 0 2px;
}
.history-meta {
  color: #909399;
  font-size: 13px;
  margin-top: 4px;
}
.history-remark {
  margin-top: 6px;
  padding: 6px 10px;
  background: #f5f7fa;
  border-radius: 4px;
  font-size: 13px;
  color: #606266;
}
</style>
