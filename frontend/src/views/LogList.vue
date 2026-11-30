<template>
  <el-card shadow="never" class="page-card">
    <template #header>
      <div class="card-header">
        <span class="title">操作日志</span>
        <el-tag type="info" effect="plain">记录所有写操作的调用轨迹</el-tag>
      </div>
    </template>

    <!-- 筛选：模块 / 操作人 / 时间区间 -->
    <el-form :inline="true" class="filter-bar" @submit.prevent>
      <el-form-item label="模块">
        <el-select v-model="query.module" placeholder="全部" clearable style="width: 150px">
          <el-option v-for="m in moduleOptions" :key="m" :label="m" :value="m" />
        </el-select>
      </el-form-item>

      <el-form-item label="操作人">
        <el-input
          v-model="query.username"
          placeholder="登录名"
          clearable
          style="width: 140px"
          @keyup.enter="onSearch"
        />
      </el-form-item>

      <el-form-item label="时间">
        <el-date-picker
          v-model="query.range"
          type="datetimerange"
          range-separator="至"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
          value-format="YYYY-MM-DD HH:mm:ss"
          style="width: 360px"
        />
      </el-form-item>

      <el-form-item>
        <el-button type="primary" @click="onSearch">查询</el-button>
        <el-button @click="onReset">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="rows" border stripe style="width: 100%">
      <el-table-column prop="id" label="ID" width="70" align="center" />
      <el-table-column prop="createTime" label="时间" width="165" align="center" />
      <el-table-column prop="module" label="模块" width="110" align="center" />
      <el-table-column prop="operation" label="操作" min-width="150" show-overflow-tooltip />
      <el-table-column prop="username" label="操作人" width="110" align="center" />
      <el-table-column prop="requestUri" label="接口" min-width="220" show-overflow-tooltip />
      <el-table-column label="耗时" width="90" align="center">
        <template #default="{ row }">{{ row.costMs != null ? row.costMs + ' ms' : '—' }}</template>
      </el-table-column>
      <el-table-column label="结果" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="row.success === 1 ? 'success' : 'danger'" size="small">
            {{ row.success === 1 ? '成功' : '失败' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="90" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="onDetail(row)">详情</el-button>
        </template>
      </el-table-column>

      <template #empty>
        <el-empty description="暂无操作日志" />
      </template>
    </el-table>

    <div class="pager">
      <el-pagination
        v-model:current-page="query.pageNo"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @current-change="loadLogs"
        @size-change="onSizeChange"
      />
    </div>
  </el-card>

  <el-drawer v-model="detailVisible" title="日志详情" size="560px">
    <el-descriptions v-if="detail" :column="1" border size="small">
      <el-descriptions-item label="日志 ID">{{ detail.id }}</el-descriptions-item>
      <el-descriptions-item label="时间">{{ detail.createTime }}</el-descriptions-item>
      <el-descriptions-item label="模块 / 操作">{{ detail.module }} / {{ detail.operation }}</el-descriptions-item>
      <el-descriptions-item label="操作人">
        {{ detail.username || '—' }}（ID {{ detail.userId ?? '—' }}）
      </el-descriptions-item>
      <el-descriptions-item label="请求方法">{{ detail.method || '—' }}</el-descriptions-item>
      <el-descriptions-item label="接口地址">{{ detail.requestUri || '—' }}</el-descriptions-item>
      <el-descriptions-item label="来源 IP">{{ detail.ip || '—' }}</el-descriptions-item>
      <el-descriptions-item label="耗时">
        {{ detail.costMs != null ? detail.costMs + ' ms' : '—' }}
      </el-descriptions-item>
      <el-descriptions-item label="结果">
        <el-tag :type="detail.success === 1 ? 'success' : 'danger'" size="small">
          {{ detail.success === 1 ? '成功' : '失败' }}
        </el-tag>
      </el-descriptions-item>
      <el-descriptions-item label="请求参数">
        <pre class="code-block">{{ detail.params || '（无）' }}</pre>
      </el-descriptions-item>
      <el-descriptions-item v-if="detail.errorMsg" label="失败原因">
        <pre class="code-block error">{{ detail.errorMsg }}</pre>
      </el-descriptions-item>
    </el-descriptions>
  </el-drawer>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { getLogModules, pageLogs } from '@/api/log'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const moduleOptions = ref([])

/** 后端分页参数是 pageNo / pageSize，时间参数是 start / end */
const query = reactive({
  pageNo: 1,
  pageSize: 10,
  module: null,
  username: '',
  range: null
})

/** 空值不传，时间区间拆成 start / end */
function buildParams() {
  const params = { pageNo: query.pageNo, pageSize: query.pageSize }
  if (query.module) params.module = query.module
  const username = (query.username || '').trim()
  if (username) params.username = username
  if (Array.isArray(query.range) && query.range.length === 2) {
    params.start = query.range[0]
    params.end = query.range[1]
  }
  return params
}

async function loadLogs() {
  loading.value = true
  try {
    const data = await pageLogs(buildParams())
    rows.value = data?.records || []
    total.value = data?.total || 0
  } catch {
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

/** 模块下拉：后端返回出现过的模块名 */
async function loadModules() {
  try {
    const list = await getLogModules()
    moduleOptions.value = Array.isArray(list) ? list : []
  } catch {
    moduleOptions.value = []
  }
}

function onSearch() {
  query.pageNo = 1
  loadLogs()
}

function onReset() {
  query.pageNo = 1
  query.module = null
  query.username = ''
  query.range = null
  loadLogs()
}

function onSizeChange() {
  query.pageNo = 1
  loadLogs()
}

/* ===== 详情抽屉 ===== */
const detailVisible = ref(false)
const detail = ref(null)

function onDetail(row) {
  detail.value = row
  detailVisible.value = true
}

onMounted(() => {
  loadModules()
  loadLogs()
})
</script>

<style scoped>
.page-card {
  border-radius: 8px;
}
.card-header {
  display: flex;
  align-items: center;
  gap: 12px;
}
.card-header .title {
  font-size: 16px;
  font-weight: 600;
}
.filter-bar {
  margin-bottom: 4px;
}
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
.code-block {
  margin: 0;
  max-height: 220px;
  overflow: auto;
  padding: 8px 10px;
  background: #f5f7fa;
  border-radius: 4px;
  font-size: 12px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
}
.code-block.error {
  background: #fef0f0;
  color: #f56c6c;
}
</style>
