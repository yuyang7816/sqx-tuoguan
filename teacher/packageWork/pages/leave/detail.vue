<template>
  <view class="teacher-page">
    <teacher-nav title="请假详情" background="#ffffff" />
    <view class="teacher-content">
      <view v-if="loading" class="loading-wrap">加载中...</view>
      <view v-else-if="!detail.id" class="loading-wrap">
        <app-empty text="未找到请假详情" top="90rpx" />
      </view>
      <view v-else class="detail-page">
        <view class="teacher-card leave-card">
          <view class="leave-card__head">
            <view class="leave-card__user">
              <up-avatar :src="detail.avatar || avatar" size="54" />
              <view>
                <view class="leave-card__name">{{ detail.studentName || '--' }}</view>
                <view class="teacher-desc">{{ detail.className || '--' }} · 学号: {{ detail.studentNo || '--' }}</view>
              </view>
            </view>
            <view class="teacher-pill" :class="leaveTypeClass">{{ leaveTypeText }}</view>
          </view>

          <view class="teacher-grid-2 time-grid">
            <view>
              <view class="teacher-desc">开始时间</view>
              <view class="time-grid__value">{{ formatTime(detail.startTime) }}</view>
            </view>
            <view>
              <view class="teacher-desc">结束时间</view>
              <view class="time-grid__value">{{ formatTime(detail.endTime) }}</view>
            </view>
          </view>

          <view class="teacher-desc reason">{{ detail.reason || '暂无原因' }}</view>

          <view v-if="detail.approveRemark" class="approve-remark">
            <view class="teacher-desc">审批备注</view>
            <view class="approve-remark__text">{{ detail.approveRemark }}</view>
          </view>

          <view v-if="detail.status === 1" class="leave-card__actions">
            <up-button shape="circle" :customStyle="ghostBtn" :loading="submitting" @click="handle(false)">拒绝</up-button>
            <up-button type="primary" shape="circle" :customStyle="primaryBtn" :loading="submitting" @click="handle(true)">同意</up-button>
          </view>
        </view>
      </view>
      <login-required-popup />
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue';
import { onLoad, onShow } from '@dcloudio/uni-app';
import { requireLogin } from '@/common/auth.js';
import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
import AppEmpty from '@/components/app-empty/app-empty.vue';
import { approveLeave, getErrorMessage, getLeaveDetail, isSuccess } from '@/common/teacherHostingApi';

const avatar = '/static/logo.png';
const loading = ref(false);
const submitting = ref(false);
const leaveId = ref('');
const detail = ref({});

const ghostBtn = { background: '#FFFFFF', color: '#1F2937', border: '2rpx solid #E6EAF2', flex: 1, height: '84rpx' };
const primaryBtn = { background: 'var(--teacher-primary)', border: 'none', flex: 1, height: '84rpx', boxShadow: '0 16rpx 28rpx rgba(255,140,66,0.22)' };

const leaveTypeText = computed(() => {
  const type = Number(detail.value.leaveType);
  if (type === 2) return '病假';
  if (type === 3) return '其他';
  return '事假';
});

const leaveTypeClass = computed(() => (Number(detail.value.leaveType) === 2 ? 'pill-pink' : 'pill-blue'));

function formatTime(value) {
  if (!value) {
    return '--';
  }
  return String(value).replace('T', ' ').slice(0, 16);
}

async function loadDetail() {
  if (!requireLogin() || !leaveId.value) {
    return;
  }
  loading.value = true;
  try {
    const res = await getLeaveDetail(leaveId.value);
    if (!isSuccess(res)) {
      uni.showToast({ title: getErrorMessage(res, '加载失败'), icon: 'none' });
      detail.value = {};
      return;
    }
    detail.value = res.data || {};
  } finally {
    loading.value = false;
  }
}

async function handle(pass) {
  if (!requireLogin() || submitting.value || !detail.value.id) {
    return;
  }
  submitting.value = true;
  try {
    const res = await approveLeave({
      leaveId: detail.value.id,
      approved: pass,
      approveRemark: pass ? '同意请假' : '本次请假未通过'
    });
    if (!isSuccess(res)) {
      uni.showToast({ title: getErrorMessage(res), icon: 'none' });
      return;
    }
    uni.showToast({ title: pass ? '审批通过' : '已拒绝', icon: 'none' });
    setTimeout(() => {
      uni.navigateBack();
    }, 500);
  } finally {
    submitting.value = false;
  }
}

onLoad((options) => {
  leaveId.value = options.leaveId || options.id || '';
  loadDetail();
});
</script>

<style lang="scss">
.loading-wrap { padding-top: 80rpx; text-align: center; color: #98a2b3; font-size: 28rpx; }
.detail-page { padding-top: 10rpx; }
.leave-card { padding: 28rpx; border: 2rpx solid rgba(255,255,255,0.72); }
.leave-card__head, .leave-card__user, .leave-card__actions { display: flex; align-items: center; }
.leave-card__head { justify-content: space-between; }
.leave-card__user { gap: 16rpx; }
.leave-card__name { font-size: 36rpx; font-weight: 700; }
.pill-pink { background: #FFF0F2; color: #FF6B81; }
.pill-blue { background: #EEF5FF; color: #5B9DFF; }
.time-grid { margin-top: 22rpx; }
.time-grid__value { margin-top: 8rpx; font-size: 32rpx; font-weight: 600; }
.reason { margin-top: 18rpx; background: #fbfcff; padding: 20rpx 22rpx; border-radius: 22rpx; }
.approve-remark { margin-top: 18rpx; }
.approve-remark__text { margin-top: 8rpx; font-size: 28rpx; color: #475569; }
.leave-card__actions { gap: 16rpx; margin-top: 24rpx; }
</style>
