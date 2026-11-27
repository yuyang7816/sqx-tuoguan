<template>
  <view class="teacher-page">
    <teacher-nav title="请假审批" background="#ffffff" />
    <view class="teacher-content">
      <view class="switch-row teacher-card">
        <view class="switch-tab" :class="{ active: activeTab === 'pending' }" @click="switchTab('pending')">
          待处理 ({{ pendingCount }})
        </view>
        <view class="switch-tab" :class="{ active: activeTab === 'processed' }" @click="switchTab('processed')">
          已处理 ({{ processedCount }})
        </view>
      </view>
      <view v-if="leaveList.length" class="leave-list">
        <view v-for="item in leaveList" :key="item.id" class="teacher-card leave-card" @click="openDetail(item)">
          <view class="leave-card__head">
            <view class="leave-card__user">
              <up-avatar :src="avatar" size="54" />
              <view>
                <view class="leave-card__name">{{ item.name }}</view>
                <view class="teacher-desc">{{ item.className || '--' }} · 学号: {{ item.studentNo || '--' }}</view>
              </view>
            </view>
            <view class="teacher-pill" :class="resolveTypeClass(item)">{{ resolveTypeLabel(item) }}</view>
          </view>

          <view class="teacher-grid-2 time-grid">
            <view>
              <view class="teacher-desc">开始时间</view>
              <view class="time-grid__value">{{ item.start }}</view>
            </view>
            <view>
              <view class="teacher-desc">结束时间</view>
              <view class="time-grid__value">{{ item.end }}</view>
            </view>
          </view>

          <view class="teacher-desc reason">{{ item.reason }}</view>

          <view v-if="activeTab === 'pending'" class="leave-card__actions" @click.stop>
            <up-button shape="circle" :customStyle="ghostBtn" @click="handle(item, false)">拒绝{{ item.type === '病假' ? '审批' : '' }}</up-button>
            <up-button type="primary" shape="circle" :customStyle="primaryBtn" @click="handle(item, true)">{{ item.type === '病假' ? '通过申请' : '同意' }}</up-button>
          </view>
          <view v-else class="leave-card__status">
            <view class="teacher-pill" :class="resolveStatusClass(item.status)">{{ resolveStatusText(item.status) }}</view>
            <text v-if="item.approveRemark" class="leave-card__remark">{{ item.approveRemark }}</text>
          </view>
        </view>
      </view>
      <app-empty v-else :text="emptyText" top="90rpx" />
      <login-required-popup />
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue';
import { onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app';
import { requireLogin } from '@/common/auth.js';
import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
import {
  approveLeave,
  getErrorMessage,
  getLeaveList,
  getSelectedClassId,
  isPageFinished,
  isSuccess,
  normalizeLeave,
  unwrapPageRecords
} from '@/common/teacherHostingApi';
import { PAGE_LIMIT, runListRequest } from '@/common/pageList.js';

const avatar = '/static/logo.png';
const activeTab = ref('pending');
const leaveList = ref([]);
const pendingCount = ref(0);
const processedCount = ref(0);
const page = ref(1);
const loading = ref(false);
const finished = ref(false);
const ghostBtn = { background: '#FFFFFF', color: '#1F2937', border: '2rpx solid #E6EAF2', flex: 1, height: '84rpx' };
const primaryBtn = { background: 'var(--teacher-primary)', border: 'none', flex: 1, height: '84rpx', boxShadow: '0 16rpx 28rpx rgba(255,140,66,0.22)' };

const emptyText = computed(() => (activeTab.value === 'pending' ? '暂无待审批请假单' : '暂无已处理请假单'));

function getPageTotal(res) {
  const total = res && res.data && (res.data.total ?? res.data.count);
  const next = Number(total);
  return Number.isNaN(next) ? 0 : next;
}

function mapLeaveRecords(res) {
  return unwrapPageRecords(res && res.data).map((item) => ({
    ...normalizeLeave(item),
    className: item.className || '',
    studentNo: item.studentNo || ''
  }));
}

function switchTab(tab) {
  if (activeTab.value === tab) {
    return;
  }
  activeTab.value = tab;
  loadLeaveList(true);
}

async function loadTabCounts() {
  const classId = getSelectedClassId();
  const base = { page: 1, limit: 1, classId };
  const [pendingRes, approvedRes, rejectedRes, cancelledRes] = await Promise.all([
    getLeaveList({ ...base, status: 1 }),
    getLeaveList({ ...base, status: 2 }),
    getLeaveList({ ...base, status: 3 }),
    getLeaveList({ ...base, status: 4 })
  ]);
  pendingCount.value = getPageTotal(pendingRes);
  processedCount.value = getPageTotal(approvedRes) + getPageTotal(rejectedRes) + getPageTotal(cancelledRes);
}

async function loadProcessedList(reset = false, { showLoading = reset } = {}) {
  if (loading.value) {
    return;
  }
  if (!reset && finished.value) {
    return;
  }
  loading.value = true;
  try {
    await runListRequest({
      showLoading,
      runner: async () => {
        if (reset) {
          page.value = 1;
          finished.value = false;
        }
        const classId = getSelectedClassId();
        const base = { page: page.value, limit: PAGE_LIMIT, classId };
        const [approvedRes, rejectedRes, cancelledRes] = await Promise.all([
          getLeaveList({ ...base, status: 2 }),
          getLeaveList({ ...base, status: 3 }),
          getLeaveList({ ...base, status: 4 })
        ]);
        const records = [...mapLeaveRecords(approvedRes), ...mapLeaveRecords(rejectedRes), ...mapLeaveRecords(cancelledRes)]
          .sort((left, right) => `${right.start}`.localeCompare(`${left.start}`));
        leaveList.value = reset ? records : [...leaveList.value, ...records];
        const pageFinished = [approvedRes, rejectedRes, cancelledRes].every((res) => isPageFinished(res.data, Number(res.data && res.data.size || PAGE_LIMIT) * page.value));
        finished.value = pageFinished;
        if (!finished.value) {
          page.value += 1;
        }
      }
    });
  } finally {
    loading.value = false;
  }
}

async function loadPendingList(reset = false, { showLoading = reset } = {}) {
  if (loading.value) {
    return;
  }
  if (!reset && finished.value) {
    return;
  }
  loading.value = true;
  try {
    await runListRequest({
      showLoading,
      runner: async () => {
        if (reset) {
          page.value = 1;
          finished.value = false;
        }
        const res = await getLeaveList({ page: page.value, limit: PAGE_LIMIT, classId: getSelectedClassId(), status: 1 });
        if (!isSuccess(res)) {
          uni.showToast({ title: getErrorMessage(res), icon: 'none' });
          return;
        }
        const records = mapLeaveRecords(res);
        leaveList.value = reset ? records : [...leaveList.value, ...records];
        finished.value = isPageFinished(res.data, leaveList.value.length);
        if (!finished.value) {
          page.value += 1;
        }
      }
    });
  } finally {
    loading.value = false;
  }
}

async function loadLeaveList(reset = true, { showLoading = reset } = {}) {
  if (!requireLogin()) {
    leaveList.value = [];
    pendingCount.value = 0;
    processedCount.value = 0;
    return;
  }
  await loadTabCounts();
  if (activeTab.value === 'pending') {
    await loadPendingList(reset, { showLoading });
    return;
  }
  await loadProcessedList(reset, { showLoading });
}

onShow(() => {
  loadLeaveList(true, { showLoading: !leaveList.value.length });
});

onPullDownRefresh(() => {
  loadLeaveList(true, { showLoading: true });
});

onReachBottom(() => {
  loadLeaveList(false, { showLoading: false });
});

function openDetail(item) {
  if (!requireLogin()) {
    return;
  }
  uni.navigateTo({
    url: `/packageWork/pages/leave/detail?leaveId=${item.id}`
  });
}

async function handle(item, pass) {
  if (!requireLogin()) {
    return;
  }
  const res = await approveLeave({
    leaveId: item.id,
    approved: pass,
    approveRemark: pass ? '同意请假，注意保暖' : '本次请假未通过'
  });
  if (!isSuccess(res)) {
    uni.showToast({ title: getErrorMessage(res), icon: 'none' });
    return;
  }
  uni.showToast({ title: `${item.name}${pass ? '审批通过' : '已拒绝'}`, icon: 'none' });
  loadLeaveList(true);
}

function resolveTypeLabel(item) {
  return item.type || '事假';
}

function resolveTypeClass(item) {
  return item.type === '病假' ? 'pill-pink' : 'pill-blue';
}

function resolveStatusText(status) {
  if (Number(status) === 2) {
    return '已通过';
  }
  if (Number(status) === 3) {
    return '已拒绝';
  }
  if (Number(status) === 4) {
    return '已取消';
  }
  return '待审批';
}

function resolveStatusClass(status) {
  if (Number(status) === 2) {
    return 'pill-green';
  }
  if (Number(status) === 3) {
    return 'pill-pink';
  }
  return 'pill-gray';
}
</script>

<style lang="scss">
.switch-row { display: grid; grid-template-columns: repeat(2, 1fr); margin: 8rpx 0 20rpx; padding: 10rpx; }
.switch-tab { text-align: center; padding: 18rpx 0; color: var(--teacher-muted); border-radius: 22rpx; }
.switch-tab.active { color: #fff; background: linear-gradient(135deg, #ff9b57 0%, #ff8440 100%); font-weight: 700; }
.leave-list { display: flex; flex-direction: column; gap: 22rpx; }
.leave-card { padding: 28rpx; border: 2rpx solid rgba(255,255,255,0.72); }
.leave-card__head, .leave-card__user, .leave-card__actions, .leave-card__status { display: flex; align-items: center; }
.leave-card__head { justify-content: space-between; }
.leave-card__user { gap: 16rpx; }
.leave-card__name { font-size: 36rpx; font-weight: 700; }
.pill-pink { background: #FFF0F2; color: #FF6B81; }
.pill-green { background: #ECFDF3; color: #16A34A; }
.pill-gray { background: #F3F4F6; color: #6B7280; }
.time-grid { margin-top: 22rpx; }
.time-grid__value { margin-top: 8rpx; font-size: 32rpx; font-weight: 600; }
.reason { margin-top: 18rpx; background: #fbfcff; padding: 20rpx 22rpx; border-radius: 22rpx; }
.leave-card__actions { gap: 16rpx; margin-top: 24rpx; }
.leave-card__status { gap: 12rpx; margin-top: 24rpx; flex-wrap: wrap; }
.leave-card__remark { font-size: 24rpx; color: var(--teacher-muted); }
</style>
