<template>
	<up-popup :show="loginPopupState.show" mode="center" :round="28" @close="hideLoginPopup">
		<view class="login-popup teacher-card">
			<view class="login-popup__badge">
				<up-icon name="lock" size="26" color="#ff8c42" />
			</view>
			<text class="login-popup__title">{{ loginPopupState.title }}</text>
			<text class="login-popup__desc">{{ loginPopupState.desc }}</text>
			<view class="login-popup__actions">
				<view class="login-popup__btn login-popup__btn--ghost" @click="hideLoginPopup">稍后处理</view>
				<view class="login-popup__btn login-popup__btn--primary" @click="goLoginPage">{{ loginPopupState.confirmText }}</view>
			</view>
		</view>
	</up-popup>
</template>

<script setup>
	import { goLoginPage, hideLoginPopup, loginPopupState } from '@/common/auth.js';
</script>

<style lang="scss">
	.login-popup {
		width: 560rpx;
		padding: 40rpx 34rpx 34rpx;
		background: linear-gradient(180deg, #fff8f1 0%, #ffffff 100%);
		border-radius: 34rpx;
		text-align: center;
	}

	.login-popup__badge {
		width: 96rpx;
		height: 96rpx;
		margin: 0 auto;
		border-radius: 28rpx;
		background: var(--teacher-primary-weak);
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.login-popup__title {
		display: block;
		margin-top: 24rpx;
		font-size: 38rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.login-popup__desc {
		display: block;
		margin-top: 16rpx;
		font-size: 26rpx;
		line-height: 1.7;
		color: var(--teacher-subtext);
	}

	.login-popup__actions {
		display: grid;
		grid-template-columns: repeat(2, 1fr);
		gap: 18rpx;
		margin-top: 34rpx;
	}

	.login-popup__btn {
		height: 88rpx;
		border-radius: 999rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 30rpx;
		font-weight: 700;
	}

	.login-popup__btn--ghost {
		background: #f4f6fa;
		color: var(--teacher-subtext);
	}

	.login-popup__btn--primary {
		background: linear-gradient(135deg, #ff9b57 0%, #ff8440 100%);
		color: #ffffff;
		box-shadow: 0 16rpx 34rpx rgba(255, 140, 66, 0.2);
	}
</style>
