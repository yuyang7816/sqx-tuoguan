<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import PageTopbar from '@/components/common/PageTopbar.vue'
import { pageEduBusinessApi } from '@/api/modules/edu-business'
import { recordFirstPaymentApi } from '@/api/modules/hosting-payment'
import { showError, showSuccess } from '@/utils/modal'

const router = useRouter()

const submitting = ref(false)
const studentLoading = ref(false)
const packageLoading = ref(false)
const studentOptions = ref([])
const packageOptions = ref([])

const payChannelOptions = [
  { label: '线下现金', value: '线下现金' },
  { label: '线下微信', value: '线下微信' },
  { label: '线下支付宝', value: '线下支付宝' },
  { label: '银行转账', value: '银行转账' },
  { label: '其他线下', value: '其他线下' },
]

const form = reactive({
  studentId: '',
  parentPhone: '',
  parentName: '',
  parentRelation: '监护人',
  packageId: '',
  amount: null,
  discountAmount: 0,
  actualAmount: null,
  serviceStartDate: '',
  serviceEndDate: '',
  payChannel: '线下现金',
  payTime: '',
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
    studentOptions.value = (result.list || []).map((item) => ({
      label: `${item.studentName || item.name || '-'} / ${item.className || '未分班'} / ${item.parentPhone || '无手机号'}`,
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
  form.parentPhone = student.parentPhone || ''
  form.parentName = student.parentName || ''
  if (student.schoolId || student.institutionId) {
    loadPackages(student.schoolId || student.institutionId)
  }
}

function fillPackageInfo(pkg) {
  if (!pkg) {
    return
  }
  form.amount = pkg.projectPrice ?? ''
  form.title = pkg.projectName || ''
  if (pkg.durationDays && form.serviceStartDate) {
    const start = new Date(`${form.serviceStartDate}T00:00:00`)
    if (!Number.isNaN(start.getTime())) {
      // 含起止当天：共 durationDays 天
      start.setDate(start.getDate() + Number(pkg.durationDays) - 1)
      const pad = (n) => String(n).padStart(2, '0')
      form.serviceEndDate = `${start.getFullYear()}-${pad(start.getMonth() + 1)}-${pad(start.getDate())}`
    }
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
    fillPackageInfo(pkg)
  }
})

watch(() => [form.amount, form.discountAmount], recalcActualAmount)

function validateForm() {
  if (!form.studentId) {
    throw new Error('请选择学员')
  }
  if (!form.parentPhone?.trim()) {
    throw new Error('请填写家长手机号')
  }
  if (!form.packageId) {
    throw new Error('请选择服务套餐')
  }
  if (form.amount === '' || Number(form.amount) < 0) {
    throw new Error('请填写正确的应付金额')
  }
  if (!form.serviceStartDate || !form.serviceEndDate) {
    throw new Error('请填写服务起止日期')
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
      parentPhone: String(form.parentPhone).trim(),
      parentName: String(form.parentName || '').trim(),
      parentRelation: String(form.parentRelation || '监护人').trim(),
      packageId: form.packageId,
      amount: Number(form.amount),
      discountAmount: Number(form.discountAmount || 0),
      actualAmount: Number(form.actualAmount || 0),
      serviceStartDate: form.serviceStartDate,
      serviceEndDate: form.serviceEndDate,
      payChannel: form.payChannel,
      payTime: form.payTime || formatNowDateTime(),
      title: form.title || selectedPackage.value?.projectName || '',
    }
    const result = await recordFirstPaymentApi(payload)
    showSuccess(`录入成功，账单号：${result?.billNo || result?.billId || ''}`)
    router.push('/orders')
  } catch (error) {
    showError(error?.msg || error?.message || '录入失败')
  } finally {
    submitting.value = false
  }
}

function handleReset() {
  form.studentId = ''
  form.parentPhone = ''
  form.parentName = ''
  form.parentRelation = '监护人'
  form.packageId = ''
  form.amount = null
  form.discountAmount = 0
  form.actualAmount = null
  form.serviceStartDate = formatToday()
  form.serviceEndDate = ''
  form.payChannel = '线下现金'
  form.payTime = formatNowDateTime()
  form.title = ''
}

onMounted(async () => {
  form.serviceStartDate = formatToday()
  form.payTime = formatNowDateTime()
  await loadStudents()
  await loadPackages()
})
</script>

<template>
  <div class="first-payment-page">
    <PageTopbar title="首次缴费录入" @back="router.back()" />

    <el-alert
      class="hint-alert"
      type="info"
      :closable="false"
      show-icon
      title="线下已完成首次缴费后，在此录入账单与服务期。录入成功后生成托管合约。家长有账号即可登录 App，未绑孩子时在首页绑定。"
    />

    <el-card shadow="never" class="form-card">
      <el-form label-width="120px" @submit.prevent>
        <el-divider content-position="left">学员与家长</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="选择学员" required>
              <el-select
                v-model="form.studentId"
                filterable
                clearable
                placeholder="请选择学员"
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
            <el-form-item label="所在班级">
              <el-input :model-value="selectedStudent?.className || ''" disabled placeholder="选择学员后自动带出" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="家长手机号" required>
              <el-input v-model="form.parentPhone" placeholder="家长登录账号" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="家长姓名">
              <el-input v-model="form.parentName" placeholder="家长姓名" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="亲子关系">
              <el-input v-model="form.parentRelation" placeholder="如：父亲、母亲" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">账单订单</el-divider>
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
              <el-input v-model="form.title" placeholder="默认取套餐名称" />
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
            <el-form-item label="支付渠道">
              <el-select v-model="form.payChannel" style="width: 100%">
                <el-option
                  v-for="item in payChannelOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="支付时间">
              <el-date-picker
                v-model="form.payTime"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="选择支付时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">托管服务期</el-divider>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="服务开始" required>
              <el-date-picker
                v-model="form.serviceStartDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="服务开始日期"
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
                placeholder="服务结束日期"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="有效天数">
              <el-input :model-value="selectedPackage?.durationDays || ''" disabled placeholder="选择套餐后自动带出" />
            </el-form-item>
          </el-col>
        </el-row>

        <div class="form-actions">
          <el-button @click="handleReset">重置</el-button>
          <el-button type="primary" :loading="submitting" @click="handleSubmit">确认录入</el-button>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<style scoped>
.first-payment-page {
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
