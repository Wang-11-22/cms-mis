<template>
  <div class="login-page" :style="{ backgroundImage: `url(${bg})` }">
    <div class="scrim"></div>

    <div class="brand">
      <div class="logo">
        <span class="mark">CMS</span>
        <span class="name">内容管理系统</span>
      </div>
      <p class="slogan">企业级内容管理平台 · SSM 架构</p>
    </div>

    <section class="panel">
      <h1>登录系统</h1>
      <p class="sub">企业级内容管理平台 · SSM 架构</p>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="onLogin">
        <el-form-item label="系统账号" prop="username">
          <el-input v-model="form.username" size="large" placeholder="请输入用户名" :prefix-icon="User" />
        </el-form-item>
        <el-form-item label="账号密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            size="large"
            placeholder="请输入密码"
            show-password
            :prefix-icon="Lock"
          />
        </el-form-item>

        <div class="aux">
          <el-checkbox v-model="remember">记住账号</el-checkbox>
          <el-button link type="primary" @click="onForgot">忘记密码？</el-button>
        </div>

        <el-button class="submit" size="large" :loading="loading" @click="onLogin">登 录</el-button>
      </el-form>

      <p class="tip">测试账号：admin / admin123</p>
    </section>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { login } from '@/api/auth'
import { saveLoginState } from '@/api/session'
import bg from '@/assets/login-bg.jpg'

const REMEMBER_KEY = 'cms_remember_username'

const route = useRoute()
const router = useRouter()

const formRef = ref(null)
const loading = ref(false)
const remember = ref(true)
const form = reactive({ username: '', password: '' })

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

onMounted(() => {
  const saved = localStorage.getItem(REMEMBER_KEY)
  if (saved) {
    form.username = saved
    remember.value = true
  }
})

async function onLogin() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const data = await login({ username: form.username.trim(), password: form.password })
    if (!data || !data.userId) {
      ElMessage.error('登录响应异常，请查看后端日志')
      return
    }
    saveLoginState(data)
    if (remember.value) {
      localStorage.setItem(REMEMBER_KEY, form.username.trim())
    } else {
      localStorage.removeItem(REMEMBER_KEY)
    }
    ElMessage.success(`欢迎，${data.realName || data.username}`)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/dashboard'
    router.replace(redirect)
  } catch {
    // 拦截器已提示具体原因（密码错误 / 账号锁定 / 账号禁用）
  } finally {
    loading.value = false
  }
}

function onForgot() {
  ElMessage.info('请联系管理员在「用户管理」中重置密码')
}
</script>

<style scoped>
.login-page {
  position: relative;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  padding: 0 13vw 0 0;
  box-sizing: border-box;
  background-color: #d9d8f4;
  background-size: cover;
  background-position: left center;
  background-repeat: no-repeat;
  overflow: hidden;
}

/* 轻遮罩：压一点整体亮度，保证卡片边缘干净 */
.scrim {
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg, rgba(255, 255, 255, 0) 0%, rgba(255, 255, 255, 0.1) 55%, rgba(246, 247, 255, 0.34) 100%);
  pointer-events: none;
}

.brand {
  position: absolute;
  left: 5vw;
  top: 6vh;
  color: #4a4e78;
}
.brand .logo {
  display: flex;
  align-items: baseline;
  gap: 10px;
}
.brand .mark {
  font-size: 26px;
  font-weight: 800;
  letter-spacing: 3px;
  color: #3b3f63;
}
.brand .name {
  font-size: 15px;
  letter-spacing: 2px;
  color: #555a80;
}
.brand .slogan {
  margin: 8px 0 0;
  font-size: 12px;
  letter-spacing: 0.6px;
  color: rgba(85, 90, 128, 0.72);
}

/* 毛玻璃卡片 */
.panel {
  position: relative;
  width: 420px;
  padding: 44px 40px 30px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.62);
  border: 1px solid rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(22px) saturate(160%);
  -webkit-backdrop-filter: blur(22px) saturate(160%);
  box-shadow: 0 26px 70px rgba(92, 96, 150, 0.24), inset 0 1px 0 rgba(255, 255, 255, 0.9);
  box-sizing: border-box;
}

.panel h1 {
  margin: 0 0 8px;
  font-size: 26px;
  font-weight: 700;
  color: #2f3350;
  letter-spacing: 1px;
}
.panel .sub {
  margin: 0 0 26px;
  font-size: 12px;
  color: #7b7f9e;
  letter-spacing: 0.5px;
}

.panel :deep(.el-form-item) { margin-bottom: 18px; }
.panel :deep(.el-form-item__label) {
  font-size: 12px;
  color: #6b6f8d;
  padding-bottom: 4px;
}
.panel :deep(.el-input__wrapper) {
  height: 46px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.82);
  box-shadow: 0 0 0 1px rgba(160, 166, 210, 0.35) inset;
  transition: box-shadow 0.2s ease;
}
.panel :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px rgba(140, 148, 205, 0.55) inset;
}
.panel :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 2px rgba(124, 140, 248, 0.55) inset;
}

.aux {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: -2px 0 20px;
}
.aux :deep(.el-checkbox__label) { font-size: 13px; color: #6b6f8d; }
.aux :deep(.el-button) { font-size: 13px; }

.submit {
  width: 100%;
  height: 48px;
  border: none;
  border-radius: 10px;
  font-size: 16px;
  letter-spacing: 4px;
  color: #fff;
  background: linear-gradient(90deg, #7c8cf8, #a3b4ff);
  box-shadow: 0 10px 24px rgba(124, 140, 248, 0.35);
  transition: filter 0.2s ease, transform 0.2s ease;
}
.submit:hover {
  filter: brightness(1.05);
  transform: translateY(-1px);
}

.tip {
  margin: 18px 0 0;
  text-align: center;
  font-size: 12px;
  color: #8b8fae;
}

@media (max-width: 960px) {
  .login-page {
    justify-content: center;
    padding: 24px;
    background-image: linear-gradient(165deg, #e8def6, #cfe1f6) !important;
    background-position: center;
  }
  .brand { display: none; }
  .panel {
    width: 100%;
    max-width: 400px;
    padding: 30px 24px 22px;
    backdrop-filter: blur(10px) saturate(140%);
    -webkit-backdrop-filter: blur(10px) saturate(140%);
  }
}
</style>
