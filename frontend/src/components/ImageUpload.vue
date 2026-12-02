<template>
  <div class="image-upload">
    <el-upload
      class="uploader"
      :show-file-list="false"
      :http-request="doUpload"
      :before-upload="beforeUpload"
      accept="image/png,image/jpeg,image/gif,image/webp"
    >
      <div class="box" v-loading="uploading">
        <img v-if="url" :src="url" alt="avatar" />
        <div v-else class="placeholder">
          <el-icon><Plus /></el-icon>
          <span>上传图片</span>
        </div>
      </div>
    </el-upload>
    <div class="tip">支持 jpg/png/gif/webp，单张不超过 15MB</div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { uploadAttachment, attachmentUrl } from '@/api/attachment'

const props = defineProps({
  modelValue: { type: Number, default: null },
  bizType: { type: String, default: 'user' },
  bizId: { type: Number, default: null }
})
const emit = defineEmits(['update:modelValue'])

const uploading = ref(false)
const url = ref('')

watch(
  () => props.modelValue,
  (id) => {
    url.value = id ? attachmentUrl(id) : ''
  },
  { immediate: true }
)

function beforeUpload(file) {
  if (file.size > 15 * 1024 * 1024) {
    ElMessage.error('图片不能超过 15MB')
    return false
  }
  return true
}

async function doUpload(options) {
  uploading.value = true
  try {
    const data = await uploadAttachment(options.file, props.bizType, props.bizId)
    url.value = data.url
    emit('update:modelValue', data.id)
    ElMessage.success('上传成功')
  } catch {
    // 拦截器已提示
  } finally {
    uploading.value = false
  }
}
</script>

<style scoped>
.image-upload { display: flex; flex-direction: column; gap: 6px; }
.box {
  width: 96px;
  height: 96px;
  border-radius: 12px;
  border: 1px dashed rgba(124, 140, 248, 0.6);
  background: rgba(255, 255, 255, 0.7);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  cursor: pointer;
  transition: border-color 0.2s ease;
}
.box:hover { border-color: #7c8cf8; }
.box img { width: 100%; height: 100%; object-fit: cover; }
.placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  color: #8b8fae;
  font-size: 12px;
}
.tip { font-size: 11px; color: #9aa0c0; }
</style>
