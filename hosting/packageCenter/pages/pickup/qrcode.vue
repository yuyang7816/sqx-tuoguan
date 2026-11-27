<template>
	<view class="qr-page">
		<parent-nav title="接送二维码" background="#F6E4B8" titleColor="#2F2418"
			iconColor="#2F2418" buttonBackground="rgba(255,255,255,0.75)" />

		<view class="qr-hero">
			<text class="qr-hero__title">向老师出示此码</text>
			<text class="qr-hero__desc">老师扫码核验或家长确认接走，均可完成离校</text>
		</view>

		<view class="qr-card">
			<view class="qr-card__head">
				<text class="qr-card__name">{{ info.studentName || '--' }}</text>
				<text class="qr-card__class">{{ info.className || '--' }}</text>
			</view>
			<view class="qr-canvas-wrap">
				<up-qrcode v-if="info.qrContent" :val="info.qrContent" :size="200" :showLoading="true" />
				<view v-else class="qr-empty">二维码生成中...</view>
			</view>
			<view class="qr-meta">
				<text class="qr-meta__label">接送人</text>
				<text class="qr-meta__value">{{ guardianText }}</text>
			</view>
			<text class="qr-tip">{{ info.tip || '请在离托现场向老师出示，请勿转发他人' }}</text>
		</view>

		<view class="qr-actions">
			<view class="qr-btn ghost" @click="refreshQr">刷新二维码</view>
			<view class="qr-btn primary" @click="goBack">我知道了</view>
		</view>
		<login-required-popup />
	</view>
</template>

<script setup>
	import { computed, getCurrentInstance, ref } from 'vue';
	import { onLoad } from '@dcloudio/uni-app';
	import { requireLogin } from '@/common/auth.js';
	import { getErrorMessage, isSuccess } from '@/common/hostingApi.js';

	const { proxy } = getCurrentInstance();
	const studentId = ref('');
	const pickupRequestId = ref('');
	const info = ref({
		studentName: '',
		className: '',
		guardianName: '',
		guardianRelation: '',
		qrContent: '',
		tip: ''
	});

	const guardianText = computed(() => {
		const name = info.value.guardianName || '家长';
		return info.value.guardianRelation ? `${name} · ${info.value.guardianRelation}` : name;
	});

	const applyQr = (data = {}) => {
		info.value = {
			studentName: data.studentName || '',
			className: data.className || '',
			guardianName: data.guardianName || '',
			guardianRelation: data.guardianRelation || '',
			qrContent: data.qrContent || '',
			tip: data.tip || ''
		};
	};

	const loadQr = async () => {
		if (!studentId.value) {
			return;
		}
		const res = await proxy.$http.postJson('/app/hosting/parent/pickup/qrcode', {
			studentId: Number(studentId.value),
			pickupRequestId: pickupRequestId.value ? Number(pickupRequestId.value) : undefined
		});
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res, '加载二维码失败'), icon: 'none' });
			return;
		}
		applyQr(res.data || {});
	};

	const refreshQr = () => loadQr();
	const goBack = () => uni.navigateBack();

	onLoad((options) => {
		if (!requireLogin()) {
			return;
		}
		studentId.value = options.studentId || '';
		pickupRequestId.value = options.pickupRequestId || '';
		if (options.qrContent) {
			const decode = (value) => {
				try {
					return value ? decodeURIComponent(value) : '';
				} catch (error) {
					return value || '';
				}
			};
			applyQr({
				studentName: decode(options.studentName),
				className: decode(options.className),
				guardianName: decode(options.guardianName),
				guardianRelation: decode(options.guardianRelation),
				qrContent: decode(options.qrContent),
				tip: decode(options.tip)
			});
			return;
		}
		loadQr();
	});
</script>

<style lang="scss">
	.qr-page {
		min-height: 100vh;
		padding-bottom: calc(40rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(40rpx + env(safe-area-inset-bottom));
		background:
			radial-gradient(ellipse 90% 42% at 15% -6%, rgba(255, 214, 150, 0.5), transparent 55%),
			linear-gradient(180deg, #f8e4b8 0%, #f5efe6 30%, #f3f1ec 100%);
	}

	.qr-hero {
		padding: 12rpx 40rpx 8rpx;
		text-align: center;
	}

	.qr-hero__title {
		display: block;
		font-size: 40rpx;
		font-weight: 700;
		color: #2f2418;
	}

	.qr-hero__desc {
		display: block;
		margin-top: 10rpx;
		font-size: 26rpx;
		color: #8a7a68;
	}

	.qr-card {
		margin: 28rpx 32rpx 0;
		padding: 36rpx 32rpx 40rpx;
		border-radius: 36rpx;
		background: rgba(255, 255, 255, 0.95);
		box-shadow: 0 20rpx 48rpx rgba(92, 64, 32, 0.08);
		text-align: center;
	}

	.qr-card__head {
		margin-bottom: 28rpx;
	}

	.qr-card__name {
		display: block;
		font-size: 40rpx;
		font-weight: 700;
		color: #2f2418;
	}

	.qr-card__class {
		display: block;
		margin-top: 8rpx;
		font-size: 26rpx;
		color: #8a7a68;
	}

	.qr-canvas-wrap {
		display: flex;
		align-items: center;
		justify-content: center;
		min-height: 420rpx;
		border-radius: 28rpx;
		background: #faf7f2;
	}

	.qr-canvas {
		width: 400rpx;
		height: 400rpx;
	}

	.qr-empty {
		font-size: 26rpx;
		color: #9a8b78;
	}

	.qr-meta {
		margin-top: 28rpx;
	}

	.qr-meta__label {
		display: block;
		font-size: 22rpx;
		color: #9a8b78;
	}

	.qr-meta__value {
		display: block;
		margin-top: 8rpx;
		font-size: 30rpx;
		font-weight: 700;
		color: #2f2418;
	}

	.qr-tip {
		display: block;
		margin-top: 24rpx;
		font-size: 24rpx;
		line-height: 1.6;
		color: #a89886;
	}

	.qr-actions {
		display: flex;
		gap: 18rpx;
		margin: 36rpx 32rpx 0;
	}

	.qr-btn {
		flex: 1;
		height: 88rpx;
		border-radius: 999rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 28rpx;
		font-weight: 700;
	}

	.qr-btn.ghost {
		color: #c9853e;
		background: rgba(201, 133, 62, 0.12);
	}

	.qr-btn.primary {
		color: #fff;
		background: linear-gradient(135deg, #d4a05a 0%, #c9853e 100%);
		box-shadow: 0 12rpx 28rpx rgba(201, 133, 62, 0.28);
	}
</style>
