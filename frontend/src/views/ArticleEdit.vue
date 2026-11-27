<template>
  <el-card shadow="never" class="page-card">
    <template #header>
      <div class="card-header">
        <span class="title">新建文章</span>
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
        <el-input
          v-model="form.content"
          type="textarea"
          :rows="14"
          placeholder="请输入文章正文"
        />
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createArticle } from '@/api/article'
import { getCategoryTree } from '@/api/category'
import { listTags } from '@/api/tag'

/**
 * 文章编辑页。
 * 保存参数对应后端 ArticleSaveDTO：不含 status —— 状态迁移走专门的
 * 提交/审核/下架接口，避免编辑正文就能把「已发布」改回「草稿」绕过审核流。
 */

const router = useRouter()

const formRef = ref()
const saving = ref(false)
const categoryOptions = ref([])
const tagOptions = ref([])

const form = reactive({
  title: '',
  summary: '',
  content: '',
  categoryId: null,
  tagIds: []
})

const rules = {
  title: [
    { required: true, message: '标题不能为空', trigger: 'blur' },
    { max: 200, message: '标题不能超过 200 个字符', trigger: 'blur' }
  ],
  summary: [{ max: 500, message: '摘要不能超过 500 个字符', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  content: [{ required: true, message: '正文不能为空', trigger: 'blur' }]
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

async function onSave() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    await createArticle({
      title: form.title.trim(),
      summary: (form.summary || '').trim(),
      content: form.content,
      categoryId: form.categoryId,
      tagIds: form.tagIds
    })
    ElMessage.success('文章已保存为草稿')
    goBack()
  } catch {
    // 拦截器已弹出后端 message（分类不存在、参数校验等）
  } finally {
    saving.value = false
  }
}

const isEdit = computed(() => false)

onMounted(() => {
  loadCategoryOptions()
  loadTagOptions()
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
</style>
