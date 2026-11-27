<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppDialog from '@/components/common/AppDialog.vue'
import BasePagination from '@/components/common/BasePagination.vue'
import PageTopbar from '@/components/common/PageTopbar.vue'
import {
  addUserBalanceApi,
  getCollectWaterRecordsApi,
  getHelpOrdersApi,
  getPrizeRecordsApi,
  getPrizeRechargeRecordsApi,
  getUserCenterDetail,
  getUserStudentsApi,
  getUserActivitiesApi,
  getUserRenewRecordsApi,
  findUserByInvitationCodeApi,
  getUserAddressesApi,
  getUserArchiveDetailApi,
  getUserChatsApi,
  getUserCollectedInfosApi,
  getUserCommentsApi,
  getUserCreditRecordsApi,
  getUserCouponsApi,
  getUserDateBallJoinedApi,
  getUserDateBallPublishedApi,
  getUserExchangeRecordsApi,
  getUserLeaveMessagesApi,
  getUserIntegralDetailsApi,
  getUserIntegralSummaryApi,
  getUserMessagesApi,
  getUserMusicPlaysApi,
  getUserOrdersApi,
  getUserPaymentsApi,
  getUserShopOrdersApi,
  getUserTeamMembersApi,
  getUserVipValueDetailsApi,
  getUserVipValueSummaryApi,
  getUserWalletDetailsApi,
  getUserWithdrawalsApi,
  getUserActivityApplyApi,
  getUserSignRecordsApi,
  getUserActivityPhotosApi,
  getUserPrizeGoldenSummaryApi,
  getTearoomListApi,
  getVipCardListApi,
  getVipListApi,
  getArtificerDetailApi,
  getArtificerMyCommentsApi,
  getArtificerOrdersApi,
  getArtificerProjectsApi,
  getArtificerReceivedCommentsApi,
  getArtificerStatsApi,
  getArtificerCreditMessagesApi,
  getArtificerLocationsApi,
  getArtificerBusyTimesApi,
  getPrizeGoldenDetailsApi,
  setUserVipCardApi,
  toggleUserStatusApi,
  createUserVipValueApi,
  deleteUserCommentApi,
  deleteUserVipValueApi,
  updateArtificerApi,
  updateArtificerBusyTimesApi,
  updateUserCreateCountApi,
  updateUserCenterApi,
  updateUserCreditScoreApi,
  updateUserIntegralApi,
  updateUserInviteMoneyApi,
  updateUserPrizeGoldenApi,
  updateUserSafetyMoneyApi,
} from '@/api/modules/user-center'
import { uploadMerchantImageApi } from '@/api/modules/merchant-center'
import { validateForm } from '@/utils/form'
import { extractUploadUrl, joinImageList, splitImageList } from '@/utils/image'
import { confirmAction, showError, showSuccess } from '@/utils/modal'
import { isAuth } from '@/utils/tool'

const route = useRoute()
const router = useRouter()

const activeTab = ref('profile')
const loading = ref(false)
const fieldDialogVisible = ref(false)
const fieldDialogLoading = ref(false)
const vipDialogVisible = ref(false)
const vipDialogLoading = ref(false)
const vipCardDialogVisible = ref(false)
const vipCardDialogLoading = ref(false)
const valueDialogVisible = ref(false)
const valueDialogLoading = ref(false)
const coachDialogVisible = ref(false)
const coachDialogLoading = ref(false)
const coachBusyDialogVisible = ref(false)
const coachBusyDialogLoading = ref(false)
const vipValueEditDialogVisible = ref(false)
const vipValueEditDialogLoading = ref(false)
const fieldFormRef = ref()

const archiveData = ref({})
const userEntity = ref({})
const userCertification = ref({})
const integralSummary = ref({})
const vipValueSummary = ref({})
const vipOptions = ref([])
const vipCardOptions = ref([])
const artificer = ref(null)
const prizeGoldenSummary = ref({})
const tearoomOptions = ref([])
const selectedTearoomId = ref('')

const fieldDialog = reactive({
  title: '',
  type: 'text',
  field: '',
  value: '',
})

const vipForm = reactive({
  vipIndex: '',
})

const vipCardForm = reactive({
  vipCardId: '',
})

const valueDialog = reactive({
  mode: '',
  title: '',
  type: 1,
  amount: '',
  remark: '',
  isVip: 2,
})

const messageState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const withdrawState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const walletState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const paymentState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false, startTime: '', endTime: '' })
const integralState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const vipValueState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const userCreditRecordState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const teamState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const commentState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const couponState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const exchangeState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const renewState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const orderState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const activityState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const applyState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const signState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const activityPhotoState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const shopOrderState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const chatState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const myStudentState = reactive({ list: [], total: 0, page: 1, size: 10 })
const dateBallPublishState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const dateBallJoinState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const leaveMessageState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const addressState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const coachCommentState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const coachReceivedCommentState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const coachOrderState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const coachReceiveOrderState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const coachProjectState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const coachStatState = ref({})
const coachCreditState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const coachLocationState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const musicState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const collectInfoState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const helpOrderState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const collectWaterState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const prizeGoldenDetailState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const prizeState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const prizeRechargeState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const coachBusyState = reactive({ list: [], total: 0, page: 1, size: 10, loading: false })
const coachBusySource = ref({})

const coachForm = reactive({
  artificerId: '',
  userId: '',
  artificerName: '',
  city: '',
  content: '',
  artificerImg: '',
  certificate: '',
  lifePhoto: '',
})

const coachCertificateList = ref([])
const coachLifePhotoList = ref([])
const coachImageUploading = ref(false)

const coachBusyForm = reactive({
  id: '',
  artificerTimeId: '',
  week: '',
  dateTime: '',
  startTime: '',
  endTime: '',
  status: 1,
})

const vipValueEditForm = reactive({
  classify: 1,
  money: '',
  ordersNo: '',
})

const fieldRules = {
  value: [{ required: true, message: '请输入内容', trigger: 'blur' }],
}

const currentUserId = computed(() => Number(route.params.id || 0))
const userStatusText = computed(() => (Number(userEntity.value?.status || 1) === 1 ? '正常' : '禁用'))
const userStatusTag = computed(() => (Number(userEntity.value?.status || 1) === 1 ? 'success' : 'danger'))
const pagedMyStudents = computed(() => {
  const start = (myStudentState.page - 1) * myStudentState.size
  return myStudentState.list.slice(start, start + myStudentState.size)
})
const authStatusText = computed(() => {
  const status = Number(userCertification.value?.status ?? -1)
  if (status === 0) return '待审核'
  if (status === 1) return '审核成功'
  if (status === 2) return '已拒绝'
  return '未认证'
})
const photoList = computed(() => splitImages(userEntity.value?.photo))
const userPhotoList = computed(() => splitImages(userEntity.value?.userPhoto))
const coachCertificates = computed(() => splitImages(artificer.value?.certificate))
const coachLifePhotos = computed(() => splitImages(artificer.value?.lifePhoto))
const isCoachUser = computed(() => Number(userEntity.value?.isAuthentication) === 2 && !!artificer.value?.artificerId)

function splitImages(value) {
  return String(value || '')
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean)
}

function calcAge(value) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '-'
  const now = new Date()
  let age = now.getFullYear() - date.getFullYear()
  const passedBirthday = now.getMonth() > date.getMonth() || (now.getMonth() === date.getMonth() && now.getDate() >= date.getDate())
  if (!passedBirthday) age -= 1
  return age >= 0 ? `${age}` : '-'
}

function studentStatusText(value) {
  return Number(value) === 1 ? '在读' : Number(value) === 2 ? '请假' : '停托'
}

async function initMyStudents() {
  const userId = Number(route.params.id || userEntity.value?.userId || 0)
  if (!userId) {
    myStudentState.list = []
    myStudentState.total = 0
    return
  }
  try {
    const data = await getUserStudentsApi({
      userId,
      page: myStudentState.page,
      limit: myStudentState.size,
    })
    myStudentState.list = (data.list || []).map((item) => ({
      ...item,
      integral: item.integral ?? item.points ?? 0,
      custodyClassName: item.custodyClassName || item.custodyClass || '',
    }))
    myStudentState.total = data.total || myStudentState.list.length
  } catch (error) {
    myStudentState.list = []
    myStudentState.total = 0
  }
  if ((myStudentState.page - 1) * myStudentState.size >= myStudentState.total) {
    myStudentState.page = 1
  }
}

function formatMoney(value) {
  const amount = Number(value || 0)
  return `${Number.isFinite(amount) ? amount.toFixed(2) : '0.00'}元`
}

function formatNullable(value, fallback = '-') {
  return value === 0 || value ? value : fallback
}

function resolveListData(data) {
  return Array.isArray(data) ? data : data?.list || data?.records || data?.content || []
}

function resolveTotal(data, list) {
  if (Array.isArray(data)) return data.length
  return Number(data?.totalCount || data?.total || data?.totalElements || data?.count || list.length || 0)
}

function imagePreviewList(row) {
  return splitImages(row?.photo || row?.photos || row?.img || row?.imgUrl || row?.image || row?.imageUrl)
}

function activityPhotoValue(row) {
  return row?.photo || row?.photos || row?.img || row?.imgUrl || row?.image || row?.imageUrl || ''
}

function activityPhotoId(row) {
  return row?.activityPhotoId || row?.photoId || row?.id || '-'
}

function coachBusyStatusText(value) {
  const map = { 0: '禁用', 1: '启用', 2: '忙碌' }
  return map[Number(value)] || formatNullable(value)
}

function creditRecordAmount(row) {
  return row?.score ?? row?.creditScore ?? row?.num ?? row?.money ?? 0
}

function paymentTypeText(value) {
  const map = {
    1: 'app微信',
    2: '微信公众号',
    3: '微信小程序',
    4: '支付宝',
    5: '支付宝H5',
    6: '系统充值',
  }
  return map[Number(value)] || '-'
}

function paymentStatusText(value) {
  const map = {
    0: '待支付',
    1: '支付成功',
    2: '支付失败',
  }
  return map[Number(value)] || '-'
}

function withdrawTypeText(value) {
  const map = {
    1: '支付宝',
    2: '微信小程序',
    3: '微信公众号',
  }
  return map[Number(value)] || '-'
}

function withdrawStatusText(value) {
  const map = {
    0: '待转账',
    1: '已转账',
    '-1': '已退款',
  }
  return map[Number(value)] || '-'
}

function vipValueTypeText(value) {
  return Number(value) === 1 ? '充值' : '消费'
}

function isIncrease(value) {
  return Number(value) === 1
}

function couponStatusText(value) {
  const map = { 1: '未使用', 2: '已使用', 3: '已过期' }
  return map[Number(value)] || '-'
}

function orderStatusText(value) {
  const map = { 1: '待支付', 2: '待使用', 3: '使用中', 4: '已完成', 5: '已取消', 6: '待评价', 7: '已退款', 8: '已失效' }
  return map[Number(value)] || '-'
}

function payWayText(value) {
  const map = { 1: '微信', 2: '支付宝', 3: '零钱', 4: '支付宝', 5: '零钱' }
  return map[Number(value)] || '-'
}

function activityStatusText(value) {
  const map = { 1: '报名中', 2: '进行中', 3: '已结束', 5: '已取消', 6: '待开始', 7: '待审核', 8: '已拒绝' }
  return map[Number(value)] || '-'
}

function dateBallStatusText(value) {
  const map = { 1: '待开始', 2: '进行中', 3: '已结束', 4: '已取消' }
  return map[Number(value)] || '-'
}

function joinedDateBallStatusText(value) {
  const map = { 1: '待签到', 2: '已签到', 3: '已结束', 4: '已取消' }
  return map[Number(value)] || '-'
}

function buildRangeDate(type) {
  const now = new Date()
  const year = now.getFullYear()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  if (type === 'start') {
    return `${year}-${month}-01`
  }
  return `${year}-${month}-${day}`
}

function prev() {
  router.back()
}

function goToUser(userId) {
  if (!userId) return
  router.push(`/users/${userId}`)
}

async function goToInviter(code) {
  if (!code) return
  const detail = await findUserByInvitationCodeApi(code)
  const userId = detail?.userId || detail?.id
  if (!userId) {
    showError('未找到邀请人信息')
    return
  }
  goToUser(userId)
}

function normalizeArchiveUser(data = {}, fallback = {}) {
  const source = data?.userEntity || data || {}
  const user = {
    ...fallback,
    ...source,
    money: source.money ?? source.balance ?? fallback.money ?? fallback.balance ?? data?.money ?? data?.balance ?? 0,
    shopMoney: source.shopMoney ?? fallback.shopMoney ?? data?.shopMoney ?? 0,
    inviteMoney: source.inviteMoney ?? fallback.inviteMoney ?? data?.inviteMoney ?? 0,
    cashDeposit: source.cashDeposit ?? source.safetyMoney ?? fallback.cashDeposit ?? fallback.safetyMoney ?? data?.cashDeposit ?? data?.safetyMoney ?? 0,
    createCount: source.createCount ?? fallback.createCount ?? data?.createCount ?? 0,
    creditScore: source.creditScore ?? fallback.creditScore ?? data?.creditScore ?? 0,
    userGoodsName: source.userGoodsName ?? fallback.userGoodsName ?? data?.userGoodsName ?? '',
    vipCardName: source.vipCardName ?? fallback.vipCardName ?? data?.vipCardName ?? data?.vipCard?.cardName ?? '',
    vipCardId: source.vipCardId ?? fallback.vipCardId ?? data?.vipCardId ?? data?.vipCard?.vipCardId ?? '',
  }
  if (user.vipIndex && !user.vipName) {
    const matched = vipOptions.value.find((item) => item.value === Number(user.vipIndex))
    if (matched) {
      user.vipName = matched.label
    }
  }
  return user
}

async function loadOptions() {
  const [vipList, vipCardList, tearoomList] = await Promise.all([getVipListApi(), getVipCardListApi(), getTearoomListApi({ page: 1, limit: 100, tearoomName: '' }).catch(() => ({ list: [] }))])
  vipOptions.value = (vipList || []).map((item) => ({
    label: item.vipName || item.name || `会员${item.vipIndex || item.id || ''}`,
    value: Number(item.vipIndex ?? item.id ?? item.vipId ?? 0),
  })).filter((item) => item.value)
  vipCardOptions.value = (vipCardList || []).map((item) => ({
    label: item.cardName || item.vipCardName || item.name || `周期卡${item.vipCardId || item.id || ''}`,
    value: Number(item.vipCardId ?? item.id ?? 0),
  })).filter((item) => item.value)
  tearoomOptions.value = (tearoomList?.list || tearoomList?.records || []).map((item) => ({
    label: item.tearoomName || item.name || `场馆${item.tearoomId || item.id || ''}`,
    value: Number(item.tearoomId ?? item.id ?? 0),
  })).filter((item) => item.value)
  if (!selectedTearoomId.value && tearoomOptions.value.length) {
    selectedTearoomId.value = tearoomOptions.value[0].value
  }
}

async function loadBaseData() {
  if (!currentUserId.value) return
  loading.value = true
  try {
    const [archive, listDetail, integral, vipValue] = await Promise.all([
      getUserArchiveDetailApi(currentUserId.value),
      getUserCenterDetail(currentUserId.value).catch(() => null),
      getUserIntegralSummaryApi(currentUserId.value),
      getUserVipValueSummaryApi(currentUserId.value),
    ])
    archiveData.value = archive || {}
    userEntity.value = normalizeArchiveUser(archive || {}, listDetail || {})
    userCertification.value = archive?.userCertification || {}
    integralSummary.value = integral || {}
    vipValueSummary.value = vipValue || {}
    vipForm.vipIndex = userEntity.value?.vipIndex ? Number(userEntity.value.vipIndex) : ''
    vipCardForm.vipCardId = userEntity.value?.vipCardId ? Number(userEntity.value.vipCardId) : ''
    await loadPrizeGoldenSummary()
    artificer.value = null
    if (archive?.artificer?.artificerId) {
      artificer.value = await getArtificerDetailApi(archive.artificer.artificerId)
    }
  } finally {
    loading.value = false
  }
}

async function loadPrizeGoldenSummary() {
  if (!currentUserId.value) return
  const tearoomId = selectedTearoomId.value || tearoomOptions.value[0]?.value || ''
  if (!tearoomId) {
    prizeGoldenSummary.value = {}
    return
  }
  prizeGoldenSummary.value = await getUserPrizeGoldenSummaryApi({ userId: currentUserId.value, tearoomId }).catch(() => ({}))
}

async function loadMessages() {
  messageState.loading = true
  try {
    const data = await getUserMessagesApi({
      userId: currentUserId.value,
      page: messageState.page,
      limit: messageState.size,
      state: 5,
    })
    messageState.list = data?.list || []
    messageState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    messageState.loading = false
  }
}

async function loadWithdrawals() {
  withdrawState.loading = true
  try {
    const data = await getUserWithdrawalsApi({
      userId: currentUserId.value,
      page: withdrawState.page,
      limit: withdrawState.size,
    })
    withdrawState.list = data?.list || []
    withdrawState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    withdrawState.loading = false
  }
}

async function loadWalletDetails() {
  walletState.loading = true
  try {
    const data = await getUserWalletDetailsApi({
      userId: currentUserId.value,
      page: walletState.page,
      limit: walletState.size,
    })
    walletState.list = data?.list || []
    walletState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    walletState.loading = false
  }
}

async function loadPayments() {
  paymentState.loading = true
  try {
    const data = await getUserPaymentsApi({
      userId: currentUserId.value,
      page: paymentState.page,
      limit: paymentState.size,
      startTime: paymentState.startTime || buildRangeDate('start'),
      endTime: paymentState.endTime || buildRangeDate('end'),
    })
    paymentState.list = data?.list || []
    paymentState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    paymentState.loading = false
  }
}

async function loadIntegralDetails() {
  integralState.loading = true
  try {
    const data = await getUserIntegralDetailsApi({
      userId: currentUserId.value,
      page: integralState.page,
      limit: integralState.size,
    })
    integralState.list = data?.records || data?.list || []
    integralState.total = Number(data?.total || data?.totalCount || 0)
  } finally {
    integralState.loading = false
  }
}

async function loadVipValueDetails() {
  vipValueState.loading = true
  try {
    const data = await getUserVipValueDetailsApi({
      userId: currentUserId.value,
      page: vipValueState.page,
      limit: vipValueState.size,
    })
    vipValueState.list = data?.records || data?.list || []
    vipValueState.total = Number(data?.total || data?.totalCount || 0)
  } finally {
    vipValueState.loading = false
  }
}

async function loadUserCreditRecords() {
  userCreditRecordState.loading = true
  try {
    const data = await getUserCreditRecordsApi({ userId: currentUserId.value, page: userCreditRecordState.page, limit: userCreditRecordState.size })
    userCreditRecordState.list = resolveListData(data)
    userCreditRecordState.total = resolveTotal(data, userCreditRecordState.list)
  } finally {
    userCreditRecordState.loading = false
  }
}

async function loadTeamMembers() {
  teamState.loading = true
  try {
    const data = await getUserTeamMembersApi({
      userId: currentUserId.value,
      page: teamState.page,
      limit: teamState.size,
      type: 1,
    })
    teamState.list = data?.list || []
    teamState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    teamState.loading = false
  }
}

async function loadComments() {
  commentState.loading = true
  try {
    const data = await getUserCommentsApi({ userId: currentUserId.value, page: commentState.page, limit: commentState.size })
    commentState.list = data?.list || []
    commentState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    commentState.loading = false
  }
}

async function removeComment(row) {
  const commentId = row?.commentId || row?.id
  if (!commentId) return
  await confirmAction('确定删除该评价吗？')
  await deleteUserCommentApi(commentId)
  showSuccess('评价已删除')
  await loadComments()
}

async function loadCoupons() {
  couponState.loading = true
  try {
    const data = await getUserCouponsApi({ userId: currentUserId.value, page: Math.max(couponState.page - 1, 0), size: couponState.size })
    couponState.list = data?.content || data?.list || []
    couponState.total = Number(data?.totalElements || data?.totalCount || data?.total || 0)
  } finally {
    couponState.loading = false
  }
}

async function loadExchangeRecords() {
  exchangeState.loading = true
  try {
    const data = await getUserExchangeRecordsApi({ userId: currentUserId.value, page: exchangeState.page, limit: exchangeState.size, state: 100 })
    exchangeState.list = data?.list || []
    exchangeState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    exchangeState.loading = false
  }
}

async function loadRenewRecords() {
  renewState.loading = true
  try {
    const data = await getUserRenewRecordsApi({ userId: currentUserId.value, page: renewState.page, limit: renewState.size })
    renewState.list = resolveListData(data)
    renewState.total = resolveTotal(data, renewState.list)
  } finally {
    renewState.loading = false
  }
}

async function loadOrders() {
  orderState.loading = true
  try {
    const data = await getUserOrdersApi({ userId: currentUserId.value, page: orderState.page, limit: orderState.size, phone: '', userName: '', goodsName: '', ordersNo: '', status: '' })
    orderState.list = data?.list || []
    orderState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    orderState.loading = false
  }
}

async function loadActivities() {
  activityState.loading = true
  try {
    const data = await getUserActivitiesApi({ userId: currentUserId.value, page: activityState.page, limit: activityState.size, userName: '', phone: '', status: '', activityName: '', city: '', activityType: '', gameId: '' })
    activityState.list = data?.list || []
    activityState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    activityState.loading = false
  }
}

async function loadActivityApply() {
  applyState.loading = true
  try {
    const data = await getUserActivityApplyApi({ userId: currentUserId.value, page: applyState.page, limit: applyState.size, status: '', activityId: '', activityName: '', userName: '', phone: '' })
    applyState.list = data?.list || []
    applyState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    applyState.loading = false
  }
}

async function loadSignRecords() {
  signState.loading = true
  try {
    const data = await getUserSignRecordsApi({ userId: currentUserId.value, page: signState.page, limit: signState.size, activityId: '', activityName: '', userName: '', phone: '' })
    signState.list = resolveListData(data)
    signState.total = resolveTotal(data, signState.list)
  } finally {
    signState.loading = false
  }
}

async function loadActivityPhotos() {
  activityPhotoState.loading = true
  try {
    const data = await getUserActivityPhotosApi({ userId: currentUserId.value, page: activityPhotoState.page, limit: activityPhotoState.size, activityId: '', activityName: '' })
    activityPhotoState.list = resolveListData(data)
    activityPhotoState.total = resolveTotal(data, activityPhotoState.list)
  } finally {
    activityPhotoState.loading = false
  }
}

async function loadShopOrders() {
  shopOrderState.loading = true
  try {
    const data = await getUserShopOrdersApi({ userId: currentUserId.value, page: shopOrderState.page, limit: shopOrderState.size })
    shopOrderState.list = data?.list || []
    shopOrderState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    shopOrderState.loading = false
  }
}

async function loadChats() {
  chatState.loading = true
  try {
    const data = await getUserChatsApi({ userId: currentUserId.value, page: chatState.page, limit: chatState.size, prompt: '', answer: '' })
    const rows = data?.records || data?.list || []
    chatState.list = rows.map((row) => {
      const prompt = row.prompt || ''
      const answer = row.answer || ''
      const content = row.content || [prompt, answer].filter(Boolean).join('\n') || ''
      return {
        ...row,
        chatId: row.chatId ?? row.id ?? '',
        content,
        senderRoleText: row.senderRoleText || (content ? '用户' : '--'),
      }
    })
    chatState.total = Number(data?.total || data?.totalCount || 0)
  } finally {
    chatState.loading = false
  }
}

async function loadDateBallPublished() {
  dateBallPublishState.loading = true
  try {
    const data = await getUserDateBallPublishedApi({ userId: currentUserId.value, page: dateBallPublishState.page, limit: dateBallPublishState.size, status: '', ballType: '', tearoomName: '', userName: '', phone: '', dateBallClassify: '' })
    dateBallPublishState.list = data?.list || []
    dateBallPublishState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    dateBallPublishState.loading = false
  }
}

async function loadDateBallJoined() {
  dateBallJoinState.loading = true
  try {
    const data = await getUserDateBallJoinedApi({ userId: currentUserId.value, page: dateBallJoinState.page, limit: dateBallJoinState.size, dateBallId: '', userName: '', phone: '' })
    dateBallJoinState.list = data?.list || []
    dateBallJoinState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    dateBallJoinState.loading = false
  }
}

async function loadLeaveMessages() {
  leaveMessageState.loading = true
  try {
    const data = await getUserLeaveMessagesApi({ userId: currentUserId.value, page: leaveMessageState.page, limit: leaveMessageState.size, userName: '', phone: '', content: '', startTime: '', endTime: '', isDelete: '' })
    leaveMessageState.list = data?.list || []
    leaveMessageState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    leaveMessageState.loading = false
  }
}

async function loadAddresses() {
  addressState.loading = true
  try {
    const data = await getUserAddressesApi({ userId: currentUserId.value, page: addressState.page, limit: addressState.size })
    addressState.list = Array.isArray(data) ? data : data?.list || data?.records || []
    addressState.total = Array.isArray(data) ? data.length : Number(data?.totalCount || data?.total || 0)
  } finally {
    addressState.loading = false
  }
}

async function loadCoachComments() {
  if (!artificer.value?.artificerId) return
  coachCommentState.loading = true
  try {
    const data = await getArtificerMyCommentsApi({ userId: currentUserId.value, page: coachCommentState.page, limit: coachCommentState.size })
    coachCommentState.list = data?.list || []
    coachCommentState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    coachCommentState.loading = false
  }
}

async function loadCoachReceivedComments() {
  if (!artificer.value?.artificerId) return
  coachReceivedCommentState.loading = true
  try {
    const data = await getArtificerReceivedCommentsApi({ id: artificer.value.artificerId, page: coachReceivedCommentState.page, limit: coachReceivedCommentState.size })
    coachReceivedCommentState.list = data?.list || []
    coachReceivedCommentState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    coachReceivedCommentState.loading = false
  }
}

async function loadCoachOrders() {
  coachOrderState.loading = true
  try {
    const data = await getArtificerOrdersApi({ userId: currentUserId.value, page: coachOrderState.page, limit: coachOrderState.size, status: '' })
    coachOrderState.list = data?.list || []
    coachOrderState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    coachOrderState.loading = false
  }
}

async function loadCoachReceiveOrders() {
  if (!artificer.value?.artificerId) return
  coachReceiveOrderState.loading = true
  try {
    const data = await getArtificerOrdersApi({ artificerId: artificer.value.artificerId, page: coachReceiveOrderState.page, limit: coachReceiveOrderState.size, status: '' })
    coachReceiveOrderState.list = data?.list || []
    coachReceiveOrderState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    coachReceiveOrderState.loading = false
  }
}

async function loadCoachProjects() {
  if (!artificer.value?.artificerId) return
  coachProjectState.loading = true
  try {
    const data = await getArtificerProjectsApi({ artificerId: artificer.value.artificerId, status: '' })
    coachProjectState.list = Array.isArray(data) ? data : data?.list || data?.records || []
    coachProjectState.total = coachProjectState.list.length
  } finally {
    coachProjectState.loading = false
  }
}

async function loadCoachStats() {
  coachStatState.value = await getArtificerStatsApi({ userId: currentUserId.value, startTime: paymentState.startTime || '', endTime: paymentState.endTime || '' })
}

async function loadCoachCreditMessages() {
  coachCreditState.loading = true
  try {
    const data = await getArtificerCreditMessagesApi({ userId: currentUserId.value, page: coachCreditState.page, limit: coachCreditState.size, state: 8 })
    coachCreditState.list = data?.list || []
    coachCreditState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    coachCreditState.loading = false
  }
}

async function loadCoachLocations() {
  coachLocationState.loading = true
  try {
    const data = await getArtificerLocationsApi({ userId: currentUserId.value, page: coachLocationState.page, limit: coachLocationState.size, artificerName: '', phone: '' })
    coachLocationState.list = data?.list || []
    coachLocationState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    coachLocationState.loading = false
  }
}

async function loadMusicPlays() {
  musicState.loading = true
  try {
    const data = await getUserMusicPlaysApi({ userId: currentUserId.value, page: musicState.page, limit: musicState.size })
    musicState.list = data?.list || []
    musicState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    musicState.loading = false
  }
}

async function loadCollectedInfos() {
  collectInfoState.loading = true
  try {
    const data = await getUserCollectedInfosApi({ userId: currentUserId.value, page: collectInfoState.page, limit: collectInfoState.size })
    collectInfoState.list = data?.records || data?.list || []
    collectInfoState.total = Number(data?.total || data?.totalCount || 0)
  } finally {
    collectInfoState.loading = false
  }
}

async function loadHelpOrders() {
  helpOrderState.loading = true
  try {
    const data = await getHelpOrdersApi({ userId: currentUserId.value, page: helpOrderState.page, limit: helpOrderState.size, phone: '', status: '', tearoomName: '', serviceName: '' })
    helpOrderState.list = data?.list || []
    helpOrderState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    helpOrderState.loading = false
  }
}

async function loadCollectWater() {
  collectWaterState.loading = true
  try {
    const data = await getCollectWaterRecordsApi({ userId: currentUserId.value, page: collectWaterState.page, limit: collectWaterState.size, phone: '', userName: '', dateTime: '' })
    collectWaterState.list = data?.list || []
    collectWaterState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    collectWaterState.loading = false
  }
}

async function loadPrizeGoldenDetails() {
  prizeGoldenDetailState.loading = true
  try {
    const tearoomId = selectedTearoomId.value || ''
    const data = await getPrizeGoldenDetailsApi({ userId: currentUserId.value, tearoomId, page: prizeGoldenDetailState.page, limit: prizeGoldenDetailState.size })
    prizeGoldenDetailState.list = resolveListData(data)
    prizeGoldenDetailState.total = resolveTotal(data, prizeGoldenDetailState.list)
  } finally {
    prizeGoldenDetailState.loading = false
  }
}

async function loadPrizeRecords() {
  prizeState.loading = true
  try {
    const data = await getPrizeRecordsApi({ userId: currentUserId.value, page: prizeState.page, limit: prizeState.size, platform: '' })
    prizeState.list = data?.list || []
    prizeState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    prizeState.loading = false
  }
}

async function loadPrizeRechargeRecords() {
  prizeRechargeState.loading = true
  try {
    const data = await getPrizeRechargeRecordsApi({ userId: currentUserId.value, page: prizeRechargeState.page, limit: prizeRechargeState.size })
    prizeRechargeState.list = data?.list || []
    prizeRechargeState.total = Number(data?.totalCount || data?.total || 0)
  } finally {
    prizeRechargeState.loading = false
  }
}

async function loadCoachBusyTimes() {
  if (!artificer.value?.artificerId) return
  coachBusyState.loading = true
  try {
    const data = await getArtificerBusyTimesApi({ artificerId: artificer.value.artificerId, page: coachBusyState.page, limit: coachBusyState.size })
    coachBusyState.list = resolveListData(data)
    coachBusyState.total = resolveTotal(data, coachBusyState.list)
  } finally {
    coachBusyState.loading = false
  }
}

async function loadActiveTabData() {
  if (activeTab.value === 'messages') return loadMessages()
  if (activeTab.value === 'withdrawals') return loadWithdrawals()
  if (activeTab.value === 'wallet') return loadWalletDetails()
  if (activeTab.value === 'payments') return loadPayments()
  if (activeTab.value === 'vip-value') return loadVipValueDetails()
  if (activeTab.value === 'user-credit-records') return loadUserCreditRecords()
  if (activeTab.value === 'team') return loadTeamMembers()
  if (activeTab.value === 'comments') return loadComments()
  if (activeTab.value === 'coupons') return loadCoupons()
  if (activeTab.value === 'exchange') return loadExchangeRecords()
  if (activeTab.value === 'renew') return loadRenewRecords()
  if (activeTab.value === 'orders') return loadOrders()
  if (activeTab.value === 'activities') return loadActivities()
  if (activeTab.value === 'activity-apply') return loadActivityApply()
  if (activeTab.value === 'activity-sign') return loadSignRecords()
  if (activeTab.value === 'activity-photos') return loadActivityPhotos()
  if (activeTab.value === 'shop-orders') return loadShopOrders()
  if (activeTab.value === 'chats') return loadChats()
  if (activeTab.value === 'dateball-publish') return loadDateBallPublished()
  if (activeTab.value === 'dateball-join') return loadDateBallJoined()
  if (activeTab.value === 'leave-messages') return loadLeaveMessages()
  if (activeTab.value === 'addresses') return loadAddresses()
  if (activeTab.value === 'coach-comments') return loadCoachComments()
  if (activeTab.value === 'coach-received-comments') return loadCoachReceivedComments()
  if (activeTab.value === 'coach-orders') return loadCoachOrders()
  if (activeTab.value === 'coach-receive-orders') return loadCoachReceiveOrders()
  if (activeTab.value === 'coach-projects') return loadCoachProjects()
  if (activeTab.value === 'coach-stats') return loadCoachStats()
  if (activeTab.value === 'coach-credit') return loadCoachCreditMessages()
  if (activeTab.value === 'coach-locations') return loadCoachLocations()
  if (activeTab.value === 'music') return loadMusicPlays()
  if (activeTab.value === 'collected-infos') return loadCollectedInfos()
  if (activeTab.value === 'help-orders') return loadHelpOrders()
  if (activeTab.value === 'collect-water') return loadCollectWater()
  if (activeTab.value === 'prize-count-details') return loadPrizeGoldenDetails()
  if (activeTab.value === 'prizes') return loadPrizeRecords()
  if (activeTab.value === 'prize-recharge') return loadPrizeRechargeRecords()
  if (activeTab.value === 'coach-busy') return loadCoachBusyTimes()
  return Promise.resolve()
}

function openFieldDialog(field) {
  fieldDialog.field = field
  fieldDialog.type = field === 'birthday' ? 'date' : 'text'
  const titleMap = {
    userName: '修改微信名称',
    phone: '修改手机号',
    inviterCode: '修改邀请人邀请码',
    vipNo: '修改会员编号',
    birthday: '修改生日',
  }
  fieldDialog.title = titleMap[field] || '修改信息'
  fieldDialog.value = userEntity.value?.[field] || ''
  fieldDialogVisible.value = true
}

async function submitFieldDialog() {
  const valid = await validateForm(fieldFormRef)
  if (!valid) return
  fieldDialogLoading.value = true
  try {
    await updateUserCenterApi({
      userId: currentUserId.value,
      [fieldDialog.field]: String(fieldDialog.value || '').trim(),
    })
    fieldDialogVisible.value = false
    showSuccess('修改成功')
    await loadBaseData()
  } finally {
    fieldDialogLoading.value = false
  }
}

function openVipDialog() {
  vipForm.vipIndex = userEntity.value?.vipIndex ? Number(userEntity.value.vipIndex) : ''
  vipDialogVisible.value = true
}

async function submitVipDialog() {
  vipDialogLoading.value = true
  try {
    await updateUserCenterApi({
      userId: currentUserId.value,
      vipIndex: vipForm.vipIndex || '',
    })
    vipDialogVisible.value = false
    showSuccess('会员等级已更新')
    await loadBaseData()
  } finally {
    vipDialogLoading.value = false
  }
}

function openVipCardDialog() {
  vipCardForm.vipCardId = userEntity.value?.vipCardId ? Number(userEntity.value.vipCardId) : ''
  vipCardDialogVisible.value = true
}

async function submitVipCardDialog() {
  vipCardDialogLoading.value = true
  try {
    await setUserVipCardApi(currentUserId.value, vipCardForm.vipCardId || null)
    vipCardDialogVisible.value = false
    showSuccess('周期卡已更新')
    await loadBaseData()
  } finally {
    vipCardDialogLoading.value = false
  }
}

async function cancelVipCard() {
  await confirmAction('确定取消该用户周期卡吗？')
  await setUserVipCardApi(currentUserId.value, null)
  showSuccess('周期卡已取消')
  await loadBaseData()
}

async function changeStatus() {
  await confirmAction('确定更改当前用户状态吗？')
  await toggleUserStatusApi(currentUserId.value)
  showSuccess('用户状态已更新')
  await loadBaseData()
}

function openValueDialog(mode) {
  const titleMap = {
    balance: '系统充值',
    inviteMoney: '修改分销收益',
    safetyMoney: '修改保证金',
    integral: '修改积分',
    credit: '修改信用分',
    createCount: '修改次数',
    prizeCount: '修改抽奖次数',
  }
  valueDialog.mode = mode
  valueDialog.title = titleMap[mode] || '修改数值'
  valueDialog.type = 1
  valueDialog.amount = ''
  valueDialog.remark = ''
  valueDialog.isVip = 2
  valueDialogVisible.value = true
}

async function submitValueDialog() {
  const amount = Number(valueDialog.amount)
  if (!Number.isFinite(amount) || amount < 0) {
    showError('请输入有效数值')
    return
  }
  if (valueDialog.type === 2) {
    if (valueDialog.mode === 'balance' && amount > Number(userEntity.value.money || 0)) {
      showError(`减少金额不能大于${userEntity.value.money || 0}`)
      return
    }
    if (valueDialog.mode === 'inviteMoney' && amount > Number(userEntity.value.inviteMoney || 0)) {
      showError(`减少金额不能大于${userEntity.value.inviteMoney || 0}`)
      return
    }
    if (valueDialog.mode === 'safetyMoney' && amount > Number(userEntity.value.cashDeposit || 0)) {
      showError(`减少金额不能大于${userEntity.value.cashDeposit || 0}`)
      return
    }
  }
  valueDialogLoading.value = true
  try {
    if (valueDialog.mode === 'balance') {
      await addUserBalanceApi(currentUserId.value, amount, valueDialog.type, valueDialog.isVip)
    } else if (valueDialog.mode === 'inviteMoney') {
      await updateUserInviteMoneyApi(currentUserId.value, amount, valueDialog.type)
    } else if (valueDialog.mode === 'safetyMoney') {
      await updateUserSafetyMoneyApi({ userId: currentUserId.value, type: valueDialog.type, money: amount })
    } else if (valueDialog.mode === 'integral') {
      await updateUserIntegralApi({ userId: currentUserId.value, type: valueDialog.type, integral: amount })
    } else if (valueDialog.mode === 'credit') {
      if (!String(valueDialog.remark || '').trim()) {
        showError('请输入修改理由')
        return
      }
      await updateUserCreditScoreApi({ userId: currentUserId.value, type: valueDialog.type, score: amount, remark: valueDialog.remark.trim() })
    } else if (valueDialog.mode === 'createCount') {
      await updateUserCreateCountApi({ userId: currentUserId.value, num: amount, type: valueDialog.type })
    } else if (valueDialog.mode === 'prizeCount') {
      if (!selectedTearoomId.value) {
        showError('请选择场馆')
        return
      }
      await updateUserPrizeGoldenApi({ userId: currentUserId.value, goldenNum: amount, type: valueDialog.type, tearoomId: selectedTearoomId.value })
    }
    valueDialogVisible.value = false
    showSuccess('修改成功')
    await loadBaseData()
    await loadActiveTabData()
  } finally {
    valueDialogLoading.value = false
  }
}

function openCoachDialog() {
  coachForm.artificerId = artificer.value?.artificerId || ''
  coachForm.userId = artificer.value?.userId || currentUserId.value || ''
  coachForm.artificerName = artificer.value?.artificerName || ''
  coachForm.city = artificer.value?.city || ''
  coachForm.content = artificer.value?.content || ''
  coachForm.artificerImg = artificer.value?.artificerImg || ''
  coachForm.certificate = artificer.value?.certificate || ''
  coachForm.lifePhoto = artificer.value?.lifePhoto || ''
  coachCertificateList.value = splitImageList(coachForm.certificate)
  coachLifePhotoList.value = splitImageList(coachForm.lifePhoto)
  coachDialogVisible.value = true
}

async function handleCoachSingleUpload(option) {
  coachImageUploading.value = true
  try {
    const data = await uploadMerchantImageApi(option.file)
    const imageUrl = extractUploadUrl(data)
    if (!imageUrl) throw new Error('未获取到图片地址')
    coachForm.artificerImg = imageUrl
    option.onSuccess?.(data)
    showSuccess('图片上传成功')
  } catch (error) {
    option.onError?.(error)
    showError(error?.message || '图片上传失败')
  } finally {
    coachImageUploading.value = false
  }
}

async function handleCoachMultiUpload(option, target) {
  coachImageUploading.value = true
  try {
    const data = await uploadMerchantImageApi(option.file)
    const imageUrl = extractUploadUrl(data)
    if (!imageUrl) throw new Error('未获取到图片地址')
    if (target === 'certificate') {
      coachCertificateList.value = [...coachCertificateList.value, imageUrl]
      coachForm.certificate = joinImageList(coachCertificateList.value)
    } else {
      coachLifePhotoList.value = [...coachLifePhotoList.value, imageUrl]
      coachForm.lifePhoto = joinImageList(coachLifePhotoList.value)
    }
    option.onSuccess?.(data)
    showSuccess('图片上传成功')
  } catch (error) {
    option.onError?.(error)
    showError(error?.message || '图片上传失败')
  } finally {
    coachImageUploading.value = false
  }
}

function removeCoachMultiImage(target, index) {
  if (target === 'certificate') {
    coachCertificateList.value = coachCertificateList.value.filter((_, i) => i !== index)
    coachForm.certificate = joinImageList(coachCertificateList.value)
  } else {
    coachLifePhotoList.value = coachLifePhotoList.value.filter((_, i) => i !== index)
    coachForm.lifePhoto = joinImageList(coachLifePhotoList.value)
  }
}

async function submitCoachDialog() {
  coachDialogLoading.value = true
  try {
    coachForm.certificate = joinImageList(coachCertificateList.value)
    coachForm.lifePhoto = joinImageList(coachLifePhotoList.value)
    await updateArtificerApi({
      ...artificer.value,
      ...coachForm,
      artificerName: String(coachForm.artificerName || '').trim(),
      city: String(coachForm.city || '').trim(),
      content: String(coachForm.content || '').trim(),
      artificerImg: String(coachForm.artificerImg || '').trim(),
      certificate: String(coachForm.certificate || '').trim(),
      lifePhoto: String(coachForm.lifePhoto || '').trim(),
    })
    coachDialogVisible.value = false
    showSuccess('教练资料已更新')
    await loadBaseData()
  } finally {
    coachDialogLoading.value = false
  }
}

function openCoachBusyDialog(row) {
  coachBusySource.value = { ...row }
  coachBusyForm.id = row?.id || ''
  coachBusyForm.artificerTimeId = row?.artificerTimeId || row?.id || ''
  coachBusyForm.week = row?.week || ''
  coachBusyForm.dateTime = row?.dateTime || row?.date || ''
  coachBusyForm.startTime = row?.startTime || ''
  coachBusyForm.endTime = row?.endTime || ''
  coachBusyForm.status = Number(row?.status ?? 1)
  coachBusyDialogVisible.value = true
}

async function submitCoachBusyDialog() {
  coachBusyDialogLoading.value = true
  try {
    await updateArtificerBusyTimesApi({
      ...coachBusySource.value,
      ...coachBusyForm,
      artificerId: coachBusySource.value?.artificerId || artificer.value?.artificerId,
      date: coachBusyForm.dateTime,
    })
    coachBusyDialogVisible.value = false
    showSuccess('忙时信息已更新')
    await loadCoachBusyTimes()
  } finally {
    coachBusyDialogLoading.value = false
  }
}

function openVipValueEditDialog() {
  vipValueEditForm.classify = 1
  vipValueEditForm.money = ''
  vipValueEditForm.ordersNo = ''
  vipValueEditDialogVisible.value = true
}

async function submitVipValueEditDialog() {
  const money = Number(vipValueEditForm.money)
  if (!Number.isFinite(money) || money <= 0) {
    showError('请输入有效会员值')
    return
  }
  vipValueEditDialogLoading.value = true
  try {
    await createUserVipValueApi({
      userId: currentUserId.value,
      classify: Number(vipValueEditForm.classify),
      money,
      ordersNo: String(vipValueEditForm.ordersNo || '').trim(),
    })
    vipValueEditDialogVisible.value = false
    showSuccess('会员值已新增')
    await loadBaseData()
    await loadVipValueDetails()
  } finally {
    vipValueEditDialogLoading.value = false
  }
}

async function removeVipValue(row) {
  const id = row?.userVipDetailsId || row?.id
  if (!id) return
  await confirmAction('确定删除这条会员值记录吗？')
  await deleteUserVipValueApi(id)
  showSuccess('会员值记录已删除')
  await loadBaseData()
  await loadVipValueDetails()
}

async function initPage() {
  paymentState.startTime = buildRangeDate('start')
  paymentState.endTime = buildRangeDate('end')
  await loadOptions()
  await loadBaseData()
  initMyStudents()
  await loadActiveTabData()
}

watch(() => route.params.id, initPage)
watch(activeTab, loadActiveTabData)
watch(selectedTearoomId, async () => {
  await loadPrizeGoldenSummary()
  if (activeTab.value === 'prize-count-details') {
    await loadPrizeGoldenDetails()
  }
})

onMounted(initPage)
</script>

<template>
  <div class="user-archive-page">
    <PageTopbar title="用户信息" @back="prev">
      <template #actions>
        <el-tag :type="userStatusTag">{{ userStatusText }}</el-tag>
        <el-button v-if="isAuth('userList:updateStatus')" @click="changeStatus">更改状态</el-button>
      </template>
    </PageTopbar>

    <el-tabs v-model="activeTab">
      <el-tab-pane label="用户信息" name="profile">
        <el-card shadow="never" class="page-card detail-card">
          <div class="detail-table-wrap">
            <table class="detail-table">
              <tbody>
                <tr>
                  <th>用户编号</th>
                  <td>{{ formatNullable(userEntity.userId) }}</td>
                  <th>用户昵称</th>
                  <td>{{ formatNullable(userEntity.userName) }}</td>
                  <th>手机号</th>
                  <td class="border-rt">{{ formatNullable(userEntity.phone, '未绑定') }}</td>
                </tr>
                <tr>
                  <th>头像</th>
                  <td><el-image :src="userEntity.avatar || 'https://www.gomyorder.cn/logo.png'" :preview-src-list="[userEntity.avatar || 'https://www.gomyorder.cn/logo.png']" fit="cover" class="avatar-image" /></td>
                  <th>性别</th>
                  <td>{{ userEntity.sex === 1 ? '男' : userEntity.sex === 2 ? '女' : '未知' }}</td>
                  <th>年龄</th>
                  <td class="border-rt">{{ calcAge(userEntity.birthday) }}</td>
                </tr>
                <tr>
                  <th>生日</th>
                  <td>{{ formatNullable(userEntity.birthday) }}</td>
                  <th>积分</th>
                  <td>{{ integralSummary.integralNum || 0 }}</td>
                  <th>状态</th>
                  <td class="border-rt">{{ userStatusText }}</td>
                </tr>
                <tr>
                  <th>邀请码</th>
                  <td>{{ formatNullable(userEntity.invitationCode, '未绑定') }}</td>
                  <th>邀请人邀请码</th>
                  <td>{{ formatNullable(userEntity.inviterCode, '未绑定') }}</td>
                  <th>创建时间</th>
                  <td class="border-rt">{{ formatNullable(userEntity.createTime) }}</td>
                </tr>
                <tr>
                  <th>钱包余额</th>
                  <td>
                    <div class="wallet-balance-cell">
                      <strong>{{ formatNullable(userEntity.money, '0') }}</strong>
                      <el-button
                        v-if="isAuth('userList:update') || isAuth('userList:list') || isAuth('userList:viewDetails')"
                        type="primary"
                        link
                        @click="openValueDialog('balance')"
                      >系统充值</el-button>
                    </div>
                  </td>
                  <th>分销收益</th>
                  <td>{{ formatNullable(userEntity.inviteMoney, '0') }}</td>
                  <th>保证金</th>
                  <td class="border-rt">{{ formatNullable(userEntity.cashDeposit, '0') }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="钱包明细" name="wallet">
        <el-card shadow="never" class="page-card">
          <div class="toolbar-row">
            <span>当前余额：{{ formatNullable(userEntity.money, '0') }} 元</span>
            <el-button type="primary" @click="openValueDialog('balance')">系统充值</el-button>
          </div>
          <el-table v-loading="walletState.loading" :data="walletState.list" border>
            <el-table-column prop="id" label="编号" width="90" />
            <el-table-column prop="title" label="标题" min-width="160" />
            <el-table-column prop="content" label="内容" min-width="220" show-overflow-tooltip />
            <el-table-column label="金额" width="120">
              <template #default="{ row }">
                <span :class="isIncrease(row.type) ? 'text-plus' : 'text-minus'">{{ isIncrease(row.type) ? '+' : '-' }} {{ row.money }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="创建时间" min-width="170" />
          </el-table>
          <BasePagination
            :current-page="walletState.page"
            :page-size="walletState.size"
            :page-sizes="[10, 20, 30, 50]"
            :total="walletState.total"
            @update:currentPage="walletState.page = $event; loadWalletDetails()"
            @update:pageSize="walletState.size = $event; walletState.page = 1; loadWalletDetails()"
          />
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="支付记录" name="payments">
        <el-card shadow="never" class="page-card">
          <div class="toolbar-row">
            <span>开始时间</span>
            <el-date-picker v-model="paymentState.startTime" type="date" value-format="YYYY-MM-DD" placeholder="开始时间" />
            <span>截止时间</span>
            <el-date-picker v-model="paymentState.endTime" type="date" value-format="YYYY-MM-DD" placeholder="截止时间" />
            <el-button type="primary" @click="paymentState.page = 1; loadPayments()">查询</el-button>
          </div>
          <el-table v-loading="paymentState.loading" :data="paymentState.list" border>
            <el-table-column prop="id" label="编号" width="80" />
            <el-table-column prop="orderId" label="支付订单号" min-width="200" />
            <el-table-column prop="money" label="支付金额" width="110" />
            <el-table-column prop="userId" label="会员编号" width="100" />
            <el-table-column label="分类" width="130">
              <template #default="{ row }">{{ paymentTypeText(row.classify) }}</template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">{{ paymentStatusText(row.state) }}</template>
            </el-table-column>
            <el-table-column prop="createTime" label="创建时间" min-width="170" />
            <el-table-column prop="payTime" label="支付时间" min-width="170" />
          </el-table>
          <BasePagination
            :current-page="paymentState.page"
            :page-size="paymentState.size"
            :page-sizes="[10, 20, 30, 50]"
            :total="paymentState.total"
            @update:currentPage="paymentState.page = $event; loadPayments()"
            @update:pageSize="paymentState.size = $event; paymentState.page = 1; loadPayments()"
          />
        </el-card>
      </el-tab-pane>

      

      <el-tab-pane label="我的订单" name="orders">
        <el-card shadow="never" class="page-card">
          <el-table v-loading="orderState.loading" :data="orderState.list" border>
            <el-table-column prop="ordersId" label="编号" width="90" />
            <el-table-column prop="tearoomName" label="羽毛球馆" min-width="160" />
            <el-table-column prop="goodsName" label="商品名称" min-width="140" />
            <el-table-column prop="ordersNo" label="订单号" min-width="200" />
            <el-table-column prop="payMoney" label="支付金额" width="110" />
            <el-table-column label="支付方式" width="110">
              <template #default="{ row }">{{ payWayText(row.payWay) }}</template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">{{ orderStatusText(row.status) }}</template>
            </el-table-column>
            <el-table-column prop="createTime" label="创建时间" min-width="170" />
          </el-table>
          <BasePagination
            :current-page="orderState.page"
            :page-size="orderState.size"
            :page-sizes="[10, 20, 30, 50]"
            :total="orderState.total"
            @update:currentPage="orderState.page = $event; loadOrders()"
            @update:pageSize="orderState.size = $event; orderState.page = 1; loadOrders()"
          />
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="聊天记录" name="chats">
        <el-card shadow="never" class="page-card">
          <el-table v-loading="chatState.loading" :data="chatState.list" border>
            <el-table-column prop="chatId" label="编号" width="90" />
            <el-table-column prop="senderRoleText" label="发送方" width="100" />
            <el-table-column prop="content" label="消息内容" min-width="280" show-overflow-tooltip />
            <el-table-column prop="createTime" label="创建时间" min-width="170" />
          </el-table>
          <BasePagination :current-page="chatState.page" :page-size="chatState.size" :total="chatState.total" @update:currentPage="chatState.page = $event; loadChats()" @update:pageSize="chatState.size = $event; chatState.page = 1; loadChats()" />
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="我的学员" name="my-students">
        <el-card shadow="never" class="page-card">
          <el-table :data="pagedMyStudents" border>
            <el-table-column prop="id" label="编号" width="90" align="center" />
            <el-table-column prop="studentName" label="学员名称" min-width="140" />
            <el-table-column label="学员头像" width="100" align="center">
              <template #default="{ row }">
                <el-image v-if="row.avatar" :src="row.avatar" fit="cover" class="team-avatar" :preview-src-list="[row.avatar]" preview-teleported />
                <span v-else>--</span>
              </template>
            </el-table-column>
            <el-table-column prop="height" label="身高" width="100" align="center" />
            <el-table-column prop="weight" label="体重" width="100" align="center" />
            <el-table-column prop="className" label="所在班级" min-width="120" />
            <el-table-column prop="custodyClassName" label="托管班级" min-width="120" />
            <el-table-column prop="integral" label="积分" width="90" align="center" />
            <el-table-column prop="studentNo" label="学籍号" min-width="130" />
            <el-table-column prop="teacherComment" label="老师评语" min-width="220" show-overflow-tooltip />
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }">{{ studentStatusText(row.status) }}</template>
            </el-table-column>
            <el-table-column prop="createTime" label="创建时间" min-width="170" />
          </el-table>
          <BasePagination
            :current-page="myStudentState.page"
            :page-size="myStudentState.size"
            :page-sizes="[10, 20, 30, 50]"
            :total="myStudentState.total"
            @update:currentPage="myStudentState.page = $event; initMyStudents()"
            @update:pageSize="myStudentState.size = $event; myStudentState.page = 1; initMyStudents()"
          />
        </el-card>
      </el-tab-pane>

    </el-tabs>

    <AppDialog
      :model-value="fieldDialogVisible"
      :title="fieldDialog.title"
      :loading="fieldDialogLoading"
      width="520px"
      @update:modelValue="fieldDialogVisible = $event"
      @confirm="submitFieldDialog"
    >
      <el-form ref="fieldFormRef" :model="fieldDialog" :rules="fieldRules" label-width="90px">
        <el-form-item label="内容" prop="value">
          <el-date-picker v-if="fieldDialog.type === 'date'" v-model="fieldDialog.value" type="date" value-format="YYYY-MM-DD" placeholder="请选择日期" style="width: 100%;" />
          <el-input v-else v-model="fieldDialog.value" placeholder="请输入内容" />
        </el-form-item>
      </el-form>
    </AppDialog>

    <AppDialog
      :model-value="vipDialogVisible"
      title="修改会员等级"
      :loading="vipDialogLoading"
      width="520px"
      @update:modelValue="vipDialogVisible = $event"
      @confirm="submitVipDialog"
    >
      <el-form label-width="90px">
        <el-form-item label="会员等级">
          <el-select v-model="vipForm.vipIndex" clearable placeholder="请选择会员等级" style="width: 100%;">
            <el-option v-for="item in vipOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
      </el-form>
    </AppDialog>

    <AppDialog
      :model-value="vipCardDialogVisible"
      title="修改周期卡"
      :loading="vipCardDialogLoading"
      width="520px"
      @update:modelValue="vipCardDialogVisible = $event"
      @confirm="submitVipCardDialog"
    >
      <el-form label-width="90px">
        <el-form-item label="周期卡">
          <el-select v-model="vipCardForm.vipCardId" clearable placeholder="请选择周期卡" style="width: 100%;">
            <el-option v-for="item in vipCardOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
      </el-form>
    </AppDialog>

    <AppDialog
      :model-value="valueDialogVisible"
      :title="valueDialog.title"
      :loading="valueDialogLoading"
      width="520px"
      @update:modelValue="valueDialogVisible = $event"
      @confirm="submitValueDialog"
    >
      <el-form label-width="90px">
        <el-form-item label="修改类型">
          <el-radio-group v-model="valueDialog.type">
            <el-radio :value="1">添加</el-radio>
            <el-radio :value="2">减少</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="数值">
          <el-input-number v-model="valueDialog.amount" :min="0" :precision="['balance', 'inviteMoney', 'safetyMoney'].includes(valueDialog.mode) ? 2 : 0" style="width: 100%;" />
        </el-form-item>
        <el-form-item v-if="valueDialog.mode === 'balance' && valueDialog.type === 1" label="设置会员">
          <el-radio-group v-model="valueDialog.isVip">
            <el-radio :value="1">是</el-radio>
            <el-radio :value="2">否</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="valueDialog.mode === 'prizeCount'" label="羽毛球馆">
          <el-select v-model="selectedTearoomId" filterable placeholder="选择羽毛球馆" style="width: 100%;">
            <el-option v-for="item in tearoomOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="valueDialog.mode === 'credit'" label="理由">
          <el-input v-model="valueDialog.remark" type="textarea" :rows="3" maxlength="100" show-word-limit placeholder="请输入修改理由" />
        </el-form-item>
      </el-form>
    </AppDialog>

    <AppDialog
      :model-value="coachDialogVisible"
      title="修改教练资料"
      :loading="coachDialogLoading"
      width="720px"
      @update:modelValue="coachDialogVisible = $event"
      @confirm="submitCoachDialog"
    >
      <el-form :model="coachForm" label-width="100px">
        <el-form-item label="教练名称">
          <el-input v-model="coachForm.artificerName" placeholder="请输入教练名称" />
        </el-form-item>
        <el-form-item label="城市">
          <el-input v-model="coachForm.city" placeholder="请输入城市" />
        </el-form-item>
        <el-form-item label="头像">
          <div class="coach-upload-row">
            <el-image
              v-if="coachForm.artificerImg"
              :src="coachForm.artificerImg"
              class="coach-upload-image"
              fit="cover"
              :preview-src-list="[coachForm.artificerImg]"
              preview-teleported
            />
            <div v-else class="coach-upload-placeholder">暂无图片</div>
            <el-upload :show-file-list="false" accept="image/*" :http-request="handleCoachSingleUpload">
              <el-button :loading="coachImageUploading">上传头像</el-button>
            </el-upload>
          </div>
        </el-form-item>
        <el-form-item label="证书">
          <div class="coach-multi-upload">
            <div class="coach-multi-list">
              <div v-for="(url, index) in coachCertificateList" :key="`${url}-${index}`" class="coach-multi-item">
                <el-image :src="url" class="coach-upload-image" fit="cover" :preview-src-list="coachCertificateList" preview-teleported />
                <el-button size="small" type="danger" @click="removeCoachMultiImage('certificate', index)">删除</el-button>
              </div>
            </div>
            <el-upload :show-file-list="false" accept="image/*" :http-request="(option) => handleCoachMultiUpload(option, 'certificate')">
              <el-button :loading="coachImageUploading">上传证书</el-button>
            </el-upload>
          </div>
        </el-form-item>
        <el-form-item label="生活照">
          <div class="coach-multi-upload">
            <div class="coach-multi-list">
              <div v-for="(url, index) in coachLifePhotoList" :key="`${url}-${index}`" class="coach-multi-item">
                <el-image :src="url" class="coach-upload-image" fit="cover" :preview-src-list="coachLifePhotoList" preview-teleported />
                <el-button size="small" type="danger" @click="removeCoachMultiImage('lifePhoto', index)">删除</el-button>
              </div>
            </div>
            <el-upload :show-file-list="false" accept="image/*" :http-request="(option) => handleCoachMultiUpload(option, 'lifePhoto')">
              <el-button :loading="coachImageUploading">上传生活照</el-button>
            </el-upload>
          </div>
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="coachForm.content" type="textarea" :rows="4" placeholder="请输入教练简介" />
        </el-form-item>
      </el-form>
    </AppDialog>

    <AppDialog
      :model-value="coachBusyDialogVisible"
      title="忙时编辑"
      :loading="coachBusyDialogLoading"
      width="560px"
      @update:modelValue="coachBusyDialogVisible = $event"
      @confirm="submitCoachBusyDialog"
    >
      <el-form :model="coachBusyForm" label-width="90px">
        <el-form-item label="星期">
          <el-input v-model="coachBusyForm.week" placeholder="请输入星期" />
        </el-form-item>
        <el-form-item label="日期">
          <el-input v-model="coachBusyForm.dateTime" placeholder="请输入日期" />
        </el-form-item>
        <el-form-item label="开始时间">
          <el-input v-model="coachBusyForm.startTime" placeholder="请输入开始时间" />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-input v-model="coachBusyForm.endTime" placeholder="请输入结束时间" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="coachBusyForm.status" style="width: 100%;">
            <el-option label="禁用" :value="0" />
            <el-option label="启用" :value="1" />
            <el-option label="忙碌" :value="2" />
          </el-select>
        </el-form-item>
      </el-form>
    </AppDialog>

    <AppDialog
      :model-value="vipValueEditDialogVisible"
      title="新增会员值"
      :loading="vipValueEditDialogLoading"
      width="520px"
      @update:modelValue="vipValueEditDialogVisible = $event"
      @confirm="submitVipValueEditDialog"
    >
      <el-form :model="vipValueEditForm" label-width="90px">
        <el-form-item label="类型">
          <el-radio-group v-model="vipValueEditForm.classify">
            <el-radio :value="1">充值</el-radio>
            <el-radio :value="2">消费</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="会员值">
          <el-input-number v-model="vipValueEditForm.money" :min="0" :precision="2" style="width: 100%;" />
        </el-form-item>
        <el-form-item label="订单号">
          <el-input v-model="vipValueEditForm.ordersNo" placeholder="请输入订单号，可不填" />
        </el-form-item>
      </el-form>
    </AppDialog>
  </div>
</template>

<style scoped>
.user-archive-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-topbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.page-title {
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: 18px;
}

.back-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--el-text-color-regular);
  text-decoration: none;
  font-size: 14px;
}

.back-icon {
  width: 1.2em;
  height: 1.2em;
}

.divider {
  color: #d9d9d9;
}

.detail-card {
  overflow: hidden;
}

.detail-table-wrap {
  overflow-x: auto;
}

.detail-table {
  width: 100%;
  border-collapse: collapse;
}

.detail-table th,
.detail-table td {
  padding: 16px 20px;
  border-right: 1px solid #e8e8e8;
  border-bottom: 1px solid #e8e8e8;
  vertical-align: middle;
}

.detail-table th {
  background: #fafafa;
  color: rgba(0, 0, 0, 0.85);
  font-weight: 400;
  white-space: nowrap;
}

.detail-table tbody tr:first-child th,
.detail-table tbody tr:first-child td {
  border-top: 1px solid #e8e8e8;
}

.detail-table tbody tr th:first-child,
.detail-table tbody tr td:first-child {
  border-left: 1px solid #e8e8e8;
}

.border-rt {
  border-right: none !important;
}

.toolbar-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.wallet-balance-cell {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}

.toolbar-row-end {
  justify-content: flex-end;
}

.inline-tearoom-select {
  width: 180px;
  margin-right: 10px;
}

.link-text {
  color: var(--el-color-primary);
  cursor: pointer;
}

.avatar-image {
  width: 80px;
  height: 80px;
  border-radius: 12px;
}

.image-group {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.thumb-image,
.team-avatar {
  width: 52px;
  height: 52px;
  border-radius: 10px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.stats-card {
  border: 1px solid var(--el-border-color-light);
  border-radius: 14px;
  padding: 18px;
  background: linear-gradient(180deg, #fbfdff 0%, #f4f8fc 100%);
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.stats-card span {
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.stats-card strong {
  font-size: 24px;
  font-weight: 700;
  color: var(--el-text-color-primary);
}

.text-plus {
  color: #006600;
}

.text-minus {
  color: #f56c6c;
}

.coach-upload-row,
.coach-multi-upload {
  display: flex;
  flex-direction: column;
  gap: 10px;
  width: 100%;
}

.coach-multi-list {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.coach-multi-item {
  display: flex;
  flex-direction: column;
  gap: 6px;
  align-items: flex-start;
}

.coach-upload-image {
  width: 72px;
  height: 72px;
  border-radius: 10px;
}

.coach-upload-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 72px;
  height: 72px;
  border: 1px dashed var(--el-border-color);
  border-radius: 10px;
  color: var(--el-text-color-secondary);
  background: var(--el-fill-color-light);
  font-size: 12px;
}

@media (max-width: 960px) {
  .page-title {
    font-size: 16px;
  }

  .detail-table th,
  .detail-table td {
    padding: 12px;
    min-width: 132px;
  }

  .stats-grid {
    grid-template-columns: 1fr;
  }
}
</style>
