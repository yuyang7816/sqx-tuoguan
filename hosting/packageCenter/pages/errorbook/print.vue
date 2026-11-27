<template>
	<view class="print-page">
		<parent-nav :title="pageTitle" background="#ffffff" />
		<view v-if="loading" class="loading-tip">正在准备练习卷...</view>
		<view v-else-if="!questionId" class="empty-wrap">
			<app-empty text="缺少错题信息" top="120rpx" />
		</view>
		<template v-else>
			<view class="print-content">
				<view class="info-card">
					<text class="info-title">{{ detail.title || '练习卷' }}</text>
					<text class="info-desc">{{ exportType === 'same' ? '同款考题' : '错题重练本' }} · 可打印或下载后练习</text>
				</view>
				<view class="hint-card">
					<text>点击「在线打印」可打开预览页，再使用系统打印；也可下载 HTML 文件到本地。</text>
				</view>
			</view>
			<view class="bottom-bar">
				<view class="action-btn action-btn--ghost" @click="handleDownload">下载</view>
				<view class="action-btn" @click="handlePrint">在线打印</view>
			</view>
		</template>
		<login-required-popup />
	</view>
</template>

<script setup>
	import { computed, ref } from 'vue';
	import { onLoad } from '@dcloudio/uni-app';
	import AppEmpty from '@/components/app-empty/app-empty.vue';
	import { requireLogin } from '@/common/auth.js';
	import {
		downloadExportFile,
		exportErrorBook,
		getErrorBookDetail,
		getErrorMessage,
		getSelectedStudentId,
		isSuccess,
		openPrintWebView
	} from '@/common/hostingApi.js';

	const loading = ref(false);
	const questionId = ref('');
	const studentId = ref('');
	const exportType = ref('retry');
	const sharedFileUrl = ref('');
	const detail = ref({});
	const exportData = ref(null);

	const pageTitle = computed(() => (exportType.value === 'same' ? '同款考题' : '打印练习'));

	async function ensureExport() {
		if (exportData.value) {
			return exportData.value;
		}
		if (sharedFileUrl.value) {
			exportData.value = {
				fileUrl: sharedFileUrl.value,
				printUrl: sharedFileUrl.value,
				htmlContent: '',
				fileName: `${exportType.value}_${questionId.value}.html`
			};
			return exportData.value;
		}
		const res = await exportErrorBook({
			wrongQuestionId: questionId.value,
			studentId: studentId.value,
			exportType: exportType.value || 'retry'
		});
		if (!isSuccess(res)) {
			throw new Error(getErrorMessage(res, '生成练习卷失败'));
		}
		exportData.value = res.data || {};
		return exportData.value;
	}

	async function loadPage() {
		if (!requireLogin() || !questionId.value) {
			return;
		}
		if (!studentId.value) {
			uni.showToast({ title: '请先选择孩子', icon: 'none' });
			return;
		}
		loading.value = true;
		try {
			const res = await getErrorBookDetail(questionId.value, studentId.value);
			if (isSuccess(res)) {
				detail.value = res.data || {};
			}
			// 预生成重练本；同款优先用老师分享的 fileUrl
			if (!sharedFileUrl.value && exportType.value !== 'same') {
				await ensureExport();
			}
		} catch (error) {
			uni.showToast({ title: (error && error.message) || '加载失败', icon: 'none' });
		} finally {
			loading.value = false;
		}
	}

	async function handlePrint() {
		try {
			uni.showLoading({ title: '准备打印' });
			const data = await ensureExport();
			openPrintWebView(data.fileUrl || data.printUrl || '', data.htmlContent || '');
		} catch (error) {
			uni.showToast({ title: (error && error.message) || '打开失败', icon: 'none' });
		} finally {
			uni.hideLoading();
		}
	}

	async function handleDownload() {
		try {
			uni.showLoading({ title: '下载中' });
			const data = await ensureExport();
			const fileUrl = data.fileUrl || data.printUrl || '';
			const htmlContent = data.htmlContent || '';
			const fileName = data.fileName || `${exportType.value}_${questionId.value}.html`;
			try {
				await downloadExportFile(fileUrl, '练习卷已下载', htmlContent, fileName);
			} catch (error) {
				if (htmlContent || fileUrl) {
					openPrintWebView(fileUrl, htmlContent);
					uni.showToast({ title: '已打开预览，可在页面中保存/打印', icon: 'none' });
					return;
				}
				throw error;
			}
		} catch (error) {
			uni.showToast({ title: (error && error.message) || '下载失败', icon: 'none' });
		} finally {
			uni.hideLoading();
		}
	}

	onLoad((options) => {
		questionId.value = options.id || options.wrongQuestionId || '';
		studentId.value = options.studentId || getSelectedStudentId() || '';
		exportType.value = options.exportType || 'retry';
		sharedFileUrl.value = options.fileUrl ? decodeURIComponent(options.fileUrl) : '';
		loadPage();
	});
</script>

<style lang="scss">
	.print-page {
		min-height: 100vh;
		background: #f6f8fc;
		padding-bottom: 160rpx;
		padding-bottom: calc(160rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(160rpx + env(safe-area-inset-bottom));
	}

	.loading-tip,
	.empty-wrap {
		padding: 48rpx 32rpx;
		text-align: center;
		font-size: 26rpx;
		color: #98a2b3;
	}

	.print-content {
		padding: 24rpx 32rpx;
	}

	.info-card,
	.hint-card {
		padding: 28rpx;
		border-radius: 24rpx;
		background: #ffffff;
		box-shadow: 0 12rpx 28rpx rgba(43, 53, 71, 0.04);
	}

	.info-card {
		margin-bottom: 20rpx;
	}

	.info-title {
		display: block;
		font-size: 34rpx;
		font-weight: 700;
		color: #273142;
		line-height: 1.5;
	}

	.info-desc {
		display: block;
		margin-top: 12rpx;
		font-size: 26rpx;
		color: #667085;
	}

	.hint-card {
		font-size: 24rpx;
		line-height: 1.6;
		color: #667085;
		background: #fff7ef;
	}

	.bottom-bar {
		position: fixed;
		left: 0;
		right: 0;
		bottom: 0;
		display: flex;
		gap: 20rpx;
		padding: 20rpx 32rpx calc(20rpx + constant(safe-area-inset-bottom));
		padding: 20rpx 32rpx calc(20rpx + env(safe-area-inset-bottom));
		background: rgba(255, 255, 255, 0.96);
		box-shadow: 0 -8rpx 24rpx rgba(43, 53, 71, 0.06);
	}

	.action-btn {
		flex: 1;
		height: 88rpx;
		border-radius: 999rpx;
		background: #ff8c42;
		color: #ffffff;
		font-size: 30rpx;
		font-weight: 600;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.action-btn--ghost {
		background: #ffffff;
		color: #ff8c42;
		border: 2rpx solid #ffc9a8;
	}
</style>
