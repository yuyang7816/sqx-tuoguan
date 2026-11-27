<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import BasePagination from '@/components/common/BasePagination.vue'
import { getUserCenterPage, getUserIntegralDetailsApi } from '@/api/modules/user-center'

const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const tableData = ref([])

const filters = reactive({
  userNickname: '',
  dateRange: [],
})

/** 积分类型文案 */
function resolveChangeType(type) {
  const normalized = Number(type)
  if (normalized === 2) return '扣减'
  return '增加'
}

/** 将接口记录映射为表格行 */
function normalizeIntegralRow(item = {}, userNickname = '') {
  return {
    id: item.id || '',
    userNickname: userNickname || item.userNickname || item.nickName || '--',
    title: item.title || resolveChangeType(item.type),
    content: item.content || '--',
    changeType: resolveChangeType(item.type),
    points: Number(item.num ?? item.points ?? 0),
    createdAt: item.createTime || item.createdAt || '--',
  }
}

const pagedRows = computed(() => tableData.value)

/** 拉取用户积分明细（按昵称筛选用户后聚合） */
async function loadData() {
  loading.value = true
  try {
    const userRes = await getUserCenterPage({
      page: pageNum.value,
      limit: pageSize.value,
      userName: filters.userNickname.trim(),
    })
    const users = userRes.list || []
    total.value = Number(userRes.total || 0)

    if (!users.length) {
      tableData.value = []
      return
    }

    const rows = []
    await Promise.all(users.map(async (user) => {
      const userId = user.userId || user.id
      if (!userId) return
      const detailRes = await getUserIntegralDetailsApi({
        userId,
        page: 1,
        limit: 200,
      })
      const list = detailRes?.records || detailRes?.list || (Array.isArray(detailRes) ? detailRes : [])
      const nickname = user.userName || user.nickName || user.name || '--'
      list.forEach((item) => {
        const createdAt = item.createTime || item.createdAt || ''
        if (Array.isArray(filters.dateRange) && filters.dateRange.length === 2 && filters.dateRange[0] && filters.dateRange[1]) {
          if (createdAt < filters.dateRange[0] || createdAt > `${filters.dateRange[1]} 23:59:59`) {
            return
          }
        }
        rows.push(normalizeIntegralRow(item, nickname))
      })
    }))

    rows.sort((a, b) => String(b.createdAt).localeCompare(String(a.createdAt)))
    tableData.value = rows
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pageNum.value = 1
  loadData()
}

function handleReset() {
  filters.userNickname = ''
  filters.dateRange = []
  pageNum.value = 1
  loadData()
}

function typeTag(value) {
  return value === '增加' ? 'success' : 'danger'
}

onMounted(loadData)
</script>

<template>
  <el-card shadow="never" class="page-card">
    <template #header>
      <div class="card-header">
        <strong>积分明细</strong>
      </div>
    </template>

    <el-form :inline="true" class="search-grid" @submit.prevent>
      <el-form-item label="用户昵称">
        <el-input v-model="filters.userNickname" clearable placeholder="请输入用户昵称" @keyup.enter="handleSearch" />
      </el-form-item>
      <el-form-item label="时间">
        <el-date-picker
          v-model="filters.dateRange"
          type="daterange"
          value-format="YYYY-MM-DD"
          format="YYYY-MM-DD"
          range-separator="至"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
          clearable
        />
      </el-form-item>
      <el-form-item>
        <el-space>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-space>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="pagedRows" border>
      <el-table-column prop="id" label="编号" width="88" />
      <el-table-column prop="userNickname" label="用户昵称" min-width="140">
        <template #default="{ row }">{{ row.userNickname || '--' }}</template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="130">
        <template #default="{ row }">{{ row.title || '--' }}</template>
      </el-table-column>
      <el-table-column prop="content" label="内容" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">{{ row.content || '--' }}</template>
      </el-table-column>
      <el-table-column label="增减类型" width="100">
        <template #default="{ row }">
          <el-tag :type="typeTag(row.changeType)">{{ row.changeType || '--' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="points" label="积分" width="90">
        <template #default="{ row }">{{ row.points ?? '--' }}</template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" width="180">
        <template #default="{ row }">{{ row.createdAt || '--' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <div class="table-ops">
            <el-button size="small" type="info" @click="$alert(`用户：${row.userNickname || '--'}\n标题：${row.title || '--'}\n内容：${row.content || '--'}\n积分：${row.points ?? '--'}`, '查看', { confirmButtonText: '关闭' })">查看</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-if="!loading && !pagedRows.length" description="暂无积分明细" />

    <BasePagination
      :current-page="pageNum"
      :page-size="pageSize"
      :page-sizes="[10, 20, 30, 40]"
      :total="total"
      @update:currentPage="pageNum = $event; loadData()"
      @update:pageSize="pageSize = $event; pageNum = 1; loadData()"
    />
  </el-card>
</template>
