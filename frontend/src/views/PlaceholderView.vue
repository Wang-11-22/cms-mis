<template>
  <el-card shadow="never">
    <template #header>{{ route.meta.title }}</template>
    <el-empty description="页面开发中，等待对应模块接口" />
  </el-card>
</template>

<script setup>
import { useRoute } from 'vue-router'
const route = useRoute()
</script>