<template>
  <view class="teacher-page">
    <teacher-nav title="待核销错题" background="#ffffff" />
    <view class="teacher-content pending-page">
      <view class="teacher-search-shell search-box">
        <up-search v-model="keyword" placeholder="搜索学生或题目" :showAction="false" bgColor="#F8FAFC"
          searchIconColor="#94A3B8" placeholderColor="#B5BECA" @search="loadList(true)" @clear="loadList(true)" />
      </view>

      <view v-if="loading" class="loading-tip">加载中...</view>
      <view v-else-if="list.length" class="pending-list">
        <view v-for="item in list" :key="item.relationId" class="teacher-card pending-card" @click="openReview(item)">
          <image class="pending-card__cover" :src="item.cover || defaultAvatar" mode="aspectFill" />
          <view class="pending-card__main">
            <view class="pending-card__title">{{ item.title || '--' }}</view>
            <view class="teacher-desc">{{ item.studentName || '--' }} · {{ item.subject || '--' }}</view>
            <view class="teacher-desc">提交于 {{ item.submitTime || '--' }}</view>
          </view>
          <view class="pending-card__action">核销</view>
        </view>
      </view>
      <app-empty v-else text="暂无待核销错题" top="100rpx" />
    </view>
    <login-required-popup />
  </view>
</template>

<script setup>
import { ref } from 'vue';
import { onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app';
import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
import AppEmpty from '@/components/app-empty/app-empty.vue';
import { requireLogin } from '@/common/auth.js';
import {
  getErrorMessage,
  getPendingCorrectPage,
  isPageFinished,
  isSuccess,
  unwrapPageRecords
} from '@/common/teacherHostingApi';
import { PAGE_LIMIT, runListRequest } from '@/common/pageList.js';

const defaultAvatar = '/static/logo.png';
const keyword = ref('');
const loading = ref(false);
const finished = ref(false);
const page = ref(1);
const list = ref([]);

async function loadList(reset = false, { showLoading = reset } = {}) {
  if (!requireLogin()) {
    list.value = [];
    return;
  }
  if (loading.value) return;
  if (!reset && finished.value) return;
  loading.value = true;
  try {
    await runListRequest({
      showLoading,
      runner: async () => {
        if (reset) {
          page.value = 1;
          finished.value = false;
        }
        try {
          const res = await getPendingCorrectPage({
            page: page.value,
            limit: PAGE_LIMIT,
            keyword: keyword.value.trim(),
            correctStatus: 2
          });
          if (!isSuccess(res)) {
            uni.showToast({ title: getErrorMessage(res), icon: 'none' });
            return;
          }
          const records = unwrapPageRecords(res.data).map((item) => ({
            relationId: item.relationId || `${item.wrongQuestionId}-${item.studentId}`,
            wrongQuestionId: item.wrongQuestionId || '',
            studentId: item.studentId || '',
            studentName: item.studentName || '--',
            title: item.title || '--',
            subject: item.subject || '--',
            submitTime: item.submitTime || '',
            cover: (item.correctImageUrls || item.imageUrls || '').split(',')[0] || defaultAvatar
          }));
          list.value = reset ? records : [...list.value, ...records];
          finished.value = isPageFinished(res.data, list.value.length);
          if (!finished.value) page.value += 1;
        } catch (error) {
          uni.showToast({ title: '网络异常，请稍后重试', icon: 'none' });
        }
      }
    });
  } finally {
    loading.value = false;
  }
}

function openReview(item) {
  if (!item.wrongQuestionId || !item.studentId) return;
  uni.navigateTo({
    url: `/packageWork/pages/error/review?wrongQuestionId=${item.wrongQuestionId}&studentId=${item.studentId}`
  });
}

onShow(() => loadList(true, { showLoading: !list.value.length }));
onPullDownRefresh(() => loadList(true, { showLoading: true }));
onReachBottom(() => loadList(false, { showLoading: false }));
</script>

<style lang="scss">
.pending-page { padding-top: 8rpx; }
.search-box { margin-bottom: 20rpx; }
.loading-tip { padding: 48rpx 0; text-align: center; color: #98a2b3; font-size: 26rpx; }
.pending-list { display: flex; flex-direction: column; gap: 16rpx; }
.pending-card {
  display: flex;
  align-items: center;
  gap: 18rpx;
  padding: 24rpx;
}
.pending-card__cover {
  width: 96rpx;
  height: 96rpx;
  border-radius: 20rpx;
  background: #f7efe6;
  flex-shrink: 0;
}
.pending-card__main { flex: 1; min-width: 0; }
.pending-card__title {
  font-size: 30rpx;
  font-weight: 700;
  color: #273142;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.pending-card__action {
  flex-shrink: 0;
  padding: 12rpx 22rpx;
  border-radius: 999rpx;
  background: #fff3e8;
  color: #ff8c42;
  font-size: 24rpx;
  font-weight: 700;
}
</style>
