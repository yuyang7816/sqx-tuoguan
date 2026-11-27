<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import BasePagination from '@/components/common/BasePagination.vue'
import { deleteUserCenterApi, getUserCenterPage, toggleUserStatusApi } from '@/api/modules/user-center'
import { confirmAction, showSuccess } from '@/utils/modal'

const router = useRouter()

const USER_TABS = [
  { key: 'all', label: '全部用户列表' },
  { key: 'teacher', label: '教师用户' },
  { key: 'parent', label: '家长用户' },
]

const loading = ref(false)
const activeTab = ref('all')
const pageNum = ref(1)
const pageSize = ref(10)
const allUsers = ref([])

const filters = reactive({
  userName: '',
  phone: '',
})

function normalizeStatus(value) {
  const normalized = Number(value)
  if (normalized === 1 || normalized === 2) {
    return normalized
  }
  return 1
}

function normalizeUserRow(item = {}) {
  return {
    ...item,
    userId: Number(item.userId || item.id || 0),
    userName: item.userName || item.nickName || item.name || '',
    phone: item.phone || item.mobile || '',
    avatar: item.avatar || item.headImg || item.headimgurl || '',
    sex: Number(item.sex || 0),
    birthday: item.birthday || item.birthDay || '',
    integralNum: Number(item.integralNum ?? item.integral ?? item.points ?? 0),
    status: normalizeStatus(item.status),
    createTime: item.createTime || item.createdAt || item.createAt || '',
    userTypeName: item.userTypeName || item.typeName || item.identityName || item.roleName || item.userRoleName || '',
    roleNames: Array.isArray(item.roleNames) ? item.roleNames.join('、') : item.roleNames || '',
    teacherName: item.teacherName || '',
    parentName: item.parentName || '',
    department: item.department || '',
    remark: item.remark || '',
  }
}

function sexText(value) {
  if (Number(value) === 1) return '男'
  if (Number(value) === 2) return '女'
  return '未设置'
}

function ageText(birthday) {
  if (!birthday) return '-'
  const date = new Date(birthday)
  if (Number.isNaN(date.getTime())) return '-'

  const now = new Date()
  let age = now.getFullYear() - date.getFullYear()
  const passedBirthday =
    now.getMonth() > date.getMonth() ||
    (now.getMonth() === date.getMonth() && now.getDate() >= date.getDate())

  if (!passedBirthday) {
    age -= 1
  }

  return age >= 0 ? `${age}` : '-'
}

function resolveUserGroup(row) {
  const summaryText = [row.userTypeName, row.roleNames, row.teacherName, row.parentName, row.department, row.remark]
    .filter(Boolean)
    .join(' ')

  if (summaryText.includes('教师') || summaryText.includes('老师')) {
    return 'teacher'
  }
  if (summaryText.includes('家长')) {
    return 'parent'
  }
  return 'all'
}

function resolveUserTypeParam() {
  if (activeTab.value === 'teacher') {
    return 2
  }
  if (activeTab.value === 'parent') {
    return 1
  }
  return undefined
}

const filteredUsers = computed(() => {
  const userName = filters.userName.trim()
  const phone = filters.phone.trim()
  const useServerTabFilter = activeTab.value === 'teacher' || activeTab.value === 'parent'

  return allUsers.value.filter((row) => {
    const matchTab =
      activeTab.value === 'all' ||
      useServerTabFilter ||
      resolveUserGroup(row) === activeTab.value
    const matchName = !userName || String(row.userName || '').includes(userName)
    const matchPhone = !phone || String(row.phone || '').includes(phone)
    return matchTab && matchName && matchPhone
  })
})

const pagedUsers = computed(() => {
  const start = (pageNum.value - 1) * pageSize.value
  return filteredUsers.value.slice(start, start + pageSize.value)
})

async function loadData() {
  loading.value = true
  try {
    const merged = []
    const batchSize = 200
    let currentPage = 1
    let total = 0

    const userType = resolveUserTypeParam()

    while (currentPage <= 20) {
      const query = {
        page: currentPage,
        limit: batchSize,
        userName: filters.userName.trim(),
        phone: filters.phone.trim(),
      }
      if (userType !== undefined) {
        query.userType = userType
      }
      const data = await getUserCenterPage(query)
      const list = (data.list || []).map(normalizeUserRow)
      total = Number(data.total || 0)
      merged.push(...list)

      if (!list.length || merged.length >= total || list.length < batchSize) {
        break
      }

      currentPage += 1
    }

    allUsers.value = merged
    const currentOffset = (pageNum.value - 1) * pageSize.value
    if (currentOffset >= filteredUsers.value.length && pageNum.value > 1) {
      pageNum.value = 1
    }
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pageNum.value = 1
  loadData()
}

function handleReset() {
  filters.userName = ''
  filters.phone = ''
  activeTab.value = 'all'
  pageNum.value = 1
  loadData()
}

function handleTabChange() {
  pageNum.value = 1
  loadData()
}

function goToDetail(userId) {
  router.push(`/users/${userId}`)
}

async function handleDelete(row) {
  await confirmAction('确定删除此用户吗？')
  await deleteUserCenterApi(row.userId)
  showSuccess('删除成功')
  await loadData()
}

async function handleStatusChange(row, previousValue) {
  try {
    await toggleUserStatusApi(row.userId)
    showSuccess('状态已更新')
    await loadData()
  } catch (error) {
    row.status = previousValue
  }
}

onMounted(() => {
  loadData()
})
</script>

<template>
  <el-card shadow="never" class="page-card user-list-page">
    <div class="panel-head">
      <div>
        <strong>用户中心</strong>
        <p>统一管理全部用户、教师用户和家长用户，保留核心查看、筛选和状态维护能力。</p>
      </div>
      <el-tag type="info">共 {{ filteredUsers.length }} 条</el-tag>
    </div>

    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <el-tab-pane v-for="item in USER_TABS" :key="item.key" :label="item.label" :name="item.key" />
    </el-tabs>

    <el-form :inline="true" class="search-grid" @submit.prevent>
      <el-form-item label="用户昵称">
        <el-input v-model="filters.userName" clearable placeholder="请输入用户昵称" @keyup.enter="handleSearch" />
      </el-form-item>
      <el-form-item label="手机号">
        <el-input v-model="filters.phone" clearable placeholder="请输入手机号" @keyup.enter="handleSearch" />
      </el-form-item>
      <el-form-item>
        <el-space>
          <el-button type="primary" @click="handleSearch">筛选</el-button>
          <el-button plain @click="handleReset">重置</el-button>
        </el-space>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="pagedUsers" border>
      <el-table-column prop="userId" label="编号" width="90" align="center" />
      <el-table-column prop="userName" label="用户昵称" min-width="160">
        <template #default="{ row }">
          <span class="user-link" @click="goToDetail(row.userId)">{{ row.userName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="phone" label="手机号" min-width="150" />
      <el-table-column label="头像" width="96" align="center">
        <template #default="{ row }">
          <el-image
            v-if="row.avatar"
            :src="row.avatar"
            class="avatar-image"
            fit="cover"
            :preview-src-list="[row.avatar]"
            preview-teleported
          />
          <div v-else class="avatar-placeholder">暂无</div>
        </template>
      </el-table-column>
      <el-table-column label="性别" width="90" align="center">
        <template #default="{ row }">{{ sexText(row.sex) }}</template>
      </el-table-column>
      <el-table-column label="年龄" width="90" align="center">
        <template #default="{ row }">{{ ageText(row.birthday) }}</template>
      </el-table-column>
      <el-table-column prop="integralNum" label="积分" width="100" align="center" />
      <el-table-column label="状态" width="140" align="center">
        <template #default="{ row }">
          <div class="status-cell">
            <span :class="row.status === 1 ? 'status-text status-text--on' : 'status-text status-text--off'">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </span>
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="2"
              @change="handleStatusChange(row, row.status === 1 ? 2 : 1)"
            />
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" min-width="170" />
      <el-table-column label="操作" fixed="right" width="200" align="center">
        <template #default="{ row }">
          <div class="table-ops">
            <el-button size="small" type="info" @click="goToDetail(row.userId)">用户信息</el-button>
            <el-button size="small" type="danger" @click="handleDelete(row)">删除用户</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-if="!loading && !pagedUsers.length" description="暂无用户数据" />

    <BasePagination
      :current-page="pageNum"
      :page-size="pageSize"
      :page-sizes="[10, 20, 30, 50]"
      :total="filteredUsers.length"
      @update:currentPage="pageNum = $event"
      @update:pageSize="pageSize = $event; pageNum = 1"
    />
  </el-card>
</template>

<style scoped>
.user-list-page {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 8px;
}

.panel-head strong {
  display: inline-block;
  margin-bottom: 6px;
  font-size: 16px;
  color: var(--ink);
}

.panel-head p {
  margin: 0;
  color: var(--muted);
}

.user-link {
  color: #4f7cff;
  cursor: pointer;
}

.avatar-image,
.avatar-placeholder {
  width: 42px;
  height: 42px;
  border-radius: 10px;
}

.avatar-image {
  object-fit: cover;
}

.avatar-placeholder {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: rgba(36, 48, 65, 0.06);
  color: var(--muted);
  font-size: 12px;
}

.status-cell {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}

.status-text {
  min-width: 28px;
  text-align: left;
}

.status-text--on {
  color: #13a36e;
}

.status-text--off {
  color: #d6654f;
}

@media (max-width: 900px) {
  .panel-head {
    flex-direction: column;
    align-items: stretch;
  }

  .status-cell {
    flex-direction: column;
  }
}
</style>
