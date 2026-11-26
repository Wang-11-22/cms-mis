<template>
  <el-card shadow="never" class="page-card">
    <template #header>
      <div class="card-header">
        <span class="title">分类与标签</span>
        <el-button :icon="Refresh" @click="onRefresh">刷新</el-button>
      </div>
    </template>

    <el-tabs v-model="activeTab">
      <!-- ================= 分类 ================= -->
      <el-tab-pane label="分类管理" name="category">
        <el-form :inline="true" class="filter-bar" @submit.prevent>
          <el-form-item label="关键词">
            <el-input
              v-model="categoryKeyword"
              placeholder="分类名称或编码"
              clearable
              style="width: 200px"
            />
          </el-form-item>
          <el-form-item>
            <el-checkbox v-model="onlyEnabled" @change="loadCategories">只看启用</el-checkbox>
          </el-form-item>
        </el-form>

        <el-table
          :key="categoryTableKey"
          v-loading="categoryLoading"
          :data="filteredCategories"
          row-key="id"
          :tree-props="{ children: 'children' }"
          default-expand-all
          border
          stripe
          style="width: 100%"
        >
          <el-table-column prop="name" label="分类名称" min-width="200" show-overflow-tooltip />
          <el-table-column prop="code" label="编码" min-width="150" show-overflow-tooltip />
          <el-table-column prop="sort" label="排序" width="80" align="center" />
          <el-table-column prop="articleCount" label="直属文章" width="100" align="center" />
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
                {{ row.status === 1 ? '启用' : '停用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="创建时间" width="170" align="center">
            <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
          </el-table-column>

          <template #empty>
            <el-empty description="暂无分类数据" />
          </template>
        </el-table>
      </el-tab-pane>

      <!-- ================= 标签 ================= -->
      <el-tab-pane label="标签管理" name="tag">
        <el-form :inline="true" class="filter-bar" @submit.prevent>
          <el-form-item>
            <span class="hint">标签按被引用次数降序排列；仍被文章引用的标签不能删除。</span>
          </el-form-item>
        </el-form>

        <el-table v-loading="tagLoading" :data="tagRows" border stripe style="width: 100%">
          <el-table-column label="标签名" min-width="200">
            <template #default="{ row }">
              <el-tag :color="row.color || undefined" :style="tagStyle(row.color)" effect="dark" size="small">
                {{ row.name }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="useCount" label="引用次数" width="110" align="center" />
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
                {{ row.status === 1 ? '启用' : '停用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="创建时间" width="170" align="center">
            <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
          </el-table-column>

          <template #empty>
            <el-empty description="暂无标签数据" />
          </template>
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </el-card>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import { getCategoryTree } from '@/api/category'
import { listTags } from '@/api/tag'

/**
 * 分类与标签管理页（第一步：只读展示）。
 * 分类用后端已组装好的树（CategoryTreeVO.children）直接渲染 el-table 树形行；
 * 标签是扁平列表，按 useCount 降序。
 */

const activeTab = ref('category')

// ---------------- 分类状态 ----------------
const categoryLoading = ref(false)
const categoryTree = ref([])
const categoryKeyword = ref('')
const onlyEnabled = ref(false)
/** 改变 key 强制 el-table 重新挂载，使 default-expand-all 在刷新后仍然生效 */
const categoryTableKey = ref(0)

// ---------------- 标签状态 ----------------
const tagLoading = ref(false)
const tagRows = ref([])

// ---------------- 分类：加载与筛选 ----------------

async function loadCategories() {
  categoryLoading.value = true
  try {
    categoryTree.value = (await getCategoryTree(onlyEnabled.value)) || []
    categoryTableKey.value += 1
  } catch {
    // 拦截器已提示，这里保证表格回到空态
    categoryTree.value = []
  } finally {
    categoryLoading.value = false
  }
}

/**
 * 按关键词过滤树：节点自身命中则保留整棵子树；
 * 否则递归保留「有后代命中」的节点，保证命中项的父链可见。
 */
function filterTree(nodes, kw) {
  const result = []
  for (const node of nodes || []) {
    const children = filterTree(node.children, kw)
    const selfHit =
      !kw ||
      (node.name || '').toLowerCase().includes(kw) ||
      (node.code || '').toLowerCase().includes(kw)
    if (selfHit || children.length) {
      result.push({ ...node, children })
    }
  }
  return result
}

const filteredCategories = computed(() =>
  filterTree(categoryTree.value, (categoryKeyword.value || '').trim().toLowerCase())
)

// ---------------- 标签：加载 ----------------

async function loadTags() {
  tagLoading.value = true
  try {
    tagRows.value = (await listTags()) || []
  } catch {
    tagRows.value = []
  } finally {
    tagLoading.value = false
  }
}

// ---------------- 通用 ----------------

/** 标签底色可能由用户自定义，深色底统一用白字保证可读性 */
function tagStyle(color) {
  return color ? { color: '#fff', borderColor: color } : {}
}

/** 后端 LocalDateTime 序列化为 'yyyy-MM-dd HH:mm:ss'，这里只兜底空值 */
function formatTime(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 19)
}

function onRefresh() {
  categoryKeyword.value = ''
  if (activeTab.value === 'category') {
    loadCategories()
  } else {
    loadTags()
  }
}

onMounted(() => {
  loadCategories()
  loadTags()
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
.hint {
  color: #909399;
  font-size: 13px;
}
</style>
