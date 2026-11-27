<template>
	<view class="package-page">
		<parent-nav title="套餐详情" background="#ffffff" />
		<app-empty v-if="loaded && !hasDetail" text="暂无套餐详情" top="120rpx" />
		<template v-else-if="loaded && hasDetail">
		<view class="hero-card">
			<text class="package-name">{{ detail.packageName || '托管套餐' }}</text>
			<text class="package-price">{{ priceText }}</text>
			<text class="package-period">{{ periodText }}</text>
		</view>
		<view class="content-card">
			<text class="section-title">套餐说明</text>
			<text class="section-text">{{ detail.description || '暂无套餐说明' }}</text>
			<view v-if="detail.durationDays" class="meta-row">
				<text class="meta-label">有效天数</text>
				<text class="meta-value">{{ detail.durationDays }} 天</text>
			</view>
			<view v-if="detail.periodLabel" class="meta-row">
				<text class="meta-label">计费周期</text>
				<text class="meta-value">{{ detail.periodLabel }}</text>
			</view>
		</view>
		</template>
	</view>
</template>

<script setup>
	import { computed, getCurrentInstance, ref } from 'vue';
	import { onLoad } from '@dcloudio/uni-app';
	import { requireLogin } from '@/common/auth.js';
	import { formatCurrency, getErrorMessage, isSuccess } from '@/common/hostingApi.js';
	import { formatPackagePeriodLabel } from '@/common/dateUtil.js';

	const { proxy } = getCurrentInstance();
	const detail = ref({});
	const loaded = ref(false);
	const hasDetail = computed(() => !!(detail.value.packageId || detail.value.packageName || detail.value.id));
	const priceText = computed(() => detail.value.price != null ? formatCurrency(detail.value.price) : '--');
	const periodText = computed(() => formatPackagePeriodLabel(detail.value.periodLabel, detail.value.durationDays)
		|| '按学期计费');

	const loadDetail = async (packageId) => {
		loaded.value = false;
		const res = await proxy.$http.postJson('/app/hosting/parent/student/package/detail', { packageId });
		loaded.value = true;
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		detail.value = res.data || {};
	};

	onLoad((options) => {
		if (!requireLogin()) {
			return;
		}
		if (options.packageId) {
			loadDetail(options.packageId);
		} else {
			loaded.value = true;
		}
	});
</script>

<style lang="scss">
	.package-page {
		padding: 28rpx 32rpx calc(40rpx + constant(safe-area-inset-bottom));
		padding: 28rpx 32rpx calc(40rpx + env(safe-area-inset-bottom));
	}

	.hero-card,
	.content-card {
		padding: 32rpx;
		border-radius: 34rpx;
		background: #ffffff;
		box-shadow: 0 16rpx 44rpx rgba(42, 53, 75, 0.06);
	}

	.hero-card {
		background: linear-gradient(135deg, #ff9d53 0%, #ff7f3b 100%);
		color: #ffffff;
	}

	.package-name {
		display: block;
		font-size: 40rpx;
		font-weight: 700;
	}

	.package-price {
		display: block;
		margin-top: 18rpx;
		font-size: 56rpx;
		font-weight: 700;
	}

	.package-period {
		display: block;
		margin-top: 12rpx;
		font-size: 26rpx;
		opacity: 0.92;
	}

	.content-card {
		margin-top: 24rpx;
	}

	.section-title {
		display: block;
		font-size: 30rpx;
		font-weight: 700;
		color: #273142;
	}

	.section-text {
		display: block;
		margin-top: 18rpx;
		font-size: 28rpx;
		line-height: 1.8;
		color: #667085;
	}

	.meta-row {
		display: flex;
		justify-content: space-between;
		margin-top: 28rpx;
		padding-top: 24rpx;
		border-top: 1rpx solid #eef2f7;
	}

	.meta-label,
	.meta-value {
		font-size: 28rpx;
		color: #273142;
	}
</style>
