<template>
  <view class="teacher-page">
    <teacher-nav title="核销订正" background="#ffffff" />
    <view v-if="loading" class="teacher-content loading-tip">加载中...</view>
    <view v-else-if="!detail.id" class="teacher-content">
      <app-empty text="未找到订正记录" top="100rpx" />
    </view>
    <view v-else class="teacher-content review-page">
      <view class="teacher-card student-card">
        <up-avatar :src="student.avatar || defaultAvatar" size="48" />
        <view>
          <view class="student-card__name">{{ student.name || '--' }}</view>
          <view class="teacher-desc">{{ detail.correctStatusText || '已提交' }}</view>
        </view>
      </view>

      <view class="section-title">原题</view>
      <view class="question-title">{{ detail.title || '--' }}</view>
      <view v-if="originImages.length" class="gallery">
        <image v-for="(item, index) in originImages" :key="`o-${index}`" class="gallery-image" :src="item"
          mode="aspectFill" @click="preview(originImages, index)" />
      </view>

      <view class="section-title">订正照片</view>
      <view v-if="correctImages.length" class="gallery">
        <image v-for="(item, index) in correctImages" :key="`c-${index}`" class="gallery-image" :src="item"
          mode="aspectFill" @click="preview(correctImages, index)" />
      </view>
      <view v-else class="teacher-desc">暂无订正照片</view>

      <view class="section-title">评语（可选）</view>
      <view class="teacher-card comment-card">
        <textarea v-model="comment" class="comment-input" maxlength="200" placeholder="写一句评语，例如：步骤清晰，继续保持" />
      </view>
    </view>

    <view v-if="canReview" class="teacher-bottom-bar action-bar">
      <up-button shape="circle" :customStyle="ghostBtn" :loading="submitting" @click="handleReview(false)">再订正</up-button>
      <up-button type="primary" shape="circle" :customStyle="primaryBtn" :loading="submitting"
        @click="handleReview(true)">通过</up-button>
    </view>
    <login-required-popup />
  </view>
</template>

<script setup>
import { computed, ref } from 'vue';
import { onLoad } from '@dcloudio/uni-app';
import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
import AppEmpty from '@/components/app-empty/app-empty.vue';
import { requireLogin } from '@/common/auth.js';
import {
  archiveWrongQuestion,
  getErrorMessage,
  getWrongQuestionDetail,
  isSuccess,
  resolveCorrectStatusText,
  reviewWrongQuestionCorrect
} from '@/common/teacherHostingApi';

const defaultAvatar = '/static/logo.png';
const loading = ref(false);
const submitting = ref(false);
const wrongQuestionId = ref('');
const studentId = ref('');
const detail = ref({});
const student = ref({});
const comment = ref('');

const originImages = computed(() => splitUrls(detail.value.imageUrls));
const correctImages = computed(() => splitUrls(detail.value.correctImageUrls));
const canReview = computed(() => Number(detail.value.correctStatus) === 2);

const ghostBtn = {
  flex: 1,
  height: '88rpx',
  background: '#FFF3E8',
  color: '#FF8C42',
  border: 'none',
  fontWeight: '700'
};
const primaryBtn = {
  flex: 1,
  height: '88rpx',
  background: 'var(--teacher-primary)',
  border: 'none',
  fontWeight: '700'
};

function splitUrls(raw = '') {
  return String(raw || '').split(',').map((item) => item.trim()).filter(Boolean);
}

async function loadDetail() {
  if (!requireLogin() || !wrongQuestionId.value || !studentId.value) return;
  loading.value = true;
  try {
    const res = await getWrongQuestionDetail(wrongQuestionId.value, studentId.value);
    if (!isSuccess(res)) {
      uni.showToast({ title: getErrorMessage(res), icon: 'none' });
      detail.value = {};
      student.value = {};
      return;
    }
    const data = res.data || {};
    const target = (data.students || []).find((item) => String(item.studentId || item.id) === String(studentId.value));
    detail.value = {
      id: data.id || wrongQuestionId.value,
      title: data.title || '',
      imageUrls: data.imageUrls || '',
      correctImageUrls: data.correctImageUrls || '',
      correctStatus: data.correctStatus || 2,
      correctStatusText: data.correctStatusText || resolveCorrectStatusText(data.correctStatus || 2)
    };
    student.value = {
      name: target?.name || '--',
      avatar: target?.avatar || defaultAvatar
    };
  } catch (error) {
    detail.value = {};
    student.value = {};
    uni.showToast({ title: '网络异常，请稍后重试', icon: 'none' });
  } finally {
    loading.value = false;
  }
}

function preview(list, index) {
  if (!list.length) return;
  uni.previewImage({ current: list[index], urls: list });
}

async function handleReview(pass) {
  if (!canReview.value || submitting.value) return;
  submitting.value = true;
  try {
    const res = await reviewWrongQuestionCorrect({
      wrongQuestionId: wrongQuestionId.value,
      studentId: studentId.value,
      pass,
      comment: comment.value.trim()
    });
    if (!isSuccess(res)) {
      uni.showToast({ title: getErrorMessage(res, '操作失败'), icon: 'none' });
      return;
    }
    uni.showToast({ title: pass ? '已通过' : '已打回再订正', icon: 'success' });
    if (pass) {
      const detailRes = await getWrongQuestionDetail(wrongQuestionId.value);
      if (isSuccess(detailRes) && detailRes.data?.allStudentsPassed) {
        setTimeout(() => {
          uni.showModal({
            title: '全部已掌握',
            content: '关联学生均已通过，是否归档该错题？',
            success: async ({ confirm }) => {
              if (!confirm) {
                uni.navigateBack();
                return;
              }
              const archiveRes = await archiveWrongQuestion(wrongQuestionId.value, 2);
              if (!isSuccess(archiveRes)) {
                uni.showToast({ title: getErrorMessage(archiveRes, '归档失败'), icon: 'none' });
              } else {
                uni.showToast({ title: '已归档', icon: 'success' });
              }
              setTimeout(() => uni.navigateBack(), 500);
            }
          });
        }, 400);
        return;
      }
    }
    setTimeout(() => uni.navigateBack(), 600);
  } catch (error) {
    uni.showToast({ title: '网络异常，请稍后重试', icon: 'none' });
  } finally {
    submitting.value = false;
  }
}

onLoad((options) => {
  wrongQuestionId.value = options.wrongQuestionId || options.id || '';
  studentId.value = options.studentId || '';
  loadDetail();
});
</script>

<style lang="scss">
.loading-tip { padding-top: 80rpx; text-align: center; color: #98a2b3; }
.review-page {
	padding-bottom: calc(40rpx + constant(safe-area-inset-bottom));
	padding-bottom: calc(40rpx + env(safe-area-inset-bottom));
}
.student-card {
  display: flex;
  align-items: center;
  gap: 16rpx;
  padding: 24rpx;
  margin-bottom: 12rpx;
}
.student-card__name { font-size: 32rpx; font-weight: 700; color: #273142; }
.section-title {
  margin-top: 28rpx;
  margin-bottom: 12rpx;
  font-size: 30rpx;
  font-weight: 700;
  color: #273142;
}
.question-title {
  font-size: 30rpx;
  line-height: 1.6;
  color: #334155;
}
.gallery {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
}
.gallery-image {
  width: 210rpx;
  height: 210rpx;
  border-radius: 20rpx;
  background: #f7efe6;
}
.comment-card { padding: 20rpx 24rpx; }
.comment-input {
  width: 100%;
  min-height: 140rpx;
  font-size: 28rpx;
  color: #273142;
}
.action-bar { display: flex; gap: 16rpx; }
</style>
