<template>
	<view class="agreement-page">
		<parent-nav title="支付协议" background="#ffffff" />
		<view class="agreement-content">
			<view class="agreement-card">
				<up-parse v-if="content" :content="content"></up-parse>
				<app-empty v-else-if="!loading" text="暂无支付协议内容" top="40rpx" />
			</view>
		</view>
	</view>
</template>

<script setup>
	import { ref } from 'vue';
	import { onLoad } from '@dcloudio/uni-app';
	import { getConfigInfo, getErrorMessage, isSuccess } from '@/common/hostingApi.js';

	const content = ref('');
	const loading = ref(false);

	const normalizeContent = (data) => {
		if (!data) {
			return '';
		}
		if (typeof data === 'string') {
			return data;
		}
		return data.content || data.configValue || data.value || data.html || '';
	};

	const loadAgreement = async () => {
		loading.value = true;
		const res = await getConfigInfo('zhifu_xieyi');
		loading.value = false;
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res, '获取支付协议失败'),
				icon: 'none'
			});
			return;
		}
		content.value = normalizeContent(res.data);
	};

	onLoad(() => {
		loadAgreement();
	});
</script>

<style lang="scss">
	.agreement-page {
		min-height: 100vh;
		background: #f8fafc;
		/* #ifdef MP || APP-PLUS */
		padding-bottom: constant(safe-area-inset-bottom);
		padding-bottom: env(safe-area-inset-bottom);
		box-sizing: border-box;
		/* #endif */
	}

	.agreement-content {
		padding: 28rpx 24rpx 40rpx;
	}

	.agreement-card {
		padding: 30rpx 28rpx;
		border-radius: 28rpx;
		background: #ffffff;
		box-shadow: 0 12rpx 36rpx rgba(43, 53, 71, 0.05);
	}
</style>
