<template>
  <el-card v-loading="loading" shadow="never" class="page-card">
    <template #header>
      <div class="card-header">
        <div class="title-wrap">
          <span class="title">{{ isEdit ? '编辑文章' : '新建文章' }}</span>
          <el-tag v-if="isEdit && detail" :type="statusTagType" size="small" class="status-tag">
            {{ detail.statusText }}
          </el-tag>
        </div>
        <div class="header-actions">
          <el-button @click="goBack">返回列表</el-button>
          <el-button
            v-if="canSaveByPerm"
            :disabled="readonly"
            type="primary"
            :loading="saving"
            @click="onSave"
          >
            保存
          </el-button>
          <el-button
            v-if="canSubmit && canSubmitByPerm"
            type="success"
            :loading="submitting"
            @click="onSubmitAudit"
          >
            提交审核
          </el-button>
        </div>
      </div>
    </template>

    <el-alert
      v-if="readonlyTip"
      class="readonly-tip"
      type="warning"
      :closable="false"
      show-icon
      :title="readonlyTip"
    />

    <el-alert
      v-if="offlineTip"
      class="audit-tip"
      type="info"
      :closable="false"
      show-icon
      :title="offlineTip"
    />

    <el-alert
      v-if="auditTip"
      class="audit-tip"
      :type="detail.status === 0 ? 'warning' : 'info'"
      :closable="false"
      show-icon
    >
      <template #title>
        最近审核意见（{{ formatTime(auditTimeText) }}）：{{ auditTip }}
      </template>
    </el-alert>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px" :disabled="readonly">
      <el-form-item label="标题" prop="title">
        <el-input
          v-model="form.title"
          maxlength="200"
          show-word-limit
          placeholder="请输入文章标题"
        />
      </el-form-item>

      <el-form-item label="摘要" prop="summary">
        <el-input
          v-model="form.summary"
          type="textarea"
          :rows="2"
          maxlength="500"
          show-word-limit
          placeholder="一两句话概括，列表页会显示"
        />
      </el-form-item>

      <el-form-item label="分类" prop="categoryId">
        <el-tree-select
          v-model="form.categoryId"
          :data="categoryOptions"
          :props="{ label: 'name', children: 'children', disabled: 'disabled' }"
          node-key="id"
          check-strictly
          :render-after-expand="false"
          default-expand-all
          placeholder="请选择分类"
          style="width: 320px"
        />
      </el-form-item>

      <el-form-item label="标签" prop="tagIds">
        <el-select
          v-model="form.tagIds"
          multiple
          filterable
          collapse-tags
          collapse-tags-tooltip
          placeholder="可选，按需选择"
          style="width: 480px"
        >
          <el-option
            v-for="tag in tagOptions"
            :key="tag.id"
            :label="tagOptionLabel(tag)"
            :value="tag.id"
          >
            <span :style="tagDotStyle(tag.color)">●</span>
            {{ tagOptionLabel(tag) }}
          </el-option>
        </el-select>
      </el-form-item>

      <el-form-item label="正文" prop="content">
        <div class="editor-wrap">
          <Toolbar
            class="editor-toolbar"
            :editor="editorRef"
            :default-config="toolbarConfig"
            mode="default"
          />
          <Editor
            v-model="form.content"
            class="editor-body"
            :default-config="editorConfig"
            mode="default"
            @on-created="handleCreated"
          />
        </div>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, shallowRef } from 'vue'
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import '@wangeditor/editor/dist/css/style.css'
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import { createArticle, getArticleDetail, submitArticle, updateArticle } from '@/api/article'
import { getCategoryTree } from '@/api/category'
import { listTags } from '@/api/tag'
import { hasPermission } from '@/api/session'
import { getAuditTimeline } from '@/api/review'

/**
 * 文章编辑页（新建与编辑共用）。
 * 保存参数对应后端 ArticleSaveDTO：不含 status —— 状态迁移走专门的
 * 提交/审核/下架接口，避免编辑正文就能把「已发布」改回「草稿」绕过审核流。
 * 编辑时必须把详情里的 version 原样回传，后端靠它做乐观锁冲突检测。
 */

const route = useRoute()
const router = useRouter()

/** 路由带 id 即为编辑态，不带则是新建 */
const editingId = computed(() => route.params.id ?? null)
const isEdit = computed(() => editingId.value !== null && editingId.value !== '')

const formRef = ref()
const saving = ref(false)
const submitting = ref(false)
const loading = ref(false)
const detail = ref(null)
const categoryOptions = ref([])
const tagOptions = ref([])

const form = reactive({
  title: '',
  summary: '',
  content: '',
  categoryId: null,
  tagIds: [],
  /** 乐观锁版本，仅编辑时有值 */
  version: null
})

/**
 * 与后端 ArticleStatusMachine.isEditable 保持一致：只有草稿与已下架可编辑。
 * 待审中改正文会让审核人看到的内容与提交时不一致，所以后端也是直接 409 拒绝。
 */
const EDITABLE_STATUSES = [0, 3]

const canEdit = computed(() => !isEdit.value || EDITABLE_STATUSES.includes(detail.value?.status))

const readonly = computed(() => isEdit.value && !canEdit.value)

const readonlyTip = computed(() => {
  if (!readonly.value) return ''
  const text = detail.value?.statusText || '当前'
  return `「${text}」状态的文章不可编辑：待审的请等审核完成，已发布的请先下架变成「已下架」再改。`
})

/** 只有草稿能送审 */
const canSubmit = computed(() => isEdit.value && detail.value?.status === 0)

/**
 * 按钮按权限码显示，和列表页把「删除」按 article:delete 显示的做法保持一致。
 * 这只是展示控制——真正的鉴权在后端切面，前端隐藏按钮挡不住直接调接口。
 */
const canSaveByPerm = computed(() =>
  isEdit.value ? hasPermission('article:edit') : hasPermission('article:add')
)

const canSubmitByPerm = computed(() => hasPermission('article:publish'))

const STATUS_TAG_TYPE = { 0: 'info', 1: 'warning', 2: 'success', 3: 'danger' }
const statusTagType = computed(() => STATUS_TAG_TYPE[detail.value?.status] ?? 'info')

/**
 * 最近一次审核意见。
 * 这里优先读审核历史而不是文章表的 auditRemark：联调发现「通过」会把意见写进
 * cms_article.audit_remark，而「驳回」只写进 cms_article_audit 历史表、文章表留空，
 * 而驳回恰恰是作者最需要看到理由的场景，所以取两边谁有就用谁。
 */
const latestRemark = ref('')
const latestRemarkTime = ref('')

const auditTip = computed(() =>
  (latestRemark.value || detail.value?.auditRemark || '').trim()
)

const auditTimeText = computed(() => latestRemarkTime.value || detail.value?.auditTime || '')

/**
 * 已下架没有「重新发布」入口——后端状态机里有 REPUBLISH（已下架 → 已发布），
 * 但没有任何接口能触发它（/approve 对已下架直接 409）。所以这里如实提示，
 * 避免用户以为保存一下文章就自动恢复发布了。
 */
const offlineTip = computed(() =>
  detail.value?.status === 3
    ? '已下架文章仍可修改内容；但后端目前的接口不支持「重新发布」，保存后状态保持已下架。'
    : ''
)

/** 后端 LocalDateTime 序列化为 'yyyy-MM-dd HH:mm:ss' */
function formatTime(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 19)
}

/** 审核历史按时间正序返回，取最后一条带意见的 */
async function loadLatestRemark(id) {
  try {
    const list = await getAuditTimeline(id)
    const withRemark = (list || []).filter((r) => (r.remark || '').trim())
    const last = withRemark[withRemark.length - 1]
    latestRemark.value = last ? last.remark.trim() : ''
    latestRemarkTime.value = last ? last.createTime : ''
  } catch {
    latestRemark.value = ''
    latestRemarkTime.value = ''
  }
}

/**
 * wangEditor 实例必须用 shallowRef 存：编辑器对象内部有大量响应式循环引用，
 * 用 ref 深度代理会拖慢输入并且容易报错。用完要在卸载时 destroy，否则内存泄漏。
 */
const editorRef = shallowRef()
const toolbarConfig = {}
const editorConfig = { placeholder: '请输入文章正文…' }

function handleCreated(editor) {
  editorRef.value = editor
}

onBeforeUnmount(() => {
  window.removeEventListener('beforeunload', handleBeforeUnload)
  editorRef.value?.destroy()
})

/** 富文本只判「有没有实际文字」，空编辑器会给 <p><br></p> 这种非空字符串 */
function plainText(html) {
  return (html || '')
    .replace(/<[^>]*>/g, '')
    .replace(/&nbsp;/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
}

const rules = {
  title: [
    { required: true, message: '标题不能为空', trigger: 'blur' },
    { max: 200, message: '标题不能超过 200 个字符', trigger: 'blur' }
  ],
  summary: [{ max: 500, message: '摘要不能超过 500 个字符', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  content: [
    {
      validator: (_rule, value, callback) => {
        if (!plainText(value)) {
          return callback(new Error('正文不能为空'))
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

/**
 * 分类下拉用全量树，停用分类标成 disabled 而不是过滤掉。
 * 后端 tree?onlyEnabled=true 会把停用父分类整个剔除，它启用的子分类却仍带着
 * 原来的 parentId 被提到根节点，层级就是假的；这里自己按 status 禁用更可靠。
 */
function buildCategoryOptions(nodes) {
  return (nodes || []).map((node) => ({
    ...node,
    disabled: node.status !== 1,
    children: buildCategoryOptions(node.children)
  }))
}

async function loadCategoryOptions() {
  try {
    categoryOptions.value = buildCategoryOptions(await getCategoryTree())
  } catch {
    categoryOptions.value = []
  }
}

async function loadTagOptions() {
  try {
    // 取全量标签而不是只取启用：文章可能绑着后来被停用的标签，
    // 若下拉里没有该选项，el-select 只能把原始 id 当标签显示出来（联调实测）。
    tagOptions.value = (await listTags(false)) || []
  } catch {
    tagOptions.value = []
  }
}

/** 停用标签加后缀，让「为什么这个标签选不了」一眼可见 */
function tagOptionLabel(tag) {
  return tag.status === 1 ? tag.name : `${tag.name}（已停用）`
}

function tagDotStyle(color) {
  return { color: color || '#909399', marginRight: '6px' }
}

function goBack() {
  router.push('/articles')
}

/** 编辑态加载详情并回填。详情已带标签，不用再单独请求一次 */
async function loadDetail() {
  if (!isEdit.value) return
  loading.value = true
  try {
    const data = await getArticleDetail(editingId.value)
    detail.value = data
    form.title = data.title || ''
    form.summary = data.summary || ''
    form.content = data.content || ''
    form.categoryId = data.categoryId ?? null
    form.tagIds = (data.tags || []).map((t) => t.id)
    form.version = data.version ?? null
    await markClean()
    await loadLatestRemark(editingId.value)
  } catch {
    // 拦截器已提示（文章不存在会走 404 分支）
  } finally {
    loading.value = false
  }
}

function buildPayload() {
  return {
    title: form.title.trim(),
    summary: (form.summary || '').trim(),
    content: form.content,
    categoryId: form.categoryId,
    tagIds: form.tagIds
  }
}

/**
 * 未保存检测：拿当前表单和「最后一次落盘时的快照」比。
 * 快照在 nextTick 之后才取，因为 wangEditor 接管 v-model 后会把 HTML 规范化一次
 * （补属性、合并标签），过早取快照会让页面刚打开就显示「未保存」。
 */
const savedSnapshot = ref('')
const isDirty = computed(() => JSON.stringify(buildPayload()) !== savedSnapshot.value)

async function markClean() {
  await nextTick()
  savedSnapshot.value = JSON.stringify(buildPayload())
}

/** 富文本编辑器会吃掉 Ctrl+S 之外的行为，这里只拦路由离开 */
onBeforeRouteLeave(async () => {
  if (!isDirty.value || readonly.value) return true
  try {
    await ElMessageBox.confirm('有未保存的修改，离开后会丢失。确定离开吗？', '未保存提醒', {
      type: 'warning'
    })
    return true
  } catch {
    return false
  }
})

/** 关标签页/刷新浏览器的兜底提示，浏览器会给默认文案 */
function handleBeforeUnload(event) {
  if (!isDirty.value || readonly.value) return
  event.preventDefault()
  event.returnValue = ''
}

async function onSave() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    if (isEdit.value) {
      await updateArticle(editingId.value, { ...buildPayload(), version: form.version })
      ElMessage.success('文章已更新')
      // 重新拉一次详情拿回新版本号；不然连续保存两次第二次必撞乐观锁
      await loadDetail()
    } else {
      const id = await createArticle(buildPayload())
      ElMessage.success('文章已保存为草稿')
      // 换成编辑态：后面提交审核要用到主键
      await router.replace(`/articles/${id}/edit`)
      await loadDetail()
    }
  } catch (error) {
    // 拦截器已经把后端 message 弹出来了；版本冲突再追加一个「加载最新」的选择
    const message = error?.message || ''
    if (message.includes('已被他人修改')) {
      try {
        await ElMessageBox.confirm(
          '这篇文章在你编辑期间已被别人保存。加载最新内容会覆盖你当前未保存的修改。',
          '版本冲突',
          {
            type: 'warning',
            confirmButtonText: '加载最新',
            cancelButtonText: '保留我的修改'
          }
        )
        await loadDetail()
      } catch {
        // 选择保留：不动表单，用户可自行复制内容后再加载
      }
    }
  } finally {
    saving.value = false
  }
}

/** 提交审核：草稿 → 待审，需要 article:publish 权限 */async function onSubmitAudit() {
  try {
    await ElMessageBox.confirm(
      '提交后文章进入「待审」，审核完成前不能再编辑。确定提交吗？',
      '提交审核',
      { type: 'warning' }
    )
  } catch {
    return
  }

  submitting.value = true
  try {
    await submitArticle(editingId.value)
    ElMessage.success('已提交审核')
    // 重新取详情：状态变成待审后页面要切成只读
    await loadDetail()
  } catch {
    // 拦截器已提示（状态不允许迁移、无权限等）
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  window.addEventListener('beforeunload', handleBeforeUnload)
  markClean()
  loadCategoryOptions()
  loadTagOptions()
  loadDetail()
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
.title-wrap {
  display: flex;
  align-items: center;
  gap: 10px;
}
.status-tag {
  margin-top: 1px;
}
.readonly-tip {
  margin-bottom: 14px;
}
.audit-tip {
  margin-bottom: 14px;
}
.header-actions {
  display: flex;
  gap: 8px;
}
/* wangEditor 需要明确的容器高度，否则编辑区会塌成一条线 */
.editor-wrap {
  width: 100%;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  overflow: hidden;
}
.editor-toolbar {
  border-bottom: 1px solid #dcdfe6;
}
.editor-body {
  height: 420px;
  overflow-y: hidden;
}
</style>
