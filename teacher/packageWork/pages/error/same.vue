<template>
  <view class="teacher-page">
    <teacher-nav title="同款考题" background="#ffffff" />
    <view class="teacher-content">
      <view v-if="loading" class="loading-wrap">正在生成相关考题，请等待...</view>
      <template v-else>
        <view v-if="sourceImage" class="paper-image teacher-card">
          <image class="paper-image__img" :src="sourceImage" mode="aspectFit" />
        </view>
        <view v-if="sourceDetail.title" class="teacher-card source-card">
          <view class="source-card__title">{{ sourceDetail.title }}</view>
          <view class="teacher-desc">{{ sourceDetail.subject || '--' }} · {{ sourceDetail.grade || '--' }}</view>
        </view>

        <view v-if="sameQuestions.length" class="same-list">
          <view v-for="(item, index) in sameQuestions" :key="`${item.id || 'same'}-${index}`" class="teacher-card same-item">
            <view class="same-item__head">
              <view class="same-item__title">{{ item.title || `相关考题 ${index + 1}` }}</view>
            </view>
            <view class="teacher-desc">{{ item.subject || '--' }} · {{ item.questionType || '--' }}</view>
            <view v-if="item.correctAnswer" class="same-item__answer">答案：{{ item.correctAnswer }}</view>
            <view v-if="item.analysis" class="same-item__analysis">{{ item.analysis }}</view>
            <image v-if="getFirstImage(item.imageUrls)" class="same-item__img" :src="getFirstImage(item.imageUrls)" mode="aspectFit" />
          </view>
        </view>
        <app-empty v-else text="暂无相关考题，请稍后重试" top="90rpx" />
      </template>
    </view>
    <view v-if="!loading && (sourceImage || sameQuestions.length)" class="teacher-bottom-bar action-row">
      <up-button type="primary" shape="circle" :customStyle="primaryBtn" @click="handleDownload">下载考题</up-button>
      <up-button shape="circle" :customStyle="ghostBtn" @click="handlePrint">在线打印</up-button>
      <up-button shape="circle" :customStyle="ghostBtn" @click="handleShareParent">发给家长</up-button>
      <up-button shape="circle" :customStyle="ghostBtn" @click="handleShare">分享图片</up-button>
    </view>
    <share-parent-popup
      v-model:show="showSharePopup"
      :wrong-question-id="wrongQuestionId"
      export-type="same"
      :limit="sameQuestions.length"
      :same-questions="sameQuestions"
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
  getErrorMessage,
  isSuccess,
  downloadExportFile,
  exportErrorBook,
  openPrintWebView
} from '@/common/teacherHostingApi';

const { proxy } = getCurrentInstance();

const loading = ref(false);
const wrongQuestionId = ref('');
const sourceDetail = ref({});
const sourceImage = ref('');
const sameQuestions = ref([]);
const showSharePopup = ref(false);
const shareSending = ref(false);

const primaryBtn = { background: 'var(--teacher-primary)', border: 'none', flex: 1, height: '88rpx', boxShadow: '0 16rpx 28rpx rgba(255,140,66,0.24)' };
const ghostBtn = { background: '#FFFFFF', color: 'var(--teacher-primary)', border: '2rpx solid #FFC9A8', flex: 1, height: '88rpx' };

function getFirstImage(imageUrls) {
  if (!imageUrls) {
    return '';
  }
  return String(imageUrls).split(',').map((item) => item.trim()).filter(Boolean)[0] || '';
}

function getDownloadImageUrl() {
  return sourceImage.value || getFirstImage(sameQuestions.value[0] && sameQuestions.value[0].imageUrls);
}

async function loadSourceDetail(id) {
  const res = await proxy.$http.getT('/app/hosting/teacher/errorbook/detail', { id });
  if (!isSuccess(res)) {
    uni.showToast({ title: getErrorMessage(res, '加载错题详情失败'), icon: 'none' });
    return;
  }
  const data = res.data || {};
  sourceDetail.value = {
    id: data.id || '',
    title: data.title || '',
    subject: data.subject || '',
    grade: data.grade || '',
    imageUrls: data.imageUrls || ''
  };
  sourceImage.value = getFirstImage(data.imageUrls);
}

async function loadSameQuestions(id) {
  const res = await proxy.$http.postJson('/app/hosting/teacher/errorbook/same', { wrongQuestionId: id });
  if (!isSuccess(res)) {
    uni.showToast({ title: getErrorMessage(res, '加载同款考题失败'), icon: 'none' });
    sameQuestions.value = [];
    return;
  }
  sameQuestions.value = Array.isArray(res.data) ? res.data : [];
}

async function loadPageData() {
  if (!requireLogin() || !wrongQuestionId.value) {
    return;
  }
  loading.value = true;
  try {
    await Promise.all([
      loadSourceDetail(wrongQuestionId.value),
      loadSameQuestions(wrongQuestionId.value)
    ]);
  } finally {
    loading.value = false;
  }
}

async function exportSameDocument() {
  if (!sameQuestions.value.length) {
    throw new Error('请先等待考题生成完成');
  }
  // 直接复用本页已生成结果（含图片），导出接口不再调用大模型
  const res = await exportErrorBook({
    wrongQuestionId: wrongQuestionId.value,
    exportType: 'same',
    limit: sameQuestions.value.length,
    sameQuestions: sameQuestions.value.map((item) => ({
      id: item.id || null,
      title: item.title || '',
      subject: item.subject || '',
      grade: item.grade || '',
      knowledgePoint: item.knowledgePoint || '',
      questionType: item.questionType || '',
      correctAnswer: item.correctAnswer || '',
      analysis: item.analysis || '',
      imageUrls: item.imageUrls || ''
    }))
  });
  if (!isSuccess(res)) {
    throw new Error(getErrorMessage(res, '导出失败'));
  }
  return res.data || {};
}

async function handleDownload() {
  if (!wrongQuestionId.value) return;
  if (loading.value) {
    uni.showToast({ title: '正在生成相关考题，请等待...', icon: 'none' });
    return;
  }
  try {
    uni.showLoading({ title: '导出中' });
    const data = await exportSameDocument();
    const fileUrl = data.fileUrl || data.printUrl || '';
    if (fileUrl) {
      await downloadExportFile(fileUrl, '考题已下载');
      return;
    }
    openPrintWebView('', data.htmlContent || '');
  } catch (error) {
    uni.showToast({ title: error.message || '导出失败，请稍后重试', icon: 'none' });
  } finally {
    uni.hideLoading();
  }
}

async function handlePrint() {
  if (!wrongQuestionId.value) return;
  if (loading.value) {
    uni.showToast({ title: '正在生成相关考题，请等待...', icon: 'none' });
    return;
  }
  try {
    uni.showLoading({ title: '准备打印' });
    const data = await exportSameDocument();
    openPrintWebView(data.fileUrl || data.printUrl || '', data.htmlContent || '');
  } catch (error) {
    uni.showToast({ title: error.message || '导出失败，请稍后重试', icon: 'none' });
  } finally {
    uni.hideLoading();
  }
}

async function handleShareParent() {
  if (!wrongQuestionId.value) return;
  if (loading.value) {
    uni.showToast({ title: '正在生成相关考题，请等待...', icon: 'none' });
    return;
  }
  if (!sameQuestions.value.length) {
    uni.showToast({ title: '请先等待考题生成完成', icon: 'none' });
    return;
  }
  showSharePopup.value = true;
}

function handleShare() {
  const imageUrl = getDownloadImageUrl();
  if (!imageUrl) {
    uni.showToast({ title: '暂无可分享内容', icon: 'none' });
    return;
  }
  if (typeof uni.share === 'function') {
    uni.share({
      provider: 'weixin',
      scene: 'WXSceneSession',
      type: 0,
      imageUrl,
      success: () => {},
      fail: () => uni.showToast({ title: '分享失败', icon: 'none' })
    });
    return;
  }
  uni.setClipboardData({
    data: imageUrl,
    success: () => uni.showToast({ title: '图片链接已复制', icon: 'none' })
  });
}

onLoad((options) => {
  wrongQuestionId.value = options.wrongQuestionId || options.id || '';
  loadPageData();
});
</script>

<style lang="scss">
.loading-wrap { padding-top: 80rpx; text-align: center; color: #98a2b3; font-size: 28rpx; }
.paper-image { width: 100%; min-height: 420rpx; border-radius: 28rpx; margin-bottom: 18rpx; box-shadow: var(--teacher-shadow-soft); background: #f7f8fb; overflow: hidden; }
.paper-image__img { width: 100%; min-height: 420rpx; }
.source-card { padding: 24rpx; margin-bottom: 18rpx; }
.source-card__title { font-size: 32rpx; font-weight: 700; color: #1f2937; }
.same-list { display: flex; flex-direction: column; gap: 18rpx; }
.same-item { padding: 24rpx; }
.same-item__head { display: flex; align-items: flex-start; justify-content: space-between; gap: 16rpx; }
.same-item__title { flex: 1; font-size: 30rpx; font-weight: 700; color: #1f2937; }
.same-item__answer { margin-top: 12rpx; font-size: 26rpx; color: #1f2937; font-weight: 600; }
.same-item__analysis { margin-top: 10rpx; font-size: 24rpx; line-height: 1.6; color: #667085; }
.same-item__img { width: 100%; height: 320rpx; margin-top: 16rpx; border-radius: 18rpx; background: #f7f8fb; }
.action-row { display: flex; flex-wrap: wrap; gap: 16rpx; }
</style>
