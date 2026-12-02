<template>
  <el-card shadow="never" class="page-card">
    <template #header>
      <div class="card-header">
        <span class="title">分类与标签</span>
        <el-button :icon="Refresh" @click="onRefresh">刷新</el-button>
      </div>
    </template>

    <el-tabs v-model="activeTab" @tab-change="onTabChange">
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
          <el-form-item label="状态">
            <el-select v-model="categoryStatus" placeholder="全部" clearable style="width: 120px">
              <el-option label="启用" :value="1" />
              <el-option label="停用" :value="0" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :icon="Plus" @click="openCreateCategory(null)">
              新增根分类
            </el-button>
          </el-form-item>
        </el-form>

        <el-alert
          v-if="categoryError"
          type="error"
          :closable="false"
          class="load-error"
          show-icon
        >
          <template #title>
            分类数据加载失败（后端未启动或会话已过期）。
            <el-button link type="primary" @click="loadCategories">重试</el-button>
          </template>
        </el-alert>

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
          <el-table-column prop="totalArticleCount" label="含子分类" width="100" align="center" />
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
          <el-table-column label="操作" width="280" align="center" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openCreateCategory(row)">加子类</el-button>
              <el-button link type="primary" @click="openEditCategory(row)">编辑</el-button>
              <el-button link :type="row.status === 1 ? 'warning' : 'success'" @click="onToggleCategoryStatus(row)">
                {{ row.status === 1 ? '停用' : '启用' }}
              </el-button>
              <el-button link type="danger" @click="onDeleteCategory(row)">删除</el-button>
            </template>
          </el-table-column>

          <template #empty>
            <el-empty :description="categoryEmptyText" />
          </template>
        </el-table>
      </el-tab-pane>

      <!-- ================= 标签 ================= -->
      <el-tab-pane label="标签管理" name="tag">
        <el-form :inline="true" class="filter-bar" @submit.prevent>
          <el-form-item label="关键词">
            <el-input
              v-model="tagKeyword"
              placeholder="标签名"
              clearable
              style="width: 180px"
            />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="tagStatus" placeholder="全部" clearable style="width: 120px">
              <el-option label="启用" :value="1" />
              <el-option label="停用" :value="0" />
            </el-select>
          </el-form-item>
          <el-form-item label="排序">
            <el-select v-model="tagSort" style="width: 130px">
              <el-option label="引用次数" value="useCount" />
              <el-option label="标签名" value="name" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :icon="Plus" @click="openCreateTag">新增标签</el-button>
          </el-form-item>
          <el-form-item>
            <span class="hint">标签按被引用次数降序排列；仍被文章引用的标签不能删除。</span>
          </el-form-item>
        </el-form>

        <el-alert
          v-if="tagError"
          type="error"
          :closable="false"
          class="load-error"
          show-icon
        >
          <template #title>
            标签数据加载失败（后端未启动或会话已过期）。
            <el-button link type="primary" @click="loadTags">重试</el-button>
          </template>
        </el-alert>

        <el-table v-loading="tagLoading" :data="filteredTags" border stripe style="width: 100%">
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
          <el-table-column label="操作" width="150" align="center" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEditTag(row)">编辑</el-button>
              <el-button link type="danger" @click="onDeleteTag(row)">删除</el-button>
            </template>
          </el-table-column>

          <template #empty>
            <el-empty :description="tagEmptyText" />
          </template>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <!-- ================= 分类弹窗 ================= -->
    <el-dialog
      v-model="catDialogVisible"
      :title="catForm.id ? '编辑分类' : '新增分类'"
      width="520px"
      destroy-on-close
    >
      <el-form ref="catFormRef" :model="catForm" :rules="catRules" label-width="90px">
        <el-form-item label="上级分类" prop="parentId">
          <el-tree-select
            v-model="catForm.parentId"
            :data="parentOptions"
            :props="{ label: 'name', children: 'children' }"
            node-key="id"
            check-strictly
            :render-after-expand="false"
            default-expand-all
            placeholder="不选则作为根分类"
            clearable
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="分类名称" prop="name">
          <el-input v-model="catForm.name" maxlength="64" show-word-limit placeholder="如：技术资讯" />
        </el-form-item>

        <el-form-item label="分类编码" prop="code">
          <el-input
            v-model="catForm.code"
            maxlength="64"
            placeholder="小写字母、数字与连字符，如 tech-news"
          />
        </el-form-item>

        <el-form-item label="排序" prop="sort">
          <el-input-number v-model="catForm.sort" :min="0" :max="9999" controls-position="right" />
          <span class="hint inline">数字越小越靠前</span>
        </el-form-item>

        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="catForm.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="catDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="catSubmitting" @click="submitCategory">保存</el-button>
      </template>
    </el-dialog>

    <!-- ================= 标签弹窗 ================= -->
    <el-dialog
      v-model="tagDialogVisible"
      :title="tagForm.id ? '编辑标签' : '新增标签'"
      width="480px"
      destroy-on-close
    >
      <el-form ref="tagFormRef" :model="tagForm" :rules="tagRules" label-width="80px">
        <el-form-item label="标签名" prop="name">
          <el-input v-model="tagForm.name" maxlength="32" show-word-limit placeholder="如：Spring" />
        </el-form-item>

        <el-form-item label="颜色" prop="color">
          <el-color-picker v-model="tagForm.color" :predefine="PRESET_COLORS" />
          <el-button link type="primary" class="clear-color" @click="tagForm.color = '#409EFF'">
            恢复默认
          </el-button>
        </el-form-item>

        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="tagForm.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="预览">
          <el-tag :color="tagForm.color || undefined" :style="tagStyle(tagForm.color)" effect="dark">
            {{ tagForm.name || '标签预览' }}
          </el-tag>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="tagDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="tagSubmitting" @click="submitTag">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh } from '@element-plus/icons-vue'
import {
  createCategory,
  deleteCategory,
  getCategoryTree,
  updateCategory
} from '@/api/category'
import { createTag, deleteTag, listTags, updateTag } from '@/api/tag'

/**
 * 分类与标签管理页。
 * 分类用后端已组装好的树（CategoryTreeVO.children）直接渲染 el-table 树形行；
 * 标签是扁平列表，按 useCount 降序。
 * 两者的写操作都要求 category:manage 权限，无权限时由 request.js 拦截器统一提示 403。
 */

/** 与后端 CategorySaveDTO.code 的校验正则保持一致 */
const CODE_PATTERN = /^[a-z0-9][a-z0-9-]{0,63}$/

/** 标签颜色预设，覆盖 Element Plus 常用主题色 */
const PRESET_COLORS = ['#409EFF', '#67C23A', '#E6A23C', '#F56C6C', '#909399', '#8E44AD', '#16A085']

const activeTab = ref('category')

// ---------------- 分类状态 ----------------
const categoryLoading = ref(false)
/** 加载失败标记：失败时表格会变空，不提示的话看起来像「分类被删光了」 */
const categoryError = ref(false)
const categoryTree = ref([])
const categoryKeyword = ref('')
/**
 * 状态筛选（null 表示全部）。
 * 刻意不用后端 tree?onlyEnabled=true：该参数会把「停用父分类」整个剔除，
 * 但它启用中的子分类仍带着原来的 parentId 被提到根节点，树就假了（联调实测）。
 * 管理页需要看到完整层级，所以永远拉全量树，筛选只在本页做、且保留祖先链。
 */
const categoryStatus = ref(null)
/** 改变 key 强制 el-table 重新挂载，使 default-expand-all 在刷新后仍然生效 */
const categoryTableKey = ref(0)

const catDialogVisible = ref(false)
const catSubmitting = ref(false)
const catFormRef = ref()
const catForm = reactive({ id: null, parentId: null, name: '', code: '', sort: 0, status: 1 })

const catRules = {
  name: [{ required: true, message: '分类名称不能为空', trigger: 'blur' }],
  code: [
    { required: true, message: '分类编码不能为空', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (!value) return callback()
        if (!CODE_PATTERN.test(value)) {
          return callback(new Error('只能用小写字母、数字与连字符，且以字母或数字开头'))
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

// ---------------- 标签状态 ----------------
const tagLoading = ref(false)
const tagError = ref(false)
const tagRows = ref([])
const tagKeyword = ref('')
/** null 表示全部；状态筛选在前端做，因为后端 list 接口只支持 onlyEnabled */
const tagStatus = ref(null)
/** 排序方式：后端固定按引用次数降序，按名字找标签时前端自己重排 */
const tagSort = ref('useCount')

const tagDialogVisible = ref(false)
const tagSubmitting = ref(false)
const tagFormRef = ref()
const tagForm = reactive({ id: null, name: '', color: '#409EFF', status: 1 })

const tagRules = {
  name: [{ required: true, message: '标签名不能为空', trigger: 'blur' }]
}

// ---------------- 分类：加载与筛选 ----------------

async function loadCategories() {
  categoryLoading.value = true
  categoryError.value = false
  try {
    // 始终拉全量树，筛选交给 filteredCategories，保证父子层级不被后端过滤打散
    categoryTree.value = (await getCategoryTree()) || []
    categoryTableKey.value += 1
  } catch {
    // 拦截器已提示，这里额外留下失败标记，供页面上给「重试」入口
    categoryTree.value = []
    categoryError.value = true
  } finally {
    categoryLoading.value = false
  }
}

/**
 * 按关键词与状态过滤树：节点自身命中则保留整棵子树；
 * 否则递归保留「有后代命中」的节点，保证命中项的父链可见。
 * 顺带算出 totalArticleCount（含子分类），后端只返回直属数。
 */
function filterTree(nodes, kw, status) {
  const result = []
  for (const node of nodes || []) {
    const children = filterTree(node.children, kw, status)
    const kwHit =
      !kw ||
      (node.name || '').toLowerCase().includes(kw) ||
      (node.code || '').toLowerCase().includes(kw)
    const statusHit = status === null || status === '' || node.status === status
    if ((kwHit && statusHit) || children.length) {
      const totalArticleCount = children.reduce(
        (sum, child) => sum + (child.totalArticleCount || 0),
        node.articleCount || 0
      )
      result.push({ ...node, children, totalArticleCount })
    }
  }
  return result
}

const filteredCategories = computed(() =>
  filterTree(
    categoryTree.value,
    (categoryKeyword.value || '').trim().toLowerCase(),
    categoryStatus.value
  )
)

/**
 * 筛选条件一变就换 key 重建表格：el-table 的 default-expand-all 只在挂载时生效，
 * 数据被筛掉一部分后不会自动重新展开，用户会看到「命中项还折叠着」的假象。
 */
watch([categoryKeyword, categoryStatus], () => {
  categoryTableKey.value += 1
})

/** 编辑分类时的上级选项：排除自己与自己的后代，否则会被后端判定为环 */
function pruneSubtree(nodes, excludeId) {
  const result = []
  for (const node of nodes || []) {
    if (node.id === excludeId) continue
    result.push({ ...node, children: pruneSubtree(node.children, excludeId) })
  }
  return result
}

const parentOptions = computed(() => pruneSubtree(categoryTree.value, catForm.id))

function resetCatForm() {
  catForm.id = null
  catForm.parentId = null
  catForm.name = ''
  catForm.code = ''
  catForm.sort = 0
  catForm.status = 1
  catFormRef.value?.clearValidate()
}

function openCreateCategory(parentRow) {
  resetCatForm()
  catForm.parentId = parentRow ? parentRow.id : null
  catDialogVisible.value = true
}

function openEditCategory(row) {
  resetCatForm()
  catForm.id = row.id
  catForm.parentId = row.parentId && row.parentId !== 0 ? row.parentId : null
  catForm.name = row.name
  catForm.code = row.code
  catForm.sort = row.sort ?? 0
  catForm.status = row.status ?? 1
  catDialogVisible.value = true
}

async function submitCategory() {
  const valid = await catFormRef.value.validate().catch(() => false)
  if (!valid) return

  // parentId 为空表示根分类，后端约定用 0
  const payload = {
    parentId: catForm.parentId ?? 0,
    name: catForm.name.trim(),
    code: catForm.code.trim(),
    sort: catForm.sort,
    status: catForm.status
  }

  catSubmitting.value = true
  try {
    if (catForm.id) {
      await updateCategory(catForm.id, payload)
      ElMessage.success('分类已更新')
    } else {
      await createCategory(payload)
      ElMessage.success('分类已新增')
    }
    catDialogVisible.value = false
    await loadCategories()
  } catch {
    // 编码重复、父子成环等错误已由拦截器弹出后端 message
  } finally {
    catSubmitting.value = false
  }
}

async function onDeleteCategory(row) {
  const tip = (row.children?.length)
    ? `分类「${row.name}」下还有子分类，后端会拒绝删除。仍要继续吗？`
    : `确定删除分类「${row.name}」吗？分类下有文章时后端会拒绝。`
  try {
    await ElMessageBox.confirm(tip, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteCategory(row.id)
    ElMessage.success('分类已删除')
    await loadCategories()
  } catch {
    // 409 冲突的说明由拦截器展示
  }
}

/**
 * 行内启用/停用。
 * 后端 PUT 是全量更新（没传的字段按 null 处理），所以必须把原有 name/code/sort/parentId
 * 一并带回去，只翻 status 那一位，否则会把分类改坏。
 */
async function onToggleCategoryStatus(row) {
  const next = row.status === 1 ? 0 : 1
  const action = next === 1 ? '启用' : '停用'
  try {
    await ElMessageBox.confirm(`确定${action}分类「${row.name}」吗？`, `${action}确认`, {
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await updateCategory(row.id, {
      parentId: row.parentId ?? 0,
      name: row.name,
      code: row.code,
      sort: row.sort ?? 0,
      status: next
    })
    ElMessage.success(`分类已${action}`)
    await loadCategories()
  } catch {
    // 编码冲突等由拦截器提示
  }
}

// ---------------- 标签：加载与增删改 ----------------

async function loadTags() {
  tagLoading.value = true
  tagError.value = false
  try {
    tagRows.value = (await listTags()) || []
  } catch {
    tagRows.value = []
    tagError.value = true
  } finally {
    tagLoading.value = false
  }
}

/** 标签关键词、状态与排序都在前端处理，避免为筛选项新增后端参数 */
const filteredTags = computed(() => {
  const kw = (tagKeyword.value || '').trim().toLowerCase()
  const list = tagRows.value.filter((t) => {
    const hitName = !kw || (t.name || '').toLowerCase().includes(kw)
    const hitStatus = tagStatus.value === null || t.status === tagStatus.value
    return hitName && hitStatus
  })
  // 排序用副本之外的新数组，filter 已返回新数组，可以直接原地排
  if (tagSort.value === 'name') {
    list.sort((a, b) => (a.name || '').localeCompare(b.name || '', 'zh-CN'))
  } else {
    list.sort(
      (a, b) =>
        (b.useCount || 0) - (a.useCount || 0) ||
        (a.name || '').localeCompare(b.name || '', 'zh-CN')
    )
  }
  return list
})

/**
 * 空表原因要分开说：后端确实没数据，还是被筛选条件挡掉了。
 * 二者都显示「暂无数据」时，用户会以为数据丢了。
 */
const categoryEmptyText = computed(() => {
  const filtering =
    !!(categoryKeyword.value || '').trim() ||
    (categoryStatus.value !== null && categoryStatus.value !== '')
  return filtering && categoryTree.value.length ? '没有匹配的分类，试试清空筛选条件' : '暂无分类数据'
})

const tagEmptyText = computed(() => {
  const filtering =
    !!(tagKeyword.value || '').trim() ||
    (tagStatus.value !== null && tagStatus.value !== '')
  return filtering && tagRows.value.length ? '没有匹配的标签，试试清空筛选条件' : '暂无标签数据'
})

function resetTagForm() {
  tagForm.id = null
  tagForm.name = ''
  tagForm.color = '#409EFF'
  tagForm.status = 1
  tagFormRef.value?.clearValidate()
}

function openCreateTag() {
  resetTagForm()
  tagDialogVisible.value = true
}

function openEditTag(row) {
  resetTagForm()
  tagForm.id = row.id
  tagForm.name = row.name
  tagForm.color = row.color || '#409EFF'
  tagForm.status = row.status ?? 1
  tagDialogVisible.value = true
}

async function submitTag() {
  const valid = await tagFormRef.value.validate().catch(() => false)
  if (!valid) return

  // 后端 TagSaveDTO.color 允许空串，但显式传空更安全（Pattern 只接受 $ 或 #RRGGBB）
  const payload = {
    name: tagForm.name.trim(),
    color: tagForm.color || '',
    status: tagForm.status
  }

  tagSubmitting.value = true
  try {
    if (tagForm.id) {
      await updateTag(tagForm.id, payload)
      ElMessage.success('标签已更新')
    } else {
      await createTag(payload)
      ElMessage.success('标签已新增')
    }
    tagDialogVisible.value = false
    await loadTags()
  } catch {
    // 重名等冲突由拦截器提示
  } finally {
    tagSubmitting.value = false
  }
}

async function onDeleteTag(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除标签「${row.name}」吗？仍被文章引用时后端会拒绝。`,
      '删除确认',
      { type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await deleteTag(row.id)
    ElMessage.success('标签已删除')
    await loadTags()
  } catch {
    // 409 冲突的说明由拦截器展示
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

function onTabChange(name) {
  if (name === 'tag' && !tagRows.value.length) {
    loadTags()
  }
}

function onRefresh() {
  categoryKeyword.value = ''
  categoryStatus.value = null
  tagKeyword.value = ''
  tagStatus.value = null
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
.load-error {
  margin-bottom: 10px;
}
.hint {
  color: #909399;
  font-size: 13px;
}
.hint.inline {
  margin-left: 10px;
}
.clear-color {
  margin-left: 10px;
}
</style>
