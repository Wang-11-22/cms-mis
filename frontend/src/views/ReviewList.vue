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
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { pagePendingArticles } from '@/api/review'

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
</style>
