<template>
	<view class="reset-page teacher-page">
		<status-bar-spacer />
		<view class="reset-nav">
			<view class="reset-nav__back teacher-card" @click="backToLogin">
				<up-icon name="arrow-left" size="20" color="var(--teacher-text)" />
				<text class="reset-nav__back-text">返回</text>
			</view>
		</view>

		<view class="reset-hero">
			<text class="reset-kicker">账号恢复</text>
			<text class="reset-title">重置教师端密码</text>
			<text class="reset-desc">校验教师手机号和验证码后，重新设置工作台登录密码。</text>
		</view>

		<view class="reset-card teacher-card">
			<view class="field-block">
				<text class="field-label">手机号</text>
				<up-input v-model="form.phone" border="none" fontSize="30rpx" placeholder="请输入教师手机号" clearable />
			</view>
			<view class="field-block field-block--code">
				<text class="field-label">验证码</text>
				<view class="code-row">
					<up-input v-model="form.verifyCode" border="none" fontSize="30rpx" placeholder="请输入验证码" clearable />
					<view class="code-btn" :class="{ 'code-btn--disabled': counting }" @click="sendCode">{{ codeText }}</view>
				</view>
			</view>
			<view class="field-block">
				<text class="field-label">新密码</text>
				<up-input v-model="form.password" type="password" password border="none" fontSize="30rpx" placeholder="请输入新密码" clearable />
			</view>
			<view class="field-block">
				<text class="field-label">确认密码</text>
				<up-input v-model="form.confirmPassword" type="password" password border="none" fontSize="30rpx" placeholder="请再次输入新密码" clearable />
			</view>
			<view class="reset-tip">建议使用 6 位以上密码，并与旧密码保持区分，便于账号安全管理。</view>
			<view class="reset-btn" @click="handleSubmit">确认重置</view>
		</view>
	</view>
</template>

<script setup>
	import { computed, ref } from 'vue';
	import { onUnload } from '@dcloudio/uni-app';
	import { LOGIN_PAGE, resetPasswordByCode, sendPhoneCode } from '@/common/auth.js';
	import { getErrorMessage, isSuccess } from '@/common/teacherHostingApi';

	const count = ref(0);
	let timer = null;
	const form = ref({
		phone: uni.getStorageSync('phone') || '',
		verifyCode: '',
		password: '',
		confirmPassword: '',
		roleType: 2
	});
	const counting = computed(() => count.value > 0);
	const codeText = computed(() => count.value > 0 ? `${count.value}s后重试` : '获取验证码');

	const clearTimer = () => {
		if (timer) {
			clearInterval(timer);
			timer = null;
		}
	};

	const startCountDown = () => {
		count.value = 60;
		clearTimer();
		timer = setInterval(() => {
			count.value -= 1;
			if (count.value <= 0) {
				clearTimer();
			}
		}, 1000);
	};

	const backToLogin = () => {
		clearTimer();
		if (getCurrentPages().length > 1) {
			uni.navigateBack();
			return;
		}
		uni.redirectTo({ url: LOGIN_PAGE });
	};

	const sendCode = async () => {
		if (counting.value) {
			return;
		}
		if (!form.value.phone) {
			uni.showToast({ title: '请先输入手机号', icon: 'none' });
			return;
		}
		const res = await sendPhoneCode({
			phone: form.value.phone,
			bizCode: 'reset_password',
			roleType: 2
		});
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res, '验证码发送失败'), icon: 'none' });
			return;
		}
		uni.showToast({ title: '验证码已发送', icon: 'success' });
		startCountDown();
	};

	const handleSubmit = async () => {
		if (!form.value.phone) {
			uni.showToast({ title: '请输入手机号', icon: 'none' });
			return;
		}
		if (!form.value.verifyCode) {
			uni.showToast({ title: '请输入验证码', icon: 'none' });
			return;
		}
		if (!form.value.password) {
			uni.showToast({ title: '请输入新密码', icon: 'none' });
			return;
		}
		if (form.value.password.length < 6) {
			uni.showToast({ title: '新密码至少 6 位', icon: 'none' });
			return;
		}
		if (form.value.password !== form.value.confirmPassword) {
			uni.showToast({ title: '两次输入的密码不一致', icon: 'none' });
			return;
		}
		const payload = {
			phone: form.value.phone,
			verifyCode: form.value.verifyCode,
			password: form.value.password,
			newPassword: form.value.password,
			roleType: form.value.roleType
		};
		const res = await resetPasswordByCode(payload);
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res, '重置密码失败'), icon: 'none' });
			return;
		}
		uni.showToast({ title: '密码已重置，请重新登录', icon: 'success' });
		setTimeout(() => {
			backToLogin();
		}, 500);
	};

	onUnload(() => {
		clearTimer();
	});
</script>

<style lang="scss">
	.reset-page {
		min-height: 100vh;
		padding: 28rpx 32rpx 40rpx;
		background: linear-gradient(180deg, #fff8f1 0%, #f6f8fc 340rpx, #f6f8fc 100%);
		/* #ifdef MP || APP-PLUS */
		padding-bottom: calc(40rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(40rpx + env(safe-area-inset-bottom));
		box-sizing: border-box;
		/* #endif */
	}

	.reset-nav {
		display: flex;
		align-items: center;
	}

	.reset-nav__back {
		display: inline-flex;
		align-items: center;
		gap: 8rpx;
		padding: 12rpx 16rpx;
		border-radius: 999rpx;
	}

	.reset-nav__back-text {
		font-size: 24rpx;
		font-weight: 600;
		color: var(--teacher-text);
	}

	.reset-hero {
		padding: 36rpx 8rpx 0;
	}

	.reset-kicker {
		display: inline-flex;
		padding: 10rpx 18rpx;
		border-radius: 999rpx;
		background: var(--teacher-primary-weak);
		color: var(--teacher-primary);
		font-size: 22rpx;
		font-weight: 700;
	}

	.reset-title {
		display: block;
		margin-top: 26rpx;
		font-size: 58rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.reset-desc {
		display: block;
		margin-top: 18rpx;
		font-size: 28rpx;
		line-height: 1.7;
		color: var(--teacher-subtext);
	}

	.reset-card {
		margin-top: 40rpx;
		padding: 32rpx;
	}

	.field-block {
		padding: 24rpx 24rpx 12rpx;
		border-radius: 28rpx;
		background: #f7f9fc;
	}

	.field-block + .field-block {
		margin-top: 20rpx;
	}

	.field-label {
		display: block;
		margin-bottom: 8rpx;
		font-size: 24rpx;
		color: var(--teacher-muted);
	}

	.field-block--code {
		padding-bottom: 22rpx;
	}

	.code-row {
		display: flex;
		align-items: center;
		gap: 18rpx;
	}

	.code-btn {
		min-width: 168rpx;
		height: 72rpx;
		padding: 0 20rpx;
		border-radius: 18rpx;
		background: var(--teacher-primary-weak);
		color: var(--teacher-primary);
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 24rpx;
		font-weight: 700;
		flex-shrink: 0;
	}

	.code-btn--disabled {
		background: #eef2f7;
		color: var(--teacher-muted);
	}

	.reset-tip {
		margin-top: 22rpx;
		padding: 0 6rpx;
		font-size: 24rpx;
		line-height: 1.7;
		color: var(--teacher-subtext);
	}

	.reset-btn {
		height: 96rpx;
		margin-top: 30rpx;
		border-radius: 999rpx;
		background: linear-gradient(135deg, #ff9b57 0%, #ff8440 100%);
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 34rpx;
		font-weight: 700;
		color: #ffffff;
		box-shadow: 0 16rpx 34rpx rgba(255, 140, 66, 0.2);
	}
</style>
