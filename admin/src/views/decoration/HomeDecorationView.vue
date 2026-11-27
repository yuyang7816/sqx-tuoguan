<script setup>
import { computed, reactive, ref, watch } from 'vue'
import BasePagination from '@/components/common/BasePagination.vue'
import { uploadMerchantImageApi } from '@/api/modules/merchant-center'
import {
  createDecorationApi,
  deleteDecorationApi,
  getDecorationPageApi,
  toggleDecorationStatusApi,
  updateDecorationApi,
} from '@/api/modules/decorations'
import { confirmAction, showError, showSuccess } from '@/utils/modal'
import { isAuth } from '@/utils/tool'

const TAB_CONFIG = {
  parentHome: {
    label: '家长端首页配置',
    classify: 1,
    addText: '添加配置',
    imageLabel: '图片',
    nameLabel: '名称',
    addTitle: '添加',
    editTitle: '修改',
    requireImage: true,
    showImage: true,
    showRemark: false,
    showUrl: true,
    showStatusText: true,
  },
  fourthly: {
    label: '邀请背景图',
    classify: 5,
    addText: '添加背景图',
    imageLabel: '图片',
    nameLabel: '背景图名称',
    addTitle: '添加',
    editTitle: '修改',
    requireImage: true,
    showImage: true,
    showRemark: true,
    showUrl: true,
    showStatusText: true,
    singleLimit: true,
    singleLimitMessage: '活动背景图只能添加一张',
  },
}

const activeTab = ref('parentHome')
const loading = ref(false)
const dialogVisible = ref(false)
const dialogLoading = ref(false)
const uploadLoading = ref(false)
const tableData = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const editingId = ref('')

const form = reactive({
  id: '',
  name: '',
  imageUrl: '',
  url: '',
  describes: '',
  state: '',
  sort: '',
  createTime: '',
})

const currentTabConfig = computed(() => TAB_CONFIG[activeTab.value])
const dialogTitle = computed(() => (editingId.value ? currentTabConfig.value.editTitle : currentTabConfig.value.addTitle))

function getCurrentTime() {
  const now = new Date()
  const year = now.getFullYear()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const date = String(now.getDate()).padStart(2, '0')
  const hours = String(now.getHours()).padStart(2, '0')
  const minutes = String(now.getMinutes()).padStart(2, '0')
  const seconds = String(now.getSeconds()).padStart(2, '0')
  return `${year}-${month}-${date} ${hours}:${minutes}:${seconds}`
}

function resetForm() {
  Object.assign(form, {
    id: '',
    name: '',
    imageUrl: '',
    url: '',
    describes: '',
    state: '',
    sort: '',
    createTime: '',
  })
}

function buildSubmitPayload() {
  const config = currentTabConfig.value
  return {
    id: editingId.value || undefined,
    classify: config.classify,
    imageUrl: config.showImage ? form.imageUrl : '',
    state: form.state,
    url: config.showUrl ? form.url.trim() : '',
    name: form.name.trim(),
    describes: config.showRemark ? form.describes.trim() : '',
    sort: form.sort,
    createTime: editingId.value ? getCurrentTime() : undefined,
  }
}

function normalizeRow(item = {}) {
  return {
    ...item,
    id: item.id,
    imageUrl: item.imageUrl || '',
    name: item.name || '',
    url: item.url || '',
    describes: item.describes || '',
    state: Number(item.state ?? 2),
    createTime: item.createTime || item.createdAt || '',
    sort: item.sort || '',
  }
}

async function loadData() {
  loading.value = true
  try {
    const data = await getDecorationPageApi({
      page: pageNum.value,
      limit: pageSize.value,
      classify: currentTabConfig.value.classify,
    })
    tableData.value = (data.list || []).map(normalizeRow)
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function handleTabChange() {
  pageNum.value = 1
  pageSize.value = 10
  loadData()
}

function openCreate() {
  if (currentTabConfig.value.singleLimit && tableData.value.length >= 1) {
    return showError(currentTabConfig.value.singleLimitMessage)
  }
  editingId.value = ''
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    id: row.id,
    name: row.name || '',
    imageUrl: row.imageUrl || '',
    url: row.url || '',
    describes: row.describes || '',
    state: row.state,
    sort: row.sort || '',
    createTime: row.createTime || '',
  })
  dialogVisible.value = true
}

async function handleImageUpload(option) {
  uploadLoading.value = true
  try {
    const data = await uploadMerchantImageApi(option.file)
    form.imageUrl = String(data?.url || data?.data || data?.src || data?.path || data || '')
    option.onSuccess?.(data)
  } catch (error) {
    option.onError?.(error)
  } finally {
    uploadLoading.value = false
  }
}

async function handleSubmit() {
  const config = currentTabConfig.value
  if (config.requireImage && !form.imageUrl) return showError('请上传图片')
  if (!form.name.trim()) return showError(`请输入${config.nameLabel}`)

  dialogLoading.value = true
  try {
    const payload = buildSubmitPayload()
    if (editingId.value) {
      await updateDecorationApi(payload)
    } else {
      delete payload.id
      delete payload.createTime
      await createDecorationApi(payload)
    }
    showSuccess('操作成功')
    dialogVisible.value = false
    await loadData()
  } finally {
    dialogLoading.value = false
  }
}

async function handleDelete(row) {
  await confirmAction('确定删除此条信息?')
  await deleteDecorationApi(row.id)
  if (tableData.value.length === 1 && pageNum.value > 1) {
    pageNum.value -= 1
  }
  showSuccess('删除成功')
  await loadData()
}

async function handleStatusChange(row) {
  try {
    await toggleDecorationStatusApi(row.id)
    showSuccess('操作成功')
    await loadData()
  } catch (error) {
    row.state = row.state === 1 ? 2 : 1
  }
}

function handleDialogVisible(value) {
  dialogVisible.value = value
  if (!value) {
    editingId.value = ''
    resetForm()
  }
}

watch(activeTab, handleTabChange)

loadData()
</script>

<template>
  <div class="home-decoration page-card">
    <el-card shadow="never">
      <el-tabs v-model="activeTab">
        <el-tab-pane v-for="(config, key) in TAB_CONFIG" :key="key" :label="config.label" :name="key">
          <div class="toolbar">
            <el-button type="primary" :disabled="!isAuth('bannerList:add')" @click="openCreate">{{ config.addText }}</el-button>
          </div>

          <el-table v-loading="loading" :data="tableData" border>
            <el-table-column prop="id" label="编号" width="80" />
            <el-table-column v-if="config.showImage" :label="config.imageLabel || '图片'" width="100">
              <template #default="{ row }">
                <el-image v-if="row.imageUrl" :src="row.imageUrl" class="thumb-image" :preview-src-list="[row.imageUrl]" preview-teleported />
                <span v-else>暂无图片</span>
              </template>
            </el-table-column>
            <el-table-column prop="name" :label="config.nameLabel" min-width="180" />
            <el-table-column v-if="config.showRemark" prop="describes" label="备注" min-width="160" show-overflow-tooltip />
            <el-table-column v-if="config.showUrl" prop="url" label="链接" min-width="220" show-overflow-tooltip />
            <el-table-column v-if="config.showStatusText" label="状态" width="100" align="center">
              <template #default="{ row }">
                <span v-if="row.state === 1">显示</span>
                <span v-else class="status-hidden">隐藏</span>
              </template>
            </el-table-column>
            <el-table-column label="是否启用" width="120" align="center">
              <template #default="{ row }">
                <el-switch
                  v-model="row.state"
                  :active-value="1"
                  :inactive-value="2"
                  :disabled="!isAuth('bannerList:update')"
                  @change="handleStatusChange(row)"
                />
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="创建时间" width="160" />
            <el-table-column label="操作" width="180" fixed="right" align="center">
              <template #default="{ row }">
                <div class="table-ops">
                  <el-button size="small" type="primary" :disabled="!isAuth('bannerList:update')" @click="openEdit(row)">修改</el-button>
                  <el-button size="small" type="danger" :disabled="!isAuth('bannerList:delete')" @click="handleDelete(row)">删除</el-button>
                </div>
              </template>
            </el-table-column>
          </el-table>

          <BasePagination
            :current-page="pageNum"
            :page-size="pageSize"
            :page-sizes="[10, 20, 30, 50, 100]"
            :total="total"
            @update:currentPage="pageNum = $event; loadData()"
            @update:pageSize="pageSize = $event; pageNum = 1; loadData()"
          />
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog :model-value="dialogVisible" :title="dialogTitle" width="720px" destroy-on-close @close="handleDialogVisible(false)">
      <div class="form-stack">
        <div v-if="currentTabConfig.showImage" class="form-row">
          <span class="form-label">图片</span>
          <div class="upload-row">
            <el-image v-if="form.imageUrl" :src="form.imageUrl" class="large-thumb" :preview-src-list="[form.imageUrl]" preview-teleported />
            <el-upload :show-file-list="false" :http-request="handleImageUpload">
              <el-button :loading="uploadLoading">上传</el-button>
            </el-upload>
          </div>
        </div>
        <div class="form-row">
          <span class="form-label">名称</span>
          <el-input v-model="form.name" class="dialog-field" :placeholder="`请输入${currentTabConfig.nameLabel}`" />
        </div>
        <div v-if="currentTabConfig.showUrl" class="form-row">
          <span class="form-label">链接</span>
          <el-input v-model="form.url" class="dialog-field" placeholder="请输入链接" />
        </div>
        <div v-if="currentTabConfig.showRemark" class="form-row">
          <span class="form-label">备注</span>
          <el-input v-model="form.describes" class="dialog-field" placeholder="请输入备注" />
        </div>
      </div>
      <template #footer>
        <el-button @click="handleDialogVisible(false)">取消</el-button>
        <el-button type="primary" :loading="dialogLoading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.home-decoration {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.toolbar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 16px;
}

.thumb-image {
  width: 60px;
  height: 60px;
  border-radius: 8px;
  display: block;
}

.status-hidden {
  color: var(--el-color-danger);
}

.form-stack {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.form-row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.form-label {
  width: 100px;
  line-height: 32px;
  text-align: right;
  color: var(--el-text-color-secondary);
  flex-shrink: 0;
}

.dialog-field {
  flex: 1;
}

.upload-row {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.large-thumb {
  width: 148px;
  height: 148px;
  border-radius: 10px;
}

@media (max-width: 768px) {
  .form-row {
    flex-direction: column;
  }

  .form-label {
    width: auto;
    text-align: left;
  }
}
</style>
