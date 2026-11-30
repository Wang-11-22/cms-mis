<template>
  <el-card shadow="never" class="page-card">
    <template #header>
      <div class="card-header">
        <span class="title">文章列表</span>
        <el-button type="primary" :icon="Plus" @click="onCreate">新建文章</el-button>
      </div>
    </template>

    <!-- 筛选栏：状态 / 分类 / 关键词，回车即查 -->
    <el-form :inline="true" class="filter-bar" @submit.prevent>
      <el-form-item label="状态">
        <el-select v-model="query.status" placeholder="全部" clearable style="width: 130px">
          <el-option v-for="(item, key) in STATUS_MAP" :key="key" :label="item.text" :value="Number(key)" />
        </el-select>
      </el-form-item>

      <el-form-item label="分类">
        <el-select v-model="query.categoryId" placeholder="全部" clearable style="width: 170px">
          <el-option
            v-for="c in categoryOptions"
            :key="c.id"
            :label="c.label"
            :value="c.id"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="关键词">
        <el-input
          v-model="query.keyword"
          placeholder="标题或摘要"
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

    <div class="pager">
      <el-pagination
        v-model:current-page="query.pageNo"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @current-change="loadArticles"
        @size-change="onSizeChange"
      />
    </div>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { deleteArticle, pageArticles } from '@/api/article'
import { getCategoryTree } from '@/api/category'

const router = useRouter()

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
const categoryOptions = ref([])

/** 查询条件。后端分页参数名是 pageNo / pageSize，必须与 ArticleController 对齐 */
const query = reactive({
  pageNo: 1,
  pageSize: 10,
  status: null,
  categoryId: null,
  keyword: ''
})

function statusText(status) {
  return STATUS_MAP[status]?.text || '未知'
}

function statusTagType(status) {
  return STATUS_MAP[status]?.type || 'info'
}

/** 请求参数：把空值剔掉，避免后端收到 status='' 这类非法值 */
function buildParams() {
  const params = { pageNo: query.pageNo, pageSize: query.pageSize }
  if (query.status !== null && query.status !== '') params.status = query.status
  if (query.categoryId !== null && query.categoryId !== '') params.categoryId = query.categoryId
  const kw = (query.keyword || '').trim()
  if (kw) params.keyword = kw
  return params
}

async function loadArticles() {
  loading.value = true
  try {
    const data = await pageArticles(buildParams())
    rows.value = data?.records || []
    total.value = data?.total || 0
  } catch {
    // 拦截器已弹错误提示，这里只保证表格回到空态
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

/** 分类树拍平成下拉选项，子分类前缀缩进体现层级 */
async function loadCategories() {
  try {
    const tree = await getCategoryTree()
    const flat = []
    const walk = (nodes, depth) => {
      ;(nodes || []).forEach((n) => {
        flat.push({ id: n.id, label: `${'　'.repeat(depth)}${n.name}` })
        if (n.children?.length) walk(n.children, depth + 1)
      })
    }
    walk(tree, 0)
    categoryOptions.value = flat
  } catch {
    categoryOptions.value = []
  }
}

function onSearch() {
  query.pageNo = 1
  loadArticles()
}

function onReset() {
  query.pageNo = 1
  query.status = null
  query.categoryId = null
  query.keyword = ''
  loadArticles()
}

function onSizeChange() {
  query.pageNo = 1
  loadArticles()
}

function onCreate() {
  router.push('/articles/new')
}

function onEdit(row) {
  router.push(`/articles/${row.id}/edit`)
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

onMounted(() => {
  loadCategories()
  loadArticles()
})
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
.filter-bar {
  margin-bottom: 4px;
}
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
