<template>
	<view class="teacher-page review-page-shell">
		<teacher-nav title="批改详情" background="#ffffff" />

		<view class="teacher-content review-page">
			<view class="student-banner teacher-card">
				<view class="student-banner__main">
					<view class="student-banner__avatar-wrap">
						<image class="student-banner__avatar" :src="studentAvatar" mode="aspectFill" />
					</view>
					<view class="student-banner__info">
						<text class="student-banner__name">{{ homeworkReview.student || '学员' }}</text>
						<text class="student-banner__time">提交于 {{ submitTimeText || '--' }}</text>
					</view>
				</view>
				<view class="student-banner__badge" :class="statusBadgeClass">{{ homeworkReview.status || '待批改' }}</view>
			</view>

			<view class="section-card section-card--media teacher-card">
				<view class="section-card__head">
					<view class="section-card__title">
						<view class="section-card__icon section-card__icon--orange">
							<up-icon name="photo" size="18" color="#FF8C42" />
						</view>
						<text>作业提交</text>
					</view>
					<text v-if="previewImages.length" class="section-card__meta">共 {{ previewImages.length }} 张</text>
				</view>

				<view v-if="previewImages.length" class="submission-viewer">
					<view class="photo-stage" @click="previewSubmitImage(previewIndex)">
						<image
							class="photo-stage__image"
							:src="currentPreviewImage"
							mode="aspectFill"
							show-menu-by-longpress
						/>
						<view class="photo-stage__shade"></view>
						<view class="photo-stage__toolbar">
							<text v-if="previewImages.length > 1" class="photo-stage__counter">
								{{ previewIndex + 1 }} / {{ previewImages.length }}
							</text>
							<view class="photo-stage__action">
								<up-icon name="search" size="15" color="#ffffff" />
								<text>查看大图</text>
							</view>
						</view>
					</view>

					<scroll-view
						v-if="previewImages.length > 1"
						scroll-x
						class="submission-thumbs"
						:show-scrollbar="false"
						:scroll-into-view="'thumb-' + previewIndex"
					>
						<view class="submission-thumbs__inner">
							<view
								v-for="(url, index) in previewImages"
								:id="'thumb-' + index"
								:key="url + '-' + index"
								class="submission-thumbs__item"
								:class="{ 'submission-thumbs__item--active': previewIndex === index }"
								@click="selectPreview(index)"
							>
								<image class="submission-thumbs__img" :src="url" mode="aspectFill" />
							</view>
						</view>
					</scroll-view>
				</view>

				<view v-else class="submission-empty">
					<view class="submission-empty__icon">
						<up-icon name="photo" size="30" color="#98A2B3" />
					</view>
					<text class="submission-empty__title">暂无提交图片</text>
					<text class="submission-empty__desc">家长提交作业后，这里会展示孩子的作业照片</text>
				</view>
			</view>

			<view class="section-card teacher-card comment-card">
				<view class="section-card__head">
					<view class="section-card__title">
						<view class="section-card__icon section-card__icon--orange">
							<up-icon name="edit-pen" size="18" color="#FF8C42" />
						</view>
						<text>批改点评</text>
					</view>
					<view v-if="!readonly" class="comment-card__upload" @click="chooseWrongImages('camera')">
						<up-icon name="camera" size="16" color="#6EA8FF" />
						<text>拍错题上传</text>
					</view>
				</view>

				<view class="rate-card">
					<text class="rate-card__label">星级评分</text>
					<up-rate :count="5" v-model="stars" :readonly="readonly" activeColor="#FF8C42" inactiveColor="#E8EDF5" gutter="10" />
				</view>

				<view v-if="readonly" class="comment-display">
					<text class="comment-display__text">{{ comment || '暂无文字点评' }}</text>
				</view>
				<view v-else class="comment-input-card">
					<textarea v-model="comment" class="comment-area" placeholder="点击输入文字点评..."
						maxlength="200"></textarea>
					<view class="comment-input-card__mic" @click="recordVoice">
						<up-icon :name="recording ? 'pause-circle' : 'mic'" size="18" color="#6EA8FF" />
					</view>
				</view>
				<view v-if="voiceUrl" class="voice-tip">已录制语音点评</view>
			</view>

			<view v-if="wrongImageList.length || !readonly" class="section-card teacher-card wrong-card">
				<view class="section-card__head">
					<view class="section-card__title">
						<view class="section-card__icon section-card__icon--blue">
							<up-icon name="file-text" size="18" color="#6EA8FF" />
						</view>
						<text>错题解析</text>
					</view>
					<text v-if="wrongImageList.length" class="section-card__meta">{{ wrongImageList.length }} 张</text>
				</view>

				<scroll-view v-if="wrongImageList.length" scroll-x class="wrong-scroll" :show-scrollbar="false">
					<view class="wrong-scroll__inner">
						<view
							v-for="(url, index) in wrongImageList"
							:key="url + '-' + index"
							class="wrong-scroll__item"
							@click="previewWrongImage(index)"
						>
							<image class="wrong-scroll__img" :src="url" mode="aspectFill" />
							<view v-if="!readonly" class="wrong-scroll__remove" @click.stop="removeWrongImage(index)">×</view>
						</view>
					</view>
				</scroll-view>

				<view v-if="!readonly" class="wrong-actions">
					<view class="wrong-action" @click="chooseWrongImages('camera')">
						<up-icon name="camera" size="24" color="#6EA8FF" />
						<text>拍照上传</text>
					</view>
					<view class="wrong-action" @click="chooseWrongImages('album')">
						<up-icon name="photo" size="24" color="#FF8C42" />
						<text>相册选择</text>
					</view>
				</view>
			</view>
		</view>

		<view v-if="!readonly" class="teacher-bottom-bar review-bottom-bar">
			<up-button type="primary" shape="circle" :customStyle="submitBtn" :loading="submitting" @click="submit">
				<up-icon name="/packageWork/static/image/sendWork.png" size="18" color="#FFFFFF" />
				<text class="submit-btn__text">批改完成并推送家长</text>
			</up-button>
		</view>
		<login-required-popup />
	</view>
</template>

<script setup>
	import { computed, getCurrentInstance, ref } from 'vue';
	import { onLoad, onUnload } from '@dcloudio/uni-app';
	import config from '@/common/config.js';
	import { requireLogin } from '@/common/auth.js';
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import { formatDateTime } from '@/common/dateUtil.js';
	import {
		getErrorMessage,
		getHomeworkDetail,
		isSuccess,
		normalizeHomeworkDetail,
		reviewHomework
	} from '@/common/teacherHostingApi';

	const { proxy } = getCurrentInstance();

	const defaultAvatar = '/static/logo.png';
	const homeworkReview = ref(normalizeHomeworkDetail());
	const homeworkId = ref('');
	const studentId = ref('');
	const submissionId = ref('');
	const studentAvatar = ref(defaultAvatar);
	const submitTimeText = ref('');
	const previewImages = ref([]);
	const previewIndex = ref(0);
	const readonly = ref(false);
	const stars = ref(5);
	const comment = ref('');
	const wrongImageList = ref([]);
	const voiceUrl = ref('');
	const recording = ref(false);
	const submitting = ref(false);
	let recorder = null;

	const currentPreviewImage = computed(() => previewImages.value[previewIndex.value] || previewImages.value[0] || '');

	const statusBadgeClass = computed(() => {
		const status = String(homeworkReview.value.status || '');
		if (status.includes('批改')) {
			return 'student-banner__badge--done';
		}
		if (status.includes('提交') || status.includes('补交')) {
			return 'student-banner__badge--submit';
		}
		return 'student-banner__badge--pending';
	});

	const submitBtn = {
		background: 'var(--teacher-primary)',
		border: 'none',
		flex: 1,
		height: '88rpx',
		fontSize: '34rpx',
		fontWeight: '700',
		boxShadow: '0 16rpx 28rpx rgba(255,140,66,0.24)'
	};

	function isImageFile(item = {}) {
		const type = Number(item.fileType);
		if (type === 2 || type === 3) {
			return false;
		}
		if (type === 1) {
			return true;
		}
		const url = String(item.fileUrl || '').toLowerCase();
		if (!url) {
			return false;
		}
		if (/\.(mp4|mov|avi|m4v|mp3|wav|m4a|aac|ogg)(\?|$)/.test(url)) {
			return false;
		}
		return /\.(jpg|jpeg|png|gif|webp|bmp)(\?|$)/.test(url) || !/\.[a-z0-9]+(\?|$)/.test(url);
	}

	function collectPreviewImages(data = {}) {
		const urls = [];
		const append = (url) => {
			const value = String(url || '').trim();
			if (!value || urls.includes(value)) {
				return;
			}
			const lower = value.toLowerCase();
			if (/\.(mp4|mov|avi|m4v|mp3|wav|m4a|aac|ogg)(\?|$)/.test(lower)) {
				return;
			}
			urls.push(value);
		};
		(data.submitFiles || []).forEach((item) => {
			if (isImageFile(item)) {
				append(item.fileUrl);
			}
		});
		append(data.previewImageUrl);
		return urls;
	}

	function resolveUploadUrl(data) {
		if (!data) {
			return '';
		}
		if (typeof data === 'string') {
			return data.replace(/\\/g, '/').trim();
		}
		return (data.fileUrl || data.url || data.src || data.fullPath || data.path || '').replace(/\\/g, '/').trim();
	}

	function uploadFile(filePath, file, bizType) {
		return new Promise((resolve, reject) => {
			uni.uploadFile({
				url: `${config.APIHOST}/file/upload`,
				filePath,
				name: 'file',
				header: {
					token: uni.getStorageSync('token') || ''
				},
				success: async (res) => {
					let data;
					try {
						data = JSON.parse(res.data || '{}');
					} catch (error) {
						reject(new Error('上传响应解析失败'));
						return;
					}
					if (!isSuccess(data)) {
						reject(new Error(getErrorMessage(data, '文件上传失败')));
						return;
					}
					const fileUrl = resolveUploadUrl(data.data);
					if (!fileUrl) {
						reject(new Error('未获取到文件地址'));
						return;
					}
					try {
						await proxy.$http.postJson('/app/hosting/common/file/record', {
							bizType,
							fileName: file?.name || filePath.split('/').pop() || `file_${Date.now()}`,
							fileUrl,
							fileType: file?.type || (bizType.includes('voice') ? 'audio/mp3' : 'image/jpeg'),
							fileSize: file?.size || 0
						});
					} catch (error) {}
					resolve(fileUrl);
				},
				fail: () => reject(new Error('文件上传失败'))
			});
		});
	}

	function chooseWrongImages(source) {
		if (!requireLogin()) {
			return;
		}
		const sourceType = source === 'camera' ? ['camera'] : ['album'];
		uni.chooseImage({
			count: 6 - wrongImageList.value.length,
			sizeType: ['compressed'],
			sourceType,
			success: async (res) => {
				const filePaths = res.tempFilePaths || [];
				if (!filePaths.length) {
					return;
				}
				try {
					for (let index = 0; index < filePaths.length; index += 1) {
						const file = res.tempFiles && res.tempFiles[index];
						const fileUrl = await uploadFile(filePaths[index], file, 'homework_wrong_image');
						wrongImageList.value.push(fileUrl);
					}
				} catch (error) {
					uni.showToast({ title: error.message || '图片上传失败', icon: 'none' });
				}
			}
		});
	}

	function removeWrongImage(index) {
		wrongImageList.value.splice(index, 1);
	}

	function recordVoice() {
		if (!requireLogin()) {
			return;
		}
		if (!recorder) {
			recorder = uni.getRecorderManager();
			recorder.onStop(async (result) => {
				recording.value = false;
				if (!result.tempFilePath) {
					return;
				}
				try {
					voiceUrl.value = await uploadFile(result.tempFilePath, { type: 'audio/mp3' }, 'homework_review_voice');
					uni.showToast({ title: '语音上传成功', icon: 'none' });
				} catch (error) {
					uni.showToast({ title: error.message || '语音上传失败', icon: 'none' });
				}
			});
			recorder.onError(() => {
				recording.value = false;
				uni.showToast({ title: '录音失败', icon: 'none' });
			});
		}
		if (recording.value) {
			recorder.stop();
			return;
		}
		recording.value = true;
		recorder.start({ format: 'mp3', duration: 60000 });
		uni.showToast({ title: '正在录音，再次点击结束', icon: 'none' });
	}

	function previewSubmitImage(index = previewIndex.value) {
		if (!previewImages.value.length) {
			return;
		}
		uni.previewImage({
			current: previewImages.value[index] || previewImages.value[0],
			urls: previewImages.value
		});
	}

	function previewWrongImage(index) {
		if (!wrongImageList.value.length) {
			return;
		}
		uni.previewImage({
			current: wrongImageList.value[index],
			urls: wrongImageList.value
		});
	}

	function selectPreview(index) {
		previewIndex.value = index;
	}

	async function loadDetail(currentHomeworkId, currentStudentId) {
		const res = await getHomeworkDetail({
			homeworkId: currentHomeworkId,
			studentId: currentStudentId
		});
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		const data = res.data || {};
		homeworkReview.value = normalizeHomeworkDetail(data);
		studentAvatar.value = homeworkReview.value.studentAvatar || defaultAvatar;
		submitTimeText.value = formatDateTime(data.submitTime || data.submittedAt);
		stars.value = homeworkReview.value.stars || 5;
		comment.value = homeworkReview.value.comment || '';
		previewImages.value = collectPreviewImages(data);
		previewIndex.value = 0;
		if (data.wrongImageUrls) {
			wrongImageList.value = String(data.wrongImageUrls).split(',').map((item) => item.trim()).filter(Boolean);
		} else {
			wrongImageList.value = [];
		}
		if (data.voiceUrl) {
			voiceUrl.value = data.voiceUrl;
		} else {
			voiceUrl.value = '';
		}
		if (data.submissionId) {
			submissionId.value = data.submissionId;
		}
		readonly.value = readonly.value || Number(data.submitStatus) === 12;
	}

	async function submit() {
		if (!requireLogin() || submitting.value) {
			return;
		}
		if (!submissionId.value) {
			uni.showToast({ title: '缺少提交记录，请从作业列表进入', icon: 'none' });
			return;
		}
		submitting.value = true;
		try {
			const res = await reviewHomework({
				submissionId: submissionId.value,
				starScore: stars.value,
				comment: comment.value,
				wrongImageUrls: wrongImageList.value.join(','),
				voiceUrl: voiceUrl.value || ''
			});
			if (!isSuccess(res)) {
				uni.showToast({ title: getErrorMessage(res), icon: 'none' });
				return;
			}
			uni.showToast({ title: '批改已完成', icon: 'none' });
			setTimeout(() => {
				uni.navigateBack();
			}, 500);
		} finally {
			submitting.value = false;
		}
	}

	onLoad(async (options) => {
		if (!requireLogin()) {
			return;
		}
		homeworkId.value = options.homeworkId || '';
		studentId.value = options.studentId || '';
		submissionId.value = options.submissionId || '';
		readonly.value = options.readonly === '1';
		if (!homeworkId.value || !studentId.value) {
			uni.showToast({ title: '缺少作业或学生信息', icon: 'none' });
			setTimeout(() => uni.navigateBack(), 800);
			return;
		}
		await loadDetail(homeworkId.value, studentId.value);
	});

	onUnload(() => {
		if (recording.value && recorder) {
			recorder.stop();
		}
	});
</script>

<style lang="scss">
	.review-page-shell {
		background: #f5f7fb;
	}

	.review-page {
		display: flex;
		flex-direction: column;
		gap: 24rpx;
		padding-bottom: calc(140rpx + env(safe-area-inset-bottom));
	}

	.student-banner {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 20rpx;
		padding: 28rpx;
		border: 2rpx solid rgba(255, 140, 66, 0.1);
	}

	.student-banner__main {
		display: flex;
		align-items: center;
		gap: 20rpx;
		flex: 1;
		min-width: 0;
	}

	.student-banner__avatar-wrap {
		width: 96rpx;
		height: 96rpx;
		border-radius: 28rpx;
		overflow: hidden;
		background: linear-gradient(135deg, #fff4eb 0%, #ffe8d6 100%);
		flex-shrink: 0;
	}

	.student-banner__avatar {
		width: 100%;
		height: 100%;
	}

	.student-banner__info {
		flex: 1;
		min-width: 0;
	}

	.student-banner__name {
		display: block;
		font-size: 36rpx;
		font-weight: 700;
		color: #1f2937;
		line-height: 1.3;
	}

	.student-banner__time {
		display: block;
		margin-top: 8rpx;
		font-size: 24rpx;
		color: #98a2b3;
	}

	.student-banner__badge {
		padding: 10rpx 18rpx;
		border-radius: 999rpx;
		font-size: 22rpx;
		font-weight: 600;
		white-space: nowrap;
		flex-shrink: 0;
	}

	.student-banner__badge--done {
		color: #17a36b;
		background: rgba(23, 163, 107, 0.12);
	}

	.student-banner__badge--submit {
		color: #5b9dff;
		background: rgba(91, 157, 255, 0.12);
	}

	.student-banner__badge--pending {
		color: #ff8c42;
		background: rgba(255, 140, 66, 0.12);
	}

	.section-card {
		padding: 28rpx;
		overflow: hidden;
	}

	.section-card__head {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 16rpx;
		margin-bottom: 24rpx;
	}

	.section-card__title {
		display: flex;
		align-items: center;
		gap: 14rpx;
		font-size: 32rpx;
		font-weight: 700;
		color: #1f2937;
	}

	.section-card__icon {
		width: 52rpx;
		height: 52rpx;
		border-radius: 16rpx;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.section-card__icon--orange {
		background: rgba(255, 140, 66, 0.12);
	}

	.section-card__icon--blue {
		background: rgba(110, 168, 255, 0.12);
	}

	.section-card__meta {
		font-size: 24rpx;
		color: #98a2b3;
	}

	.section-card--media {
		padding: 0;
		overflow: hidden;
	}

	.section-card--media .section-card__head {
		padding: 28rpx 28rpx 0;
		margin-bottom: 20rpx;
	}

	.section-card--media .submission-empty {
		margin: 0 28rpx 28rpx;
	}

	.photo-stage {
		position: relative;
		height: 560rpx;
		margin: 0 28rpx 28rpx;
		border-radius: 28rpx;
		overflow: hidden;
		background: #111827;
		box-shadow: 0 20rpx 48rpx rgba(15, 23, 42, 0.16);
	}

	.photo-stage__image {
		width: 100%;
		height: 100%;
	}

	.photo-stage__shade {
		position: absolute;
		left: 0;
		right: 0;
		bottom: 0;
		height: 160rpx;
		background: linear-gradient(180deg, rgba(17, 24, 39, 0) 0%, rgba(17, 24, 39, 0.72) 100%);
		pointer-events: none;
	}

	.photo-stage__toolbar {
		position: absolute;
		left: 0;
		right: 0;
		bottom: 0;
		padding: 24rpx 28rpx;
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 16rpx;
	}

	.photo-stage__counter {
		font-size: 24rpx;
		font-weight: 600;
		color: rgba(255, 255, 255, 0.88);
	}

	.photo-stage__action {
		display: inline-flex;
		align-items: center;
		gap: 8rpx;
		padding: 12rpx 22rpx;
		border-radius: 999rpx;
		background: rgba(255, 255, 255, 0.16);
		backdrop-filter: blur(10px);
		font-size: 24rpx;
		color: #ffffff;
	}

	.submission-thumbs {
		margin: -8rpx 28rpx 28rpx;
		white-space: nowrap;
	}

	.submission-thumbs__inner {
		display: inline-flex;
		gap: 16rpx;
		padding: 4rpx 2rpx;
	}

	.submission-thumbs__item {
		width: 128rpx;
		height: 128rpx;
		border-radius: 20rpx;
		overflow: hidden;
		border: 4rpx solid transparent;
		box-sizing: border-box;
		flex-shrink: 0;
	}

	.submission-thumbs__item--active {
		border-color: #ff8c42;
		box-shadow: 0 8rpx 20rpx rgba(255, 140, 66, 0.18);
	}

	.submission-thumbs__img {
		width: 100%;
		height: 100%;
	}

	.submission-empty {
		padding: 56rpx 32rpx;
		border-radius: 24rpx;
		background: linear-gradient(180deg, #fafbfd 0%, #f3f6fa 100%);
		display: flex;
		flex-direction: column;
		align-items: center;
	}

	.submission-empty__icon {
		width: 96rpx;
		height: 96rpx;
		border-radius: 28rpx;
		background: #ffffff;
		display: flex;
		align-items: center;
		justify-content: center;
		box-shadow: 0 10rpx 24rpx rgba(15, 23, 42, 0.05);
	}

	.submission-empty__title {
		margin-top: 24rpx;
		font-size: 30rpx;
		font-weight: 700;
		color: #344054;
	}

	.submission-empty__desc {
		margin-top: 12rpx;
		font-size: 24rpx;
		line-height: 1.6;
		color: #98a2b3;
		text-align: center;
	}

	.comment-card__upload {
		min-width: 166rpx;
		height: 56rpx;
		padding: 0 18rpx;
		border-radius: 18rpx;
		background: #eef5ff;
		display: inline-flex;
		align-items: center;
		justify-content: center;
		gap: 8rpx;
		color: #6ea8ff;
		font-size: 22rpx;
	}

	.rate-card {
		min-height: 92rpx;
		padding: 0 24rpx;
		border-radius: 24rpx;
		background: #fafbfd;
		border: 2rpx solid #eef2f7;
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.rate-card__label {
		font-size: 28rpx;
		color: #667085;
	}

	.comment-display {
		margin-top: 20rpx;
		padding: 28rpx;
		border-radius: 24rpx;
		background: linear-gradient(180deg, #fffaf5 0%, #fff7ef 100%);
		border: 2rpx solid rgba(255, 140, 66, 0.12);
	}

	.comment-display__text {
		font-size: 30rpx;
		line-height: 1.8;
		color: #344054;
	}

	.comment-input-card {
		margin-top: 20rpx;
		min-height: 206rpx;
		border-radius: 24rpx;
		background: #fafbfd;
		border: 2rpx solid #eef2f7;
		position: relative;
		overflow: hidden;
	}

	.comment-area {
		width: 100%;
		min-height: 206rpx;
		padding: 26rpx 24rpx 70rpx;
		font-size: 28rpx;
		line-height: 1.7;
		box-sizing: border-box;
	}

	.comment-input-card__mic {
		position: absolute;
		right: 18rpx;
		bottom: 18rpx;
		width: 60rpx;
		height: 60rpx;
		border-radius: 50%;
		background: #eef5ff;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.voice-tip {
		margin-top: 14rpx;
		font-size: 24rpx;
		color: #6ea8ff;
	}

	.wrong-scroll {
		white-space: nowrap;
	}

	.wrong-scroll__inner {
		display: inline-flex;
		gap: 16rpx;
		padding: 4rpx 2rpx;
	}

	.wrong-scroll__item {
		position: relative;
		width: 200rpx;
		height: 200rpx;
		border-radius: 22rpx;
		overflow: hidden;
		flex-shrink: 0;
		background: #eef2f7;
	}

	.wrong-scroll__img {
		width: 100%;
		height: 100%;
	}

	.wrong-scroll__remove {
		position: absolute;
		top: 10rpx;
		right: 10rpx;
		width: 40rpx;
		height: 40rpx;
		border-radius: 50%;
		background: rgba(15, 23, 42, 0.52);
		color: #fff;
		font-size: 28rpx;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.wrong-actions {
		display: grid;
		grid-template-columns: repeat(2, 1fr);
		gap: 16rpx;
		margin-top: 20rpx;
	}

	.wrong-action {
		min-height: 120rpx;
		border-radius: 22rpx;
		border: 2rpx dashed #e3e8ef;
		background: #fafbfd;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		gap: 12rpx;
		font-size: 24rpx;
		color: #667085;
	}

	.review-bottom-bar {
		display: flex;
		align-items: center;
		gap: 18rpx;
	}

	.submit-btn__text {
		margin-left: 10rpx;
	}
</style>
