<template>
  <div class="login-page">
    <el-card class="login-card">
      <h2>CMS 内容管理系统</h2>
      <el-form :model="form" label-width="0">
        <el-form-item>
          <el-input v-model="form.username" placeholder="用户名" size="large" />
        </el-form-item>
        <el-form-item>
          <el-input v-model="form.password" type="password" placeholder="密码" size="large" show-password />
        </el-form-item>
        <el-button type="primary" size="large" style="width: 100%" @click="onLogin">
          登录
        </el-button>
      </el-form>
      <p class="tip">认证接口合并后启用真实登录（当前为占位页）。</p>
    </el-card>
  </div>
</template>

<script setup>
import { reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

const router = useRouter()
const form = reactive({ username: '', password: '' })

function onLogin() {
  if (!form.username) {
    ElMessage.warning('请输入用户名')
    return
  }
  // TODO: 认证模块合并后改为调用 POST /api/auth/login
  localStorage.setItem('cms_user', form.username)
  localStorage.setItem('cms_token', 'dev-placeholder')
  router.push('/dashboard')
}
</script>

<style scoped>
.login-page {
  height: 100vh; display: flex; align-items: center; justify-content: center;
  background: linear-gradient(135deg, #1f2d3d, #409eff);
}
.login-card { width: 380px; padding: 12px 8px; }
h2 { text-align: center; margin: 8px 0 24px; color: #303133; }
.tip { color: #909399; font-size: 12px; text-align: center; margin-top: 12px; }
</style>