<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import PageTopbar from '@/components/common/PageTopbar.vue'
import { pageEduBusinessApi } from '@/api/modules/edu-business'
import { recordRenewPaymentApi } from '@/api/modules/hosting-payment'
import { showError, showSuccess } from '@/utils/modal'

const router = useRouter()

const submitting = ref(false)
const studentLoading = ref(false)
const packageLoading = ref(false)
const studentOptions = ref([])
const packageOptions = ref([])

const form = reactive({
  studentId: '',
  packageId: '',
  amount: null,
  discountAmount: 0,
  actualAmount: null,
  serviceStartDate: '',
  serviceEndDate: '',
  deadline: '',
  title: '',
})

const selectedStudent = computed(() =>
  studentOptions.value.find((item) => item.value === form.studentId)?.raw || null,
)

const selectedPackage = computed(() =>
  packageOptions.value.find((item) => item.value === form.packageId)?.raw || null,
)

function formatNowDateTime() {
  const now = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
}

function formatToday() {
  const now = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`
}

function addDays(dateStr, days) {
  if (!dateStr) return ''
  const date = new Date(`${dateStr}T00:00:00`)
  if (Number.isNaN(date.getTime())) return ''
  date.setDate(date.getDate() + Number(days || 0))
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

function recalcActualAmount() {
  const amount = Number(form.amount || 0)
  const discount = Number(form.discountAmount || 0)
  const actual = Math.max(amount - discount, 0)
  form.actualAmount = Number.isFinite(actual) ? actual.toFixed(2) : ''
}

async function loadStudents() {
  studentLoading.value = true
  try {
    const result = await pageEduBusinessApi('students', { status: 1 }, { page: 1, limit: 500 })
    studentOptions.value = (result.list || [])
      .filter((item) => item.contractExpire)
      .map((item) => ({
        label: `${item.studentName || item.name || '-'} / ${item.className || '未分班'} / 到期 ${item.contractExpire || '--'}`,
        value: item.id,
        raw: item,
      }))
  } catch (error) {
    studentOptions.value = []
    showError(error?.msg || error?.message || '加载学员列表失败')
  } finally {
    studentLoading.value = false
  }
}

async function loadPackages(institutionId) {
  packageLoading.value = true
  try {
    const extra = institutionId ? { institutionId } : {}
    const result = await pageEduBusinessApi('services', { status: 1 }, { page: 1, limit: 200 }, extra)
    packageOptions.value = (result.list || []).map((item) => ({
      label: `${item.projectName || '-'} / ¥${item.projectPrice ?? 0}`,
      value: item.id,
      raw: item,
    }))
  } catch (error) {
    packageOptions.value = []
    showError(error?.msg || error?.message || '加载套餐列表失败')
  } finally {
    packageLoading.value = false
  }
}

function fillStudentInfo(student) {
  if (!student) {
    return
  }
  if (student.schoolId || student.institutionId) {
    loadPackages(student.schoolId || student.institutionId)
  }
  if (student.contractExpire) {
    form.serviceStartDate = addDays(student.contractExpire, 1)
  } else {
    form.serviceStartDate = formatToday()
  }
}

function fillPackageInfo(pkg) {
  if (!pkg) {
    return
  }
  form.amount = pkg.projectPrice ?? ''
  form.title = `${pkg.projectName || ''}（续费）`.trim()
  if (pkg.durationDays && form.serviceStartDate) {
    form.serviceEndDate = addDays(form.serviceStartDate, Number(pkg.durationDays) - 1)
  }
  recalcActualAmount()
}

watch(() => form.studentId, (value) => {
  const student = studentOptions.value.find((item) => item.value === value)?.raw
  fillStudentInfo(student)
})

watch(() => form.packageId, (value) => {
  const pkg = packageOptions.value.find((item) => item.value === value)?.raw
  fillPackageInfo(pkg)
})

watch(() => form.serviceStartDate, () => {
  const pkg = selectedPackage.value
  if (pkg?.durationDays && form.serviceStartDate) {
    form.serviceEndDate = addDays(form.serviceStartDate, Number(pkg.durationDays) - 1)
  }
})

watch(() => [form.amount, form.discountAmount], recalcActualAmount)

function validateForm() {
  if (!form.studentId) {
    throw new Error('请选择已有合约的学员')
  }
  if (!form.packageId) {
    throw new Error('请选择服务套餐')
  }
  if (form.amount === '' || Number(form.amount) < 0) {
    throw new Error('请填写正确的应付金额')
  }
  if (!form.serviceStartDate || !form.serviceEndDate) {
    throw new Error('请填写续费服务起止日期')
  }
  if (form.serviceEndDate < form.serviceStartDate) {
    throw new Error('服务结束日期不能早于开始日期')
  }
}

async function handleSubmit() {
  try {
    validateForm()
  } catch (error) {
    showError(error.message)
    return
  }

  submitting.value = true
  try {
    const payload = {
      studentId: form.studentId,
      packageId: form.packageId,
      amount: Number(form.amount),
      discountAmount: Number(form.discountAmount || 0),
      actualAmount: Number(form.actualAmount || 0),
      serviceStartDate: form.serviceStartDate,
      serviceEndDate: form.serviceEndDate,
      title: form.title || selectedPackage.value?.projectName || '',
    }
    if (form.deadline) {
      payload.deadline = form.deadline
    }
    const result = await recordRenewPaymentApi(payload)
    showSuccess(`续费账单已生成：${result?.billNo || result?.billId || ''}，家长可在 App 缴费中心支付`)
    router.push('/orders')
  } catch (error) {
    showError(error?.msg || error?.message || '生成失败')
  } finally {
    submitting.value = false
  }
}

function handleReset() {
  form.studentId = ''
  form.packageId = ''
  form.amount = null
  form.discountAmount = 0
  form.actualAmount = null
  form.serviceStartDate = formatToday()
  form.serviceEndDate = ''
  form.deadline = ''
  form.title = ''
}

onMounted(async () => {
  form.serviceStartDate = formatToday()
  form.deadline = formatNowDateTime()
  await loadStudents()
  await loadPackages()
})
</script>

<template>
  <div class="renew-payment-page">
    <PageTopbar title="续费账单录入" @back="router.back()" />

    <el-alert
      class="hint-alert"
      type="info"
      :closable="false"
      show-icon
      title="为已完成首次缴费的学员生成续费待缴账单。账单状态为待支付，家长在 App「缴费中心」在线支付；支付成功后自动延长托管合约。"
    />

    <el-card shadow="never" class="form-card">
      <el-form label-width="120px" @submit.prevent>
        <el-divider content-position="left">学员信息</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="选择学员" required>
              <el-select
                v-model="form.studentId"
                filterable
                clearable
                placeholder="请选择已有合约学员"
                :loading="studentLoading"
                style="width: 100%"
              >
                <el-option
                  v-for="item in studentOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="当前合约到期">
              <el-input :model-value="selectedStudent?.contractExpire || ''" disabled placeholder="选择学员后自动带出" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">续费账单</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="服务套餐" required>
              <el-select
                v-model="form.packageId"
                filterable
                clearable
                placeholder="请选择套餐"
                :loading="packageLoading"
                style="width: 100%"
              >
                <el-option
                  v-for="item in packageOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="账单标题">
              <el-input v-model="form.title" placeholder="默认取套餐名称（续费）" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="应付金额" required>
              <el-input-number v-model="form.amount" :min="0" :precision="2" :step="100" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="优惠金额">
              <el-input-number v-model="form.discountAmount" :min="0" :precision="2" :step="10" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="实付金额" required>
              <el-input-number v-model="form.actualAmount" :min="0" :precision="2" :step="100" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="缴费截止">
              <el-date-picker
                v-model="form.deadline"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="默认14天内"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">续费服务期</el-divider>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="服务开始" required>
              <el-date-picker
                v-model="form.serviceStartDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="续费开始日期"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="服务结束" required>
              <el-date-picker
                v-model="form.serviceEndDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="续费结束日期"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="套餐天数">
              <el-input :model-value="selectedPackage?.durationDays || ''" disabled placeholder="选择套餐后自动带出" />
            </el-form-item>
          </el-col>
        </el-row>

        <div class="form-actions">
          <el-button @click="handleReset">重置</el-button>
          <el-button type="primary" :loading="submitting" @click="handleSubmit">生成待缴账单</el-button>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<style scoped>
.renew-payment-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.hint-alert {
  margin-top: 4px;
}

.form-card {
  border-radius: 12px;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 8px;
}
</style>
