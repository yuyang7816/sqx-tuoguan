<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import AppDialog from '@/components/common/AppDialog.vue'
import BasePagination from '@/components/common/BasePagination.vue'
import { createCityApi, deleteCityApi, getCityPage, updateCityApi } from '@/api/modules/cities'
import { validateForm } from '@/utils/form'
import { confirmAction, showSuccess } from '@/utils/modal'
import { isAuth } from '@/utils/tool'

const loading = ref(false)
const dialogVisible = ref(false)
const dialogLoading = ref(false)
const formRef = ref()
const tableData = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const editingId = ref(0)

const initialForm = {
  cityId: 0,
  city: '',
  status: 1,
}

const form = reactive({ ...initialForm })

const rules = {
  city: [{ required: true, message: '请输入城市名', trigger: 'blur' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }],
}

function resetForm() {
  Object.assign(form, initialForm)
}

function normalizeCityRow(item = {}) {
  return {
    ...item,
    cityId: item.cityId,
    city: item.city || '',
    status: Number(item.status ?? 1),
  }
}

function buildSubmitPayload() {
  return {
    cityId: editingId.value || undefined,
    city: form.city.trim(),
    status: Number(form.status),
  }
}

async function loadData() {
  loading.value = true
  try {
    const data = await getCityPage({
      page: pageNum.value,
      limit: pageSize.value,
      city: '',
    })
    tableData.value = (data.list || []).map(normalizeCityRow)
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

async function openCreate() {
  editingId.value = 0
  resetForm()
  dialogVisible.value = true
  await nextTick()
  formRef.value?.clearValidate()
}

async function openEdit(row) {
  editingId.value = row.cityId
  Object.assign(form, {
    cityId: row.cityId,
    city: row.city,
    status: Number(row.status ?? 1),
  })
  dialogVisible.value = true
  await nextTick()
  formRef.value?.clearValidate()
}

async function handleSubmit() {
  const valid = await validateForm(formRef)
  if (!valid) return
  dialogLoading.value = true
  try {
    if (editingId.value) {
      await updateCityApi(buildSubmitPayload())
      showSuccess('城市已更新')
    } else {
      await createCityApi(buildSubmitPayload())
      showSuccess('城市已新增')
    }
    dialogVisible.value = false
    await loadData()
  } finally {
    dialogLoading.value = false
  }
}

async function handleDelete(row) {
  await confirmAction(`确定删除城市“${row.city}”吗？`)
  await deleteCityApi(row.cityId)
  if (tableData.value.length === 1 && pageNum.value > 1) {
    pageNum.value -= 1
  }
  showSuccess('删除成功')
  await loadData()
}

async function handleStatusChange(row) {
  try {
    await updateCityApi({
      cityId: row.cityId,
      city: row.city,
      status: Number(row.status),
    })
    showSuccess('状态已更新')
    await loadData()
  } catch (error) {
    row.status = row.status === 1 ? 2 : 1
  }
}

function handleDialogVisible(value) {
  dialogVisible.value = value
  if (!value) {
    editingId.value = 0
    resetForm()
  }
}

onMounted(loadData)
</script>

<template>
  <el-card shadow="never" class="page-card">
    <template #header>
      <div class="card-header">
        <strong>城市管理</strong>
        <el-button v-if="isAuth('citys:add')" type="primary" @click="openCreate">添加城市</el-button>
      </div>
    </template>

    <el-table v-loading="loading" :data="tableData" border>
      <el-table-column prop="cityId" label="编号" width="80" align="center" />
      <el-table-column prop="city" label="城市" min-width="220" />
      <el-table-column label="状态" width="120" align="center">
        <template #default="{ row }">
          <el-switch
            v-model="row.status"
            :active-value="1"
            :inactive-value="2"
            :disabled="!isAuth('citys:update')"
            inline-prompt
            active-text="开"
            inactive-text="关"
            @change="handleStatusChange(row)"
          />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="160" fixed="right" align="center">
        <template #default="{ row }">
          <div class="table-ops">
            <el-button v-if="isAuth('citys:update')" size="small" type="primary" @click="openEdit(row)">修改</el-button>
            <el-button v-if="isAuth('citys:delete')" size="small" type="danger" @click="handleDelete(row)">删除</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <BasePagination
      :current-page="pageNum"
      :page-size="pageSize"
      :page-sizes="[10, 20, 30, 40]"
      :total="total"
      @update:currentPage="pageNum = $event; loadData()"
      @update:pageSize="pageSize = $event; pageNum = 1; loadData()"
    />

    <AppDialog
      :model-value="dialogVisible"
      :title="editingId ? '修改城市' : '添加城市'"
      :loading="dialogLoading"
      width="560px"
      @update:modelValue="handleDialogVisible"
      @confirm="handleSubmit"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px">
        <el-form-item label="城市名称" prop="city">
          <el-input v-model="form.city" placeholder="请输入城市名称" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">开启</el-radio>
            <el-radio :value="2">关闭</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
    </AppDialog>
  </el-card>
</template>
