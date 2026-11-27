<template>
  <view class="teacher-page submissions-page">
    <teacher-nav title="提交列表" background="#ffffff" />

    <view class="teacher-content submissions-page__body">
      <view v-if="homeworkTitle" class="homework-brief teacher-card">
        <view class="homework-brief__title">{{ homeworkTitle }}</view>
        <view class="homework-brief__desc">点击学生进入批改详情</view>
      </view>

      <view class="status-tabs">
        <view v-for="item in statusTabs" :key="item.value" class="status-tab"
          :class="{ 'status-tab--active': activeStatus === item.value }" @click="switchStatus(item.value)">
          <text class="status-tab__text">{{ item.label }}</text>
          <view v-if="activeStatus === item.value" class="status-tab__line" />
        </view>
      </view>

      <view v-if="loading" class="loading-tip">加载中...</view>
      <view v-else-if="submissionList.length" class="submission-list">
        <view v-for="item in submissionList" :key="item.submissionId" class="teacher-card submission-row"
          @click="openReview(item)">
          <view class="submission-row__left">
            <up-avatar :src="item.studentAvatar" size="48" />
            <view class="submission-row__info">
              <view class="submission-row__name">{{ item.studentName }}</view>
              <view class="submission-row__status" :class="{ 'submission-row__status--pending': item.pending }">
                {{ item.statusText }}
              </view>
              <view class="teacher-desc">提交于 {{ item.submitTimeText || '--' }}</view>
            </view>
          </view>
          <view class="submission-row__right">
            <image v-if="item.previewImageUrl" class="submission-row__preview" :src="item.previewImageUrl"
              mode="aspectFill" />
            <view v-if="item.starScore" class="submission-row__stars">{{ item.starScore }} 星</view>
            <up-icon name="arrow-right" size="14" color="#C0CAD6" />
          </view>
        </view>
      </view>
      <app-empty v-else :text="emptyText" top="100rpx" />
    </view>

    <login-required-popup />
  </view>
</template>

<script setup>
import { computed, ref } from 'vue';
import { onLoad, onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app';
import { requireLogin } from '@/common/auth.js';
import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
import AppEmpty from '@/components/app-empty/app-empty.vue';
import {
  getErrorMessage,
  getHomeworkSubmissions,
  isPageFinished,
  isSuccess,
  normalizeHomeworkSubmission,
  unwrapPageRecords
} from '@/common/teacherHostingApi';
import { PAGE_LIMIT, runListRequest } from '@/common/pageList.js';

const homeworkId = ref('');
const homeworkTitle = ref('');
const loading = ref(false);
const finished = ref(false);
const page = ref(1);
const submissionList = ref([]);
const activeStatus = ref(1);
const statusTabs = [
  { label: '待批改', value: 1 },
  { label: '已批改', value: 2 },
  { label: '全部', value: 0 }
];

const emptyText = computed(() => {
  if (activeStatus.value === 1) {
    return '暂无待批改提交';
  }
  if (activeStatus.value === 2) {
    return '暂无已批改提交';
  }
  return '暂无学生提交';
});

async function loadSubmissions(reset = false, { showLoading = reset } = {}) {
  if (!requireLogin() || !homeworkId.value) {
    submissionList.value = [];
    return;
  }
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
        const res = await getHomeworkSubmissions({
          homeworkId: homeworkId.value,
          reviewStatus: activeStatus.value === 0 ? undefined : activeStatus.value,
          page: page.value,
          limit: PAGE_LIMIT
        });
        if (!isSuccess(res)) {
          uni.showToast({ title: getErrorMessage(res), icon: 'none' });
          return;
        }
        const records = unwrapPageRecords(res.data).map((item) => normalizeHomeworkSubmission(item));
        submissionList.value = reset ? records : [...submissionList.value, ...records];
        finished.value = isPageFinished(res.data, submissionList.value.length);
        if (!finished.value) {
          page.value += 1;
        }
      }
    });
  } finally {
    loading.value = false;
  }
}

function switchStatus(status) {
  if (activeStatus.value === status) {
    return;
  }
  activeStatus.value = status;
  loadSubmissions(true);
}

function openReview(item) {
  if (!item || !item.studentId) {
    return;
  }
  const query = [
    `homeworkId=${homeworkId.value}`,
    `studentId=${item.studentId}`,
    item.submissionId ? `submissionId=${item.submissionId}` : '',
    activeStatus.value === 2 ? 'readonly=1' : ''
  ].filter(Boolean).join('&');
  uni.navigateTo({ url: `/packageWork/pages/homework/review?${query}` });
}

onLoad((options) => {
  homeworkId.value = options.homeworkId || '';
  homeworkTitle.value = options.title ? decodeURIComponent(options.title) : '';
  if (options.mode === 'reviewed') {
    activeStatus.value = 2;
  } else if (options.mode === 'all') {
    activeStatus.value = 0;
  } else {
    activeStatus.value = 1;
  }
});

onShow(() => {
  loadSubmissions(true, { showLoading: !submissionList.value.length });
});

onPullDownRefresh(() => {
  loadSubmissions(true, { showLoading: true });
});

onReachBottom(() => {
  loadSubmissions(false, { showLoading: false });
});
</script>

<style lang="scss">
.submissions-page {
  background: #f3f5f9;
}

.submissions-page__body {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.homework-brief {
  padding: 24rpx 28rpx;
}

.homework-brief__title {
  font-size: 34rpx;
  font-weight: 700;
  color: #1f2937;
}

.homework-brief__desc {
  margin-top: 8rpx;
  font-size: 24rpx;
  color: #98a2b3;
}

.status-tabs {
  display: flex;
  align-items: center;
  justify-content: space-around;
  padding: 0 12rpx;
}

.status-tab {
  position: relative;
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 10rpx 0 18rpx;
}

.status-tab__text {
  font-size: 30rpx;
  color: #94a3b8;
  font-weight: 500;
}

.status-tab--active .status-tab__text {
  color: #ff8c42;
  font-weight: 700;
}

.status-tab__line {
  position: absolute;
  bottom: 0;
  width: 48rpx;
  height: 6rpx;
  border-radius: 999rpx;
  background: linear-gradient(90deg, #ffb066 0%, #ff8c42 100%);
}

.loading-tip {
  margin-top: 48rpx;
  text-align: center;
  font-size: 26rpx;
  color: #98a2b3;
}

.submission-list {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.submission-row {
  padding: 24rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
}

.submission-row__left {
  display: flex;
  align-items: center;
  gap: 16rpx;
  flex: 1;
  min-width: 0;
}

.submission-row__info {
  min-width: 0;
}

.submission-row__name {
  font-size: 32rpx;
  font-weight: 700;
  color: #1f2937;
}

.submission-row__status {
  margin-top: 8rpx;
  font-size: 26rpx;
  color: #64748b;
}

.submission-row__status--pending {
  color: #5b9dff;
}

.submission-row__right {
  display: flex;
  align-items: center;
  gap: 12rpx;
  flex-shrink: 0;
}

.submission-row__preview {
  width: 72rpx;
  height: 72rpx;
  border-radius: 16rpx;
  background: #eef2f7;
}

.submission-row__stars {
  font-size: 22rpx;
  color: #ff8c42;
  font-weight: 600;
}
</style>
