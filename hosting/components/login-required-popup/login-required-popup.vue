<template>
	<up-popup :show="loginPopupState.show" mode="center" :round="28" @close="hideLoginPopup">
		<view class="login-popup">
			<view class="login-popup__badge">
				<up-icon name="lock" size="26" color="#ff9a4d" />
			</view>
			<text class="login-popup__title">{{ loginPopupState.title }}</text>
			<text class="login-popup__desc">{{ loginPopupState.desc }}</text>
			<view class="login-popup__actions">
				<view class="login-popup__btn login-popup__btn--ghost" @click="hideLoginPopup">稍后再说</view>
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
		background: linear-gradient(180deg, #fffaf5 0%, #ffffff 100%);
		border-radius: 34rpx;
		text-align: center;
	}

	.login-popup__badge {
		width: 96rpx;
		height: 96rpx;
		margin: 0 auto;
		border-radius: 28rpx;
		background: rgba(255, 154, 77, 0.12);
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.login-popup__title {
		display: block;
		margin-top: 24rpx;
		font-size: 38rpx;
		font-weight: 700;
		color: #273142;
	}

	.login-popup__desc {
		display: block;
		margin-top: 16rpx;
		font-size: 26rpx;
		line-height: 1.7;
		color: #98a2b3;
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
		background: #f5f7fb;
		color: #667085;
	}

	.login-popup__btn--primary {
		background: linear-gradient(135deg, #ff9d53 0%, #ff7f3b 100%);
		color: #ffffff;
		box-shadow: 0 16rpx 34rpx rgba(255, 141, 70, 0.2);
	}
</style>
