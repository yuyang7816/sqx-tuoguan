<template>
  <view class="teacher-page">
    <teacher-nav :title="pageTitle" background="#ffffff" />

    <view class="teacher-content student-error-page">
      <view v-if="loadingStats" class="loading-tip">加载中...</view>
      <view v-else class="student-hero teacher-card">
        <view class="student-hero__main">
          <up-avatar :src="stats.avatar || defaultAvatar" size="56" />
          <view>
            <view class="student-hero__name">{{ stats.studentName || '--' }}</view>
            <view class="teacher-desc">{{ stats.className || '未分班' }}</view>
          </view>
        </view>
        <view class="stats-row">
          <view class="stats-item">
            <view class="stats-item__value">{{ stats.totalCount || 0 }}</view>
            <view class="stats-item__label">错题总数</view>
          </view>
          <view class="stats-item">
            <view class="stats-item__value">{{ stats.weekNewCount || 0 }}</view>
            <view class="stats-item__label">本周新增</view>
          </view>
        </view>
        <view v-if="stats.subjectStats && stats.subjectStats.length" class="stat-tags">
          <view v-for="item in stats.subjectStats" :key="item.name" class="teacher-pill pill-orange">
            {{ item.name }} {{ item.count }}
          </view>
        </view>
      </view>

      <view class="filter-panel teacher-card">
        <view class="filter-panel__head">
          <view class="filter-panel__title">
            <view class="filter-panel__icon">
              <up-icon name="grid" size="16" color="#FF8C42" />
            </view>
            <text>筛选条件</text>
            <view v-if="activeFilterCount" class="filter-panel__badge">{{ activeFilterCount }}</view>
          </view>
          <view v-if="activeFilterCount" class="filter-panel__reset" @click="resetFilters">重置</view>
        </view>

        <view class="search-box teacher-search-shell">
          <up-search v-model="keyword" placeholder="搜索错题关键词" :showAction="false" bgColor="#F8FAFC"
            searchIconColor="#94A3B8" placeholderColor="#B5BECA" @search="loadList(true)" @clear="loadList(true)" />
        </view>

        <scroll-view scroll-x class="filter-scroll" :show-scrollbar="false">
          <view class="filter-scroll__inner">
            <view v-for="item in filterFields" :key="item.key" class="filter-chip"
              :class="{ 'filter-chip--active': !!filters[item.key] }" @click="openFilter(item.key)">
              <view class="filter-chip__icon" :class="`filter-chip__icon--${item.key}`">
                <up-icon :name="resolveFilterIcon(item.key)" size="14"
                  :color="filters[item.key] ? '#FF8C42' : '#94A3B8'" />
              </view>
              <view class="filter-chip__body">
                <text class="filter-chip__label">{{ item.label }}</text>
                <text class="filter-chip__value">{{ filters[item.key] || '全部' }}</text>
              </view>
              <up-icon name="arrow-down" size="12" :color="filters[item.key] ? '#FF8C42' : '#CBD5E1'" />
            </view>
          </view>
        </scroll-view>

        <view v-if="activeFilterTags.length" class="active-tags">
          <view v-for="tag in activeFilterTags" :key="tag.key" class="active-tag" @click="clearFilter(tag.key)">
            <text>{{ tag.label }}：{{ tag.value }}</text>
            <text class="active-tag__close">×</text>
          </view>
        </view>
      </view>

      <view v-if="loadingList" class="loading-tip">加载列表...</view>
      <view v-else-if="questionList.length" class="book-list">
        <view v-for="item in questionList" :key="item.id" class="teacher-card book-row" @click="openDetail(item)">
          <view class="book-row__main">
            <view class="book-row__title-row">
              <view class="book-row__title">{{ item.title || '--' }}</view>
              <text v-if="item.archived" class="book-row__archive">已归档</text>
            </view>
            <view class="teacher-desc">
              {{ item.subject || '--' }} · {{ item.questionType || '--' }}
              <text v-if="item.correctStatusText"> · {{ item.correctStatusText }}</text>
              <text v-if="item.retryCount"> · 重练{{ item.retryCount }}次</text>
            </view>
          </view>
          <up-icon name="arrow-right" size="16" color="#CBD5E1" />
        </view>
      </view>
      <app-empty v-else text="暂无错题记录" top="80rpx" />
    </view>

    <up-picker :show="pickerVisible" :columns="pickerColumns" keyName="label" @confirm="handlePickerConfirm"
      @cancel="pickerVisible = false" @close="pickerVisible = false" />
    <login-required-popup />
  </view>
</template>

<script setup>
import { computed, ref } from 'vue';
import { onLoad, onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app';
import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
import AppEmpty from '@/components/app-empty/app-empty.vue';
import { requireLogin } from '@/common/auth.js';
import {
  getErrorBookFields,
  getErrorMessage,
  getStudentErrorBookStats,
  getWrongQuestionList,
  isPageFinished,
  isSuccess,
  unwrapPageRecords
} from '@/common/teacherHostingApi';
import { PAGE_LIMIT, runListRequest } from '@/common/pageList.js';

const FILTER_PARAM_MAP = {
  subject: 'subject',
  grade: 'grade',
  question_type: 'questionType',
  knowledge_point: 'knowledgePoint',
  wrong_reason: 'wrongReason'
};

const defaultAvatar = '/static/logo.png';
const studentId = ref('');
const pageTitle = ref('学生错题本');
const loadingStats = ref(false);
const loadingList = ref(false);
const listFinished = ref(false);
const listPage = ref(1);
const keyword = ref('');
const stats = ref({});
const questionList = ref([]);
const pickerVisible = ref(false);
const activeFilter = ref('');
const filters = ref({});
const fieldConfigs = ref([]);

const filterFields = computed(() => fieldConfigs.value
  .filter((item) => FILTER_PARAM_MAP[item.fieldKey])
  .map((item) => ({ key: item.fieldKey, label: item.label, options: item.options || [] })));

const activeFilterCount = computed(() => Object.values(filters.value).filter(Boolean).length);

const activeFilterTags = computed(() => filterFields.value
  .filter((item) => filters.value[item.key])
  .map((item) => ({
    key: item.key,
    label: item.label,
    value: filters.value[item.key]
  })));

const FILTER_ICON_MAP = {
  subject: 'bookmark-fill',
  grade: 'calendar',
  question_type: 'edit-pen',
  knowledge_point: 'tags-fill',
  wrong_reason: 'info-circle'
};

function resolveFilterIcon(fieldKey) {
  return FILTER_ICON_MAP[fieldKey] || 'grid';
}

function resetFilters() {
  const nextFilters = { ...filters.value };
  Object.keys(nextFilters).forEach((key) => {
    nextFilters[key] = '';
  });
  filters.value = nextFilters;
  loadList(true);
}

function clearFilter(fieldKey) {
  filters.value = {
    ...filters.value,
    [fieldKey]: ''
  };
  loadList(true);
}

const pickerColumns = computed(() => {
  const field = filterFields.value.find((item) => item.key === activeFilter.value);
  const options = (field && field.options) || [];
  return [[{ label: '全部', value: '' }, ...options.map((item) => ({ label: item.value, value: item.value }))]];
});

async function loadFieldConfigs() {
  const res = await getErrorBookFields();
  if (!isSuccess(res) || !Array.isArray(res.data)) {
    fieldConfigs.value = [];
    return;
  }
  fieldConfigs.value = res.data;
  const nextFilters = { ...filters.value };
  res.data.forEach((item) => {
    if (FILTER_PARAM_MAP[item.fieldKey] && nextFilters[item.fieldKey] === undefined) {
      nextFilters[item.fieldKey] = '';
    }
  });
  filters.value = nextFilters;
}

async function loadStats() {
  if (!studentId.value) return;
  loadingStats.value = true;
  try {
    const res = await getStudentErrorBookStats(studentId.value);
    if (!isSuccess(res)) {
      uni.showToast({ title: getErrorMessage(res, '加载统计失败'), icon: 'none' });
      stats.value = {};
      return;
    }
    stats.value = res.data || {};
    if (stats.value.studentName) {
      pageTitle.value = `${stats.value.studentName}的错题本`;
    }
  } finally {
    loadingStats.value = false;
  }
}

async function loadList(reset = false, { showLoading = reset } = {}) {
  if (!requireLogin() || !studentId.value) {
    questionList.value = [];
    return;
  }
  if (loadingList.value) {
    return;
  }
  if (!reset && listFinished.value) {
    return;
  }
  loadingList.value = true;
  try {
    await runListRequest({
      showLoading,
      runner: async () => {
        if (reset) {
          listPage.value = 1;
          listFinished.value = false;
        }
        const query = {
          page: listPage.value,
          limit: PAGE_LIMIT,
          studentId: studentId.value,
          keyword: keyword.value.trim(),
          includeArchived: true
        };
        Object.entries(filters.value).forEach(([fieldKey, value]) => {
          const paramKey = FILTER_PARAM_MAP[fieldKey];
          if (paramKey && value) {
            query[paramKey] = value;
          }
        });
        const res = await getWrongQuestionList(query);
        if (!isSuccess(res)) {
          uni.showToast({ title: getErrorMessage(res, '加载失败'), icon: 'none' });
          return;
        }
        const records = unwrapPageRecords(res.data).map((item) => ({
          id: item.id || '',
          title: item.title || '未命名题目',
          subject: item.subject || '--',
          questionType: item.questionType || '--',
          retryCount: item.retryCount || 0,
          archived: Number(item.status) === 2,
          correctStatus: item.correctStatus || 1,
          correctStatusText: item.correctStatusText || ''
        }));
        questionList.value = reset ? records : [...questionList.value, ...records];
        listFinished.value = isPageFinished(res.data, questionList.value.length);
        if (!listFinished.value) {
          listPage.value += 1;
        }
      }
    });
  } finally {
    loadingList.value = false;
  }
}

function openFilter(field) {
  activeFilter.value = field;
  pickerVisible.value = true;
}

function handlePickerConfirm(e) {
  const selected = e.value && e.value[0];
  if (selected && activeFilter.value) {
    filters.value[activeFilter.value] = selected.value || '';
    loadList(true);
  }
  pickerVisible.value = false;
}

function openDetail(item) {
  if (!item || !item.id) return;
  if (Number(item.correctStatus) === 2 && studentId.value) {
    uni.navigateTo({
      url: `/packageWork/pages/error/review?wrongQuestionId=${item.id}&studentId=${studentId.value}`
    });
    return;
  }
  uni.navigateTo({ url: `/packageWork/pages/error/detail?id=${item.id}` });
}

onLoad(async (options) => {
  if (!requireLogin()) return;
  studentId.value = options.studentId || '';
  await loadFieldConfigs();
  await Promise.all([loadStats(), loadList(true)]);
});

onShow(() => {
  if (studentId.value) {
    loadStats();
    loadList(true, { showLoading: !questionList.value.length });
  }
});

onPullDownRefresh(async () => {
  if (!studentId.value) return;
  await Promise.all([loadStats(), loadList(true, { showLoading: true })]);
});

onReachBottom(() => {
  loadList(false, { showLoading: false });
});
</script>

<style lang="scss">
.student-error-page {
  padding-top: 8rpx;
  padding-bottom: calc(40rpx + constant(safe-area-inset-bottom));
  padding-bottom: calc(40rpx + env(safe-area-inset-bottom));
  background: #f3f6fb;
}

.loading-tip {
  margin: 24rpx 0;
  text-align: center;
  color: #98a2b3;
  font-size: 26rpx;
}

.student-hero {
  padding: 28rpx;
  margin-bottom: 20rpx;
  background: linear-gradient(135deg, #ffffff 0%, #fffbf7 100%);
  border: 2rpx solid rgba(255, 255, 255, 0.9);
}

.student-hero__main {
  display: flex;
  align-items: center;
  gap: 18rpx;
}

.student-hero__name {
  font-size: 36rpx;
  font-weight: 800;
  color: #1f2937;
}

.stats-row {
  margin-top: 24rpx;
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16rpx;
}

.stats-item {
  padding: 22rpx 16rpx;
  border-radius: 24rpx;
  background: linear-gradient(180deg, #fff7ed 0%, #fffdfb 100%);
  text-align: center;
  border: 2rpx solid #ffe8d4;
}

.stats-item__value {
  font-size: 40rpx;
  font-weight: 800;
  color: var(--teacher-primary);
}

.stats-item__label {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: #94a3b8;
}

.stat-tags {
  margin-top: 18rpx;
  display: flex;
  flex-wrap: wrap;
  gap: 10rpx;
}

.filter-panel {
  padding: 24rpx;
  margin-bottom: 20rpx;
}

.filter-panel__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20rpx;
}

.filter-panel__title {
  display: flex;
  align-items: center;
  gap: 10rpx;
  font-size: 30rpx;
  font-weight: 700;
  color: #1f2937;
}

.filter-panel__icon {
  width: 44rpx;
  height: 44rpx;
  border-radius: 14rpx;
  background: #fff4eb;
  display: flex;
  align-items: center;
  justify-content: center;
}

.filter-panel__badge {
  min-width: 34rpx;
  height: 34rpx;
  padding: 0 10rpx;
  border-radius: 999rpx;
  background: #ff8c42;
  color: #fff;
  font-size: 20rpx;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.filter-panel__reset {
  font-size: 24rpx;
  font-weight: 600;
  color: #ff8c42;
  padding: 8rpx 16rpx;
  border-radius: 999rpx;
  background: #fff4eb;
}

.search-box {
  margin-bottom: 20rpx;
}

.filter-scroll {
  width: 100%;
  white-space: nowrap;
}

.filter-scroll__inner {
  display: inline-flex;
  gap: 14rpx;
  padding-bottom: 4rpx;
}

.filter-chip {
  display: inline-flex;
  align-items: center;
  gap: 12rpx;
  min-width: 196rpx;
  padding: 18rpx 20rpx;
  border-radius: 24rpx;
  background: #f8fafc;
  border: 2rpx solid #eef2f7;
  box-shadow: 0 6rpx 18rpx rgba(15, 23, 42, 0.03);
}

.filter-chip--active {
  background: linear-gradient(180deg, #fff8f2 0%, #ffffff 100%);
  border-color: #ffd4b8;
  box-shadow: 0 10rpx 24rpx rgba(255, 140, 66, 0.12);
}

.filter-chip__icon {
  width: 48rpx;
  height: 48rpx;
  border-radius: 16rpx;
  background: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.filter-chip__icon--subject {
  background: #fff3e8;
}

.filter-chip__icon--grade {
  background: #eef5ff;
}

.filter-chip__icon--question_type {
  background: #f3ecff;
}

.filter-chip__icon--knowledge_point {
  background: #ecfdf5;
}

.filter-chip__icon--wrong_reason {
  background: #fff0f2;
}

.filter-chip__body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4rpx;
}

.filter-chip__label {
  font-size: 22rpx;
  color: #94a3b8;
}

.filter-chip__value {
  font-size: 26rpx;
  font-weight: 700;
  color: #334155;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 140rpx;
}

.filter-chip--active .filter-chip__value {
  color: #ff8c42;
}

.active-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  margin-top: 20rpx;
  padding-top: 20rpx;
  border-top: 2rpx dashed #eef2f7;
}

.active-tag {
  display: inline-flex;
  align-items: center;
  gap: 8rpx;
  padding: 10rpx 16rpx;
  border-radius: 999rpx;
  background: #fff7ed;
  border: 2rpx solid #ffd4b8;
  font-size: 22rpx;
  color: #ea580c;
  font-weight: 600;
}

.active-tag__close {
  font-size: 28rpx;
  line-height: 1;
  opacity: 0.72;
}

.book-list {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.book-row {
  padding: 24rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
  border: 2rpx solid rgba(255, 255, 255, 0.92);
}

.book-row__title-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12rpx;
}

.book-row__title {
  flex: 1;
  min-width: 0;
  font-size: 30rpx;
  font-weight: 700;
  color: #1f2937;
  line-height: 1.5;
}

.book-row__archive {
  flex-shrink: 0;
  padding: 4rpx 12rpx;
  border-radius: 999rpx;
  font-size: 20rpx;
  font-weight: 600;
  color: #667085;
  background: #f2f4f7;
}
</style>
