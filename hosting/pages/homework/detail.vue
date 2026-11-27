<template>
	<view class="detail-page">
		<parent-nav title="作业详情" background="#f5f7fb" iconColor="#64748B"
			:rightActions="[{ name: 'share', icon: 'share-square', color: '#64748B' }]" @action="handleNavAction" />
		<view v-if="loading" class="detail-loading">
			<text>作业详情加载中...</text>
		</view>
		<view v-else-if="loadError" class="detail-error" @click="retryLoad">
			<text>{{ loadError }}</text>
			<text class="detail-error__retry">点击重试</text>
		</view>
		<view v-else class="detail-body">
			<view class="summary-card">
				<view class="summary-accent"></view>
				<view class="summary-main">
					<view class="summary-top">
						<text class="subject-pill">{{ homework.subject || '课程作业' }}</text>
						<text class="status-pill" :class="homework.submitted ? 'status-pill--done' : 'status-pill--pending'">
							{{ homework.statusText || (homework.submitted ? '已提交' : '待提交') }}
						</text>
					</view>
					<text class="summary-title">{{ homework.title || '作业详情' }}</text>
					<view class="summary-meta">
						<view class="meta-chip">
							<up-icon name="clock" size="16" color="#98a2b3" />
							<text>截止 {{ homework.deadline || '-' }}</text>
						</view>
						<view v-if="studentName" class="meta-chip">
							<up-icon name="account-fill" size="16" color="#98a2b3" />
							<text>{{ studentName }} 的作业</text>
						</view>
					</view>
				</view>
			</view>

			<view class="content-card">
				<view class="section">
					<text class="section-title">作业要求</text>
					<view class="content-panel">
						<text class="content-text">{{ homework.content || '暂无作业要求' }}</text>
					</view>
				</view>

				<view v-if="referenceImages.length" class="section">
					<text class="section-title">老师附件</text>
					<view class="gallery">
						<image v-for="(item, index) in referenceImages" :key="item + '-' + index" class="gallery-image"
							:src="item" mode="aspectFill" @click="previewReference(index)" />
					</view>
				</view>

				<view v-if="homework.sampleAudioUrl" class="audio-box" @click="togglePlay">
					<view class="play-btn">
						<up-icon :name="playing ? 'pause' : 'play-right-fill'" size="22" color="#ffffff" />
					</view>
					<view class="progress-bar">
						<view class="progress-value" :style="{ width: progress + '%' }"></view>
					</view>
					<text class="audio-time">{{ audioDurationText }}</text>
				</view>

				<view class="section">
					<view class="section-head">
						<text class="section-title">{{ homework.submitted ? '已提交作业' : '作业提交' }}</text>
						<view v-if="homework.submitted" class="stars">
							<up-icon v-for="i in 5" :key="i" name="star-fill" size="18"
								:color="i <= homework.starScore ? '#ff8d46' : '#d7dce5'" />
						</view>
					</view>
					<view v-if="images.length" class="gallery">
						<image v-for="(item, index) in images" :key="index" class="gallery-image" :src="item"
							mode="aspectFill" @click="preview(index)" />
					</view>
					<app-empty v-else-if="homework.submitted" text="暂无提交附件" top="40rpx" />
				</view>

				<view v-if="homework.reviewComment" class="section">
					<text class="section-title">老师点评</text>
					<view class="content-panel content-panel--soft">
						<text class="content-text">{{ homework.reviewComment }}</text>
					</view>
				</view>

				<view v-if="!homework.submitted" class="section submit-section">
					<text class="section-title">提交作业</text>
					<textarea v-model="submitContent" class="submit-textarea" placeholder="请输入作业说明（可选）"
						maxlength="500" />
					<view class="submit-gallery">
						<view v-for="(item, index) in submitFiles" :key="item.fileUrl + '-' + index" class="submit-file-item">
							<image v-if="item.fileType === 1" class="gallery-image" :src="item.fileUrl" mode="aspectFill" @click="previewSubmit(index)" />
							<view v-else class="media-chip">
								<up-icon :name="item.fileType === 2 ? 'play-circle' : 'mic'" size="22" color="#6aa8ff" />
								<text>{{ item.fileType === 2 ? '视频' : '音频' }}</text>
							</view>
						</view>
						<view v-if="submitFiles.length < 6" class="upload-add" @click="chooseSubmitImages">
							<up-icon name="plus" size="24" color="#98a2b3" />
						</view>
						<view v-if="submitFiles.length < 6" class="upload-add" @click="chooseSubmitVideo">
							<up-icon name="camera" size="24" color="#98a2b3" />
						</view>
						<view v-if="submitFiles.length < 6" class="upload-add" @click="chooseSubmitAudio">
							<up-icon name="mic" size="24" color="#98a2b3" />
						</view>
					</view>
					<view class="submit-btn" :class="{ 'submit-btn--disabled': submitting }" @click="handleSubmit">
						{{ submitting ? '提交中...' : '提交作业' }}
					</view>
				</view>

				<view class="contact-btn" @click="contactTeacher">
					<up-icon name="chat" size="22" color="#69a6ef" />
					<text>联系老师</text>
				</view>
			</view>
		</view>
		<login-required-popup />
	</view>
</template>

<script setup>
	import {
		ref
	} from 'vue';
	import {
		onLoad,
		onUnload
	} from '@dcloudio/uni-app';
	import {
		requireLogin
	} from '@/common/auth.js';
	import {
		getErrorMessage,
		getHomeworkDetail,
		getSelectedStudentId,
		getStudents,
		isSuccess,
		normalizeStudent,
		resolveHomeworkSubmissionStatus,
		submitHomework,
		buildPageUrl
	} from '@/common/hostingApi.js';
	import config from '@/common/config.js';
	import { postJson } from '@/common/httpRequest.js';

	const images = ref([]);
	const referenceImages = ref([]);
	const submitFiles = ref([]);
	const submitContent = ref('');
	const submitting = ref(false);
	const homeworkId = ref('');
	const studentIdRef = ref('');
	const loading = ref(false);
	const loadError = ref('');
	const playing = ref(false);
	const progress = ref(0);
	const audioDurationText = ref('示例音频');
	let audioContext = null;
	const studentName = ref('');
	const homework = ref({
		title: '',
		subject: '',
		deadline: '',
		content: '',
		sampleAudioUrl: '',
		starScore: 0,
		reviewComment: '',
		submitted: false,
		teacherUserId: '',
		teacherName: ''
	});

	const resolveUploadUrl = (data) => String(data?.url || data?.data || data?.src || data?.path || data || '');

	const parseAttachmentUrls = (attachmentUrls = '', sampleAudioUrl = '') => {
		const images = [];
		let audio = sampleAudioUrl || '';
		String(attachmentUrls || '')
			.split(',')
			.map((item) => item.trim())
			.filter(Boolean)
			.forEach((url) => {
				const lower = url.toLowerCase();
				if (/\.(mp3|m4a|wav|aac|ogg)/.test(lower)) {
					if (!audio) {
						audio = url;
					}
					return;
				}
				if (/\.(mp4|mov|avi|m4v)/.test(lower)) {
					return;
				}
				images.push(url);
			});
		return { images, audio };
	};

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

	const loadDetail = async (currentHomeworkId, studentId) => {
		loading.value = true;
		loadError.value = '';
		try {
			const res = await getHomeworkDetail({
				homeworkId: currentHomeworkId,
				studentId
			});
			if (!isSuccess(res)) {
				loadError.value = getErrorMessage(res, '作业详情加载失败');
				return;
			}
			const data = res.data || {};
			const attachments = parseAttachmentUrls(data.attachmentUrls, data.sampleAudioUrl || '');
			const submission = resolveHomeworkSubmissionStatus(data.submitStatus ?? data.submissionStatus);
			const hasSubmission = !!(data.submitTime || (data.submitFiles && data.submitFiles.length) || submission.submitted);
			homework.value = {
				title: data.title || '',
				subject: data.subject || data.subjectName || '',
				deadline: data.deadline || data.deadlineTime || data.endTime || '',
				content: data.description || data.content || data.requirement || '',
				sampleAudioUrl: attachments.audio,
				starScore: Number(data.starScore || 0),
				reviewComment: data.reviewComment || '',
				submitted: hasSubmission,
				statusText: data.submitStatusText || submission.text || (hasSubmission ? '已提交' : '待提交'),
				teacherUserId: data.teacherUserId || '',
				teacherName: data.teacherName || ''
			};
			referenceImages.value = attachments.images;
			images.value = [...(data.submitFiles || []).map((item) => item.fileUrl), ...(data.wrongImageUrls ? data.wrongImageUrls.split(',') : [])].filter(Boolean);
			if (data.studentName) {
				studentName.value = data.studentName;
			}
		} catch (error) {
			loadError.value = error?.message || '作业详情加载失败，请检查网络后重试';
		} finally {
			loading.value = false;
		}
	};

	const retryLoad = () => {
		if (homeworkId.value && studentIdRef.value) {
			loadDetail(homeworkId.value, studentIdRef.value);
		}
	};

	const detectFileType = (filePath = '', mimeType = '') => {
		const text = `${filePath} ${mimeType}`.toLowerCase();
		if (text.includes('video') || /\.(mp4|mov|avi|m4v)/.test(text)) {
			return 2;
		}
		if (text.includes('audio') || /\.(mp3|m4a|wav|aac|ogg)/.test(text)) {
			return 3;
		}
		return 1;
	};

	const uploadAndRecord = async (filePath, file, bizType) => {
		const fileUrl = await uploadFile(filePath);
		try {
			await postJson('/app/hosting/common/file/record', {
				bizType,
				fileName: file?.name || filePath.split('/').pop() || `homework_${Date.now()}`,
				fileUrl,
				fileType: file?.type || 'application/octet-stream',
				fileSize: file?.size || 0
			});
		} catch (error) {}
		return fileUrl;
	};

	const appendSubmitFile = async (filePath, file, bizType) => {
		const fileUrl = await uploadAndRecord(filePath, file, bizType);
		submitFiles.value = [...submitFiles.value, {
			fileType: detectFileType(filePath, file?.type || ''),
			fileUrl
		}].slice(0, 6);
	};

	const chooseSubmitImages = () => {
		if (!requireLogin() || homework.value.submitted) {
			return;
		}
		uni.chooseImage({
			count: 6 - submitFiles.value.length,
			sizeType: ['compressed'],
			sourceType: ['album', 'camera'],
			success: async (res) => {
				const filePaths = res.tempFilePaths || [];
				if (!filePaths.length) {
					return;
				}
				try {
					for (let index = 0; index < filePaths.length; index += 1) {
						const file = res.tempFiles && res.tempFiles[index];
						await appendSubmitFile(filePaths[index], file, 'homework_submit');
					}
				} catch (error) {
					uni.showToast({ title: error?.message || '图片上传失败', icon: 'none' });
				}
			}
		});
	};

	const chooseSubmitVideo = () => {
		if (!requireLogin() || homework.value.submitted) {
			return;
		}
		uni.chooseVideo({
			sourceType: ['album', 'camera'],
			maxDuration: 180,
			success: async (res) => {
				try {
					await appendSubmitFile(res.tempFilePath, { type: 'video/mp4', size: res.size }, 'homework_submit');
				} catch (error) {
					uni.showToast({ title: error?.message || '视频上传失败', icon: 'none' });
				}
			}
		});
	};

	const chooseSubmitAudio = () => {
		if (!requireLogin() || homework.value.submitted) {
			return;
		}
		const startRecord = () => {
			const recorder = uni.getRecorderManager();
			uni.showModal({
				title: '录音提交',
				content: '点击确定开始录音，再次点击页面停止按钮结束录音。',
				success: ({ confirm }) => {
					if (!confirm) {
						return;
					}
					recorder.onStop(async (result) => {
						try {
							await appendSubmitFile(result.tempFilePath, { type: 'audio/mp3' }, 'homework_submit');
						} catch (error) {
							uni.showToast({ title: error?.message || '音频上传失败', icon: 'none' });
						}
					});
					recorder.start({ format: 'mp3' });
					setTimeout(() => recorder.stop(), 60000);
				}
			});
		};
		if (typeof uni.chooseMessageFile === 'function') {
			uni.chooseMessageFile({
				count: 1,
				type: 'file',
				success: async (res) => {
					const file = (res.tempFiles || [])[0];
					const filePath = file?.path || '';
					if (!filePath) {
						return;
					}
					try {
						await appendSubmitFile(filePath, file, 'homework_submit');
					} catch (error) {
						uni.showToast({ title: error?.message || '音频上传失败', icon: 'none' });
					}
				},
				fail: startRecord
			});
			return;
		}
		startRecord();
	};

	const handleSubmit = async () => {
		if (!requireLogin() || submitting.value || homework.value.submitted) {
			return;
		}
		if (!homeworkId.value || !studentIdRef.value) {
			uni.showToast({ title: '缺少作业或学员信息', icon: 'none' });
			return;
		}
		if (!submitContent.value.trim() && !submitFiles.value.length) {
			uni.showToast({ title: '请填写说明或上传作业附件', icon: 'none' });
			return;
		}
		submitting.value = true;
		try {
			const res = await submitHomework({
				homeworkId: homeworkId.value,
				studentId: studentIdRef.value,
				content: submitContent.value.trim(),
				files: submitFiles.value
			});
			if (!isSuccess(res)) {
				uni.showToast({ title: getErrorMessage(res, '提交失败'), icon: 'none' });
				return;
			}
			uni.showToast({ title: '作业提交成功', icon: 'success' });
			submitContent.value = '';
			submitFiles.value = [];
			await loadDetail(homeworkId.value, studentIdRef.value);
		} catch (error) {
			uni.showToast({ title: error?.message || '提交失败', icon: 'none' });
		} finally {
			submitting.value = false;
		}
	};

	const loadStudentName = async (studentId) => {
		if (!studentId) {
			studentName.value = '';
			return;
		}
		const res = await getStudents();
		if (!isSuccess(res)) {
			return;
		}
		const student = (res.data || []).map(normalizeStudent).find((item) => String(item.id) === String(studentId));
		studentName.value = student?.name || '';
	};

	onLoad(async (options) => {
		if (!requireLogin()) {
			return;
		}
		const studentId = options.studentId || getSelectedStudentId();
		studentIdRef.value = studentId;
		homeworkId.value = options.homeworkId || '';
		if (!options.homeworkId || !studentId) {
			loadError.value = '缺少作业或学员信息';
			return;
		}
		await loadStudentName(studentId);
		loadDetail(options.homeworkId, studentId);
	});

	const handleNavAction = (name) => {
		if (name === 'share') {
			shareWork();
		}
	};
	const shareWork = () => uni.showToast({
		title: '已触发分享',
		icon: 'none'
	});
	const contactTeacher = () => {
		const teacherUserId = homework.value.teacherUserId;
		const studentId = studentIdRef.value || getSelectedStudentId() || '';
		if (!teacherUserId) {
			uni.showToast({
				title: '暂无法联系老师，缺少老师信息',
				icon: 'none'
			});
			return;
		}
		uni.navigateTo({
			url: buildPageUrl('/packageCenter/pages/chat/detail', {
				teacherUserId,
				studentId,
				studentName: studentName.value || '',
				targetName: homework.value.teacherName || '老师'
			})
		});
	};
	const togglePlay = () => {
		if (!homework.value.sampleAudioUrl) {
			return;
		}
		if (!audioContext) {
			audioContext = uni.createInnerAudioContext();
			audioContext.src = homework.value.sampleAudioUrl;
			audioContext.onTimeUpdate(() => {
				if (!audioContext.duration) {
					return;
				}
				progress.value = Math.min(100, Math.round((audioContext.currentTime / audioContext.duration) * 100));
				audioDurationText.value = `${Math.round(audioContext.currentTime)}''`;
			});
			audioContext.onEnded(() => {
				playing.value = false;
				progress.value = 0;
			});
		}
		if (playing.value) {
			audioContext.pause();
			playing.value = false;
			return;
		}
		audioContext.play();
		playing.value = true;
	};

	onUnload(() => {
		if (audioContext) {
			audioContext.stop();
			audioContext.destroy();
			audioContext = null;
		}
	});
	const preview = (current) => uni.previewImage({
		current,
		urls: images.value
	});
	const previewReference = (current) => uni.previewImage({
		current,
		urls: referenceImages.value
	});
	const previewSubmit = (current) => {
		const imageFiles = submitFiles.value.filter((item) => item.fileType === 1);
		const target = imageFiles[current];
		if (!target) {
			return;
		}
		uni.previewImage({
			current: target.fileUrl,
			urls: imageFiles.map((item) => item.fileUrl)
		});
	};
</script>

<style lang="scss">
	.detail-page {
		min-height: 100vh;
		background: #f5f7fb;
		padding-bottom: constant(safe-area-inset-bottom);
		padding-bottom: env(safe-area-inset-bottom);
		box-sizing: border-box;
	}

	.detail-body {
		padding: 20rpx 28rpx calc(48rpx + constant(safe-area-inset-bottom));
		padding: 20rpx 28rpx calc(48rpx + env(safe-area-inset-bottom));
	}

	.detail-loading,
	.detail-error {
		padding: 120rpx 40rpx;
		text-align: center;
		font-size: 28rpx;
		color: #667085;
	}

	.detail-error__retry {
		display: block;
		margin-top: 16rpx;
		color: #ff8d46;
	}

	.summary-card {
		position: relative;
		display: flex;
		padding: 32rpx 30rpx 30rpx 26rpx;
		border-radius: 32rpx;
		background: #ffffff;
		border: 2rpx solid rgba(255, 146, 76, 0.12);
		box-shadow: 0 14rpx 40rpx rgba(42, 53, 75, 0.05);
		overflow: hidden;
	}

	.summary-accent {
		position: absolute;
		left: 0;
		top: 28rpx;
		bottom: 28rpx;
		width: 8rpx;
		border-radius: 0 8rpx 8rpx 0;
		background: linear-gradient(180deg, #ffb067 0%, #ff8d46 100%);
	}

	.summary-main {
		flex: 1;
		padding-left: 18rpx;
	}

	.summary-top {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 16rpx;
	}

	.subject-pill {
		display: inline-flex;
		align-items: center;
		padding: 8rpx 18rpx;
		border-radius: 999rpx;
		font-size: 24rpx;
		font-weight: 600;
		color: #e07a2e;
		background: rgba(255, 141, 70, 0.12);
	}

	.status-pill {
		padding: 8rpx 18rpx;
		border-radius: 999rpx;
		font-size: 22rpx;
		font-weight: 600;
	}

	.status-pill--pending {
		color: #ff8d46;
		background: rgba(255, 141, 70, 0.1);
	}

	.status-pill--done {
		color: #17a36b;
		background: rgba(23, 163, 107, 0.1);
	}

	.summary-title {
		display: block;
		margin-top: 22rpx;
		font-size: 40rpx;
		font-weight: 700;
		line-height: 1.45;
		color: #273142;
	}

	.summary-meta {
		display: flex;
		flex-wrap: wrap;
		gap: 14rpx;
		margin-top: 22rpx;
	}

	.meta-chip {
		display: inline-flex;
		align-items: center;
		gap: 8rpx;
		padding: 10rpx 16rpx;
		border-radius: 999rpx;
		background: #f8fafc;
		font-size: 24rpx;
		color: #667085;
	}

	.content-card {
		margin-top: 24rpx;
		padding: 8rpx 4rpx 20rpx;
	}

	.section {
		margin-top: 28rpx;
	}

	.section-head {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.section-title {
		display: block;
		margin-bottom: 16rpx;
		font-size: 32rpx;
		font-weight: 700;
		color: #273142;
	}

	.content-panel {
		padding: 26rpx 28rpx;
		border-radius: 24rpx;
		background: #ffffff;
		border: 2rpx solid #eef2f7;
	}

	.content-panel--soft {
		background: #fff9f3;
		border-color: rgba(255, 146, 76, 0.14);
	}

	.content-text {
		display: block;
		font-size: 28rpx;
		line-height: 1.85;
		color: #667085;
	}

	.audio-box {
		display: flex;
		align-items: center;
		gap: 20rpx;
		margin-top: 28rpx;
		padding: 24rpx;
		border-radius: 24rpx;
		background: #ffffff;
		border: 2rpx solid #eef2f7;
	}

	.play-btn {
		width: 72rpx;
		height: 72rpx;
		border-radius: 50%;
		background: #ff8d46;
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
	}

	.progress-bar {
		flex: 1;
		height: 14rpx;
		border-radius: 999rpx;
		background: #f0e6da;
		overflow: hidden;
	}

	.progress-value {
		height: 100%;
		border-radius: 999rpx;
		background: linear-gradient(90deg, #ff8d46 0%, #ffb067 100%);
	}

	.audio-time {
		font-size: 26rpx;
		font-weight: 700;
		color: #ff8d46;
	}

	.stars {
		display: flex;
		gap: 8rpx;
	}

	.gallery {
		display: grid;
		grid-template-columns: repeat(2, 1fr);
		gap: 18rpx;
	}

	.gallery-image {
		width: 100%;
		height: 220rpx;
		border-radius: 22rpx;
		background: #f7efe6;
		border: 2rpx solid #eef2f7;
	}

	.contact-btn {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 12rpx;
		margin-top: 40rpx;
		height: 92rpx;
		border-radius: 24rpx;
		background: #ffffff;
		border: 2rpx solid #e9edf3;
		color: #344054;
		font-size: 30rpx;
		font-weight: 600;
	}

	.submit-section {
		margin-top: 8rpx;
	}

	.submit-textarea {
		width: 100%;
		min-height: 180rpx;
		padding: 24rpx;
		box-sizing: border-box;
		border-radius: 24rpx;
		background: #ffffff;
		border: 2rpx solid #eef2f7;
		font-size: 28rpx;
		line-height: 1.6;
		color: #344054;
	}

	.submit-gallery {
		display: grid;
		grid-template-columns: repeat(3, 1fr);
		gap: 16rpx;
		margin-top: 20rpx;
	}

	.upload-add {
		height: 180rpx;
		border-radius: 22rpx;
		border: 2rpx dashed #d0d5dd;
		display: flex;
		align-items: center;
		justify-content: center;
		background: #ffffff;
	}

	.media-chip {
		height: 180rpx;
		border-radius: 22rpx;
		background: #f8fafc;
		border: 2rpx solid #eef2f7;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		gap: 12rpx;
		font-size: 24rpx;
		color: #667085;
	}

	.submit-btn {
		margin-top: 24rpx;
		height: 92rpx;
		border-radius: 24rpx;
		background: linear-gradient(90deg, #ff8d46 0%, #ffb067 100%);
		color: #ffffff;
		font-size: 32rpx;
		font-weight: 700;
		display: flex;
		align-items: center;
		justify-content: center;
		box-shadow: 0 12rpx 28rpx rgba(255, 141, 70, 0.22);
	}

	.submit-btn--disabled {
		opacity: 0.7;
	}
</style>
