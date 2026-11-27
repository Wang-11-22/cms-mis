<template>
  <el-card v-loading="loading" shadow="never" class="page-card">
    <template #header>
      <div class="card-header">
        <span class="title">{{ isEdit ? '编辑文章' : '新建文章' }}</span>
        <div class="header-actions">
          <el-button @click="goBack">返回列表</el-button>
          <el-button type="primary" :loading="saving" @click="onSave">保存草稿</el-button>
        </div>
      </div>
    </template>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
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
          <el-option v-for="tag in tagOptions" :key="tag.id" :label="tag.name" :value="tag.id">
            <span :style="tagDotStyle(tag.color)">●</span>
            {{ tag.name }}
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
import { computed, onBeforeUnmount, onMounted, reactive, ref, shallowRef } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import '@wangeditor/editor/dist/css/style.css'
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import { createArticle, getArticleDetail, updateArticle } from '@/api/article'
import { getCategoryTree } from '@/api/category'
import { listTags } from '@/api/tag'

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
    tagOptions.value = (await listTags(true)) || []
  } catch {
    tagOptions.value = []
  }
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
  } catch {
    // 拦截器已弹出后端 message（分类不存在、版本冲突 409 等）
  } finally {
    saving.value = false
  }
}

onMounted(() => {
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
