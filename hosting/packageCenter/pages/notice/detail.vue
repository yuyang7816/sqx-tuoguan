<template>
	<view class="notice-detail-page">
		<parent-nav title="通知详情" background="#ffffff" />
		<view v-if="notice.title" class="notice-card">
			<text class="notice-title">{{ notice.title }}</text>
			<text class="notice-time">{{ notice.time }}</text>
			<text class="notice-content">{{ notice.content }}</text>
		</view>
		<app-empty v-else text="通知不存在或已删除" top="90rpx" />
		<login-required-popup />
	</view>
</template>

<script setup>
	import { ref } from 'vue';
	import { onLoad } from '@dcloudio/uni-app';
	import { requireLogin } from '@/common/auth.js';
	import {
		getErrorMessage,
		getNoticeDetail,
		isSuccess,
		normalizeNotice,
		readNotice
	} from '@/common/hostingApi.js';

	const notice = ref({});

	onLoad(async (options) => {
		if (!requireLogin() || !options.id) return;
		const res = await getNoticeDetail(options.id, 1);
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		notice.value = normalizeNotice(res.data || {});
		await readNotice({ noticeId: options.id, roleType: 1 });
	});
</script>

<style lang="scss">
	.notice-detail-page {
		padding: 24rpx 28rpx calc(40rpx + constant(safe-area-inset-bottom));
		padding: 24rpx 28rpx calc(40rpx + env(safe-area-inset-bottom));
	}

	.notice-card {
		padding: 32rpx;
		border-radius: 28rpx;
		background: #ffffff;
	}

	.notice-title {
		display: block;
		font-size: 40rpx;
		font-weight: 700;
		color: #273142;
	}

	.notice-time {
		display: block;
		margin-top: 12rpx;
		font-size: 24rpx;
		color: #98a2b3;
	}

	.notice-content {
		display: block;
		margin-top: 28rpx;
		font-size: 28rpx;
		line-height: 1.8;
		color: #475467;
		white-space: pre-wrap;
	}
</style>
