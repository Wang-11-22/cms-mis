<template>
  <el-card shadow="never" class="page-card">
    <template #header>
      <div class="card-header">
        <span class="title">文章列表</span>
        <el-button type="primary" :icon="Plus" @click="onCreate">新建文章</el-button>
      </div>
    </template>

    <el-table v-loading="loading" :data="rows" border stripe style="width: 100%">
      <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
      <el-table-column prop="summary" label="摘要" min-width="240" show-overflow-tooltip />
      <el-table-column prop="categoryName" label="分类" width="130" align="center" />
      <el-table-column prop="authorName" label="作者" width="110" align="center" />
      <el-table-column label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)" size="small">
            {{ statusText(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="viewCount" label="浏览量" width="90" align="center" />
      <el-table-column label="发布时间" width="165" align="center">
        <template #default="{ row }">{{ row.publishTime || '—' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="150" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="onEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="onDelete(row)">删除</el-button>
        </template>
      </el-table-column>

      <template #empty>
        <el-empty description="暂无文章数据" />
      </template>
    </el-table>
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { deleteArticle, pageArticles } from '@/api/article'

/** 状态字典与后端 CmsArticle 保持一致：0 草稿 / 1 待审 / 2 已发布 / 3 已下架 */
const STATUS_MAP = {
  0: { text: '草稿', type: 'info' },
  1: { text: '待审', type: 'warning' },
  2: { text: '已发布', type: 'success' },
  3: { text: '已下架', type: 'danger' }
}

const loading = ref(false)
const rows = ref([])

function statusText(status) {
  return STATUS_MAP[status]?.text || '未知'
}

function statusTagType(status) {
  return STATUS_MAP[status]?.type || 'info'
}

/** 拉列表：当前只取第一页，筛选与分页在后续提交里接上 */
async function loadArticles() {
  loading.value = true
  try {
    const data = await pageArticles({ pageNo: 1, pageSize: 10 })
    rows.value = data?.records || []
  } catch (e) {
    // 拦截器已弹过错误提示，这里只保证表格回到空态
    rows.value = []
  } finally {
    loading.value = false
  }
}

function onCreate() {
  ElMessage.info('新建文章页尚未开发（ArticleEdit.vue 由组长/聂文韬负责）')
}

function onEdit(row) {
  ElMessage.info(`编辑文章 #${row.id} 的页面尚未开发`)
}

async function onDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除文章「${row.title}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteArticle(row.id)
    ElMessage.success('删除成功')
    await loadArticles()
  } catch {
    // 拦截器已提示
  }
}

onMounted(loadArticles)
</script>

<style scoped>
.page-card {
  border-radius: 8px;
}
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.card-header .title {
  font-size: 16px;
  font-weight: 600;
}
</style>
