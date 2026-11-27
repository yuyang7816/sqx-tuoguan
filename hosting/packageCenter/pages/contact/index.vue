<template>
	<view class="contact-page">
		<parent-nav title="联系机构" background="#ffffff" />
		<view class="hero-card">
			<text class="hero-badge">人工支持</text>
			<text class="hero-title">工作日在线服务</text>
			<text class="hero-desc">{{ contactInfo.serviceTime || '工作日 09:00-18:00' }}，支持电话、微信和邮件联系。</text>
		</view>
		<app-empty v-if="loaded && !hasContactInfo" text="暂无客服联系方式" top="120rpx" />
		<view v-else-if="loaded" class="info-card">
			<view class="info-row" @click="makePhoneCall">
				<view>
					<text class="info-label">客服电话</text>
					<text class="info-value">{{ contactInfo.phone || '--' }}</text>
				</view>
				<text class="info-action">立即拨打</text>
			</view>
			<view class="info-row" @click="copyText(contactInfo.wechat, '客服微信已复制')">
				<view>
					<text class="info-label">客服微信</text>
					<text class="info-value">{{ contactInfo.wechat || '--' }}</text>
				</view>
				<text class="info-action">复制账号</text>
			</view>
			<view class="info-row" @click="copyText(contactInfo.email, '客服邮箱已复制')">
				<view>
					<text class="info-label">支持邮箱</text>
					<text class="info-value">{{ contactInfo.email || '--' }}</text>
				</view>
				<text class="info-action">复制邮箱</text>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { computed, getCurrentInstance, ref } from 'vue';
	import { onShow } from '@dcloudio/uni-app';
	import { getErrorMessage, isSuccess } from '@/common/hostingApi.js';

	const { proxy } = getCurrentInstance();
	const contactInfo = ref({});
	const loaded = ref(false);
	const hasContactInfo = computed(() => !!(contactInfo.value.phone || contactInfo.value.wechat || contactInfo.value.email));

	const loadContact = async () => {
		loaded.value = false;
		try {
			const res = await proxy.$http.getT('/app/hosting/common/support/contact', {});
			if (!isSuccess(res)) {
				uni.showToast({ title: getErrorMessage(res, '加载联系方式失败'), icon: 'none' });
				loaded.value = true;
				return;
			}
			contactInfo.value = res.data || {};
		} catch (error) {
			uni.showToast({ title: '加载联系方式失败', icon: 'none' });
		} finally {
			loaded.value = true;
		}
	};

	onShow(() => {
		loadContact();
	});

	const makePhoneCall = () => {
		if (!contactInfo.value.phone) {
			uni.showToast({ title: '暂无客服电话', icon: 'none' });
			return;
		}
		uni.makePhoneCall({ phoneNumber: String(contactInfo.value.phone) });
	};

	const copyText = (value, title) => {
		if (!value) {
			uni.showToast({ title: '暂无可复制内容', icon: 'none' });
			return;
		}
		uni.setClipboardData({
			data: String(value),
			success: () => uni.showToast({ title, icon: 'none' })
		});
	};
</script>

<style lang="scss">
	.contact-page {
		padding: 28rpx 32rpx calc(40rpx + constant(safe-area-inset-bottom));
		padding: 28rpx 32rpx calc(40rpx + env(safe-area-inset-bottom));
	}

	.hero-card,
	.info-card {
		padding: 30rpx;
		border-radius: 34rpx;
		background: #ffffff;
		box-shadow: 0 16rpx 44rpx rgba(42, 53, 75, 0.06);
	}

	.hero-card {
		background: linear-gradient(180deg, #fff8f1 0%, #ffffff 100%);
	}

	.hero-badge {
		display: inline-block;
		padding: 10rpx 18rpx;
		border-radius: 999rpx;
		background: rgba(255, 141, 70, 0.12);
		font-size: 22rpx;
		color: #ff8d46;
	}

	.hero-title {
		display: block;
		margin-top: 22rpx;
		font-size: 40rpx;
		font-weight: 700;
		color: #273142;
	}

	.hero-desc {
		display: block;
		margin-top: 14rpx;
		font-size: 26rpx;
		line-height: 1.8;
		color: #808b9d;
	}

	.info-card {
		margin-top: 24rpx;
	}

	.info-row {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 14rpx 0;
	}

	.info-row + .info-row {
		margin-top: 18rpx;
		padding-top: 32rpx;
		border-top: 1rpx solid #eef2f7;
	}

	.info-label {
		display: block;
		font-size: 24rpx;
		color: #98a2b3;
	}

	.info-value {
		display: block;
		margin-top: 10rpx;
		font-size: 30rpx;
		font-weight: 700;
		color: #273142;
	}

	.info-action {
		padding: 16rpx 24rpx;
		border-radius: 999rpx;
		background: #fff4eb;
		font-size: 24rpx;
		font-weight: 700;
		color: #ff8d46;
	}
</style>
