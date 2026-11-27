<template>
  <view class="teacher-page homework-page">
    <teacher-nav title="作业中心" background="#ffffff"
      :rightActions="[{ name: 'add', icon: 'plus', color: '#FF8C42' }]" @action="openCreate" />

    <view class="teacher-content homework-page__body">
      <view class="status-tabs">
        <view v-for="item in statusTabs" :key="item.value" class="status-tab"
          :class="{ 'status-tab--active': activeStatus === item.value }" @click="switchStatus(item.value)">
          <text class="status-tab__text">{{ item.label }}</text>
          <view v-if="activeStatus === item.value" class="status-tab__line" />
        </view>
      </view>

      <view v-if="loading" class="loading-tip">加载中...</view>
      <view v-else-if="homeworkList.length" class="work-list">
        <view v-for="item in homeworkList" :key="item.id" class="work-card">
          <view class="work-card__header">
            <view class="work-card__title-row">
              <view class="subject-tag" :class="resolveSubjectClass(item.subject)">{{ item.subject }}</view>
              <view class="work-card__title">{{ item.title }}</view>
            </view>
            <view class="work-card__more" @click.stop="openActions(item)">
              <up-icon name="more-dot-fill" size="18" color="#C0CAD6" />
            </view>
          </view>

          <view class="work-card__desc">{{ item.desc }}</view>

          <view class="stats-grid">
            <view class="stats-box">
              <view class="stats-box__label">截止日期</view>
              <view class="stats-box__value" :class="{ 'stats-box__value--urgent': item.deadlineUrgent }">
                {{ item.deadlineText }}
              </view>
            </view>
            <view class="stats-box">
              <view class="stats-box__label">已提交</view>
              <view class="stats-box__value stats-box__value--primary">
                <text class="stats-box__highlight">{{ item.submitCount }}</text>
                <text class="stats-box__muted">/ {{ item.totalCount }}</text>
              </view>
            </view>
            <view class="stats-box">
              <view class="stats-box__label">未提交</view>
              <view class="stats-box__value stats-box__value--warn">{{ item.unsubmittedCount }}</view>
            </view>
          </view>

          <view v-if="activeStatus === 1" class="action-btn action-btn--draft" @click="openEdit(item)">
            <up-icon name="edit-pen" size="18" color="#FF8C42" />
            <text>继续编辑</text>
          </view>
          <view v-else class="action-btn" :class="{ 'action-btn--disabled': !canReview(item) }"
            @click="openReview(item)">
            <up-icon name="edit-pen" size="18" color="#FF8C42" />
            <text>{{ activeStatus === 3 ? '查看批改' : '前往批改' }}</text>
            <view v-if="item.reviewCount" class="action-btn__badge">{{ item.reviewCount > 99 ? '99+' : item.reviewCount }}</view>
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
import { onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app';
import { requireLogin } from '@/common/auth.js';
import { formatHomeworkDeadline, parseTimestamp } from '@/common/dateUtil.js';
import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
import AppEmpty from '@/components/app-empty/app-empty.vue';
import {
  deleteHomework,
  getErrorMessage,
  getHomeworkList,
  getSelectedClassId,
  isPageFinished,
  isSuccess,
  normalizeHomework,
  publishHomework,
  updateHomework,
  unwrapPageRecords
} from '@/common/teacherHostingApi';
import { PAGE_LIMIT, runListRequest } from '@/common/pageList.js';

const homeworkList = ref([]);
const loading = ref(false);
const finished = ref(false);
const page = ref(1);
const activeStatus = ref(2);
const statusTabs = [
  { label: '进行中', value: 2 },
  { label: '已结束', value: 3 },
  { label: '存草稿', value: 1 }
];

const emptyText = computed(() => {
  if (activeStatus.value === 1) {
    return '还没有草稿，点击右上角发布新作业';
  }
  if (activeStatus.value === 3) {
    return '暂无已结束作业';
  }
  return '当前班级还没有进行中的作业';
});

function decorateHomework(item) {
  const deadlineTs = parseTimestamp(item.deadlineRaw || item.deadline);
  const now = Date.now();
  const urgent = deadlineTs && deadlineTs - now > 0 && deadlineTs - now <= 6 * 3600000;
  return {
    ...item,
    deadlineText: formatHomeworkDeadline(item.deadlineRaw || item.deadline),
    deadlineUrgent: !!urgent
  };
}

function resolveSubjectClass(subject = '') {
  if (subject.includes('数')) return 'subject-tag--math';
  if (subject.includes('英')) return 'subject-tag--english';
  if (subject.includes('手') || subject.includes('美')) return 'subject-tag--art';
  return 'subject-tag--chinese';
}

function canReview(item) {
  return activeStatus.value !== 1;
}

async function loadHomeworkList(reset = false, { showLoading = reset } = {}) {
  if (!requireLogin()) {
    homeworkList.value = [];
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
        const res = await getHomeworkList({
          page: page.value,
          limit: PAGE_LIMIT,
          classId: getSelectedClassId(),
          status: activeStatus.value
        });
        if (!isSuccess(res)) {
          uni.showToast({ title: getErrorMessage(res), icon: 'none' });
          return;
        }
        const records = unwrapPageRecords(res.data).map((item) => decorateHomework(normalizeHomework(item)));
        homeworkList.value = reset ? records : [...homeworkList.value, ...records];
        finished.value = isPageFinished(res.data, homeworkList.value.length);
        if (!finished.value) {
          page.value += 1;
        }
      }
    });
  } finally {
    loading.value = false;
  }
}

onShow(() => {
  loadHomeworkList(true, { showLoading: !homeworkList.value.length });
});

onPullDownRefresh(() => {
  loadHomeworkList(true, { showLoading: true });
});

onReachBottom(() => {
  loadHomeworkList(false, { showLoading: false });
});

function switchStatus(status) {
  if (activeStatus.value === status) {
    return;
  }
  activeStatus.value = status;
  loadHomeworkList(true);
}

function openCreate() {
  if (!requireLogin()) return;
  uni.navigateTo({ url: '/packageWork/pages/homework/create' });
}

function openEdit(item) {
  if (!item || !item.id) return;
  uni.navigateTo({ url: `/packageWork/pages/homework/create?homeworkId=${item.id}` });
}

function openReview(item) {
  if (!requireLogin() || !canReview(item) || !item || !item.id) return;
  const mode = activeStatus.value === 3 ? 'reviewed' : 'pending';
  const title = encodeURIComponent(item.title || '');
  uni.navigateTo({ url: `/packageWork/pages/homework/submissions?homeworkId=${item.id}&title=${title}&mode=${mode}` });
}

async function publishDraft(item) {
  const res = await publishHomework(item.id);
  if (!isSuccess(res)) {
    uni.showToast({ title: getErrorMessage(res, '发布失败'), icon: 'none' });
    return;
  }
  uni.showToast({ title: '作业已发布', icon: 'success' });
  loadHomeworkList(true);
}

async function saveAsDraft(item) {
  const res = await updateHomework({
    homeworkId: item.id,
    classId: item.classId || getSelectedClassId(),
    subject: item.subject,
    title: item.title,
    description: item.desc,
    attachmentUrls: item.attachmentUrls || '',
    deadline: item.deadlineRaw || item.deadline,
    allowLateSubmit: item.allowLateSubmit || 0,
    saveDraft: true
  });
  if (!isSuccess(res)) {
    uni.showToast({ title: getErrorMessage(res, '保存草稿失败'), icon: 'none' });
    return;
  }
  uni.showToast({ title: '已存为草稿', icon: 'success' });
  loadHomeworkList(true);
}

function openActions(item) {
  if (!requireLogin() || !item || !item.id) return;
  if (activeStatus.value === 1) {
    uni.showActionSheet({
      itemList: ['编辑作业', '发布作业', '删除作业'],
      success: ({ tapIndex }) => {
        if (tapIndex === 0) openEdit(item);
        else if (tapIndex === 1) publishDraft(item);
        else confirmDelete(item);
      }
    });
    return;
  }
  if (activeStatus.value === 2) {
    uni.showActionSheet({
      itemList: ['编辑作业', '存为草稿', '删除作业'],
      success: ({ tapIndex }) => {
        if (tapIndex === 0) openEdit(item);
        else if (tapIndex === 1) saveAsDraft(item);
        else confirmDelete(item);
      }
    });
    return;
  }
  uni.showActionSheet({
    itemList: ['编辑作业', '删除作业'],
    success: ({ tapIndex }) => {
      if (tapIndex === 0) openEdit(item);
      else confirmDelete(item);
    }
  });
}

function confirmDelete(item) {
  uni.showModal({
    title: '删除作业',
    content: '删除后不可恢复，确认继续吗？',
    confirmColor: '#FF6B81',
    success: async ({ confirm }) => {
      if (!confirm) return;
      const res = await deleteHomework(item.id);
      if (!isSuccess(res)) {
        uni.showToast({ title: getErrorMessage(res), icon: 'none' });
        return;
      }
      uni.showToast({ title: '已删除', icon: 'success' });
      loadHomeworkList(true);
    }
  });
}
</script>

<style lang="scss">
.homework-page {
  background: #f3f5f9;
}

.homework-page__body {
  padding-top: 8rpx;
}

.status-tabs {
  display: flex;
  align-items: center;
  justify-content: space-around;
  margin-bottom: 24rpx;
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
  transition: all 0.2s ease;
}

.status-tab--active .status-tab__text {
  color: #ff8c42;
  font-weight: 700;
  font-size: 32rpx;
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

.work-list {
  display: flex;
  flex-direction: column;
  gap: 24rpx;
}

.work-card {
  background: #ffffff;
  border-radius: 28rpx;
  padding: 28rpx;
  box-shadow: 0 10rpx 36rpx rgba(15, 23, 42, 0.06);
  border: 2rpx solid rgba(255, 255, 255, 0.9);
}

.work-card__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16rpx;
}

.work-card__title-row {
  display: flex;
  align-items: center;
  gap: 12rpx;
  flex: 1;
  min-width: 0;
}

.subject-tag {
  flex-shrink: 0;
  padding: 6rpx 14rpx;
  border-radius: 999rpx;
  font-size: 22rpx;
  font-weight: 700;
}

.subject-tag--chinese {
  background: #fff3e8;
  color: #ff8c42;
}

.subject-tag--math {
  background: #eaf3ff;
  color: #5b9dff;
}

.subject-tag--english {
  background: #ecfdf5;
  color: #34c38f;
}

.subject-tag--art {
  background: #f3ecff;
  color: #9b6bff;
}

.work-card__title {
  font-size: 34rpx;
  font-weight: 700;
  color: #1f2937;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.work-card__more {
  width: 48rpx;
  height: 48rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.work-card__desc {
  margin-top: 16rpx;
  font-size: 26rpx;
  line-height: 1.7;
  color: #64748b;
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  overflow: hidden;
}

.stats-grid {
  margin-top: 22rpx;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12rpx;
}

.stats-box {
  background: #f8fafc;
  border-radius: 22rpx;
  padding: 18rpx 16rpx;
  min-height: 108rpx;
}

.stats-box__label {
  font-size: 22rpx;
  color: #94a3b8;
}

.stats-box__value {
  margin-top: 10rpx;
  font-size: 28rpx;
  font-weight: 700;
  color: #334155;
  line-height: 1.2;
}

.stats-box__value--primary .stats-box__highlight {
  color: #5b9dff;
  font-size: 34rpx;
}

.stats-box__value--warn {
  color: #ff8c42;
  font-size: 34rpx;
}

.stats-box__value--urgent {
  color: #ff6b6b;
}

.stats-box__muted {
  color: #94a3b8;
  font-size: 24rpx;
  font-weight: 600;
}

.action-btn {
  margin-top: 22rpx;
  height: 88rpx;
  border-radius: 22rpx;
  border: 2rpx solid #edf2f7;
  background: #ffffff;
  box-shadow: 0 8rpx 20rpx rgba(15, 23, 42, 0.04);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10rpx;
  font-size: 30rpx;
  font-weight: 700;
  color: #334155;
  position: relative;
}

.action-btn--draft {
  color: #ff8c42;
}

.action-btn--disabled {
  opacity: 0.72;
}

.action-btn__badge {
  min-width: 34rpx;
  height: 34rpx;
  padding: 0 8rpx;
  border-radius: 999rpx;
  background: #ff5a5f;
  color: #ffffff;
  font-size: 20rpx;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  margin-left: 4rpx;
}
</style>
