<template>
  <div>
    <el-row :gutter="16">
      <el-col v-for="card in cards" :key="card.label" :span="6">
        <el-card shadow="hover">
          <div class="card-label">{{ card.label }}</div>
          <div class="card-value">{{ card.value }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="mt" shadow="never">
      <template #header>开发提示</template>
      <p>前端基建已就绪：Vite + Vue 3 + Element Plus + Router + axios。</p>
      <p>待接入：登录页联调（认证模块合并后）、文章/分类/审核/日志页面。</p>
    </el-card>
  </div>
</template>

<script setup>
const cards = [
  { label: '文章总数', value: '-' },
  { label: '待审核', value: '-' },
  { label: '用户数', value: '-' },
  { label: '今日发布', value: '-' }
]
</script>

<style scoped>
.card-label { color: #909399; font-size: 13px; }
.card-value { font-size: 26px; font-weight: 600; margin-top: 8px; }
.mt { margin-top: 16px; }
</style>