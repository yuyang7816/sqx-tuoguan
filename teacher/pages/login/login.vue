<template>
	<view class="login-page teacher-page">
		<status-bar-spacer />
		<view class="login-topbar">
			<view class="login-topbar__back teacher-card" @click="backToPrev">
				<up-icon name="arrow-left" size="18" color="var(--teacher-text)" />
				<text class="login-topbar__back-text">返回</text>
			</view>
		</view>
		<view class="login-hero">
			<text class="login-kicker">托管教师端</text>
			<text class="login-title">教师工作台登录</text>
			<!-- #ifdef MP-WEIXIN -->
			<text class="login-desc">使用微信授权手机号，一键登录教师账号</text>
			<!-- #endif -->
			<!-- #ifndef MP-WEIXIN -->
			<text class="login-desc">使用手机号与密码登录教师账号</text>
			<!-- #endif -->
		</view>

		<view class="login-card teacher-card">
			<!-- #ifndef MP-WEIXIN -->
			<view class="field-block">
				<text class="field-label">手机号</text>
				<up-input v-model="form.phone" border="none" fontSize="30rpx" type="number" maxlength="11"
					placeholder="请输入登录手机号" clearable />
			</view>
			<view class="field-block">
				<text class="field-label">密码</text>
				<up-input v-model="form.password" type="password" password border="none" fontSize="30rpx"
					placeholder="请输入登录密码" clearable />
			</view>
			<!-- #endif -->

			<view class="agreement-row" @click="agreementChecked = !agreementChecked">
				<up-icon :name="agreementChecked ? 'checkmark-circle-fill' : 'checkmark-circle'" size="20"
					:color="agreementChecked ? 'var(--teacher-primary)' : '#c7cfdd'" />
				<text class="agreement-text">我已阅读并同意</text>
				<text class="agreement-link" @click.stop="openArticle('user')">《用户协议》</text>
				<text class="agreement-text">与</text>
				<text class="agreement-link" @click.stop="openArticle('privacy')">《隐私协议》</text>
			</view>

			<!-- #ifdef MP-WEIXIN -->
			<button
				v-if="agreementChecked"
				class="wx-login-btn"
				open-type="getPhoneNumber"
				:loading="wxLogging"
				:disabled="wxLogging"
				@getphonenumber="handleWxPhoneLogin"
			>微信一键登录</button>
			<view v-else class="wx-login-btn" @click="requireAgreement">微信一键登录</view>
			<!-- #endif -->

			<!-- #ifndef MP-WEIXIN -->
			<view
				class="pwd-login-btn"
				:class="{ 'pwd-login-btn--disabled': pwdLogging }"
				@click="handlePasswordLogin"
			>{{ pwdLogging ? '登录中...' : '登录' }}</view>
			<view class="login-extra" @click="goResetPassword">忘记密码？去重置</view>
			<!-- #endif -->
		</view>
	</view>
</template>

<script setup>
	import { ref } from 'vue';
	import {
		afterLoginRedirect,
		loginByPassword,
		saveLoginInfo,
		wxPhoneLogin
	} from '@/common/auth.js';
	import {
		getErrorMessage,
		isSuccess
	} from '@/common/teacherHostingApi';

	const agreementChecked = ref(false);
	const wxLogging = ref(false);
	const pwdLogging = ref(false);
	const form = ref({
		phone: '',
		password: ''
	});

	const requireAgreement = () => {
		uni.showToast({ title: '请先勾选用户协议与隐私协议', icon: 'none' });
	};

	const handlePasswordLogin = async () => {
		// #ifndef MP-WEIXIN
		if (!agreementChecked.value) {
			requireAgreement();
			return;
		}
		const phone = String(form.value.phone || '').trim();
		const password = String(form.value.password || '');
		if (!/^1\d{10}$/.test(phone)) {
			uni.showToast({ title: '请输入正确的手机号', icon: 'none' });
			return;
		}
		if (!password) {
			uni.showToast({ title: '请输入登录密码', icon: 'none' });
			return;
		}
		if (pwdLogging.value) {
			return;
		}
		pwdLogging.value = true;
		try {
			const res = await loginByPassword({
				phone,
				password,
				roleType: 2,
				loginType: 'password'
			});
			if (!isSuccess(res)) {
				uni.showToast({ title: getErrorMessage(res, '登录失败'), icon: 'none' });
				return;
			}
			saveLoginInfo(res.data || {});
			uni.showToast({ title: '登录成功', icon: 'success' });
			setTimeout(() => {
				afterLoginRedirect();
			}, 300);
		} catch (error) {
			uni.showToast({ title: error?.message || '登录失败', icon: 'none' });
		} finally {
			pwdLogging.value = false;
		}
		// #endif
	};

	const handleWxPhoneLogin = async (event) => {
		// #ifdef MP-WEIXIN
		const detail = event?.detail || {};
		if (detail.errMsg && detail.errMsg.indexOf('ok') === -1) {
			uni.showToast({ title: '需要授权手机号才能微信登录', icon: 'none' });
			return;
		}
		const phoneCode = detail.code;
		if (!phoneCode) {
			uni.showToast({ title: '未获取到手机号授权，请重试', icon: 'none' });
			return;
		}
		if (wxLogging.value) {
			return;
		}
		wxLogging.value = true;
		try {
			const loginRes = await new Promise((resolve, reject) => {
				uni.login({
					provider: 'weixin',
					success: resolve,
					fail: reject
				});
			});
			if (!loginRes?.code) {
				uni.showToast({ title: '微信登录失败，请重试', icon: 'none' });
				return;
			}
			const res = await wxPhoneLogin({
				loginCode: loginRes.code,
				phoneCode,
				roleType: 2
			});
			if (!isSuccess(res)) {
				uni.showToast({ title: getErrorMessage(res, '微信登录失败'), icon: 'none' });
				return;
			}
			saveLoginInfo(res.data || {});
			uni.showToast({ title: '登录成功', icon: 'success' });
			setTimeout(() => {
				afterLoginRedirect();
			}, 300);
		} catch (error) {
			uni.showToast({ title: error?.message || '微信登录失败', icon: 'none' });
		} finally {
			wxLogging.value = false;
		}
		// #endif
	};

	const openArticle = (type) => {
		uni.navigateTo({
			url: `/packageMy/pages/article/index?type=${type}`
		});
	};

	const goResetPassword = () => {
		uni.navigateTo({
			url: '/pages/login/reset-password'
		});
	};

	const backToPrev = () => {
		if (getCurrentPages().length > 1) {
			uni.navigateBack();
			return;
		}
		uni.switchTab({
			url: '/pages/index/index'
		});
	};
</script>

<style lang="scss">
	.login-page {
		min-height: 100vh;
		padding: 24rpx 32rpx 40rpx;
		background: linear-gradient(180deg, #fff8f1 0%, #f6f8fc 340rpx, #f6f8fc 100%);
		padding-bottom: calc(40rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(40rpx + env(safe-area-inset-bottom));
		box-sizing: border-box;
	}

	.login-topbar {
		display: flex;
		align-items: center;
	}

	.login-topbar__back {
		display: inline-flex;
		align-items: center;
		gap: 8rpx;
		padding: 12rpx 16rpx;
		border-radius: 999rpx;
	}

	.login-topbar__back-text {
		font-size: 24rpx;
		font-weight: 600;
		color: var(--teacher-text);
	}

	.login-hero {
		padding: 30rpx 8rpx 0;
	}

	.login-kicker {
		display: inline-flex;
		padding: 10rpx 18rpx;
		border-radius: 999rpx;
		background: var(--teacher-primary-weak);
		color: var(--teacher-primary);
		font-size: 22rpx;
		font-weight: 700;
	}

	.login-title {
		display: block;
		margin-top: 26rpx;
		font-size: 64rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.login-desc {
		display: block;
		margin-top: 18rpx;
		font-size: 28rpx;
		line-height: 1.7;
		color: var(--teacher-subtext);
	}

	.login-card {
		margin-top: 42rpx;
		padding: 32rpx;
	}

	.field-block {
		padding: 8rpx 6rpx 22rpx;
		margin-bottom: 12rpx;
		border-bottom: 1rpx solid var(--teacher-border);
	}

	.field-label {
		display: block;
		margin-bottom: 10rpx;
		font-size: 24rpx;
		color: var(--teacher-muted);
	}

	.agreement-row {
		display: flex;
		align-items: center;
		flex-wrap: wrap;
		gap: 8rpx;
		padding: 18rpx 6rpx 0;
	}

	.agreement-text,
	.agreement-link {
		font-size: 24rpx;
		line-height: 1.7;
	}

	.agreement-text {
		color: var(--teacher-muted);
	}

	.agreement-link {
		color: var(--teacher-primary);
		font-weight: 600;
	}

	.wx-login-btn,
	.pwd-login-btn {
		height: 96rpx;
		margin-top: 34rpx;
		border-radius: 999rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 34rpx;
		font-weight: 700;
		color: #ffffff;
		border: none;
		line-height: 96rpx;
	}

	.wx-login-btn {
		background: #07c160;
	}

	.pwd-login-btn {
		background: linear-gradient(135deg, #ff9a57 0%, #ff8c42 100%);
	}

	.pwd-login-btn--disabled {
		opacity: 0.7;
	}

	.wx-login-btn::after {
		border: none;
	}

	.login-extra {
		margin-top: 28rpx;
		text-align: center;
		font-size: 26rpx;
		color: var(--teacher-muted);
	}
</style>
