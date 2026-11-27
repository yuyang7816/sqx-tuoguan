<script setup>
import { computed, reactive, ref, watch } from 'vue'
import BasePagination from '@/components/common/BasePagination.vue'
import MapAddressPicker from '@/components/common/MapAddressPicker.vue'
import {
  childModuleMap,
  deleteEduBusinessApi,
  infoEduBusinessApi,
  pageEduBusinessApi,
  pageEduChildApi,
  saveEduBusinessApi,
  updateEduBusinessApi,
} from '@/api/modules/edu-business'
import { getUserCenterPage } from '@/api/modules/user-center'
import { resetHostingAccountPasswordApi } from '@/api/modules/hosting-scope'
import { getClassListApi, getGradeListApi } from '@/api/modules/hosting-org'
import { uploadMerchantImageApi } from '@/api/modules/merchant-center'
import { recordFirstPaymentApi } from '@/api/modules/hosting-payment'
import { getEduBusinessConfig } from '@/constants/edu-business-config'
import { confirmAction, showError, showSuccess } from '@/utils/modal'
import { extractUploadUrl, isAudioColumn, isImageColumn, isImageFieldKey, isImageUrl, isVideoColumn, joinImageList, mediaKind, splitImageList } from '@/utils/image'
import { formatActionLabel, resolveActionButtonType, resolveActionColumnWidth } from '@/utils/table-action'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()
const config = computed(() => getEduBusinessConfig(route.meta?.eduKey))
const currentModule = computed(() => route.meta?.eduKey || '')

const pageNum = ref(1)
const pageSize = ref(10)
const totalCount = ref(0)
const loading = ref(false)
const childLoading = ref(false)
const childTotalCount = ref(0)
const activeTab = ref('all')
const tableData = ref([])
const dialogVisible = ref(false)
const dialogMode = ref('create')
const discountDialogVisible = ref(false)
const discountForm = reactive({ id: 0, discountAmount: 0 })
const statusDialogVisible = ref(false)
const statusDialogLoading = ref(false)
const statusForm = reactive({ id: 0, status: '', remark: '' })
const previewVisible = ref(false)
const previewTitle = ref('')
const previewRows = ref([])
const previewChildren = ref([])
const imageUploadLoading = ref(false)
const userPickerVisible = ref(false)
const userPickerLoading = ref(false)
const childDialogVisible = ref(false)
const childDialogMode = ref('')
const childDialogConfig = ref(null)
const childDialogTitle = ref('')
const childDialogSchoolName = ref('')
const childDialogModule = ref('')
const childDialogStack = ref([])
const childPageNum = ref(1)
const childPageSize = ref(10)
const childTableData = ref([])
const schoolOptions = ref([])
const schoolOptionsLoading = ref(false)
const gradeOptions = ref([])
const gradeOptionsLoading = ref(false)
const classOptions = ref([])
const classOptionsLoading = ref(false)
const studentSelectOptions = ref([])
const studentSelectLoading = ref(false)
const packageSelectOptions = ref([])
const packageSelectLoading = ref(false)
const orgModules = ['teachers', 'students', 'classes', 'grades', 'parents', 'services']
const userPickerData = ref([])
const formModel = reactive({})
const filters = reactive({})
const childFilters = reactive({})
const childFormModel = reactive({})
const childParentRow = ref(null)
const childActionName = ref('')
const userPickerFilters = reactive({
  userName: '',
  phone: '',
})

const visibleFormFields = computed(() => {
  return (config.value?.formFields || []).filter((field) => {
    if (dialogMode.value === 'create' && field.editOnly) return false
    if (dialogMode.value === 'edit' && field.createOnly) return false
    return true
  })
})

const dialogWidth = computed(() => {
  if (currentModule.value === 'schools') return '920px'
  if (currentModule.value === 'parents' && dialogMode.value === 'create') return '820px'
  return '680px'
})

/** 每次打开弹窗刷新地图选点组件，保证一进来就展示并自动定位 */
const mapPickerKey = ref(0)

function pad2(value) {
  return `${value}`.padStart(2, '0')
}

function formatToday() {
  const now = new Date()
  return `${now.getFullYear()}-${pad2(now.getMonth() + 1)}-${pad2(now.getDate())}`
}

function formatNowDateTime() {
  const now = new Date()
  return `${now.getFullYear()}-${pad2(now.getMonth() + 1)}-${pad2(now.getDate())} ${pad2(now.getHours())}:${pad2(now.getMinutes())}:${pad2(now.getSeconds())}`
}

function addDaysToDate(dateText, days) {
  if (!dateText || days == null || days === '') return ''
  const start = new Date(`${dateText}T00:00:00`)
  if (Number.isNaN(start.getTime())) return ''
  start.setDate(start.getDate() + Number(days))
  return `${start.getFullYear()}-${pad2(start.getMonth() + 1)}-${pad2(start.getDate())}`
}

/** 按套餐有效天数计算结束日（含起止当天，共 durationDays 天） */
function calcServiceEndDate(startDate, durationDays) {
  const days = Number(durationDays)
  if (!startDate || !Number.isFinite(days) || days <= 0) return ''
  return addDaysToDate(startDate, days - 1)
}

const PERIOD_DURATION_HINT = {
  周: 7,
  月: 30,
  学期: 180,
  年: 365,
}

function recalcParentPaymentActual() {
  const amount = Number(formModel.amount || 0)
  const discount = Number(formModel.discountAmount || 0)
  const actual = Math.max(amount - discount, 0)
  formModel.actualAmount = Number.isFinite(actual) ? Number(actual.toFixed(2)) : 0
}

function normalizeOption(option) {
  return typeof option === 'object' ? option : { label: option, value: option }
}

function isTeacherSchoolField(field) {
  return orgModules.includes(currentModule.value) && field?.prop === 'schoolId'
}

function isGradeField(field) {
  return field?.type === 'gradeSelect' || field?.type === 'gradeMultiSelect' || field?.prop === 'gradeId' || field?.prop === 'gradeIds'
}

function isClassField(field) {
  return field?.type === 'classSelect' || field?.type === 'classMultiSelect' || field?.prop === 'classId' || field?.prop === 'classIds'
}

function isMultiSelectField(field) {
  return field?.type === 'gradeMultiSelect' || field?.type === 'classMultiSelect'
}

function currentFormModel() {
  return childDialogMode.value ? childFormModel : formModel
}

function isImageUploadField(field) {
  return field?.type === 'image-upload'
}

function isMediaUploadField(field) {
  return field?.type === 'media-upload'
}

function mediaUrlsOf(value) {
  return splitImageList(value)
}

function mediaPreviewLabel(url) {
  const kind = mediaKind(url)
  if (kind === 'image') return '图片'
  if (kind === 'audio') return '音频'
  if (kind === 'video') return '视频'
  return '文件'
}

function removeMediaUrl(model, fieldProp, url) {
  const next = mediaUrlsOf(model[fieldProp]).filter((item) => item !== url)
  model[fieldProp] = joinImageList(next)
}

function firstMediaUrl(value) {
  return mediaUrlsOf(value)[0] || ''
}

function imagePreviewList(value) {
  return mediaUrlsOf(value).filter((item) => isImageUrl(item) || mediaKind(item) === 'image')
}

function normalizeTeacherBirthDate(value) {
  if (!value) {
    return ''
  }
  const raw = String(value)
  if (/^\d{4}-\d{2}$/.test(raw)) {
    return `${raw}-01`
  }
  if (/^\d{4}-\d{2}-\d{2}$/.test(raw)) {
    return raw
  }
  return raw
}

function buildUserPickerQueryParams() {
  const params = {
    page: 1,
    limit: 200,
    userName: userPickerFilters.userName.trim(),
    phone: userPickerFilters.phone.trim(),
  }
  Object.keys(params).forEach((key) => {
    if (params[key] === '' || params[key] === null || typeof params[key] === 'undefined') {
      delete params[key]
    }
  })
  return params
}

async function loadUserPickerData() {
  userPickerLoading.value = true
  try {
    const result = await getUserCenterPage(buildUserPickerQueryParams())
    userPickerData.value = result.list || []
  } catch (error) {
    userPickerData.value = []
    showError(error?.msg || error?.message || '加载用户列表失败', error)
  } finally {
    userPickerLoading.value = false
  }
}

function openGroupUserPicker() {
  userPickerFilters.userName = ''
  userPickerFilters.phone = ''
  userPickerVisible.value = true
  loadUserPickerData()
}

function handleUserPickerSearch() {
  loadUserPickerData()
}

function handleUserPickerReset() {
  userPickerFilters.userName = ''
  userPickerFilters.phone = ''
  loadUserPickerData()
}

function selectGroupUser(row) {
  childFormModel.userNickname = row.userName || row.userNickname || ''
  childFormModel.userAvatar = row.avatar || row.userAvatar || ''
  childFormModel.userId = row.userId || row.id || ''
  userPickerVisible.value = false
}

function getFieldOptions(field) {
  if (isTeacherSchoolField(field)) {
    return schoolOptions.value
  }
  if (isGradeField(field)) {
    return gradeOptions.value
  }
  if (isClassField(field)) {
    return classOptions.value
  }
  return field.options || []
}

function resolveInstitutionId(model = currentFormModel()) {
  return model.schoolId || undefined
}

function resolveGradeId(model = currentFormModel()) {
  return model.gradeId || undefined
}

function resolveGradeIds(model = currentFormModel()) {
  const value = model.gradeIds
  if (Array.isArray(value)) {
    return value.filter((item) => item !== '' && item !== null && typeof item !== 'undefined')
  }
  if (model.gradeId) {
    return [model.gradeId]
  }
  return []
}

function findSchoolIdByName(name) {
  const matched = schoolOptions.value.find((item) => item.label === name)
  return matched?.value ?? ''
}

async function loadGradeOptions(institutionId) {
  gradeOptionsLoading.value = true
  try {
    const list = await getGradeListApi({
      institutionId: institutionId || undefined,
    })
    gradeOptions.value = (list || []).map((item) => ({
      label: item.gradeName || item.name,
      value: item.id || item.gradeId,
      raw: item,
    }))
  } catch (error) {
    gradeOptions.value = []
    showError(error?.msg || error?.message || '加载年级列表失败', error)
  } finally {
    gradeOptionsLoading.value = false
  }
}

async function loadClassOptions(institutionId, gradeId) {
  classOptionsLoading.value = true
  try {
    const list = await getClassListApi({
      institutionId: institutionId || undefined,
      gradeId: gradeId || undefined,
    })
    classOptions.value = (list || []).map((item) => ({
      label: item.className || item.name,
      value: item.id || item.classId,
      raw: item,
    }))
  } catch (error) {
    classOptions.value = []
    showError(error?.msg || error?.message || '加载班级列表失败', error)
  } finally {
    classOptionsLoading.value = false
  }
}

async function loadClassOptionsByGrades(institutionId, gradeIds = []) {
  classOptionsLoading.value = true
  try {
    const ids = Array.isArray(gradeIds) ? gradeIds.filter(Boolean) : []
    if (!ids.length) {
      classOptions.value = []
      return
    }
    const resultLists = await Promise.all(ids.map((gradeId) => getClassListApi({
      institutionId: institutionId || undefined,
      gradeId,
    })))
    const merged = new Map()
    resultLists.flat().forEach((item) => {
      const value = item.id || item.classId
      if (!merged.has(value)) {
        merged.set(value, {
          label: item.className || item.name,
          value,
          raw: item,
        })
      }
    })
    classOptions.value = Array.from(merged.values())
  } catch (error) {
    classOptions.value = []
    showError(error?.msg || error?.message || '加载班级列表失败', error)
  } finally {
    classOptionsLoading.value = false
  }
}

async function loadOrgOptionsForModel(model = formModel) {
  const institutionId = resolveInstitutionId(model)
  const gradeIds = resolveGradeIds(model)
  const gradeId = resolveGradeId(model)
  if (currentModule.value === 'teachers' && gradeIds.length) {
    await Promise.all([
      loadSchoolOptions(),
      loadGradeOptions(institutionId),
      loadClassOptionsByGrades(institutionId, gradeIds),
    ])
    return
  }
  await Promise.all([
    loadSchoolOptions(),
    loadGradeOptions(institutionId),
    loadClassOptions(institutionId, gradeId),
  ])
}

async function handleImageUpload(option, model, fieldProp) {
  imageUploadLoading.value = true
  try {
    const data = await uploadMerchantImageApi(option.file)
    const imageUrl = extractUploadUrl(data)
    if (!imageUrl) {
      throw new Error('未获取到图片地址')
    }
    model[fieldProp] = imageUrl
    option.onSuccess?.(data)
    showSuccess('图片上传成功')
  } catch (error) {
    option.onError?.(error)
    showError(error?.message || '图片上传失败', error)
  } finally {
    imageUploadLoading.value = false
  }
}

async function handleMediaUpload(option, model, field, fieldProp) {
  imageUploadLoading.value = true
  try {
    const data = await uploadMerchantImageApi(option.file)
    const fileUrl = extractUploadUrl(data)
    if (!fileUrl) {
      throw new Error('未获取到文件地址')
    }
    const multiple = field?.multiple !== false
    if (multiple) {
      const next = mediaUrlsOf(model[fieldProp])
      if (!next.includes(fileUrl)) {
        next.push(fileUrl)
      }
      model[fieldProp] = joinImageList(next)
    } else {
      model[fieldProp] = fileUrl
    }
    option.onSuccess?.(data)
    showSuccess('上传成功')
  } catch (error) {
    option.onError?.(error)
    showError(error?.message || '上传失败', error)
  } finally {
    imageUploadLoading.value = false
  }
}

async function loadStudentSelectOptions() {
  studentSelectLoading.value = true
  try {
    const result = await pageEduBusinessApi('students', { status: 1 }, { page: 1, limit: 500 })
    studentSelectOptions.value = (result.list || []).map((item) => ({
      label: `${item.studentName || item.name || '-'} / ${item.className || '未分班'} / ${item.parentPhone || '无手机号'}`,
      value: item.id,
      raw: item,
    }))
  } catch (error) {
    studentSelectOptions.value = []
    showError(error?.msg || error?.message || '加载学员列表失败', error)
  } finally {
    studentSelectLoading.value = false
  }
}

async function loadPackageSelectOptions(institutionId) {
  packageSelectLoading.value = true
  try {
    if (!institutionId) {
      packageSelectOptions.value = []
      return
    }
    const result = await pageEduBusinessApi('services', { status: 1 }, { page: 1, limit: 200 }, { institutionId, schoolId: institutionId })
    packageSelectOptions.value = (result.list || []).map((item) => ({
      label: `${item.projectName || '-'} / ¥${item.projectPrice ?? 0}${item.durationDays ? ` / ${item.durationDays}天` : ''}`,
      value: item.id,
      raw: item,
    }))
  } catch (error) {
    packageSelectOptions.value = []
    showError(error?.msg || error?.message || '加载套餐列表失败', error)
  } finally {
    packageSelectLoading.value = false
  }
}

async function resolveLinkStudentByPhone(phone, schoolId) {
  const trimmed = String(phone || '').trim()
  if (!trimmed) return null
  const filters = { phone: trimmed, status: 1 }
  const { list } = await pageEduBusinessApi('students', filters, { page: 1, limit: 20 })
  const matched = (list || []).filter((item) => {
    if (!schoolId) return true
    return String(item.schoolId || item.institutionId || '') === String(schoolId)
  })
  if (!matched.length) {
    throw new Error(schoolId ? `未在该学校下找到手机号为 ${trimmed} 的学员` : `未找到手机号为 ${trimmed} 的学员`)
  }
  return matched[0]
}
function applyParentPackageInfo(packageId) {
  const pkg = packageSelectOptions.value.find((item) => item.value === packageId)?.raw
  if (!pkg) return
  formModel.amount = pkg.projectPrice == null ? formModel.amount : Number(pkg.projectPrice)
  if (!formModel.serviceStartDate) {
    formModel.serviceStartDate = formatToday()
  }
  if (pkg.durationDays && formModel.serviceStartDate) {
    formModel.serviceEndDate = calcServiceEndDate(formModel.serviceStartDate, pkg.durationDays)
  }
  if (!formModel.payChannel) {
    formModel.payChannel = '线下现金'
  }
  if (!formModel.payTime) {
    formModel.payTime = formatNowDateTime()
  }
  if (formModel.discountAmount === '' || formModel.discountAmount === null || typeof formModel.discountAmount === 'undefined') {
    formModel.discountAmount = 0
  }
  recalcParentPaymentActual()
}

async function loadSchoolOptions() {
  if (!orgModules.includes(currentModule.value)) {
    schoolOptions.value = []
    return
  }
  schoolOptionsLoading.value = true
  try {
    const result = await pageEduBusinessApi('schools', {}, { page: 1, limit: 200 })
    schoolOptions.value = (result.list || []).map((item) => ({
      label: item.schoolName,
      value: item.id,
      raw: item,
    }))
  } catch (error) {
    schoolOptions.value = []
    showError(error?.msg || error?.message || '加载学校列表失败', error)
  } finally {
    schoolOptionsLoading.value = false
  }
}

function buildListFilters() {
  const payload = { ...filters }
  const currentTab = config.value?.tabs?.find((item) => item.key === activeTab.value)
  if (currentTab?.filter) {
    Object.assign(payload, currentTab.filter)
  }
  return payload
}

function parentRowHasChildren(row = {}) {
  if (Array.isArray(row.children) && row.children.length) return true
  if (Number(row.childrenCount) > 0) return true
  const text = String(row.childrenText || '').trim()
  return Boolean(text && text !== '-' && text !== '暂无')
}

function applyChildrenToParentRow(row, children = []) {
  const list = Array.isArray(children) ? children : []
  row.children = list
  row.childrenCount = list.length
  row.childrenText = list.map((item) => item.studentName).filter(Boolean).join('、') || '暂无'
  return row
}

async function loadParentChildrenBrief(parentRow) {
  if (!parentRow?.id && !parentRow?.parentId) return []
  const { list } = await pageEduChildApi(
    'parents',
    'children',
    parentRow,
    {},
    { page: 1, limit: 200 },
  )
  return Array.isArray(list) ? list : []
}

/** 孩子列表接口已有数据时，补齐关联孩子/孩子数（与详情汇总字段对齐） */
async function enrichParentChildrenRows(rows = []) {
  const pending = (rows || []).filter((row) => !parentRowHasChildren(row))
  const concurrency = 3
  for (let i = 0; i < pending.length; i += concurrency) {
    const chunk = pending.slice(i, i + concurrency)
    await Promise.all(chunk.map(async (row) => {
      try {
        applyChildrenToParentRow(row, await loadParentChildrenBrief(row))
      } catch (_) {
        if (row.childrenCount == null) row.childrenCount = 0
        if (!row.childrenText) row.childrenText = '暂无'
      }
    }))
  }
  return rows
}

async function loadTableData() {
  if (!currentModule.value) {
    tableData.value = []
    totalCount.value = 0
    return
  }
  const requestId = ++listRequestSeq
  loading.value = true
  try {
    const result = await pageEduBusinessApi(
      currentModule.value,
      buildListFilters(),
      { page: pageNum.value, limit: pageSize.value },
    )
    if (requestId !== listRequestSeq) {
      return
    }
    const rows = (result.list || []).map((item) => ({ ...item }))
    if (currentModule.value === 'parents') {
      await enrichParentChildrenRows(rows)
      if (requestId !== listRequestSeq) {
        return
      }
    }
    tableData.value = rows
    totalCount.value = result.total || 0
  } catch (error) {
    if (requestId !== listRequestSeq) {
      return
    }
    showError(error?.msg || error?.message || '加载列表失败', error)
    tableData.value = []
    totalCount.value = 0
  } finally {
    if (requestId === listRequestSeq) {
      loading.value = false
    }
  }
}

async function loadChildTableData() {
  if (!childDialogConfig.value || !childParentRow.value || !childActionName.value) {
    return
  }
  const requestId = ++childListRequestSeq
  childLoading.value = true
  try {
    const childModule = childModuleMap[childActionName.value]
    const result = await pageEduChildApi(
      childDialogModule.value || currentModule.value,
      childModule,
      childParentRow.value,
      childFilters,
      { page: childPageNum.value, limit: childPageSize.value },
      childDialogConfig.value?.relationFilters || [],
    )
    if (requestId !== childListRequestSeq) {
      return
    }
    childTableData.value = (result.list || []).map((item) => ({ ...item }))
    childTotalCount.value = result.total || 0
  } catch (error) {
    if (requestId !== childListRequestSeq) {
      return
    }
    showError(error?.msg || error?.message || '加载子列表失败', error)
    childTableData.value = []
    childTotalCount.value = 0
  } finally {
    if (requestId === childListRequestSeq) {
      childLoading.value = false
    }
  }
}

let suppressListReload = false
let listRequestSeq = 0
let childListRequestSeq = 0

function initState() {
  suppressListReload = true
  pageNum.value = 1
  pageSize.value = 10
  totalCount.value = 0
  activeTab.value = config.value?.tabs?.[0]?.key || 'all'
  Object.keys(filters).forEach((key) => delete filters[key])
  ;(config.value?.filters || []).forEach((item) => {
    filters[item.prop] = item.type === 'daterange' ? [] : ''
  })
  closeChildDialog()
  suppressListReload = false
  loadSchoolOptions()
  if (['classes', 'grades'].includes(currentModule.value)) {
    loadGradeOptions()
  }
  loadTableData()
}

watch(() => route.meta?.eduKey, initState, { immediate: true })
watch([pageNum, pageSize], () => {
  if (suppressListReload) return
  loadTableData()
})
watch(activeTab, () => {
  if (suppressListReload) return
  if (pageNum.value !== 1) {
    // 重置页码时由 pageNum watch 触发加载，避免重复请求
    pageNum.value = 1
    return
  }
  loadTableData()
})
watch([childPageNum, childPageSize], () => {
  loadChildTableData()
})
watch(() => formModel.schoolId, (schoolId) => {
  if (currentModule.value === 'parents' && dialogMode.value === 'create' && dialogVisible.value) {
    loadPackageSelectOptions(schoolId || undefined)
    formModel.packageId = undefined
    formModel.packageQuantity = formModel.packageQuantity || 1
    return
  }
  if (!orgModules.includes(currentModule.value) || !dialogVisible.value) {
    return
  }
  loadGradeOptions(schoolId || undefined)
  if (currentModule.value === 'teachers') {
    loadClassOptionsByGrades(schoolId || undefined, formModel.gradeIds || [])
    if (dialogMode.value !== 'edit') {
      formModel.gradeIds = []
      formModel.classIds = []
    }
    return
  }
  loadClassOptions(schoolId || undefined, formModel.gradeId || undefined)
  if (dialogMode.value !== 'edit') {
    formModel.gradeId = undefined
    formModel.classId = undefined
  }
})
watch(() => formModel.gradeId, (gradeId) => {
  if (!orgModules.includes(currentModule.value) || !dialogVisible.value || currentModule.value === 'teachers') {
    return
  }
  loadClassOptions(formModel.schoolId || undefined, gradeId || undefined)
  if (dialogMode.value !== 'edit') {
    formModel.classId = undefined
  }
})
watch(() => formModel.gradeIds, (gradeIds) => {
  if (currentModule.value !== 'teachers' || !dialogVisible.value) {
    return
  }
  loadClassOptionsByGrades(formModel.schoolId || undefined, gradeIds || [])
  if (dialogMode.value !== 'edit') {
    formModel.classIds = []
  }
}, { deep: true })
watch(() => formModel.packageId, (packageId) => {
  if (currentModule.value !== 'parents' || dialogMode.value !== 'create' || !dialogVisible.value || !packageId) {
    return
  }
  applyParentPackageInfo(packageId)
})
watch(() => formModel.serviceStartDate, () => {
  if (currentModule.value !== 'parents' || dialogMode.value !== 'create' || !dialogVisible.value) {
    return
  }
  if (formModel.packageId) {
    applyParentPackageInfo(formModel.packageId)
  }
})
watch(() => formModel.periodLabel, (periodLabel) => {
  if (currentModule.value !== 'services' || !dialogVisible.value) {
    return
  }
  const hint = PERIOD_DURATION_HINT[periodLabel]
  if (!hint) {
    return
  }
  const current = Number(formModel.durationDays)
  // 空值或仍是其它周期建议值时，随周期自动带出，避免手填脏数据
  if (!current || Object.values(PERIOD_DURATION_HINT).includes(current)) {
    formModel.durationDays = hint
  }
})
watch(() => childFormModel.periodLabel, (periodLabel) => {
  if (!childDialogVisible.value || childModuleMap[childActionName.value] !== 'services') {
    return
  }
  const hint = PERIOD_DURATION_HINT[periodLabel]
  if (!hint) {
    return
  }
  const current = Number(childFormModel.durationDays)
  if (!current || Object.values(PERIOD_DURATION_HINT).includes(current)) {
    childFormModel.durationDays = hint
  }
})
watch(() => [formModel.amount, formModel.discountAmount], () => {
  if (currentModule.value !== 'parents' || dialogMode.value !== 'create' || !dialogVisible.value) {
    return
  }
  recalcParentPaymentActual()
})
watch(() => childFormModel.schoolId, (schoolId) => {
  if (!childDialogMode.value) {
    return
  }
  loadGradeOptions(schoolId || undefined)
  loadClassOptions(schoolId || undefined, childFormModel.gradeId || undefined)
  if (childDialogMode.value === 'create') {
    childFormModel.gradeId = ''
    childFormModel.classId = ''
  }
})
watch(() => childFormModel.gradeId, (gradeId) => {
  if (!childDialogMode.value) {
    return
  }
  loadClassOptions(childFormModel.schoolId || undefined, gradeId || undefined)
  if (childDialogMode.value === 'create') {
    childFormModel.classId = ''
  }
})

const pagedRows = computed(() => tableData.value)
const childPagedRows = computed(() => childTableData.value)

function handleSearch() {
  pageNum.value = 1
  loadTableData()
}

function handleReset() {
  ;(config.value?.filters || []).forEach((item) => {
    filters[item.prop] = item.type === 'daterange' ? [] : ''
  })
  pageNum.value = 1
  loadTableData()
}

function handleChildSearch() {
  childPageNum.value = 1
  loadChildTableData()
}

function handleChildReset() {
  ;(childDialogConfig.value?.filters || []).forEach((item) => {
    childFilters[item.prop] = item.type === 'daterange' ? [] : ''
  })
  childPageNum.value = 1
  loadChildTableData()
}

function formatMoney(value) {
  return Number(value || 0).toFixed(2)
}

function statusText(value) {
  return Number(value) === 1 ? '启用' : '停用'
}

function formatSex(value) {
  if (Number(value) === 1) return '男'
  if (Number(value) === 2) return '女'
  return '-'
}

function parseMeasureValue(value, unit) {
  if (value === '' || value === null || typeof value === 'undefined') {
    return ''
  }
  const raw = String(value).replace(new RegExp(`${unit}$`), '').trim()
  const num = Number(raw)
  return Number.isNaN(num) ? '' : num
}

function isStudentField(field) {
  return field?.prop === 'sex' || field?.prop === 'height' || field?.prop === 'weight'
}

function normalizeStudentFieldValue(field, row, mode) {
  if (mode !== 'edit') {
    if (field.type === 'number') {
      return field.prop === 'points' ? 0 : undefined
    }
    return ''
  }
  if (field.prop === 'sex') {
    return row?.sex ?? ''
  }
  if (field.prop === 'height') {
    return parseMeasureValue(row?.height, 'cm')
  }
  if (field.prop === 'weight') {
    return parseMeasureValue(row?.weight, 'kg')
  }
  if (field.type === 'number') {
    const value = row?.[field.prop]
    return value === '' || value === null || typeof value === 'undefined' ? undefined : Number(value)
  }
  return row?.[field.prop] ?? ''
}

function tagType(value) {
  if (['已签到', '已接走', '已通过', '已离校'].includes(value)) return 'success'
  if (['请假', '请假中', '病假', '待接送', '待审批', '待签到'].includes(value)) return 'warning'
  if (['已拒绝', '异常', '已驳回', '缺勤'].includes(value)) return 'danger'
  return 'info'
}

function formatTodayYmd() {
  const today = new Date()
  const y = today.getFullYear()
  const m = String(today.getMonth() + 1).padStart(2, '0')
  const d = String(today.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

function isAttendanceToday(row) {
  if (row?.operableToday === true) return true
  if (row?.operableToday === false) return false
  const date = String(row?.attendanceDate || '').slice(0, 10)
  return !!date && date === formatTodayYmd()
}

function attendanceStatusCode(row) {
  if (row?.statusCode != null && row?.statusCode !== '') {
    return Number(row.statusCode)
  }
  const map = {
    待签到: 1,
    已签到: 2,
    已离校: 3,
    请假: 4,
    请假中: 4,
    病假: 5,
    缺勤: 6,
    异常: 7,
  }
  return map[row?.status] ?? 0
}

function canAttendanceCancel(row) {
  return isAttendanceToday(row) && attendanceStatusCode(row) === 2
}

function canAttendanceCheckIn(row) {
  if (!isAttendanceToday(row)) return false
  return [1, 4, 5, 6, 7].includes(attendanceStatusCode(row))
}

function canAttendanceLeave(row) {
  if (!isAttendanceToday(row)) return false
  return [1, 6, 7].includes(attendanceStatusCode(row))
}

function canAttendanceModify(row) {
  return isAttendanceToday(row)
}

function isAttendanceActionDisabled(action, row) {
  if (currentModule.value !== 'attendance') return false
  if (action === '取消签到') return !canAttendanceCancel(row)
  if (action === '签到') return !canAttendanceCheckIn(row)
  if (action === '请假') return !canAttendanceLeave(row)
  if (action === '修改状态') return !canAttendanceModify(row)
  return false
}

function attendanceActionDisabledTip(action, row) {
  if (currentModule.value !== 'attendance' || isAttendanceToday(row)) {
    return ''
  }
  return '仅当天考勤可操作'
}

function parentCreateHasPayment() {
  return !!formModel.packageId
}

function buildPreviewItem(label, value) {
  if (value === '-' || value === '' || value === null || typeof value === 'undefined') {
    return {
      label,
      value: value ?? '-',
      isImage: false,
      isMedia: false,
      images: [],
      mediaList: [],
    }
  }
  const list = splitImageList(value)
  const images = list.filter((item) => isImageUrl(item) || mediaKind(item) === 'image')
  const audios = list.filter((item) => mediaKind(item) === 'audio')
  const videos = list.filter((item) => mediaKind(item) === 'video')
  const labelText = String(label || '')
  const forceImage = /图片|头像|封面|照片/.test(labelText) || isImageFieldKey(labelText)
  const forceAudio = /音频|语音/.test(labelText)
  const forceVideo = /视频/.test(labelText)
  const forceMedia = /附件/.test(labelText)
  const showAsImage = images.length > 0 && (forceImage || (images.length === list.length && list.length > 0 && !forceAudio && !forceVideo))
  const showAsMedia = !showAsImage && (
    forceAudio || forceVideo || forceMedia
    || audios.length > 0 || videos.length > 0
  ) && list.length > 0
  return {
    label,
    value: value ?? '-',
    isImage: showAsImage,
    isMedia: showAsMedia,
    images: showAsImage ? images : [],
    mediaList: showAsMedia ? list : [],
  }
}

/** 预览中隐藏的技术字段：各类 id、内部字段 */
function isHiddenPreviewKey(key = '') {
  const k = String(key || '').trim()
  if (!k) return true
  if (k.startsWith('__')) return true
  if (k === 'id') return true
  if (/Id$/i.test(k) || /_id$/i.test(k)) return true
  return false
}

function resolvePreviewColumns(preferredColumns) {
  if (Array.isArray(preferredColumns) && preferredColumns.length) {
    return preferredColumns
  }
  if (childDialogVisible.value && Array.isArray(childDialogConfig.value?.columns) && childDialogConfig.value.columns.length) {
    return childDialogConfig.value.columns
  }
  return config.value?.columns || []
}

function formatPreviewCellValue(column, row) {
  const prop = column?.prop
  let value = row?.[prop]
  if (column?.type === 'money') {
    return formatMoney(value)
  }
  if (column?.type === 'sex') {
    return formatSex(value)
  }
  if (column?.type === 'status') {
    return statusText(value)
  }
  if ((column?.type === 'image' || isImageColumn(column)) && (row?.imageUrls || row?.attachmentImageUrls)) {
    return row.imageUrls || row.attachmentImageUrls || value
  }
  return displayPreviewValue(prop, value)
}

/**
 * 按中文列配置渲染查看弹窗，不展示 id，不展示英文字段名。
 */
function renderSchemaPreview(row, title, preferredColumns) {
  const columns = resolvePreviewColumns(preferredColumns)
    .filter((column) => column?.prop && column?.label && !isHiddenPreviewKey(column.prop))
  previewTitle.value = title || config.value?.title || '详情'
  previewChildren.value = []
  if (!columns.length) {
    // 兜底：仍避免英文 key，只展示有中文映射的常见字段
    previewRows.value = Object.entries(COMMON_PREVIEW_LABELS)
      .filter(([key]) => !isHiddenPreviewKey(key))
      .filter(([key]) => row?.[key] !== '' && row?.[key] !== null && typeof row?.[key] !== 'undefined')
      .map(([key, label]) => buildPreviewItem(label, displayPreviewValue(key, row[key])))
  } else {
    previewRows.value = columns.map((column) => buildPreviewItem(column.label, formatPreviewCellValue(column, row)))
  }
  previewVisible.value = true
}

/** @deprecated 保留别名，统一走中文列预览 */
function renderPreview(row, action) {
  renderSchemaPreview(row, `${config.value?.title || ''} · ${action || '详情'}`)
}

const COMMON_PREVIEW_LABELS = {
  studentName: '学员姓名',
  parentName: '家长姓名',
  teacherName: '教师名称',
  schoolName: '学校名称',
  className: '班级名称',
  gradeName: '年级',
  avatar: '头像',
  phone: '手机号',
  content: '内容',
  title: '标题',
  subject: '科目',
  submitTime: '提交时间',
  createdAt: '创建时间',
  status: '状态',
  answerType: '提交形式',
  imageUrl: '图片',
  imageUrls: '图片',
  videoUrl: '视频',
  audioUrl: '音频',
  correctStatusText: '订正状态',
  retryCount: '重练次数',
  reviewComment: '批改评语',
  reviewTime: '批改时间',
}

const TEACHER_PREVIEW_FIELDS = [
  ['teacherName', '教师名称'],
  ['schoolName', '学校名称'],
  ['gradeName', '绑定年级'],
  ['className', '绑定班级'],
  ['phone', '手机号'],
  ['jobNo', '工号'],
  ['teacherType', '教师类型'],
  ['gender', '性别'],
  ['status', '状态'],
  ['avatar', '头像'],
  ['createdAt', '创建时间'],
]

const PARENT_PREVIEW_FIELDS = [
  ['parentName', '家长名称'],
  ['phone', '手机号'],
  ['points', '积分'],
  ['childrenCount', '关联孩子数'],
  ['childrenText', '孩子姓名'],
  ['avatar', '头像'],
  ['createdAt', '创建时间'],
]

const STUDENT_PREVIEW_FIELDS = [
  ['studentName', '学员名称'],
  ['schoolName', '学校名称'],
  ['gradeName', '年级'],
  ['className', '所在班级'],
  ['teacherName', '任课教师'],
  ['sex', '性别'],
  ['parentName', '家长姓名'],
  ['parentPhone', '家长手机号'],
  ['allergyHistory', '过敏史'],
  ['healthNote', '特殊禁忌'],
  ['packageName', '当前套餐'],
  ['contractExpire', '合约到期'],
  ['studentNo', '学籍号'],
  ['points', '积分'],
  ['height', '身高'],
  ['weight', '体重'],
  ['avatar', '学员头像'],
  ['status', '状态'],
  ['createdAt', '创建时间'],
]

const HOMEWORK_SUBMITTED_PREVIEW_FIELDS = [
  ['studentName', '学员姓名'],
  ['answerType', '提交形式'],
  ['content', '文本内容'],
  ['imageUrls', '提交图片'],
  ['videoUrl', '提交视频'],
  ['audioUrl', '提交音频'],
  ['submitTime', '提交时间'],
]

const HOMEWORK_PENDING_PREVIEW_FIELDS = [
  ['studentName', '学员姓名'],
  ['avatar', '学员头像'],
]

const MISTAKE_STUDENT_PREVIEW_FIELDS = [
  ['studentName', '学员姓名'],
  ['correctStatusText', '订正状态'],
  ['retryCount', '重练次数'],
  ['answerType', '提交形式'],
  ['imageUrls', '订正图片'],
  ['submitTime', '提交时间'],
  ['reviewComment', '批改评语'],
  ['reviewTime', '批改时间'],
]

function isTeacherEntityRow(row = {}) {
  return row.jobNo !== undefined || row.teacherType !== undefined
}

function displayPreviewValue(key, value) {
  if (key === 'status' && value !== '' && value != null) {
    return Number(value) === 1 ? '启用' : '停用'
  }
  if (key === 'sex') {
    return formatSex(value)
  }
  if (key === 'schoolName' && (value === '' || value == null)) {
    return '未关联机构'
  }
  if (value === '' || value === null || typeof value === 'undefined') {
    return '-'
  }
  return value
}

function buildTypedPreviewRows(fields, detail = {}) {
  return fields
    .map(([key, label]) => {
      const raw = detail[key]
      if (raw === '' || raw === null || typeof raw === 'undefined') {
        return buildPreviewItem(label, '-')
      }
      return buildPreviewItem(label, displayPreviewValue(key, raw))
    })
}

function showPersonPreview(title, fields, detail = {}, children = []) {
  previewTitle.value = title
  previewRows.value = buildTypedPreviewRows(fields, detail)
  previewChildren.value = Array.isArray(children) ? children : []
  previewVisible.value = true
}

function showHomeworkSubmittedPreview(row = {}) {
  showPersonPreview(
    `${row.studentName || '学员'} · 提交详情`,
    HOMEWORK_SUBMITTED_PREVIEW_FIELDS,
    {
      ...row,
      // 优先用完整列表，避免与 imageUrl 首图重复
      imageUrls: row.imageUrls || row.imageUrl || '',
    },
  )
}

function showHomeworkPendingPreview(row = {}) {
  showPersonPreview(
    `${row.studentName || '学员'} · 未提交详情`,
    HOMEWORK_PENDING_PREVIEW_FIELDS,
    row,
  )
}

function showMistakeStudentPreview(row = {}) {
  showPersonPreview(
    `${row.studentName || '学员'} · 订正详情`,
    MISTAKE_STUDENT_PREVIEW_FIELDS,
    {
      ...row,
      imageUrls: row.imageUrls || row.imageUrl || '',
    },
  )
}

function resolveTeacherLinks(row = {}) {
  if (Array.isArray(row.teachers) && row.teachers.length) {
    return row.teachers
      .filter((item) => item?.teacherName)
      .map((item) => ({
        id: item.teacherId || item.id || null,
        name: item.teacherName,
        phone: item.teacherPhone || item.phone || '',
        isHead: item.isHead,
      }))
  }
  const name = String(row.teacherName || '').trim()
  if (!name) return []
  if (row.teacherId) {
    return [{ id: row.teacherId, name, phone: row.phone || '' }]
  }
  // 教师列表行本身的 id 才是教师档案 id；学员/班级等行勿误用 row.id
  if (isTeacherEntityRow(row)) {
    return [{ id: row.id, name, phone: row.phone || '' }]
  }
  return [{ id: null, name, phone: '' }]
}

function resolveParentTarget(row = {}) {
  const name = String(row.parentName || row.payUser || '').trim()
  if (!name && !row.parentId) return null
  return {
    id: row.parentId || (currentModule.value === 'parents' ? row.id : null),
    name: name || '家长',
    phone: row.parentPhone || row.phone || '',
  }
}

function resolveStudentTarget(row = {}) {
  const name = String(row.studentName || '').trim()
  const fromStudentsModule = currentModule.value === 'students' || currentModule.value === 'children'
  const fromStudentChildDialog = childDialogVisible.value && ['students', 'children'].includes(childModuleMap[childActionName.value] || '')
  const id = row.studentId
    || ((fromStudentsModule || fromStudentChildDialog) ? row.id : null)
    || (name && row.id && !row.homeworkId && !row.mistakeId && row.attendanceDate === undefined
      && row.transferTime === undefined && row.leaveType === undefined ? row.id : null)
  if (!name && !id) return null
  return { id: id || null, name: name || '学员' }
}

async function lookupTeacherDetail(teacher) {
  if (teacher?.id) {
    const detail = await infoEduBusinessApi('teachers', teacher.id)
    if (detail?.id || detail?.teacherName) return detail
  }
  if (!teacher?.name) return null
  const { list } = await pageEduBusinessApi('teachers', { teacherName: teacher.name }, { page: 1, limit: 30 })
  const matched = (list || []).find((item) => item.teacherName === teacher.name)
  return matched || null
}

async function lookupParentDetail(parent) {
  if (parent?.id) {
    const detail = await infoEduBusinessApi('parents', parent.id)
    if (detail?.id || detail?.parentName) return detail
  }
  if (!parent?.name && !parent?.phone) return null
  const filters = {}
  if (parent.name) filters.parentName = parent.name
  const { list } = await pageEduBusinessApi('parents', filters, { page: 1, limit: 30 })
  const matched = (list || []).find((item) => {
    if (parent.phone && item.phone && String(item.phone) === String(parent.phone)) return true
    return parent.name && item.parentName === parent.name
  })
  return matched || null
}

async function lookupStudentDetail(student) {
  if (student?.id) {
    const detail = await infoEduBusinessApi('students', student.id)
    if (detail?.id || detail?.studentName) return detail
  }
  if (!student?.name) return null
  const { list } = await pageEduBusinessApi('students', { studentName: student.name }, { page: 1, limit: 30 })
  const matched = (list || []).find((item) => item.studentName === student.name)
  return matched || null
}

function formatPlainCell(value) {
  if (value === '' || value === null || typeof value === 'undefined') return '-'
  return value
}

function formatParentChildrenText(row = {}) {
  if (Array.isArray(row.children) && row.children.length) {
    return row.children.map((item) => item.studentName).filter(Boolean).join('、') || '暂无'
  }
  const text = String(row.childrenText || '').trim()
  if (!text || text === '-') return '暂无'
  return text
}

function formatParentChildrenCount(row = {}) {
  if (Array.isArray(row.children)) return row.children.length
  if (row.childrenCount === 0 || row.childrenCount === '0') return 0
  if (row.childrenCount === '' || row.childrenCount == null) return 0
  return Number(row.childrenCount) || 0
}

async function openTeacherDetail(teacher) {
  if (!teacher) return
  try {
    const detail = await lookupTeacherDetail(teacher) || {
      teacherName: teacher.name,
      phone: teacher.phone || '',
      schoolName: '',
    }
    showPersonPreview(
      `${detail.teacherName || teacher.name || '教师'} · 教师详情`,
      TEACHER_PREVIEW_FIELDS,
      detail,
    )
  } catch (error) {
    showError(error?.msg || error?.message || '获取教师详情失败', error)
  }
}

async function openParentDetail(parentOrRow) {
  const parent = (parentOrRow?.parentName !== undefined || parentOrRow?.payUser !== undefined || parentOrRow?.parentId)
    ? resolveParentTarget(parentOrRow)
    : parentOrRow
  if (!parent) return
  try {
    const detail = await lookupParentDetail(parent) || {
      parentName: parent.name,
      phone: parent.phone || '',
      id: parent.id || null,
      children: [],
      childrenCount: 0,
      childrenText: '暂无',
    }
    let children = Array.isArray(detail.children) ? detail.children : []
    if (!children.length && Array.isArray(parentOrRow?.children) && parentOrRow.children.length) {
      children = parentOrRow.children
    }
    if (!children.length) {
      try {
        children = await loadParentChildrenBrief({
          id: detail.id || parent.id,
          parentId: detail.parentId || parent.id,
          parentName: detail.parentName || parent.name,
          phone: detail.phone || parent.phone,
        })
      } catch (_) {
        children = []
      }
    }
    applyChildrenToParentRow(detail, children)
    showPersonPreview(
      `${detail.parentName || parent.name || '家长'} · 家长详情`,
      PARENT_PREVIEW_FIELDS,
      detail,
      children,
    )
  } catch (error) {
    showError(error?.msg || error?.message || '获取家长详情失败', error)
  }
}

async function openStudentDetail(studentOrRow) {
  const student = studentOrRow?.studentName !== undefined || studentOrRow?.studentId
    ? resolveStudentTarget(studentOrRow)
    : studentOrRow
  if (!student) return
  try {
    const detail = await lookupStudentDetail(student) || {
      studentName: student.name,
    }
    showPersonPreview(
      `${detail.studentName || student.name || '学员'} · 学员详情`,
      STUDENT_PREVIEW_FIELDS,
      detail,
    )
  } catch (error) {
    showError(error?.msg || error?.message || '获取学员详情失败', error)
  }
}

function closeChildDialog() {
  childDialogVisible.value = false
  childDialogMode.value = ''
  childDialogConfig.value = null
  childDialogTitle.value = ''
  childDialogSchoolName.value = ''
  childDialogModule.value = ''
  childDialogStack.value = []
  childParentRow.value = null
  childActionName.value = ''
  childPageNum.value = 1
  childPageSize.value = 10
  childTableData.value = []
  childTotalCount.value = 0
  Object.keys(childFilters).forEach((key) => delete childFilters[key])
  Object.keys(childFormModel).forEach((key) => delete childFormModel[key])
}

function restoreChildDialogFromStack() {
  const previous = childDialogStack.value.pop()
  if (!previous) {
    closeChildDialog()
    return
  }
  childDialogConfig.value = previous.config
  childDialogTitle.value = previous.title
  childDialogSchoolName.value = previous.schoolName
  childDialogModule.value = previous.module
  childParentRow.value = previous.parentRow
  childActionName.value = previous.actionName
  childPageNum.value = previous.pageNum
  childPageSize.value = previous.pageSize
  childDialogMode.value = ''
  Object.keys(childFormModel).forEach((key) => delete childFormModel[key])
  loadChildTableData()
}

function openChildDialog(action, row) {
  const actionDialog = config.value?.actionDialogs?.[action]
  if (!actionDialog) {
    return false
  }
  childDialogConfig.value = JSON.parse(JSON.stringify(actionDialog))
  childDialogSchoolName.value = row.schoolName || ''
  childDialogTitle.value = `${row.schoolName || row.teacherName || config.value?.title} · ${action}`
  childDialogModule.value = currentModule.value
  childParentRow.value = { ...row }
  childActionName.value = action
  childDialogStack.value = []
  ;(childDialogConfig.value.filters || []).forEach((item) => {
    childFilters[item.prop] = item.type === 'daterange' ? [] : ''
  })
  childPageNum.value = 1
  childPageSize.value = 10
  childDialogVisible.value = true
  loadChildTableData()
  return true
}

function normalizeIdArray(value) {
  if (Array.isArray(value)) {
    return value.filter((item) => item !== '' && item !== null && typeof item !== 'undefined')
  }
  if (value === '' || value === null || typeof value === 'undefined') {
    return []
  }
  return [value]
}

function normalizeTeacherFieldValue(field, row, mode) {
  if (mode !== 'edit') {
    if (field.type === 'gradeMultiSelect' || field.type === 'classMultiSelect') {
      return []
    }
    if (field.type === 'moneyNumber' || field.type === 'number') {
      return field.prop === 'discountAmount' ? 0 : undefined
    }
    return ''
  }
  if (field.prop === 'gradeIds') {
    return normalizeIdArray(row?.gradeIds?.length ? row.gradeIds : row?.gradeId)
  }
  if (field.prop === 'classIds') {
    return normalizeIdArray(row?.classIds?.length ? row.classIds : row?.classId)
  }
  if (isTeacherSchoolField(field)) {
    return row?.schoolId ?? ''
  }
  if (field.prop === 'gradeId') {
    return row?.gradeId ?? ''
  }
  if (field.prop === 'classId') {
    return row?.classId ?? ''
  }
  if (currentModule.value === 'teachers' && field?.prop === 'birthMonth') {
    return normalizeTeacherBirthDate(row?.birthMonth)
  }
  if (currentModule.value === 'students' && isStudentField(field)) {
    return normalizeStudentFieldValue(field, row, mode)
  }
  return row?.[field.prop] ?? (field.type === 'number' ? 0 : '')
}

function openNestedChildDialog(action, row) {
  const nestedDialog = childDialogConfig.value?.nestedDialogs?.[action]
  if (!nestedDialog) {
    return false
  }
  childDialogStack.value.push({
    config: childDialogConfig.value,
    title: childDialogTitle.value,
    schoolName: childDialogSchoolName.value,
    module: childDialogModule.value,
    parentRow: childParentRow.value,
    actionName: childActionName.value,
    pageNum: childPageNum.value,
    pageSize: childPageSize.value,
  })
  childDialogConfig.value = JSON.parse(JSON.stringify(nestedDialog))
  childDialogTitle.value = `${row.gradeName || row.name || row.className} · ${action}`
  childDialogModule.value = 'grades'
  childParentRow.value = {
    ...row,
    schoolId: row.schoolId || childDialogStack.value[0]?.parentRow?.id,
    schoolName: row.schoolName || childDialogSchoolName.value,
  }
  childActionName.value = action
  childDialogMode.value = ''
  ;(childDialogConfig.value.filters || []).forEach((item) => {
    childFilters[item.prop] = item.type === 'daterange' ? [] : ''
  })
  childPageNum.value = 1
  childPageSize.value = 10
  loadChildTableData()
  return true
}

async function openDialog(mode, row) {
  dialogMode.value = mode
  dialogVisible.value = true
  mapPickerKey.value += 1
  Object.keys(formModel).forEach((key) => delete formModel[key])
  visibleFormFields.value.forEach((field) => {
    formModel[field.prop] = normalizeTeacherFieldValue(field, row, mode)
  })
  formModel.__id = row?.[config.value.idKey || 'id'] || 0
  if (mode === 'create') {
    if (visibleFormFields.value.some((field) => field.prop === 'status') && (formModel.status === '' || formModel.status == null)) {
      formModel.status = 1
    }
    if (currentModule.value === 'teachers' && (formModel.teacherType === '' || formModel.teacherType == null)) {
      formModel.teacherType = '全职'
    }
  }
  if (currentModule.value === 'schools') {
    formModel.longitude = row?.longitude ?? null
    formModel.latitude = row?.latitude ?? null
  }
  if (orgModules.includes(currentModule.value)) {
    if (mode === 'edit') {
      formModel.schoolId = row?.schoolId ?? findSchoolIdByName(row?.schoolName) ?? formModel.schoolId
      if (currentModule.value === 'students') {
        formModel.gradeId = row?.gradeId ?? ''
        formModel.classId = row?.classId ?? ''
      }
    }
    await loadOrgOptionsForModel(formModel)
  }
  if (currentModule.value === 'parents' && mode === 'create') {
    formModel.parentRelation = formModel.parentRelation || '监护人'
    formModel.payChannel = formModel.payChannel || '线下现金'
    formModel.discountAmount = formModel.discountAmount ?? 0
    formModel.packageQuantity = formModel.packageQuantity ?? 1
    formModel.serviceStartDate = formModel.serviceStartDate || formatToday()
    formModel.payTime = formModel.payTime || formatNowDateTime()
    packageSelectOptions.value = []
    await loadSchoolOptions()
  }
}

function openDiscountDialog(row) {
  discountForm.id = row[config.value.idKey || 'id']
  discountForm.discountAmount = Number(row.discountAmount || 0)
  discountDialogVisible.value = true
}

function openStatusDialog(row) {
  statusForm.id = row[config.value.idKey || 'id']
  statusForm.status = row.status || (config.value.statusOptions?.[0] ? normalizeOption(config.value.statusOptions[0]).value : '')
  statusForm.remark = row.remark || ''
  statusDialogVisible.value = true
}

async function saveStatusDialog() {
  if (!statusForm.status && statusForm.status !== 0) {
    showError('请选择状态')
    return
  }
  if (currentModule.value === 'attendance') {
    const row = tableData.value.find((item) => item[config.value.idKey || 'id'] === statusForm.id)
    if (row && !canAttendanceModify(row)) {
      showError('仅当天考勤可修改状态')
      return
    }
  }
  statusDialogLoading.value = true
  try {
    await updateEduBusinessApi(currentModule.value, {
      id: statusForm.id,
      status: statusForm.status,
      remark: statusForm.remark || undefined,
    })
    statusDialogVisible.value = false
    showSuccess('状态已更新')
    loadTableData()
  } catch (error) {
    showError(error?.msg || error?.message || '状态更新失败', error)
  } finally {
    statusDialogLoading.value = false
  }
}

async function saveDiscount() {
  const idKey = config.value.idKey || 'id'
  const target = tableData.value.find((item) => item[idKey] === discountForm.id)
  if (target) {
    try {
      await updateEduBusinessApi(currentModule.value, {
        id: discountForm.id,
        discountAmount: Number(discountForm.discountAmount || 0),
        projectAmount: Number(target.projectAmount || 0),
      })
      discountDialogVisible.value = false
      showSuccess('优惠金额修改成功')
      loadTableData()
    } catch (error) {
      showError(error?.msg || error?.message || '修改失败', error)
    }
  }
}

function validateRequiredFields(fields, model) {
  for (const field of fields || []) {
    if (!field.required) {
      continue
    }
    const value = model[field.prop]
    if (isMultiSelectField(field)) {
      if (!Array.isArray(value) || value.length === 0) {
        showError(`${field.label}不能为空`)
        return false
      }
      continue
    }
    if (value === '' || value === null || typeof value === 'undefined') {
      showError(`${field.label}不能为空`)
      return false
    }
  }
  return true
}

async function saveParentWithFirstPayment(studentId) {
  const phone = String(formModel.phone || '').trim()
  const packageRaw = packageSelectOptions.value.find((item) => item.value === formModel.packageId)?.raw
  if (!studentId) {
    throw new Error('请输入关联学员手机号')
  }
  if (!formModel.packageId) {
    throw new Error('请勾选服务套餐')
  }
  if (!formModel.schoolId) {
    throw new Error('请选择所属学校')
  }
  if (!phone) {
    throw new Error('请填写家长手机号')
  }
  if (!formModel.serviceStartDate || !formModel.serviceEndDate) {
    throw new Error('请填写服务起止日期')
  }
  if (formModel.serviceEndDate < formModel.serviceStartDate) {
    throw new Error('服务结束日期不能早于开始日期')
  }
  const payload = {
    studentId,
    parentPhone: phone,
    parentName: String(formModel.parentName || '').trim(),
    parentRelation: String(formModel.parentRelation || '监护人').trim(),
    parentAvatar: String(formModel.avatar || '').trim() || undefined,
    packageId: formModel.packageId,
    amount: Number(formModel.amount || 0),
    discountAmount: Number(formModel.discountAmount || 0),
    actualAmount: Number(formModel.actualAmount || 0),
    serviceStartDate: formModel.serviceStartDate,
    serviceEndDate: formModel.serviceEndDate,
    payChannel: formModel.payChannel || '线下现金',
    payTime: formModel.payTime || formatNowDateTime(),
    title: packageRaw?.projectName || '',
  }
  return recordFirstPaymentApi(payload)
}

async function saveForm() {
  if (!validateRequiredFields(visibleFormFields.value, formModel)) {
    return
  }
  const payload = Object.fromEntries(visibleFormFields.value.map((field) => [field.prop, formModel[field.prop]]))
  Object.keys(payload).forEach((key) => {
    if (payload[key] === '') {
      payload[key] = null
    }
  })
  if (currentModule.value === 'schools') {
    payload.longitude = formModel.longitude ?? null
    payload.latitude = formModel.latitude ?? null
  }
  if (currentModule.value === 'teachers') {
    const selectedSchool = schoolOptions.value.find((item) => item.value === payload.schoolId)
    payload.schoolName = selectedSchool?.label || ''
    payload.phone = String(formModel.phone || '').trim()
    payload.gradeIds = normalizeIdArray(formModel.gradeIds)
    payload.classIds = normalizeIdArray(formModel.classIds)
    delete payload.gradeId
    delete payload.classId
  }
  if (['students', 'classes', 'grades', 'services'].includes(currentModule.value)) {
    const selectedSchool = schoolOptions.value.find((item) => item.value === payload.schoolId)
    payload.schoolName = selectedSchool?.label || ''
  }
  if (currentModule.value === 'students') {
    payload.parentPhone = String(formModel.parentPhone || '').trim()
    payload.parentName = String(formModel.parentName || '').trim()
  }
  if (currentModule.value === 'parents') {
    payload.phone = String(formModel.phone || '').trim()
  }
  if (currentModule.value === 'configs') {
    const currentTab = config.value?.tabs?.find((item) => item.key === activeTab.value)
    if (currentTab?.filter?.configType) {
      payload.configType = currentTab.filter.configType
    }
    if (!payload.remark && currentTab?.label) {
      payload.remark = currentTab.label
    }
  }
  try {
    if (dialogMode.value === 'edit') {
      await updateEduBusinessApi(currentModule.value, { ...payload, id: formModel.__id })
      showSuccess('修改成功')
    } else if (currentModule.value === 'parents') {
      const linkStudentPhone = String(formModel.linkStudentPhone || '').trim()
      const hasStudent = !!linkStudentPhone
      const hasPackage = !!formModel.packageId
      let linkedStudentId = null
      if (hasPackage && !formModel.schoolId) {
        showError('选择套餐前请先选择学校')
        return
      }
      if (hasStudent) {
        const linkedStudent = await resolveLinkStudentByPhone(linkStudentPhone, formModel.schoolId)
        linkedStudentId = linkedStudent?.id
      }
      if (hasStudent && hasPackage) {
        const result = await saveParentWithFirstPayment(linkedStudentId)
        showSuccess(`新增成功，已录入首次缴费（账单号：${result?.billNo || result?.billId || '-'}）`)
      } else if (!hasStudent && hasPackage) {
        if (!formModel.serviceStartDate || !formModel.serviceEndDate) {
          showError('选择套餐时请填写服务起止日期')
          return
        }
        if (formModel.serviceEndDate < formModel.serviceStartDate) {
          showError('服务结束日期不能早于开始日期')
          return
        }
        await saveEduBusinessApi(currentModule.value, {
          parentName: payload.parentName,
          phone: payload.phone,
          avatar: payload.avatar || '',
          schoolId: formModel.schoolId,
          packageId: formModel.packageId,
          packageQuantity: Math.max(1, Number(formModel.packageQuantity || 1)),
          amount: Number(formModel.amount || 0),
          discountAmount: Number(formModel.discountAmount || 0),
          actualAmount: Number(formModel.actualAmount || 0),
          serviceStartDate: formModel.serviceStartDate,
          serviceEndDate: formModel.serviceEndDate,
          payChannel: formModel.payChannel || '线下现金',
          payTime: formModel.payTime || formatNowDateTime(),
        })
        showSuccess('新增成功：已记下首次套餐名额；已有同号孩子将按顺序一对一关联，其余在绑定孩子时自动挂上')
      } else if (!hasStudent && !hasPackage) {
        const parentPayload = {
          parentName: payload.parentName,
          phone: payload.phone,
          avatar: payload.avatar || '',
        }
        await saveEduBusinessApi(currentModule.value, parentPayload)
        showSuccess('新增成功：若已有学员记下同号家长手机，将自动关联孩子')
      } else {
        showError('输入学员手机号时请同时勾选套餐；若暂无孩子，可只选套餐或都不选')
        return
      }
    } else {
      await saveEduBusinessApi(currentModule.value, payload)
      showSuccess('新增成功')
    }
    dialogVisible.value = false
    loadTableData()
  } catch (error) {
    showError(error?.msg || error?.message || '保存失败', error)
  }
}

function openChildForm(mode, row) {
  childDialogMode.value = mode
  Object.keys(childFormModel).forEach((key) => delete childFormModel[key])
  const childModule = childModuleMap[childActionName.value] || ''
  ;(childDialogConfig.value?.formFields || []).forEach((field) => {
    if (mode === 'edit') {
      childFormModel[field.prop] = childModule === 'students' && isStudentField(field)
        ? normalizeStudentFieldValue(field, row, mode)
        : (row?.[field.prop] ?? (field.type === 'number' ? undefined : ''))
      return
    }
    if (field.prop === 'status') {
      childFormModel[field.prop] = 1
      return
    }
    if (field.prop === 'mealDate' && field.type === 'date') {
      const now = new Date()
      const month = String(now.getMonth() + 1).padStart(2, '0')
      const day = String(now.getDate()).padStart(2, '0')
      childFormModel[field.prop] = `${now.getFullYear()}-${month}-${day}`
      return
    }
    if (field.prop === 'mealType') {
      childFormModel[field.prop] = 2
      return
    }
    childFormModel[field.prop] = field.type === 'number' ? (field.prop === 'points' ? 0 : undefined) : ''
  })
  childFormModel.__id = row?.[childDialogConfig.value?.idKey || 'id'] || 0
  childFormModel.userId = row?.userId || ''
  if ((childDialogConfig.value?.formFields || []).some((field) => isTeacherSchoolField(field) || isGradeField(field) || isClassField(field))) {
    loadOrgOptionsForModel(childFormModel)
  }
}

async function saveChildForm() {
  if (!validateRequiredFields(childDialogConfig.value?.formFields, childFormModel)) {
    return
  }
  const payload = Object.fromEntries((childDialogConfig.value?.formFields || []).map((field) => [field.prop, childFormModel[field.prop]]))
  Object.keys(payload).forEach((key) => {
    if (payload[key] === '') {
      payload[key] = null
    }
  })
  if (payload.parentPhone) {
    payload.parentPhone = String(payload.parentPhone).trim()
  }
  try {
    const childModule = childModuleMap[childActionName.value] || 'classes'
    const isSchoolServiceDialog = currentModule.value === 'schools' && childModule === 'services'
    const isGradeDialog = childDialogConfig.value?.apiType === 'grade' || childModule === 'grades'
    const isClassDialog = childModule === 'classes'
    if (isGradeDialog) {
      const gradePayload = {
        gradeName: payload.gradeName || payload.name,
        sortNo: payload.sortNo ?? 0,
        status: payload.status ?? 1,
        schoolId: childParentRow.value?.id,
      }
      if (childDialogMode.value === 'edit') {
        await updateEduBusinessApi('grades', { ...gradePayload, id: childFormModel.__id })
        showSuccess('修改成功')
      } else {
        await saveEduBusinessApi('grades', gradePayload)
        showSuccess('新增成功')
      }
    } else if (isClassDialog) {
      const classPayload = {
        className: payload.className,
        status: payload.status ?? 1,
        gradeId: childParentRow.value?.id,
        schoolId: childParentRow.value?.schoolId,
        schoolName: childParentRow.value?.schoolName || childDialogSchoolName.value,
        classStartTime: payload.classStartTime,
        classEndTime: payload.classEndTime,
        pickupDeadlineTime: payload.pickupDeadlineTime,
        overtimeMinutes: payload.overtimeMinutes,
      }
      if (childDialogMode.value === 'edit') {
        await updateEduBusinessApi('classes', { ...classPayload, id: childFormModel.__id })
        showSuccess('修改成功')
      } else {
        await saveEduBusinessApi('classes', classPayload)
        showSuccess('新增成功')
      }
    } else {
      if (isSchoolServiceDialog) {
        payload.schoolId = childParentRow.value?.id
        payload.schoolName = childParentRow.value?.schoolName || childDialogSchoolName.value
      }
      if (childDialogMode.value === 'edit') {
        await updateEduBusinessApi(childModule || currentModule.value, { ...payload, id: childFormModel.__id })
        showSuccess('修改成功')
      } else {
        const createPayload = {
          ...payload,
          schoolName: childDialogSchoolName.value,
          parentPhone: childParentRow.value?.phone,
        }
        if (currentModule.value === 'schools') {
          createPayload.schoolId = childParentRow.value?.id
        }
        if (currentModule.value === 'classes' && childActionName.value === '学员管理') {
          createPayload.classId = childParentRow.value?.id
          createPayload.institutionId = childParentRow.value?.schoolId || childParentRow.value?.institutionId || undefined
        } else {
          createPayload.parentId = childParentRow.value?.id
        }
        await saveEduBusinessApi(childModule || currentModule.value, createPayload)
        if (currentModule.value === 'parents' && childActionName.value === '孩子列表') {
          showSuccess('新增成功（若家长新增时已勾选套餐，将自动关联到该孩子）')
          if (childParentRow.value) {
            try {
              applyChildrenToParentRow(childParentRow.value, await loadParentChildrenBrief(childParentRow.value))
              const target = tableData.value.find((item) => item.id === childParentRow.value.id)
              if (target) applyChildrenToParentRow(target, childParentRow.value.children)
            } catch (_) { /* ignore */ }
          }
        } else {
          showSuccess('新增成功')
        }
      }
    }
    childDialogMode.value = ''
    Object.keys(childFormModel).forEach((key) => delete childFormModel[key])
    loadChildTableData()
  } catch (error) {
    showError(error?.msg || error?.message || '保存失败', error)
  }
}

async function handleChildAction(action, row) {
  if (action === '班级管理' && childDialogConfig.value?.nestedDialogs?.[action] && openNestedChildDialog(action, row)) {
    return
  }
  if (action === '查看') {
    if (currentModule.value === 'homework' && childActionName.value === '已提交学员') {
      showHomeworkSubmittedPreview(row)
      return
    }
    if (currentModule.value === 'homework' && childActionName.value === '未提交学员') {
      showHomeworkPendingPreview(row)
      return
    }
    if (currentModule.value === 'mistakes' && childActionName.value === '学员列表') {
      showMistakeStudentPreview(row)
      return
    }
    // 其它子弹内查看：统一用当前子弹表格列的中文标签，不展示 id / 英文字段
    renderSchemaPreview(row, `${childDialogTitle.value || config.value?.title || ''} · 详情`)
    return
  }
  if (action === 'edit') {
    openChildForm('edit', row)
    return
  }
  if (action === 'delete' || action === '移除用户') {
    const actionText = action === '移除用户' ? '移除' : '删除'
    await confirmAction(`确认${actionText}“${row[childDialogConfig.value?.columns?.[1]?.prop] || row.id}”吗？`)
    try {
      const childModule = childModuleMap[childActionName.value]
      const deleteModule = childModule === 'grades' || childDialogConfig.value?.apiType === 'grade'
        ? 'grades'
        : (childModule === 'classes' ? 'classes' : (childModule || currentModule.value))
      await deleteEduBusinessApi(deleteModule, row[childDialogConfig.value?.idKey || 'id'])
      showSuccess(action === '移除用户' ? '移除成功' : '删除成功')
      loadChildTableData()
    } catch (error) {
      showError(error?.msg || error?.message || `${actionText}失败`, error)
    }
  }
}

async function handleAction(action, row) {
  if (config.value?.title === '订单中心' && action === '查看') {
    renderSchemaPreview(row, `订单详情 · ${row.orderNo || row.projectName || ''}`)
    return
  }
  if (config.value?.title === '订单中心' && action === '修改优惠金额') {
    openDiscountDialog(row)
    return
  }
  if (config.value?.title === '订单中心' && action === '退款') {
    await confirmAction(`确认对订单「${row.orderNo || row.id}」执行退款吗？`)
    try {
      await updateEduBusinessApi(currentModule.value, { id: row.id, status: '已退款' })
      showSuccess('退款成功')
      loadTableData()
    } catch (error) {
      showError(error?.msg || error?.message || '退款失败', error)
    }
    return
  }
  if (currentModule.value === 'leaves' && (action === '通过' || action === '驳回')) {
    if (row.status !== '待审批') {
      showError('仅待审批请假可操作')
      return
    }
    await confirmAction(action === '通过' ? '确认通过该请假申请？' : '确认驳回该请假申请？')
    try {
      await updateEduBusinessApi(currentModule.value, {
        id: row.id,
        approved: action === '通过',
        status: action === '通过' ? '已通过' : '已拒绝',
        approveRemark: action === '通过' ? '管理端审批通过' : '管理端审批驳回',
      })
      showSuccess(action === '通过' ? '已通过' : '已驳回')
      loadTableData()
    } catch (error) {
      showError(error?.msg || error?.message || '审批失败', error)
    }
    return
  }
  if (config.value?.title === '作业管理' && action === '作业详情') {
    previewTitle.value = `${row.title || row.subject} · 作业详情`
    previewChildren.value = []
    previewRows.value = [
      buildPreviewItem('科目', row.subject || '-'),
      buildPreviewItem('类型', row.homeworkType || '-'),
      buildPreviewItem('标题', row.title || '-'),
      buildPreviewItem('说明', row.description || row.content || '-'),
      buildPreviewItem('作业附件', row.attachmentUrls || ''),
      buildPreviewItem('附件图片', row.attachmentImageUrls || row.attachmentImageUrl || ''),
      buildPreviewItem('示例音频', row.sampleAudioUrl || ''),
      buildPreviewItem('示例视频', row.sampleVideoUrl || ''),
      buildPreviewItem('发布时间', row.publishTime || '-'),
      buildPreviewItem('截止日期', row.deadline || '-'),
    ]
    previewVisible.value = true
    return
  }
  if (openChildDialog(action, row)) {
    return
  }
  if (action === 'edit') {
    openDialog('edit', row)
    return
  }
  if (action === '重置密码') {
    const phone = String(row.phone || '').trim()
    if (!phone) {
      showError('该记录没有手机号，无法重置密码')
      return
    }
    await confirmAction(`确认将手机号 ${phone} 的密码重置为手机号吗？`)
    try {
      await resetHostingAccountPasswordApi(phone)
      showSuccess('密码已重置为手机号')
    } catch (error) {
      showError(error?.msg || error?.message || '重置密码失败', error)
    }
    return
  }
  if (action === 'delete') {
    await confirmAction(`确认删除“${row[config.value.columns?.[1]?.prop] || row.id}”吗？`)
    try {
      await deleteEduBusinessApi(currentModule.value, row[config.value.idKey || 'id'])
      showSuccess('删除成功')
      loadTableData()
    } catch (error) {
      showError(error?.msg || error?.message || '删除失败', error)
    }
    return
  }
  if (action === '修改状态') {
    if (currentModule.value === 'attendance' && !canAttendanceModify(row)) {
      showError('仅当天考勤可修改状态，历史日期不可操作')
      return
    }
    if (config.value?.statusOptions?.length) {
      openStatusDialog(row)
      return
    }
    try {
      const nextStatus = typeof row.status === 'number'
        ? (row.status === 1 ? 0 : 1)
        : row.status
      await updateEduBusinessApi(currentModule.value, { id: row.id, status: nextStatus })
      showSuccess('状态已更新')
      loadTableData()
    } catch (error) {
      showError(error?.msg || error?.message || '状态更新失败', error)
    }
    return
  }
  if (action === '取消签到') {
    if (!canAttendanceCancel(row)) {
      showError(isAttendanceToday(row) ? '仅「已签到」可取消签到' : '仅当天考勤可取消签到')
      return
    }
    await confirmAction('确认取消该学员今日签到？取消后状态将变为「异常」。')
    try {
      await updateEduBusinessApi(currentModule.value, { id: row.id, status: '异常', remark: '已取消签到，待重新处理' })
      showSuccess('取消签到成功')
      loadTableData()
    } catch (error) {
      showError(error?.msg || error?.message || '操作失败', error)
    }
    return
  }
  if (action === '签到') {
    if (!canAttendanceCheckIn(row)) {
      showError(isAttendanceToday(row) ? '当前状态不可签到' : '仅当天考勤可签到')
      return
    }
    await confirmAction('确认将该学员标记为已签到？')
    try {
      await updateEduBusinessApi(currentModule.value, { id: row.id, status: '已签到', remark: '前台补签成功' })
      showSuccess('签到成功')
      loadTableData()
    } catch (error) {
      showError(error?.msg || error?.message || '操作失败', error)
    }
    return
  }
  if (action === '请假') {
    if (!canAttendanceLeave(row)) {
      showError(isAttendanceToday(row) ? '当前状态不可请假（已签到请先取消签到）' : '仅当天考勤可请假')
      return
    }
    await confirmAction('确认将该学员登记为请假中？')
    try {
      await updateEduBusinessApi(currentModule.value, { id: row.id, status: '请假中', remark: '家长请假已登记' })
      showSuccess('请假成功')
      loadTableData()
    } catch (error) {
      showError(error?.msg || error?.message || '操作失败', error)
    }
    return
  }
  // 兜底查看：按当前模块表格列中文展示，过滤 id
  renderSchemaPreview(row, `${config.value?.title || ''} · 详情`)
}
</script>

<template>
  <el-card v-if="config" shadow="never" class="page-card">
    <template #header>
      <div class="card-header">
        <strong>{{ config.title }}</strong>
        <el-space>
          <el-button v-if="currentModule === 'orders' || currentModule === 'parents'" @click="router.push('/first-payment')">首次缴费录入</el-button>
          <el-button v-if="currentModule === 'orders'" @click="router.push('/renew-payment')">续费账单录入</el-button>
          <el-button v-if="currentModule === 'mistakes'" @click="router.push('/mistake-notebook/batch-import')">批量录入错题</el-button>
          <el-button v-if="config.createLabel" type="primary" @click="openDialog('create')">{{ config.createLabel }}</el-button>
        </el-space>
      </div>
    </template>

    <el-alert
      v-if="config.deprecated"
      :title="config.deprecatedMessage || '该模块已下线，仅保留历史数据查询。'"
      type="warning"
      show-icon
      :closable="false"
      class="module-alert"
    />

    <el-tabs v-if="config.tabs?.length" v-model="activeTab" class="edu-tabs">
      <el-tab-pane v-for="item in config.tabs" :key="item.key" :label="item.label" :name="item.key" />
    </el-tabs>

    <el-form :inline="true" class="search-grid" @submit.prevent>
      <el-form-item v-for="item in config.filters" :key="item.prop" :label="item.label">
        <el-input
          v-if="item.type === 'input'"
          v-model="filters[item.prop]"
          clearable
          :placeholder="item.placeholder || `请输入${item.label}`"
          @keyup.enter="handleSearch"
        />
        <el-select v-else-if="item.type === 'select' || item.type === 'gradeSelect'" v-model="filters[item.prop]" clearable :placeholder="item.placeholder || `请选择${item.label}`" :loading="item.type === 'gradeSelect' && gradeOptionsLoading">
          <el-option v-for="option in (item.type === 'gradeSelect' ? gradeOptions : item.options || [])" :key="normalizeOption(option).value" :label="normalizeOption(option).label" :value="normalizeOption(option).value" />
        </el-select>
        <el-date-picker
          v-else-if="item.type === 'daterange'"
          v-model="filters[item.prop]"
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
      <el-table-column v-for="column in config.columns" :key="column.prop" :prop="column.prop" :label="column.label" :width="column.width" :min-width="column.minWidth" show-overflow-tooltip>
        <template #default="{ row }">
          <template v-if="isImageColumn(column)">
            <div v-if="imagePreviewList(row[column.prop] || row.imageUrls || row.attachmentImageUrls).length" class="table-media-row">
              <el-image
                v-for="url in imagePreviewList(row[column.prop] || row.imageUrls || row.attachmentImageUrls).slice(0, 3)"
                :key="url"
                :src="url"
                class="table-image"
                fit="cover"
                :preview-src-list="imagePreviewList(row[column.prop] || row.imageUrls || row.attachmentImageUrls)"
                preview-teleported
              />
            </div>
            <span v-else>-</span>
          </template>
          <template v-else-if="isAudioColumn(column)">
            <audio v-if="firstMediaUrl(row[column.prop])" class="table-audio" controls :src="firstMediaUrl(row[column.prop])" />
            <span v-else>-</span>
          </template>
          <template v-else-if="isVideoColumn(column)">
            <a v-if="firstMediaUrl(row[column.prop])" class="table-link" :href="firstMediaUrl(row[column.prop])" target="_blank" rel="noopener">查看视频</a>
            <span v-else>-</span>
          </template>
          <el-tag v-else-if="column.type === 'status'" :type="Number(row[column.prop]) === 1 ? 'success' : 'info'">{{ statusText(row[column.prop]) }}</el-tag>
          <el-tag v-else-if="column.type === 'tag'" :type="tagType(row[column.prop])">{{ row[column.prop] }}</el-tag>
          <span v-else-if="column.type === 'sex'">{{ formatSex(row[column.prop]) }}</span>
          <span v-else-if="column.type === 'money'">{{ formatMoney(row[column.prop]) }}</span>
          <span v-else-if="column.linkType === 'teacher'" class="table-link-group">
            <template v-if="resolveTeacherLinks(row).length">
              <span v-for="(teacher, index) in resolveTeacherLinks(row)" :key="`${teacher.id || teacher.name}-${index}`">
                <span v-if="index > 0" class="table-link-sep">、</span>
                <a class="table-link" href="javascript:;" @click.stop="openTeacherDetail(teacher)">{{ teacher.name }}</a>
              </span>
            </template>
            <span v-else>-</span>
          </span>
          <a
            v-else-if="column.linkType === 'parent' && resolveParentTarget(row)"
            class="table-link"
            href="javascript:;"
            @click.stop="openParentDetail(row)"
          >{{ row[column.prop] || '-' }}</a>
          <a
            v-else-if="column.linkType === 'student' && resolveStudentTarget(row)"
            class="table-link"
            href="javascript:;"
            @click.stop="openStudentDetail(row)"
          >{{ row[column.prop] || '-' }}</a>
          <a
            v-else-if="column.prop === 'childrenText'"
            class="table-link"
            href="javascript:;"
            @click.stop="openParentDetail(row)"
          >{{ formatParentChildrenText(row) }}</a>
          <span v-else-if="column.prop === 'childrenCount'">{{ formatParentChildrenCount(row) }}</span>
          <span v-else>{{ formatPlainCell(row[column.prop]) }}</span>
        </template>
      </el-table-column>
      <el-table-column
        v-if="config.actions?.length"
        label="操作"
        fixed="right"
        :min-width="resolveActionColumnWidth(config.actions)"
        align="left"
      >
        <template #default="{ row }">
          <div class="table-ops">
            <el-button
              v-for="action in config.actions"
              :key="action"
              size="small"
              :type="resolveActionButtonType(action)"
              :disabled="isAttendanceActionDisabled(action, row)"
              :title="attendanceActionDisabledTip(action, row)"
              @click="handleAction(action, row)"
            >{{ formatActionLabel(action) }}</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <BasePagination
      :current-page="pageNum"
      :page-size="pageSize"
      :page-sizes="[10, 20, 30, 50]"
      :total="totalCount"
      @update:currentPage="pageNum = $event"
      @update:pageSize="pageSize = $event; pageNum = 1"
    />
  </el-card>

  <el-dialog
    v-model="dialogVisible"
    :title="`${dialogMode === 'edit' ? '编辑' : '新增'}${config?.title || ''}`"
    :width="dialogWidth"
  >
    <el-alert
      v-if="currentModule === 'parents' && dialogMode === 'create'"
      type="info"
      :closable="false"
      show-icon
      class="parent-pay-alert"
      title="支持两种顺序：①先建孩子并记下家长手机号，再建同号家长时自动关联孩子并可勾选套餐；②先建家长（可勾套餐），再在孩子列表添加孩子并自动挂套餐。同一手机号一家长多孩。"
    />
    <el-form label-width="110px">
      <el-form-item
        v-for="field in visibleFormFields"
        :key="field.prop"
        :label="field.label"
        :required="field.required"
        :class="{ 'is-map-address': field.type === 'map-address' }"
      >
        <el-input v-if="field.type === 'input'" v-model="formModel[field.prop]" :placeholder="field.placeholder || `请输入${field.label}`" />
        <MapAddressPicker
          v-else-if="field.type === 'map-address'"
          :key="mapPickerKey"
          v-model="formModel[field.prop]"
          v-model:longitude="formModel.longitude"
          v-model:latitude="formModel.latitude"
          :placeholder="field.placeholder || `请选择${field.label}`"
        />
        <div v-else-if="isImageUploadField(field)" class="dialog-upload-row">
          <el-image v-if="formModel[field.prop]" :src="formModel[field.prop]" class="dialog-upload-image" :preview-src-list="[formModel[field.prop]]" preview-teleported />
          <div v-else class="dialog-upload-placeholder">暂无图片</div>
          <el-upload :show-file-list="false" :http-request="(option) => handleImageUpload(option, formModel, field.prop)" accept="image/*">
            <el-button :loading="imageUploadLoading">上传图片</el-button>
          </el-upload>
        </div>
        <div v-else-if="isMediaUploadField(field)" class="dialog-media-upload">
          <div v-if="mediaUrlsOf(formModel[field.prop]).length" class="dialog-media-list">
            <div v-for="url in mediaUrlsOf(formModel[field.prop])" :key="url" class="dialog-media-item">
              <el-image
                v-if="mediaKind(url) === 'image'"
                :src="url"
                class="dialog-upload-image"
                fit="cover"
                :preview-src-list="imagePreviewList(formModel[field.prop])"
                preview-teleported
              />
              <audio v-else-if="mediaKind(url) === 'audio'" class="table-audio" controls :src="url" />
              <a v-else-if="mediaKind(url) === 'video'" class="table-link" :href="url" target="_blank" rel="noopener">{{ mediaPreviewLabel(url) }}</a>
              <a v-else class="table-link" :href="url" target="_blank" rel="noopener">{{ mediaPreviewLabel(url) }}</a>
              <el-button link type="danger" @click="removeMediaUrl(formModel, field.prop, url)">移除</el-button>
            </div>
          </div>
          <div v-else class="dialog-upload-placeholder dialog-upload-placeholder--wide">暂无附件</div>
          <el-upload
            :show-file-list="false"
            :multiple="field.multiple !== false"
            :http-request="(option) => handleMediaUpload(option, formModel, field, field.prop)"
            :accept="field.accept || 'image/*,audio/*,video/*'"
          >
            <el-button :loading="imageUploadLoading">上传附件</el-button>
          </el-upload>
        </div>
        <el-input v-else-if="field.type === 'textarea'" v-model="formModel[field.prop]" type="textarea" :rows="4" :placeholder="`请输入${field.label}`" />
        <el-date-picker v-else-if="field.type === 'date'" v-model="formModel[field.prop]" type="date" value-format="YYYY-MM-DD" format="YYYY-MM-DD" style="width: 100%" :placeholder="`请选择${field.label}`" />
        <el-date-picker
          v-else-if="field.type === 'datetime'"
          v-model="formModel[field.prop]"
          type="datetime"
          value-format="YYYY-MM-DD HH:mm:ss"
          format="YYYY-MM-DD HH:mm:ss"
          style="width: 100%"
          :placeholder="`请选择${field.label}`"
        />
        <el-input-number v-else-if="field.type === 'number'" v-model="formModel[field.prop]" :min="0" style="width: 100%" />
        <el-input-number
          v-else-if="field.type === 'moneyNumber'"
          v-model="formModel[field.prop]"
          :min="0"
          :precision="2"
          :step="10"
          style="width: 100%"
        />
        <el-select
          v-else-if="field.type === 'studentSelect'"
          v-model="formModel[field.prop]"
          filterable
          clearable
          style="width: 100%"
          :loading="studentSelectLoading"
          :placeholder="field.placeholder || `请选择${field.label}`"
        >
          <el-option v-for="option in studentSelectOptions" :key="option.value" :label="option.label" :value="option.value" />
        </el-select>
        <el-select
          v-else-if="field.type === 'packageSelect'"
          v-model="formModel[field.prop]"
          filterable
          clearable
          style="width: 100%"
          :disabled="currentModule === 'parents' && !formModel.schoolId"
          :loading="packageSelectLoading"
          :placeholder="currentModule === 'parents' && !formModel.schoolId ? '请先选择学校' : (field.placeholder || `请选择${field.label}`)"
        >
          <el-option v-for="option in packageSelectOptions" :key="option.value" :label="option.label" :value="option.value" />
        </el-select>
        <el-select
          v-else-if="field.type === 'select' || field.type === 'gradeSelect' || field.type === 'classSelect'"
          v-model="formModel[field.prop]"
          style="width: 100%"
          clearable
          filterable
          :loading="(isTeacherSchoolField(field) && schoolOptionsLoading) || (isGradeField(field) && gradeOptionsLoading) || (isClassField(field) && classOptionsLoading)"
          :placeholder="`请选择${field.label}`"
        >
          <el-option v-for="option in getFieldOptions(field)" :key="normalizeOption(option).value" :label="normalizeOption(option).label" :value="normalizeOption(option).value" />
        </el-select>
        <el-select
          v-else-if="field.type === 'gradeMultiSelect' || field.type === 'classMultiSelect'"
          v-model="formModel[field.prop]"
          style="width: 100%"
          multiple
          clearable
          filterable
          collapse-tags
          collapse-tags-tooltip
          :loading="(isGradeField(field) && gradeOptionsLoading) || (isClassField(field) && classOptionsLoading)"
          :placeholder="`请选择${field.label}`"
        >
          <el-option v-for="option in getFieldOptions(field)" :key="normalizeOption(option).value" :label="normalizeOption(option).label" :value="normalizeOption(option).value" />
        </el-select>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" @click="saveForm">{{ currentModule === 'parents' && dialogMode === 'create' && parentCreateHasPayment() ? '保存并录入缴费' : '保存' }}</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="previewVisible" :title="previewTitle" width="720px">
    <div class="preview-grid">
      <div v-for="item in previewRows" :key="item.label" class="preview-item">
        <span>{{ item.label }}</span>
        <div v-if="item.isImage" class="preview-images">
          <el-image
            v-for="url in item.images"
            :key="url"
            :src="url"
            class="preview-image"
            fit="cover"
            :preview-src-list="item.images"
            preview-teleported
          />
          <span v-if="!item.images?.length">-</span>
        </div>
        <div v-else-if="item.isMedia" class="preview-media-list">
          <div v-for="url in item.mediaList" :key="url" class="preview-media-item">
            <el-image
              v-if="mediaKind(url) === 'image'"
              :src="url"
              class="preview-image"
              fit="cover"
              :preview-src-list="item.mediaList.filter((itemUrl) => mediaKind(itemUrl) === 'image')"
              preview-teleported
            />
            <audio v-else-if="mediaKind(url) === 'audio'" class="table-audio" controls :src="url" />
            <a v-else class="table-link" :href="url" target="_blank" rel="noopener">{{ mediaPreviewLabel(url) }}</a>
          </div>
          <span v-if="!item.mediaList?.length">-</span>
        </div>
        <strong v-else>{{ item.value }}</strong>
      </div>
    </div>
    <div v-if="previewChildren.length" class="preview-children">
      <div class="preview-children-title">关联孩子</div>
      <div class="preview-children-list">
        <div v-for="child in previewChildren" :key="child.studentId || child.id || child.studentName" class="preview-child-card">
          <a class="table-link" href="javascript:;" @click.stop="openStudentDetail(child)">{{ child.studentName || '-' }}</a>
          <div class="preview-child-meta">
            <span>{{ child.schoolName || '未关联机构' }}</span>
            <span>{{ child.gradeName || '-' }}</span>
            <span>{{ child.className || '未分班' }}</span>
            <span>{{ child.packageName || '无套餐' }}</span>
          </div>
        </div>
      </div>
    </div>
  </el-dialog>

  <el-dialog v-model="userPickerVisible" title="选择用户" width="920px" destroy-on-close>
    <el-form :inline="true" class="search-grid" @submit.prevent>
      <el-form-item label="用户昵称">
        <el-input v-model="userPickerFilters.userName" clearable placeholder="请输入用户昵称" @keyup.enter="handleUserPickerSearch" />
      </el-form-item>
      <el-form-item label="手机号">
        <el-input v-model="userPickerFilters.phone" clearable placeholder="请输入手机号" @keyup.enter="handleUserPickerSearch" />
      </el-form-item>
      <el-form-item>
        <el-space>
          <el-button type="primary" @click="handleUserPickerSearch">查询</el-button>
          <el-button @click="handleUserPickerReset">重置</el-button>
        </el-space>
      </el-form-item>
    </el-form>

    <el-table v-loading="userPickerLoading" :data="userPickerData" border>
      <el-table-column prop="userId" label="ID" width="88" />
      <el-table-column prop="userName" label="用户昵称" min-width="160" />
      <el-table-column prop="phone" label="手机号" width="140" />
      <el-table-column label="头像" width="90">
        <template #default="{ row }">
          <el-image v-if="row.avatar" :src="row.avatar" class="table-image" fit="cover" :preview-src-list="[row.avatar]" preview-teleported />
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <div class="table-ops">
            <el-button size="small" type="primary" @click="selectGroupUser(row)">选择</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>
  </el-dialog>

  <el-dialog v-model="discountDialogVisible" title="修改优惠金额" width="420px">
    <el-form label-width="96px">
      <el-form-item label="优惠金额">
        <el-input-number v-model="discountForm.discountAmount" :min="0" :precision="2" style="width: 100%" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="discountDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="saveDiscount">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="statusDialogVisible" title="修改状态" width="420px" destroy-on-close>
    <el-form label-width="96px">
      <el-form-item label="状态">
        <el-select v-model="statusForm.status" style="width: 100%" placeholder="请选择状态">
          <el-option
            v-for="option in (config?.statusOptions || [])"
            :key="normalizeOption(option).value"
            :label="normalizeOption(option).label"
            :value="normalizeOption(option).value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="statusForm.remark" type="textarea" :rows="3" placeholder="选填备注" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="statusDialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="statusDialogLoading" @click="saveStatusDialog">确定</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="childDialogVisible" :title="childDialogTitle" width="1200px" destroy-on-close>
    <template v-if="childDialogConfig">
      <div class="child-toolbar">
        <el-space>
          <el-button v-if="childDialogStack.length" @click="restoreChildDialogFromStack">返回上级</el-button>
          <el-button v-if="childDialogConfig.createLabel && !childDialogMode" type="primary" @click="openChildForm('create')">{{ childDialogConfig.createLabel }}</el-button>
        </el-space>
      </div>
      <el-alert
        v-if="currentModule === 'parents' && childActionName === '孩子列表' && childDialogMode === 'create' && childDialogConfig.createTip"
        type="info"
        :closable="false"
        show-icon
        class="parent-pay-alert"
        :title="childDialogConfig.createTip"
      />

      <el-form v-if="childDialogConfig.filters?.length" :inline="true" class="search-grid" @submit.prevent>
        <el-form-item v-for="item in childDialogConfig.filters" :key="item.prop" :label="item.label">
          <el-input
            v-if="item.type === 'input'"
            v-model="childFilters[item.prop]"
            clearable
            :placeholder="item.placeholder || `请输入${item.label}`"
            @keyup.enter="handleChildSearch"
          />
          <el-select v-else-if="item.type === 'select'" v-model="childFilters[item.prop]" clearable :placeholder="item.placeholder || `请选择${item.label}`">
            <el-option v-for="option in item.options || []" :key="normalizeOption(option).value" :label="normalizeOption(option).label" :value="normalizeOption(option).value" />
          </el-select>
          <el-date-picker
            v-else-if="item.type === 'daterange'"
            v-model="childFilters[item.prop]"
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
            <el-button type="primary" @click="handleChildSearch">查询</el-button>
            <el-button @click="handleChildReset">重置</el-button>
          </el-space>
        </el-form-item>
      </el-form>

      <el-form v-if="childDialogMode && childDialogConfig.formFields?.length" label-width="96px" class="child-form-card">
        <el-form-item v-for="field in childDialogConfig.formFields" :key="field.prop" :label="field.label">
          <el-input v-if="field.type === 'input'" v-model="childFormModel[field.prop]" :placeholder="`请输入${field.label}`" />
          <div v-else-if="isImageUploadField(field)" class="dialog-upload-row">
            <el-image v-if="childFormModel[field.prop]" :src="childFormModel[field.prop]" class="dialog-upload-image" :preview-src-list="[childFormModel[field.prop]]" preview-teleported />
            <div v-else class="dialog-upload-placeholder">暂无图片</div>
            <el-upload :show-file-list="false" :http-request="(option) => handleImageUpload(option, childFormModel, field.prop)" accept="image/*">
              <el-button :loading="imageUploadLoading">上传图片</el-button>
            </el-upload>
          </div>
          <div v-else-if="isMediaUploadField(field)" class="dialog-media-upload">
            <div v-if="mediaUrlsOf(childFormModel[field.prop]).length" class="dialog-media-list">
              <div v-for="url in mediaUrlsOf(childFormModel[field.prop])" :key="url" class="dialog-media-item">
                <el-image
                  v-if="mediaKind(url) === 'image'"
                  :src="url"
                  class="dialog-upload-image"
                  fit="cover"
                  :preview-src-list="imagePreviewList(childFormModel[field.prop])"
                  preview-teleported
                />
                <audio v-else-if="mediaKind(url) === 'audio'" class="table-audio" controls :src="url" />
                <a v-else class="table-link" :href="url" target="_blank" rel="noopener">{{ mediaPreviewLabel(url) }}</a>
                <el-button link type="danger" @click="removeMediaUrl(childFormModel, field.prop, url)">移除</el-button>
              </div>
            </div>
            <div v-else class="dialog-upload-placeholder dialog-upload-placeholder--wide">暂无附件</div>
            <el-upload
              :show-file-list="false"
              :multiple="field.multiple !== false"
              :http-request="(option) => handleMediaUpload(option, childFormModel, field, field.prop)"
              :accept="field.accept || 'image/*,audio/*,video/*'"
            >
              <el-button :loading="imageUploadLoading">上传附件</el-button>
            </el-upload>
          </div>
          <el-input v-else-if="field.type === 'textarea'" v-model="childFormModel[field.prop]" type="textarea" :rows="3" :placeholder="`请输入${field.label}`" />
          <el-date-picker
            v-else-if="field.type === 'date'"
            v-model="childFormModel[field.prop]"
            type="date"
            value-format="YYYY-MM-DD"
            format="YYYY-MM-DD"
            style="width: 100%"
            :placeholder="`请选择${field.label}`"
          />
          <el-input-number v-else-if="field.type === 'number'" v-model="childFormModel[field.prop]" :min="0" style="width: 100%" />
          <el-select
            v-else-if="field.type === 'select' || field.type === 'gradeSelect' || field.type === 'classSelect'"
            v-model="childFormModel[field.prop]"
            style="width: 100%"
            clearable
            filterable
            :loading="(isTeacherSchoolField(field) && schoolOptionsLoading) || (isGradeField(field) && gradeOptionsLoading) || (isClassField(field) && classOptionsLoading)"
            :placeholder="`请选择${field.label}`"
          >
            <el-option v-for="option in getFieldOptions(field)" :key="normalizeOption(option).value" :label="normalizeOption(option).label" :value="normalizeOption(option).value" />
          </el-select>
        </el-form-item>
        <div class="child-form-actions">
          <el-button @click="childDialogMode = ''">取消</el-button>
          <el-button type="primary" @click="saveChildForm">保存</el-button>
        </div>
      </el-form>

      <el-table v-loading="childLoading" :data="childPagedRows" border>
        <el-table-column v-for="column in childDialogConfig.columns" :key="column.prop" :prop="column.prop" :label="column.label" :width="column.width" :min-width="column.minWidth" show-overflow-tooltip>
          <template #default="{ row }">
            <template v-if="isImageColumn(column)">
              <div v-if="imagePreviewList(row[column.prop] || row.imageUrls).length" class="table-media-row">
                <el-image
                  v-for="url in imagePreviewList(row[column.prop] || row.imageUrls).slice(0, 3)"
                  :key="url"
                  :src="url"
                  class="table-image"
                  fit="cover"
                  :preview-src-list="imagePreviewList(row[column.prop] || row.imageUrls)"
                  preview-teleported
                />
              </div>
              <span v-else>-</span>
            </template>
            <template v-else-if="isAudioColumn(column)">
              <audio v-if="firstMediaUrl(row[column.prop])" class="table-audio" controls :src="firstMediaUrl(row[column.prop])" />
              <span v-else>-</span>
            </template>
            <template v-else-if="isVideoColumn(column)">
              <a v-if="firstMediaUrl(row[column.prop])" class="table-link" :href="firstMediaUrl(row[column.prop])" target="_blank" rel="noopener">查看视频</a>
              <span v-else>-</span>
            </template>
            <el-tag v-else-if="column.type === 'status'" :type="Number(row[column.prop]) === 1 ? 'success' : 'info'">{{ statusText(row[column.prop]) }}</el-tag>
            <el-tag v-else-if="column.type === 'tag'" :type="tagType(row[column.prop])">{{ row[column.prop] }}</el-tag>
            <span v-else-if="column.type === 'sex'">{{ formatSex(row[column.prop]) }}</span>
            <span v-else-if="column.type === 'money'">{{ formatMoney(row[column.prop]) }}</span>
            <span v-else-if="column.linkType === 'teacher'" class="table-link-group">
              <template v-if="resolveTeacherLinks(row).length">
                <span v-for="(teacher, index) in resolveTeacherLinks(row)" :key="`${teacher.id || teacher.name}-${index}`">
                  <span v-if="index > 0" class="table-link-sep">、</span>
                  <a class="table-link" href="javascript:;" @click.stop="openTeacherDetail(teacher)">{{ teacher.name }}</a>
                </span>
              </template>
              <span v-else>-</span>
            </span>
            <a
              v-else-if="column.linkType === 'parent' && resolveParentTarget(row)"
              class="table-link"
              href="javascript:;"
              @click.stop="openParentDetail(row)"
            >{{ row[column.prop] || '-' }}</a>
            <a
              v-else-if="column.linkType === 'student' && resolveStudentTarget(row)"
              class="table-link"
              href="javascript:;"
              @click.stop="openStudentDetail(row)"
            >{{ row[column.prop] || '-' }}</a>
            <a
              v-else-if="column.prop === 'childrenText'"
              class="table-link"
              href="javascript:;"
              @click.stop="openParentDetail(row)"
            >{{ formatParentChildrenText(row) }}</a>
            <span v-else-if="column.prop === 'childrenCount'">{{ formatParentChildrenCount(row) }}</span>
            <span v-else>{{ formatPlainCell(row[column.prop]) }}</span>
          </template>
        </el-table-column>
        <el-table-column
          v-if="childDialogConfig.rowActions?.length"
          label="操作"
          fixed="right"
          :min-width="resolveActionColumnWidth(childDialogConfig.rowActions, 140, 72, 360)"
        >
          <template #default="{ row }">
            <div class="table-ops">
              <el-button
                v-for="action in childDialogConfig.rowActions"
                :key="action"
                size="small"
                :type="resolveActionButtonType(action)"
                @click="handleChildAction(action, row)"
              >{{ formatActionLabel(action) }}</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <BasePagination
        :current-page="childPageNum"
        :page-size="childPageSize"
        :page-sizes="[10, 20, 30, 50]"
        :total="childTotalCount"
        @update:currentPage="childPageNum = $event"
        @update:pageSize="childPageSize = $event; childPageNum = 1"
      />
    </template>
  </el-dialog>
</template>

<style scoped>
.edu-tabs {
  margin-bottom: 8px;
}

.module-alert {
  margin-bottom: 16px;
}

.parent-pay-alert {
  margin-bottom: 16px;
}

:deep(.is-map-address) {
  align-items: flex-start;
}

:deep(.is-map-address .el-form-item__content) {
  width: 100%;
}

.table-image {
  width: 52px;
  height: 52px;
  border-radius: 10px;
  background: #f5f7fa;
}

.table-link-group {
  display: inline;
  line-height: 1.5;
}

.table-link {
  color: var(--el-color-primary);
  cursor: pointer;
  text-decoration: none;
}

.table-link:hover {
  text-decoration: underline;
}

.table-link-sep {
  color: var(--el-text-color-regular);
}

.child-toolbar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 16px;
}

.child-form-card {
  margin-bottom: 16px;
  padding: 18px 18px 2px;
  border: 1px solid var(--el-border-color-light);
  border-radius: 14px;
  background: var(--el-fill-color-blank);
}

.child-form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding-bottom: 16px;
}

.dialog-upload-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.dialog-media-upload {
  display: flex;
  flex-direction: column;
  gap: 12px;
  width: 100%;
}

.dialog-media-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.dialog-media-item {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.dialog-upload-image {
  width: 72px;
  height: 72px;
  border-radius: 12px;
  background: #f5f7fa;
}

.dialog-upload-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 72px;
  height: 72px;
  border: 1px dashed var(--el-border-color);
  border-radius: 12px;
  color: var(--el-text-color-secondary);
  background: var(--el-fill-color-light);
}

.dialog-upload-placeholder--wide {
  width: 100%;
  min-height: 72px;
}

.table-media-row {
  display: flex;
  align-items: center;
  gap: 6px;
}

.table-audio {
  width: 180px;
  height: 32px;
}

.preview-media-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.preview-media-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.preview-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.preview-children {
  margin-top: 18px;
}

.preview-children-title {
  margin-bottom: 10px;
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.preview-children-list {
  display: grid;
  gap: 10px;
}

.preview-child-card {
  padding: 12px 14px;
  border: 1px solid var(--el-border-color-light);
  border-radius: 12px;
  background: var(--el-fill-color-blank);
}

.preview-child-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 14px;
  margin-top: 8px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.preview-item {
  padding: 14px 16px;
  border: 1px solid var(--el-border-color-light);
  border-radius: 12px;
  background: var(--el-fill-color-blank);
}

.preview-item span {
  display: block;
  margin-bottom: 6px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.preview-item strong {
  color: var(--el-text-color-primary);
  word-break: break-all;
}

.preview-images {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.preview-image {
  width: 72px;
  height: 72px;
  border-radius: 10px;
}
</style>
