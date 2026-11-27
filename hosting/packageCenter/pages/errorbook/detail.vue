<template>
	<view class="error-detail-page">
		<parent-nav title="错题订正" background="#ffffff" />
		<view v-if="loading" class="loading-tip">加载中...</view>
		<view v-else-if="!detail.id" class="empty-wrap">
			<app-empty text="未找到错题详情" top="120rpx" />
		</view>
		<view v-else class="detail-content">
			<view class="status-banner" :class="`status-banner--${statusTone}`">
				<text class="status-banner__text">{{ detail.correctStatusText || '待订正' }}</text>
				<text v-if="detail.reviewComment" class="status-banner__comment">{{ detail.reviewComment }}</text>
			</view>

			<view class="tag-row">
				<text v-if="detail.subject" class="meta-tag">{{ detail.subject }}</text>
				<text v-if="detail.questionType" class="meta-tag">{{ detail.questionType }}</text>
			</view>
			<text class="question-title">{{ detail.title || '--' }}</text>
			<view class="info-grid">
				<view class="info-item">
					<text class="info-label">年级</text>
					<text class="info-value">{{ detail.grade || '--' }}</text>
				</view>
				<view class="info-item">
					<text class="info-label">知识点</text>
					<text class="info-value">{{ detail.knowledgePoint || '--' }}</text>
				</view>
				<view class="info-item">
					<text class="info-label">错误原因</text>
					<text class="info-value accent">{{ detail.wrongReason || '--' }}</text>
				</view>
				<view class="info-item">
					<text class="info-label">来源</text>
					<text class="info-value">{{ detail.source || '--' }}</text>
				</view>
			</view>

			<text class="section-title">原题图片</text>
			<view v-if="imageList.length" class="gallery">
				<image v-for="(item, index) in imageList" :key="`origin-${index}`" class="gallery-image" :src="item"
					mode="aspectFill" @click="previewImage(imageList, index)" />
			</view>
			<text v-else class="section-text">暂无原题图片</text>

			<text class="section-title">正确答案</text>
			<text class="section-text">{{ detail.correctAnswer || '--' }}</text>
			<text class="section-title">解析</text>
			<text class="section-text">{{ detail.analysis || '暂无解析' }}</text>

			<text class="section-title">订正照片（最多3张）</text>
			<view class="upload-row">
				<view v-for="(item, index) in submitImages" :key="`submit-${index}`" class="upload-item">
					<image class="upload-item__image" :src="item" mode="aspectFill"
						@click="previewImage(submitImages, index)" />
					<view v-if="canSubmit" class="upload-item__remove" @click.stop="removeImage(index)">×</view>
				</view>
				<view v-if="canSubmit && submitImages.length < 3" class="upload-add" @click="chooseImages">
					<up-icon name="camera" size="28" color="#FF8C42" />
					<text>拍照上传</text>
				</view>
			</view>
			<text v-if="!canSubmit && !submitImages.length" class="section-text">暂无订正照片</text>
		</view>

		<view v-if="detail.id" class="bottom-bar">
			<view class="print-btn" @click="openPrint">打印练习</view>
			<view v-if="canSubmit" class="submit-btn" :class="{ 'submit-btn--disabled': submitting }" @click="handleSubmit">
				{{ submitting ? '提交中...' : '提交订正' }}
			</view>
		</view>
		<login-required-popup />
	</view>
</template>

<script setup>
	import { computed, ref } from 'vue';
	import { onLoad } from '@dcloudio/uni-app';
	import AppEmpty from '@/components/app-empty/app-empty.vue';
	import { requireLogin } from '@/common/auth.js';
	import config from '@/common/config.js';
	import { postJson } from '@/common/httpRequest.js';
	import {
		getErrorBookDetail,
		getErrorMessage,
		getSelectedStudentId,
		isSuccess,
		resolveCorrectStatusText,
		submitErrorBookCorrect
	} from '@/common/hostingApi.js';

	const loading = ref(false);
	const submitting = ref(false);
	const questionId = ref('');
	const studentId = ref('');
	const detail = ref({});
	const submitImages = ref([]);

	const imageList = computed(() => splitUrls(detail.value.imageUrls));
	const correctStatus = computed(() => Number(detail.value.correctStatus || 1));
	const canSubmit = computed(() => correctStatus.value === 1 || correctStatus.value === 4);
	const statusTone = computed(() => {
		if (correctStatus.value === 2) return 'blue';
		if (correctStatus.value === 3) return 'green';
		if (correctStatus.value === 4) return 'orange';
		return 'gray';
	});

	function splitUrls(raw = '') {
		return String(raw || '').split(',').map((item) => item.trim()).filter(Boolean);
	}

	async function loadDetail() {
		if (!requireLogin() || !questionId.value || !studentId.value) {
			return;
		}
		loading.value = true;
		try {
			const res = await getErrorBookDetail(questionId.value, studentId.value);
			if (!isSuccess(res)) {
				uni.showToast({ title: getErrorMessage(res), icon: 'none' });
				detail.value = {};
				submitImages.value = [];
				return;
			}
			const data = res.data || {};
			detail.value = {
				...data,
				correctStatusText: data.correctStatusText || resolveCorrectStatusText(data.correctStatus)
			};
			submitImages.value = splitUrls(data.correctImageUrls);
		} catch (error) {
			detail.value = {};
			submitImages.value = [];
			uni.showToast({ title: '网络异常，请稍后重试', icon: 'none' });
		} finally {
			loading.value = false;
		}
	}

	function previewImage(list, current) {
		if (!list || !list.length) return;
		uni.previewImage({ current: list[current], urls: list });
	}

	function removeImage(index) {
		submitImages.value = submitImages.value.filter((_, i) => i !== index);
	}

	const resolveUploadUrl = (data) => String(data?.url || data?.data || data?.src || data?.path || data || '');

	const uploadFile = (filePath) => new Promise((resolve, reject) => {
		uni.uploadFile({
			url: `${config.APIHOST}/file/upload`,
			filePath,
			name: 'file',
			header: {
				token: uni.getStorageSync('token') || ''
			},
			success: (res) => {
				let data;
				try {
					data = JSON.parse(res.data || '{}');
				} catch (error) {
					reject(new Error('上传响应解析失败'));
					return;
				}
				if (!isSuccess(data)) {
					reject(new Error(getErrorMessage(data, '上传失败')));
					return;
				}
				const fileUrl = resolveUploadUrl(data.data);
				if (!fileUrl) {
					reject(new Error('未获取到文件地址'));
					return;
				}
				resolve(fileUrl);
			},
			fail: () => reject(new Error('上传失败'))
		});
	});

	async function chooseImages() {
		if (!canSubmit.value) return;
		uni.chooseImage({
			count: 3 - submitImages.value.length,
			sizeType: ['compressed'],
			sourceType: ['album', 'camera'],
			success: async (res) => {
				const paths = res.tempFilePaths || [];
				if (!paths.length) return;
				try {
					uni.showLoading({ title: '上传中' });
					for (let i = 0; i < paths.length; i += 1) {
						const fileUrl = await uploadFile(paths[i]);
						try {
							await postJson('/app/hosting/common/file/record', {
								bizType: 'errorbook_correct',
								fileName: paths[i].split('/').pop() || `correct_${Date.now()}.jpg`,
								fileUrl,
								fileType: 'image/jpeg',
								fileSize: (res.tempFiles && res.tempFiles[i] && res.tempFiles[i].size) || 0
							});
						} catch (e) {}
						submitImages.value = [...submitImages.value, fileUrl].slice(0, 3);
					}
				} catch (error) {
					uni.showToast({ title: error?.message || '图片上传失败', icon: 'none' });
				} finally {
					uni.hideLoading();
				}
			}
		});
	}

	async function handleSubmit() {
		if (!canSubmit.value || submitting.value) return;
		if (!submitImages.value.length) {
			uni.showToast({ title: '请先上传订正照片', icon: 'none' });
			return;
		}
		submitting.value = true;
		try {
			const res = await submitErrorBookCorrect({
				wrongQuestionId: questionId.value,
				studentId: studentId.value,
				imageUrls: submitImages.value.join(',')
			});
			if (!isSuccess(res)) {
				uni.showToast({ title: getErrorMessage(res, '提交失败'), icon: 'none' });
				return;
			}
			uni.showToast({ title: '已提交，等待老师核销', icon: 'success' });
			await loadDetail();
		} catch (error) {
			uni.showToast({ title: '网络异常，请稍后重试', icon: 'none' });
		} finally {
			submitting.value = false;
		}
	}

	function openPrint() {
		if (!questionId.value || !studentId.value) {
			uni.showToast({ title: '请先选择孩子', icon: 'none' });
			return;
		}
		uni.navigateTo({
			url: `/packageCenter/pages/errorbook/print?id=${questionId.value}&studentId=${studentId.value}&exportType=retry`
		});
	}

	onLoad((options) => {
		questionId.value = options.id || '';
		studentId.value = options.studentId || getSelectedStudentId() || '';
		if (!studentId.value) {
			uni.showToast({ title: '请先选择孩子', icon: 'none' });
		}
		loadDetail();
	});
</script>

<style lang="scss">
	.error-detail-page {
		min-height: 100vh;
		background: #f6f8fc;
		padding-bottom: 160rpx;
		padding-bottom: calc(160rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(160rpx + env(safe-area-inset-bottom));
	}

	.loading-tip,
	.empty-wrap {
		padding: 48rpx 32rpx;
	}

	.loading-tip {
		text-align: center;
		font-size: 26rpx;
		color: #98a2b3;
	}

	.detail-content {
		padding: 24rpx 32rpx 48rpx;
	}

	.status-banner {
		padding: 20rpx 24rpx;
		border-radius: 20rpx;
		margin-bottom: 20rpx;
		background: #eef2f6;
	}

	.status-banner--blue { background: #e8f3ff; }
	.status-banner--green { background: #e8f8ef; }
	.status-banner--orange { background: #fff3e8; }
	.status-banner--gray { background: #eef2f6; }

	.status-banner__text {
		display: block;
		font-size: 28rpx;
		font-weight: 700;
		color: #273142;
	}

	.status-banner__comment {
		display: block;
		margin-top: 8rpx;
		font-size: 24rpx;
		color: #667085;
		line-height: 1.5;
	}

	.tag-row {
		display: flex;
		flex-wrap: wrap;
		gap: 12rpx;
	}

	.meta-tag {
		padding: 8rpx 18rpx;
		border-radius: 999rpx;
		background: #fff3e8;
		color: #ff8d46;
		font-size: 22rpx;
		font-weight: 600;
	}

	.question-title {
		display: block;
		margin-top: 24rpx;
		font-size: 36rpx;
		font-weight: 700;
		line-height: 1.5;
		color: #273142;
	}

	.info-grid {
		display: grid;
		grid-template-columns: repeat(2, 1fr);
		gap: 16rpx;
		margin-top: 28rpx;
	}

	.info-item {
		padding: 20rpx;
		border-radius: 24rpx;
		background: #ffffff;
	}

	.info-label {
		display: block;
		font-size: 22rpx;
		color: #98a2b3;
	}

	.info-value {
		display: block;
		margin-top: 8rpx;
		font-size: 28rpx;
		font-weight: 600;
		color: #273142;
	}

	.info-value.accent {
		color: #ff8d46;
	}

	.section-title {
		display: block;
		margin-top: 32rpx;
		font-size: 30rpx;
		font-weight: 700;
		color: #273142;
	}

	.section-text {
		display: block;
		margin-top: 12rpx;
		font-size: 28rpx;
		line-height: 1.7;
		color: #667085;
	}

	.gallery,
	.upload-row {
		display: flex;
		flex-wrap: wrap;
		gap: 16rpx;
		margin-top: 16rpx;
	}

	.gallery-image,
	.upload-item__image,
	.upload-add {
		width: 200rpx;
		height: 200rpx;
		border-radius: 20rpx;
		background: #f7efe6;
	}

	.upload-item {
		position: relative;
	}

	.upload-item__remove {
		position: absolute;
		top: -10rpx;
		right: -10rpx;
		width: 36rpx;
		height: 36rpx;
		border-radius: 50%;
		background: rgba(0, 0, 0, 0.6);
		color: #fff;
		font-size: 24rpx;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.upload-add {
		border: 2rpx dashed #ffc49a;
		background: #fff8f2;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		gap: 8rpx;
		color: #ff8c42;
		font-size: 22rpx;
	}

	.bottom-bar {
		position: fixed;
		left: 0;
		right: 0;
		bottom: 0;
		display: flex;
		gap: 20rpx;
		padding: 20rpx 32rpx calc(20rpx + env(safe-area-inset-bottom));
		background: rgba(255, 255, 255, 0.96);
		box-shadow: 0 -8rpx 24rpx rgba(39, 49, 66, 0.06);
	}

	.print-btn,
	.submit-btn {
		flex: 1;
		height: 88rpx;
		border-radius: 999rpx;
		font-size: 30rpx;
		font-weight: 700;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.print-btn {
		background: #ffffff;
		color: #ff8c42;
		border: 2rpx solid #ffc9a8;
	}

	.submit-btn {
		background: #ff8c42;
		color: #fff;
	}

	.submit-btn--disabled {
		opacity: 0.6;
	}
</style>
