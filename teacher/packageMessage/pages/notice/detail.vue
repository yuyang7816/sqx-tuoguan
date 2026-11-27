<template>
	<view class="teacher-page">
		<teacher-nav title="通知详情" background="#ffffff" />
		<view class="teacher-content">
			<view v-if="notice.title" class="teacher-card detail-card">
				<text class="detail-title">{{ notice.title }}</text>
				<text class="detail-time">{{ notice.time }}</text>
				<text class="detail-content">{{ notice.content }}</text>
			</view>
			<app-empty v-else text="通知不存在或已删除" top="90rpx" />
		</view>
		<login-required-popup />
	</view>
</template>

<script setup>
	import { ref } from 'vue';
	import { onLoad } from '@dcloudio/uni-app';
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import { requireLogin } from '@/common/auth.js';
	import {
		getErrorMessage,
		getNoticeDetail,
		isSuccess,
		normalizeNotice,
		readNotice
	} from '@/common/teacherHostingApi';

	const notice = ref({});

	onLoad(async (options) => {
		if (!requireLogin() || !options.id) return;
		const res = await getNoticeDetail(options.id, 2);
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		notice.value = normalizeNotice(res.data || {});
		await readNotice({ noticeId: options.id, roleType: 2 });
	});
</script>

<style lang="scss">
	.detail-card {
		padding: 30rpx;
	}

	.detail-title {
		display: block;
		font-size: 40rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.detail-time {
		display: block;
		margin-top: 12rpx;
		font-size: 24rpx;
		color: var(--teacher-muted);
	}

	.detail-content {
		display: block;
		margin-top: 28rpx;
		font-size: 28rpx;
		line-height: 1.8;
		color: var(--teacher-subtext);
		white-space: pre-wrap;
	}
</style>
