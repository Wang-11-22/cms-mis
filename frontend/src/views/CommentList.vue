<template>
  <el-card shadow="never" class="page-card">
    <template #header>
      <div class="card-header">
        <span class="title">评论管理</span>
      </div>
    </template>

    <!-- 筛选：状态 / 文章 ID / 关键词 -->
    <el-form :inline="true" class="filter-bar" @submit.prevent>
      <el-form-item label="状态">
        <el-select v-model="query.status" placeholder="全部" clearable style="width: 130px">
          <el-option v-for="(item, key) in STATUS_MAP" :key="key" :label="item.text" :value="Number(key)" />
        </el-select>
      </el-form-item>

      <el-form-item label="文章 ID">
        <el-input v-model="query.articleId" placeholder="按文章筛选" clearable style="width: 130px" />
      </el-form-item>

      <el-form-item label="关键词">
        <el-input
          v-model="query.keyword"
          placeholder="评论内容"
          clearable
          style="width: 200px"
          @keyup.enter="onSearch"
        />
      </el-form-item>

      <el-form-item>
        <el-button type="primary" @click="onSearch">查询</el-button>
        <el-button @click="onReset">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="rows" border stripe style="width: 100%">
      <el-table-column prop="id" label="ID" width="70" align="center" />
      <el-table-column prop="content" label="评论内容" min-width="260" show-overflow-tooltip />
      <el-table-column prop="articleTitle" label="所属文章" min-width="200" show-overflow-tooltip />
      <el-table-column label="评论人" width="130" align="center">
        <template #default="{ row }">{{ row.realName || row.username || '—' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="likeCount" label="点赞" width="70" align="center" />
      <el-table-column prop="createTime" label="评论时间" width="165" align="center" />
      <el-table-column label="操作" width="200" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="success" :disabled="row.status !== 0" @click="onApprove(row)">通过</el-button>
          <el-button link type="danger" :disabled="row.status !== 0" @click="onReject(row)">拒绝</el-button>
          <el-button link type="primary" @click="onDelete(row)">删除</el-button>
        </template>
      </el-table-column>

      <template #empty>
        <el-empty description="暂无评论数据" />
      </template>
    </el-table>

    <div class="pager">
      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @current-change="loadComments"
        @size-change="onSizeChange"
      />
    </div>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { auditComment, deleteComment, pageComments } from '@/api/comment'

/** 评论状态：0 待审 / 1 通过 / 2 拒绝（与 cms_comment.status 一致） */
const STATUS_MAP = {
  0: { text: '待审', type: 'warning' },
  1: { text: '已通过', type: 'success' },
  2: { text: '已拒绝', type: 'danger' }
}

const loading = ref(false)
const rows = ref([])
const total = ref(0)

/** 评论分页参数是 page / size，与文章接口的 pageNo / pageSize 不同 */
const query = reactive({
  page: 1,
  size: 10,
  status: null,
  articleId: '',
  keyword: ''
})

function statusText(status) {
  return STATUS_MAP[status]?.text || '未知'
}

function statusTagType(status) {
  return STATUS_MAP[status]?.type || 'info'
}

/** 组装请求参数：空值不传，避免后端收到空字符串 */
function buildParams() {
  const params = { page: query.page, size: query.size }
  if (query.status !== null && query.status !== '') params.status = query.status
  const articleId = String(query.articleId || '').trim()
  if (articleId) params.articleId = articleId
  const kw = (query.keyword || '').trim()
  if (kw) params.keyword = kw
  return params
}

async function loadComments() {
  loading.value = true
  try {
    const data = await pageComments(buildParams())
    rows.value = data?.records || []
    total.value = data?.total || 0
  } catch {
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function onSearch() {
  query.page = 1
  loadComments()
}

function onReset() {
  query.page = 1
  query.status = null
  query.articleId = ''
  query.keyword = ''
  loadComments()
}

function onSizeChange() {
  query.page = 1
  loadComments()
}

/** 审核通过：待审 → 已通过 */
async function onApprove(row) {
  try {
    await ElMessageBox.confirm('确认通过这条评论？通过后前台立即可见。', '审核通过', { type: 'success' })
  } catch {
    return
  }
  try {
    await auditComment(row.id, 1)
    ElMessage.success('已通过')
    await loadComments()
  } catch {
    // 拦截器已提示（重复审核会返回 409）
  }
}

/** 审核拒绝：待审 → 已拒绝 */
async function onReject(row) {
  try {
    await ElMessageBox.confirm('确认拒绝这条评论？拒绝后前台不可见。', '审核拒绝', { type: 'warning' })
  } catch {
    return
  }
  try {
    await auditComment(row.id, 2)
    ElMessage.success('已拒绝')
    await loadComments()
  } catch {
    // 拦截器已提示
  }
}

/** 删除：会级联删除其子评论 */
async function onDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确认删除评论 #${row.id}？其下所有回复（子评论）会一并删除，且不可恢复。`,
      '删除确认',
      { type: 'error' }
    )
  } catch {
    return
  }
  try {
    await deleteComment(row.id)
    ElMessage.success('已删除')
    await loadComments()
  } catch {
    // 拦截器已提示
  }
}

onMounted(loadComments)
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
.filter-bar {
  margin-bottom: 4px;
}
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
