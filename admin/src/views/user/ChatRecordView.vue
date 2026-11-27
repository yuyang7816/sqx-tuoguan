<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessageBox } from 'element-plus'
import BasePagination from '@/components/common/BasePagination.vue'
import { deleteChatRecordApi, getChatRecordPageApi } from '@/api/modules/chat-record'
import { getUserCenterPage } from '@/api/modules/user-center'
import { isImageUrl } from '@/utils/image'
import { confirmAction, showSuccess } from '@/utils/modal'

const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const tableData = ref([])

const detailPageNum = ref(1)
const detailPageSize = ref(10)
const detailVisible = ref(false)
const detailLoading = ref(false)
const currentSessionUser = ref('')
const currentUserId = ref('')
const detailData = ref([])

const filters = reactive({
  chatUser: '',
})

const detailFilters = reactive({
  content: '',
})

const filteredDetailRows = computed(() => {
  return detailData.value.filter((item) => {
    if (detailFilters.content.trim() && !String(item.content || '').includes(detailFilters.content.trim())) {
      return false
    }
    return true
  })
})

const pagedDetailRows = computed(() => {
  const start = (detailPageNum.value - 1) * detailPageSize.value
  return filteredDetailRows.value.slice(start, start + detailPageSize.value)
})

/** 将会话列表行映射为表格结构 */
function normalizeSessionRow(user = {}, latest = {}) {
  const prompt = latest.prompt || ''
  const answer = latest.answer || ''
  return {
    id: latest.id || latest.chatId || user.userId,
    userId: user.userId || user.id,
    chatUsers: [user.userName || user.nickName || '--'],
    avatars: [user.avatar || user.headImg || ''],
    latestContent: prompt || answer || '--',
    createTime: latest.createTime || '--',
  }
}

/** 将聊天详情映射为表格结构 */
function normalizeDetailRow(item = {}, user = {}) {
  const prompt = item.prompt || ''
  const answer = item.answer || ''
  return {
    id: item.id || item.chatId || '',
    chatUser: user.userName || user.nickName || '--',
    avatar: user.avatar || user.headImg || '',
    contentType: prompt && answer ? '问答' : (prompt ? '提问' : '回复'),
    content: [prompt, answer].filter(Boolean).join('\n') || '--',
    sendTime: item.createTime || '--',
    raw: item,
  }
}

/** 加载聊天记录列表（按用户聚合最新一条） */
async function loadData() {
  loading.value = true
  try {
    const userRes = await getUserCenterPage({
      page: pageNum.value,
      limit: pageSize.value,
      userName: filters.chatUser.trim(),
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
      const chatRes = await getChatRecordPageApi({ userId, page: 1, limit: 1 })
      const latest = (chatRes.list || [])[0]
      if (latest) {
        rows.push(normalizeSessionRow(user, latest))
      }
    }))
    rows.sort((a, b) => String(b.createTime).localeCompare(String(a.createTime)))
    tableData.value = rows
  } finally {
    loading.value = false
  }
}

async function loadDetail(userId, userName = '') {
  if (!userId) return
  detailLoading.value = true
  try {
    const userRes = await getUserCenterPage({ page: 1, limit: 1, userId })
    const user = (userRes.list || [])[0] || { userName, userId }
    const chatRes = await getChatRecordPageApi({ userId, page: 1, limit: 200 })
    detailData.value = (chatRes.list || []).map((item) => normalizeDetailRow(item, user))
  } finally {
    detailLoading.value = false
  }
}

function handleSearch() {
  pageNum.value = 1
  loadData()
}

function handleReset() {
  filters.chatUser = ''
  pageNum.value = 1
  loadData()
}

async function openDetail(row) {
  currentSessionUser.value = (row.chatUsers || []).join(' / ') || '--'
  currentUserId.value = row.userId || ''
  detailFilters.content = ''
  detailPageNum.value = 1
  detailVisible.value = true
  await loadDetail(currentUserId.value, currentSessionUser.value)
}

function handleDetailSearch() {
  detailPageNum.value = 1
}

function handleDetailReset() {
  detailFilters.content = ''
  detailPageNum.value = 1
}

function isChatImageRow(row = {}) {
  const type = String(row.contentType || '').toLowerCase()
  if (type.includes('image') || type.includes('img') || type.includes('图片')) return true
  return isImageUrl(row.content)
}

function handleView(row) {
  if (isChatImageRow(row) && row.content) {
    ElMessageBox.alert(
      `<div style="text-align:center"><img src="${row.content}" style="max-width:100%;max-height:420px;border-radius:8px" /></div>`,
      '聊天内容',
      { confirmButtonText: '关闭', dangerouslyUseHTMLString: true }
    )
    return
  }
  const content = row.content || '--'
  ElMessageBox.alert(content, '聊天内容', { confirmButtonText: '关闭' })
}

async function handleDeleteDetail(row) {
  await confirmAction('确定删除此条聊天记录吗？')
  const chatId = row.raw?.chatId || row.raw?.id || row.id
  await deleteChatRecordApi(chatId)
  showSuccess('删除成功')
  await loadDetail(currentUserId.value, currentSessionUser.value)
}

onMounted(loadData)
</script>

<template>
  <el-card shadow="never" class="page-card">
    <template #header>
      <div class="card-header">
        <strong>聊天记录</strong>
      </div>
    </template>

    <el-form :inline="true" class="search-grid" @submit.prevent>
      <el-form-item label="用户昵称">
        <el-input v-model="filters.chatUser" clearable placeholder="请输入用户昵称" @keyup.enter="handleSearch" />
      </el-form-item>
      <el-form-item>
        <el-space>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-space>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="tableData" border>
      <el-table-column prop="id" label="编号" width="88" />
      <el-table-column label="聊天用户" min-width="180">
        <template #default="{ row }">
          <div class="user-pair user-pair--text">
            <span v-for="name in row.chatUsers" :key="name" class="user-pair__name">{{ name || '--' }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="用户头像" width="140">
        <template #default="{ row }">
          <div class="user-pair">
            <el-image
              v-for="avatar in row.avatars.filter(Boolean)"
              :key="avatar"
              :src="avatar"
              class="avatar-image"
              fit="cover"
              :preview-src-list="row.avatars.filter(Boolean)"
              preview-teleported
            />
            <span v-if="!row.avatars.filter(Boolean).length">--</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="latestContent" label="最新聊天内容" min-width="260" show-overflow-tooltip>
        <template #default="{ row }">{{ row.latestContent || '--' }}</template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="180">
        <template #default="{ row }">{{ row.createTime || '--' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <div class="table-ops">
            <el-button size="small" type="info" @click="openDetail(row)">聊天详情</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-if="!loading && !tableData.length" description="暂无聊天记录" />

    <BasePagination
      :current-page="pageNum"
      :page-size="pageSize"
      :page-sizes="[10, 20, 30, 40]"
      :total="total"
      @update:currentPage="pageNum = $event; loadData()"
      @update:pageSize="pageSize = $event; pageNum = 1; loadData()"
    />

    <el-dialog v-model="detailVisible" :title="`${currentSessionUser || '--'} · 聊天详情`" width="1100px" destroy-on-close>
      <el-form :inline="true" class="search-grid" @submit.prevent>
        <el-form-item label="内容">
          <el-input v-model="detailFilters.content" clearable placeholder="请输入内容" @keyup.enter="handleDetailSearch" />
        </el-form-item>
        <el-form-item>
          <el-space>
            <el-button type="primary" @click="handleDetailSearch">查询</el-button>
            <el-button @click="handleDetailReset">重置</el-button>
          </el-space>
        </el-form-item>
      </el-form>

      <el-table v-loading="detailLoading" :data="pagedDetailRows" border>
        <el-table-column prop="id" label="编号" width="88" />
        <el-table-column prop="chatUser" label="用户昵称" width="130">
          <template #default="{ row }">{{ row.chatUser || '--' }}</template>
        </el-table-column>
        <el-table-column label="用户头像" width="100">
          <template #default="{ row }">
            <el-image v-if="row.avatar" :src="row.avatar" class="avatar-image" fit="cover" :preview-src-list="[row.avatar]" preview-teleported />
            <span v-else>--</span>
          </template>
        </el-table-column>
        <el-table-column prop="contentType" label="内容类型" width="100">
          <template #default="{ row }">{{ row.contentType || '--' }}</template>
        </el-table-column>
        <el-table-column prop="content" label="内容" min-width="260" show-overflow-tooltip>
          <template #default="{ row }">
            <el-image
              v-if="isChatImageRow(row) && row.content"
              :src="row.content"
              class="avatar-image"
              fit="cover"
              :preview-src-list="[row.content]"
              preview-teleported
            />
            <span v-else>{{ row.content || '--' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="sendTime" label="发送时间" width="180">
          <template #default="{ row }">{{ row.sendTime || '--' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <div class="table-ops">
              <el-button size="small" type="info" @click="handleView(row)">查看</el-button>
              <el-button size="small" type="danger" @click="handleDeleteDetail(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!detailLoading && !filteredDetailRows.length" description="暂无聊天详情" />

      <BasePagination
        :current-page="detailPageNum"
        :page-size="detailPageSize"
        :page-sizes="[10, 20, 30, 40]"
        :total="filteredDetailRows.length"
        @update:currentPage="detailPageNum = $event"
        @update:pageSize="detailPageSize = $event; detailPageNum = 1"
      />
    </el-dialog>
  </el-card>
</template>

<style scoped>
.avatar-image {
  width: 52px;
  height: 52px;
  border-radius: 50%;
}

.user-pair {
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-pair--text {
  flex-wrap: wrap;
}

.user-pair__name {
  padding: 4px 10px;
  border-radius: 999px;
  background: #f5f7fa;
  font-size: 13px;
}
</style>
