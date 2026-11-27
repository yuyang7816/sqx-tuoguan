<template>
  <view class="teacher-page">
    <teacher-nav title="错题详情" background="#ffffff" :rightActions="actions" @action="handleAction" />

    <view v-if="loading" class="teacher-content loading-wrap">加载中...</view>
    <view v-else-if="!detail.id" class="teacher-content">
      <app-empty text="未找到错题详情" top="120rpx" />
    </view>
    <view v-else class="teacher-content error-detail-page">
      <view class="detail-card">
        <view class="tag-row">
          <view v-if="detail.subject" class="meta-tag">{{ detail.subject }}</view>
          <view v-if="detail.questionType" class="meta-tag">{{ detail.questionType }}</view>
        </view>

        <view class="question-title">{{ detail.title || '--' }}</view>

        <view class="info-grid">
          <view v-for="item in displayFields" :key="item.fieldKey" class="info-item">
            <view class="info-item__label">{{ item.label }}</view>
            <view class="info-item__value" :class="{ 'info-item__value--orange': item.fieldKey === 'wrong_reason' }">
              {{ item.value || '--' }}
            </view>
          </view>
        </view>

        <view class="section-title">正确答案</view>
        <view class="answer-text">{{ detail.correctAnswer || '--' }}</view>

        <view class="section-title">解析</view>
        <view class="analysis-text">{{ detail.analysis || '暂无解析' }}</view>

        <view class="meta-line">
          <text v-if="detail.source">来源：{{ detail.source }}</text>
          <text>添加时间：{{ detail.createTime || '--' }}</text>
        </view>
      </view>

      <view class="student-block">
        <view class="student-block__title">关联学生 ({{ relatedStudents.length }}人)</view>
        <view v-if="relatedStudents.length" class="student-list">
          <view v-for="item in relatedStudents" :key="item.studentId || item.name" class="student-item">
            <view class="student-item__left">
              <view class="student-item__avatar">
                <image class="student-item__avatar-img" :src="item.avatar || defaultAvatar" mode="aspectFit" />
              </view>
              <view class="student-item__main">
                <view class="student-item__name">{{ item.name || '--' }}</view>
                <view class="teacher-desc">{{ item.correctStatusText || '待订正' }}</view>
              </view>
            </view>
            <view class="student-item__actions">
              <view v-if="Number(item.correctStatus) === 2" class="student-item__btn student-item__btn--primary"
                @click="openReview(item)">去核销</view>
              <view class="student-item__btn" @click="retryForStudent(item)">单独重练</view>
            </view>
          </view>
        </view>
        <app-empty v-else text="暂无关联学生" top="40rpx" />
      </view>
    </view>

    <view v-if="detail.id" class="teacher-bottom-bar action-bar">
      <up-button v-if="allStudentsPassed && detail.status !== 2" shape="circle" :customStyle="ghostBtn"
        @click="archiveAllMastered">归档(全部掌握)</up-button>
      <up-button type="primary" shape="circle" :customStyle="primaryBtn" @click="openDownload">下载重练</up-button>
    </view>
    <login-required-popup />
  </view>
</template>

<script setup>
import { computed, getCurrentInstance, ref } from 'vue';
import { onLoad, onShow } from '@dcloudio/uni-app';
import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
import AppEmpty from '@/components/app-empty/app-empty.vue';
import { requireLogin } from '@/common/auth.js';
import {
  archiveWrongQuestion,
  deleteWrongQuestion,
  exportErrorBook,
  getErrorBookFields,
  getErrorMessage,
  isSuccess,
  openPrintWebView,
  retryWrongQuestion
} from '@/common/teacherHostingApi';

const { proxy } = getCurrentInstance();
const defaultAvatar = '/static/logo.png';
const loading = ref(false);
const questionId = ref('');
const detail = ref({});
const fieldConfigs = ref([]);
const relatedStudents = ref([]);
const allStudentsPassed = ref(false);

const displayFields = computed(() => {
  const values = detail.value.fieldValues || {};
  return fieldConfigs.value.map((item) => ({
    fieldKey: item.fieldKey,
    label: item.label,
    value: values[item.fieldKey] || ''
  }));
});

async function loadFieldConfigs() {
  const res = await getErrorBookFields();
  if (!isSuccess(res) || !Array.isArray(res.data)) {
    fieldConfigs.value = [];
    return;
  }
  fieldConfigs.value = res.data;
}

const actions = [
  { name: 'edit', text: '编辑错题' },
  { name: 'archive', text: '归档错题' },
  { name: 'delete', text: '删除错题' },
  { name: 'printer', text: '导出打印' }
];

const primaryBtn = {
  background: 'var(--teacher-primary)',
  border: 'none',
  flex: 1,
  height: '88rpx',
  fontSize: '32rpx',
  fontWeight: '700'
};

const ghostBtn = {
  background: '#FFFFFF',
  color: 'var(--teacher-primary)',
  border: '2rpx solid #FFC9A8',
  flex: 1,
  height: '88rpx',
  fontSize: '28rpx',
  fontWeight: '700'
};

/** 加载错题详情 */
async function loadDetail() {
  if (!requireLogin() || !questionId.value) return;
  loading.value = true;
  try {
    const res = await proxy.$http.getT('/app/hosting/teacher/errorbook/detail', { id: questionId.value });
    if (!res || res.code !== 0) {
      uni.showToast({ title: (res && res.msg) || '加载失败', icon: 'none' });
      detail.value = {};
      relatedStudents.value = [];
      return;
    }
    const data = res.data || {};
    detail.value = {
      id: data.id || '',
      title: data.title || '',
      subject: data.subject || '',
      grade: data.grade || '',
      questionType: data.questionType || '',
      knowledgePoint: data.knowledgePoint || '',
      wrongReason: data.wrongReason || '',
      correctAnswer: data.correctAnswer || '',
      analysis: data.analysis || '',
      source: data.source || '',
      createTime: data.createTime || '',
      status: data.status || 1,
      allStudentsPassed: !!data.allStudentsPassed,
      fieldValues: data.fieldValues || {
        subject: data.subject,
        grade: data.grade,
        question_type: data.questionType,
        knowledge_point: data.knowledgePoint,
        wrong_reason: data.wrongReason,
        source: data.source
      }
    };
    relatedStudents.value = (data.students || []).map((item) => ({
      studentId: item.studentId || item.id || '',
      name: item.name || '--',
      avatar: item.avatar || defaultAvatar,
      correctStatus: item.correctStatus || 1,
      correctStatusText: item.correctStatusText || '待订正'
    }));
    allStudentsPassed.value = !!data.allStudentsPassed
      || (relatedStudents.value.length > 0
        && relatedStudents.value.every((item) => Number(item.correctStatus) === 3));
  } catch (error) {
    detail.value = {};
    relatedStudents.value = [];
    uni.showToast({ title: '网络异常，请稍后重试', icon: 'none' });
  } finally {
    loading.value = false;
  }
}

function openDownload() {
  if (!detail.value.id) return;
  uni.navigateTo({ url: `/packageWork/pages/error/download?id=${detail.value.id}` });
}

function openReview(item) {
  if (!detail.value.id || !item.studentId) return;
  uni.navigateTo({
    url: `/packageWork/pages/error/review?wrongQuestionId=${detail.value.id}&studentId=${item.studentId}`
  });
}

function archiveAllMastered() {
  uni.showModal({
    title: '归档全部掌握',
    content: '关联学生均已通过，确认归档该错题？归档后默认列表不再显示。',
    success: async ({ confirm }) => {
      if (!confirm || !detail.value.id) return;
      const res = await archiveWrongQuestion(detail.value.id, 2);
      if (!isSuccess(res)) {
        uni.showToast({ title: getErrorMessage(res, '归档失败'), icon: 'none' });
        return;
      }
      uni.showToast({ title: '已归档', icon: 'success' });
      loadDetail();
    }
  });
}

async function retryForStudent(item) {
  if (!detail.value.id || !item.studentId) return;
  try {
    const res = await retryWrongQuestion(detail.value.id, item.studentId);
    if (!isSuccess(res)) {
      uni.showToast({ title: getErrorMessage(res, '重练记录失败'), icon: 'none' });
      return;
    }
    uni.showToast({ title: '已通知家长重新订正', icon: 'success' });
    loadDetail();
    openDownload();
  } catch (error) {
    uni.showToast({ title: '网络异常，请稍后重试', icon: 'none' });
  }
}

function confirmArchive() {
  const isArchived = detail.value.status === 2;
  uni.showModal({
    title: isArchived ? '取消归档' : '归档错题',
    content: isArchived ? '恢复后将在默认列表中显示' : '归档后默认列表不再显示',
    success: async ({ confirm }) => {
      if (!confirm || !detail.value.id) return;
      const res = await archiveWrongQuestion(detail.value.id, isArchived ? 1 : 2);
      if (!isSuccess(res)) {
        uni.showToast({ title: getErrorMessage(res, '操作失败'), icon: 'none' });
        return;
      }
      uni.showToast({ title: isArchived ? '已恢复' : '已归档', icon: 'success' });
      loadDetail();
    }
  });
}

function confirmDelete() {
  uni.showModal({
    title: '删除错题',
    content: '删除后不可恢复，确认继续？',
    success: async ({ confirm }) => {
      if (!confirm || !detail.value.id) return;
      const res = await deleteWrongQuestion(detail.value.id);
      if (!isSuccess(res)) {
        uni.showToast({ title: getErrorMessage(res, '删除失败'), icon: 'none' });
        return;
      }
      uni.showToast({ title: '已删除', icon: 'success' });
      setTimeout(() => uni.navigateBack(), 600);
    }
  });
}

function handleAction(name) {
  if (name === 'edit') {
    if (!detail.value.id) return;
    uni.navigateTo({ url: `/packageWork/pages/error/add?id=${detail.value.id}` });
    return;
  }
  if (name === 'archive') {
    confirmArchive();
    return;
  }
  if (name === 'delete') {
    confirmDelete();
    return;
  }
  if (name === 'printer') {
    handlePrint();
    return;
  }
  uni.showToast({ title: '功能开发中', icon: 'none' });
}

async function handlePrint() {
  if (!detail.value.id) return;
  try {
    uni.showLoading({ title: '生成中' });
    const res = await exportErrorBook({
      wrongQuestionId: detail.value.id,
      exportType: 'retry'
    });
    if (!isSuccess(res)) {
      uni.showToast({ title: getErrorMessage(res, '导出失败'), icon: 'none' });
      return;
    }
    const data = res.data || {};
    openPrintWebView(data.fileUrl || data.printUrl || '', data.htmlContent || '');
  } catch (error) {
    uni.showToast({ title: '导出失败，请稍后重试', icon: 'none' });
  } finally {
    uni.hideLoading();
  }
}

onLoad(async (options) => {
  questionId.value = options.id || '';
  await loadFieldConfigs();
  loadDetail();
});

onShow(() => {
  if (questionId.value) {
    loadDetail();
  }
});
</script>

<style lang="scss">
.loading-wrap { padding-top: 80rpx; text-align: center; color: #98a2b3; font-size: 28rpx; }
.error-detail-page { padding-top: 8rpx; padding-bottom: 24rpx; }
.detail-card {
  padding: 28rpx 26rpx 24rpx;
  border-radius: 28rpx;
  background: #ffffff;
  box-shadow: 0 10rpx 28rpx rgba(31, 41, 55, 0.05);
}
.tag-row { display: flex; gap: 12rpx; flex-wrap: wrap; }
.meta-tag { height: 44rpx; padding: 0 18rpx; border-radius: 999rpx; background: #f3f5f8; color: #7b8798; font-size: 22rpx; display: inline-flex; align-items: center; justify-content: center; }
.question-title { margin-top: 20rpx; font-size: 36rpx; line-height: 1.55; font-weight: 700; color: #1f2937; }
.info-grid { margin-top: 28rpx; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 24rpx 28rpx; }
.info-item__label { font-size: 22rpx; color: #98A2B3; }
.info-item__value { margin-top: 8rpx; font-size: 30rpx; font-weight: 600; color: #1f2937; line-height: 1.4; word-break: break-all; }
.info-item__value--orange { color: var(--teacher-primary); }
.section-title { margin-top: 28rpx; font-size: 28rpx; font-weight: 700; color: #1f2937; }
.answer-text { margin-top: 12rpx; font-size: 36rpx; font-weight: 700; color: #1f2937; }
.analysis-text { margin-top: 12rpx; font-size: 28rpx; line-height: 1.7; color: #667085; }
.meta-line { margin-top: 24rpx; padding-top: 18rpx; border-top: 1rpx solid #eef2f7; display: flex; align-items: center; justify-content: space-between; gap: 20rpx; font-size: 22rpx; color: #98A2B3; flex-wrap: wrap; }
.student-block { margin-top: 22rpx; border-radius: 28rpx; background: #ffffff; padding: 22rpx 0 8rpx; box-shadow: 0 10rpx 28rpx rgba(31, 41, 55, 0.04); }
.student-block__title { padding: 0 24rpx; font-size: 30rpx; font-weight: 700; color: #1f2937; }
.student-list { margin-top: 12rpx; }
.student-item { padding: 22rpx 24rpx; display: flex; align-items: center; justify-content: space-between; gap: 18rpx; border-top: 1rpx solid #eef2f7; }
.student-item__left { display: flex; align-items: center; gap: 16rpx; flex: 1; min-width: 0; }
.student-item__avatar { width: 64rpx; height: 64rpx; border-radius: 50%; overflow: hidden; background: linear-gradient(180deg, #f8fafc 0%, #ffffff 100%); display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.student-item__avatar-img { width: 54rpx; height: 54rpx; }
.student-item__name { font-size: 32rpx; font-weight: 700; color: #1f2937; line-height: 1.25; }
.student-item__actions { display: flex; flex-direction: column; gap: 10rpx; align-items: flex-end; flex-shrink: 0; }
.student-item__btn { flex: 0 0 auto; min-width: 138rpx; height: 58rpx; padding: 0 22rpx; border-radius: 999rpx; border: 2rpx solid #ffb184; color: var(--teacher-primary); font-size: 24rpx; display: inline-flex; align-items: center; justify-content: center; background: #fff; }
.student-item__btn--primary { background: var(--teacher-primary); color: #fff; border-color: var(--teacher-primary); }
.action-bar { display: flex; gap: 16rpx; }
</style>
