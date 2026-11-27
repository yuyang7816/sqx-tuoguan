<template>
  <view class="teacher-page">
    <teacher-nav title="下载重练本" background="#ffffff" />
    <view v-if="loading" class="teacher-content loading-wrap">加载中...</view>
    <view v-else-if="!detail.id" class="teacher-content">
      <app-empty text="未找到错题内容" top="120rpx" />
    </view>
    <view v-else class="teacher-content">
      <view class="teacher-desc">题目内容</view>
      <view class="teacher-card text-card">{{ detail.title || '--' }}</view>
      <view class="teacher-grid-2 form-grid">
        <view class="teacher-card selector">{{ detail.subject || '--' }}</view>
        <view class="teacher-card selector">{{ detail.grade || '--' }}</view>
        <view class="teacher-card selector">{{ detail.questionType || '--' }}</view>
        <view class="teacher-card selector">{{ detail.knowledgePoint || '--' }}</view>
        <view class="teacher-card selector">{{ detail.wrongReason || '--' }}</view>
        <view class="teacher-card selector">{{ detail.source || '--' }}</view>
      </view>
      <view class="teacher-desc title-space">关联学生 ({{ students.length }} 人)</view>
      <view v-if="students.length" class="tag-list">
        <view v-for="item in students" :key="item.studentId || item.name" class="teacher-pill"
          :class="Number(item.correctStatus) === 3 ? 'pill-green' : (Number(item.correctStatus) === 2 ? 'pill-blue' : 'pill-orange')">
          {{ item.name || '--' }} · {{ item.correctStatusText || '待订正' }}
        </view>
      </view>
      <app-empty v-else text="暂无关联学生" top="40rpx" />
    </view>
    <view v-if="detail.id" class="teacher-bottom-bar action-row">
      <up-button type="primary" shape="circle" :customStyle="primaryBtn" @click="openSame">生成同款考题</up-button>
      <up-button shape="circle" :customStyle="ghostBtn" @click="handleDownload">下载错题</up-button>
      <up-button shape="circle" :customStyle="ghostBtn" @click="handlePrint">在线打印</up-button>
      <up-button shape="circle" :customStyle="ghostBtn" @click="handleShareParent">发给家长</up-button>
    </view>
    <share-parent-popup
      v-model:show="showSharePopup"
      :wrong-question-id="detail.id"
      export-type="retry"
      v-model:sending="shareSending"
    />
    <login-required-popup />
  </view>
</template>

<script setup>
import { getCurrentInstance, ref } from 'vue';
import { onLoad } from '@dcloudio/uni-app';
import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
import AppEmpty from '@/components/app-empty/app-empty.vue';
import ShareParentPopup from '@/components/share-parent-popup/share-parent-popup.vue';
import { requireLogin } from '@/common/auth.js';
import {
  downloadExportFile,
  exportErrorBook,
  getErrorMessage,
  isSuccess,
  openPrintWebView
} from '@/common/teacherHostingApi';

const { proxy } = getCurrentInstance();
const loading = ref(false);
const detail = ref({});
const students = ref([]);
const showSharePopup = ref(false);
const shareSending = ref(false);

const primaryBtn = { background: 'var(--teacher-primary)', border: 'none', flex: 1, height: '88rpx', boxShadow: '0 16rpx 28rpx rgba(255,140,66,0.24)' };
const ghostBtn = { background: '#FFFFFF', color: 'var(--teacher-primary)', border: '2rpx solid #FFC9A8', flex: 1, height: '88rpx' };

/** 加载错题详情用于下载重练 */
async function loadDetail(id) {
  if (!requireLogin() || !id) return;
  loading.value = true;
  try {
    const res = await proxy.$http.getT('/app/hosting/teacher/errorbook/detail', { id });
    if (!res || res.code !== 0) {
      uni.showToast({ title: (res && res.msg) || '加载失败', icon: 'none' });
      detail.value = {};
      students.value = [];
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
      source: data.source || ''
    };
    students.value = (data.students || []).map((item) => ({
      studentId: item.studentId || item.id || '',
      name: item.name || '--',
      correctStatus: item.correctStatus || 1,
      correctStatusText: item.correctStatusText || '待订正'
    }));
  } catch (error) {
    detail.value = {};
    students.value = [];
    uni.showToast({ title: '网络异常，请稍后重试', icon: 'none' });
  } finally {
    loading.value = false;
  }
}

function openSame() {
  if (!detail.value.id) return;
  uni.navigateTo({ url: `/packageWork/pages/error/same?wrongQuestionId=${detail.value.id}` });
}

async function exportRetry(openPrint = false) {
  if (!detail.value.id) return;
  try {
    uni.showLoading({ title: openPrint ? '生成中' : '导出中' });
    const res = await exportErrorBook({
      wrongQuestionId: detail.value.id,
      exportType: 'retry'
    });
    if (!isSuccess(res)) {
      uni.showToast({ title: getErrorMessage(res, '导出失败'), icon: 'none' });
      return;
    }
    const data = res.data || {};
    const fileUrl = data.fileUrl || data.printUrl || '';
    const htmlContent = data.htmlContent || '';
    const fileName = data.fileName || `retry_${detail.value.id}.html`;
    if (openPrint) {
      openPrintWebView(fileUrl, htmlContent);
      return;
    }
    try {
      await downloadExportFile(fileUrl, '重练本已下载', htmlContent, fileName);
    } catch (error) {
      if (htmlContent || fileUrl) {
        openPrintWebView(fileUrl, htmlContent);
        uni.showToast({ title: '已打开预览，可在页面中保存/打印', icon: 'none' });
        return;
      }
      throw error;
    }
  } catch (error) {
    uni.showToast({ title: (error && error.message) || '导出失败，请稍后重试', icon: 'none' });
  } finally {
    uni.hideLoading();
  }
}

async function handleDownload() {
  await exportRetry(false);
}

async function handlePrint() {
  await exportRetry(true);
}

function handleShareParent() {
  if (!detail.value.id) return;
  if (!students.value.length) {
    uni.showToast({ title: '该错题尚未关联学员', icon: 'none' });
    return;
  }
  showSharePopup.value = true;
}

onLoad((options) => {
  loadDetail(options.id || '');
});
</script>

<style lang="scss">
.loading-wrap { padding-top: 80rpx; text-align: center; color: #98a2b3; font-size: 28rpx; }
.text-card, .selector { padding: 22rpx; font-size: 28rpx; margin-top: 16rpx; }
.text-card { border: 2rpx solid rgba(255,255,255,0.72); }
.form-grid { margin-top: 20rpx; }
.title-space { margin: 22rpx 0 12rpx; }
.tag-list, .action-row { display: flex; flex-wrap: wrap; gap: 14rpx; }
.action-row { flex-wrap: wrap; }
.selector { border: 2rpx solid rgba(255,255,255,0.72); }
.pill-blue { background: #e8f3ff; color: #2f80ed; }
.pill-green { background: #e8f8ef; color: #219653; }
</style>
