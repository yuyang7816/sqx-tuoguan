<template>
	<view class="reset-page teacher-page">
		<teacher-nav title="修改密码" background="#ffffff" />
		<view class="teacher-content reset-content">
			<view class="teacher-card reset-card">
				<view class="reset-kicker">安全校验</view>
				<view class="reset-title">验证码修改密码</view>
				<view class="reset-desc">接口文档提供的是重置密码接口，当前页按登录后验证码修改密码方式接入。</view>
				<view class="field-block">
					<text class="field-label">手机号</text>
					<input :value="form.phone" class="field-input field-input--disabled" disabled />
				</view>
				<view class="field-block field-block--code">
					<text class="field-label">验证码</text>
					<view class="code-row">
						<input v-model="form.verifyCode" class="field-input" type="number" maxlength="6" placeholder="请输入验证码" placeholder-class="field-placeholder" />
						<view class="code-btn" :class="{ 'code-btn--disabled': counting }" @click="sendCode">{{ codeText }}</view>
					</view>
				</view>
				<view class="field-block">
					<text class="field-label">新密码</text>
					<input v-model="form.password" class="field-input" password maxlength="20" placeholder="请输入新密码" placeholder-class="field-placeholder" />
				</view>
				<view class="field-block">
					<text class="field-label">确认密码</text>
					<input v-model="form.confirmPassword" class="field-input" password maxlength="20" placeholder="请再次输入新密码" placeholder-class="field-placeholder" />
				</view>
				<view class="submit-btn" @click="submitForm">确认修改</view>
			</view>
			<login-required-popup />
		</view>
	</view>
</template>

<script setup>
	import { computed, ref } from 'vue';
	import { onShow, onUnload } from '@dcloudio/uni-app';
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import { requireLogin, resetPasswordByCode, sendPhoneCode } from '@/common/auth.js';
	import { getErrorMessage, getRoleProfile, isSuccess } from '@/common/teacherHostingApi';

	const count = ref(0);
	let timer = null;
	const form = ref({
		phone: '',
		verifyCode: '',
		password: '',
		confirmPassword: '',
		roleType: 2
	});
	const counting = computed(() => count.value > 0);
	const codeText = computed(() => count.value > 0 ? `${count.value}s后重试` : '获取验证码');

	function clearTimer() {
		if (timer) {
			clearInterval(timer);
			timer = null;
		}
	}

	function startCountDown() {
		count.value = 60;
		clearTimer();
		timer = setInterval(() => {
			count.value -= 1;
			if (count.value <= 0) {
				clearTimer();
			}
		}, 1000);
	}

	async function loadProfile() {
		if (!requireLogin()) {
			return;
		}
		const res = await getRoleProfile();
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		form.value.phone = res.data && res.data.phone || '';
	}

	onShow(() => {
		loadProfile();
	});

	onUnload(() => {
		clearTimer();
	});

	async function sendCode() {
		if (counting.value) {
			return;
		}
		if (!form.value.phone) {
			uni.showToast({ title: '未获取到手机号', icon: 'none' });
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
	}

	async function submitForm() {
		if (!form.value.verifyCode) {
			uni.showToast({ title: '请输入验证码', icon: 'none' });
			return;
		}
		if (!form.value.password || form.value.password.length < 6) {
			uni.showToast({ title: '新密码至少 6 位', icon: 'none' });
			return;
		}
		if (form.value.password !== form.value.confirmPassword) {
			uni.showToast({ title: '两次输入的密码不一致', icon: 'none' });
			return;
		}
		const res = await resetPasswordByCode({
			phone: form.value.phone,
			verifyCode: form.value.verifyCode,
			password: form.value.password,
			newPassword: form.value.password,
			roleType: 2
		});
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res, '修改密码失败'), icon: 'none' });
			return;
		}
		uni.showToast({ title: '密码修改成功', icon: 'success' });
		setTimeout(() => uni.navigateBack(), 500);
	}
</script>

<style lang="scss">
	.reset-content {
		padding-top: 18rpx;
	}

	.reset-card {
		padding: 32rpx;
	}

	.reset-kicker {
		display: inline-flex;
		padding: 10rpx 18rpx;
		border-radius: 999rpx;
		background: var(--teacher-primary-weak);
		font-size: 22rpx;
		font-weight: 700;
		color: var(--teacher-primary);
	}

	.reset-title {
		margin-top: 24rpx;
		font-size: 44rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.reset-desc {
		margin-top: 14rpx;
		font-size: 26rpx;
		line-height: 1.7;
		color: var(--teacher-subtext);
	}

	.field-block {
		margin-top: 22rpx;
		padding: 24rpx;
		border-radius: 28rpx;
		background: #f7f9fc;
	}

	.field-label {
		display: block;
		margin-bottom: 12rpx;
		font-size: 24rpx;
		color: var(--teacher-muted);
	}

	.field-input {
		width: 100%;
		height: 72rpx;
		font-size: 30rpx;
		color: var(--teacher-text);
		background: transparent;
	}

	.field-input--disabled {
		color: var(--teacher-subtext);
	}

	.field-placeholder {
		color: #b5beca;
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
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 24rpx;
		font-weight: 700;
		color: var(--teacher-primary);
	}

	.code-btn--disabled {
		background: #eef2f7;
		color: var(--teacher-muted);
	}

	.submit-btn {
		height: 88rpx;
		margin-top: 30rpx;
		border-radius: 999rpx;
		background: linear-gradient(135deg, #ff9b57 0%, #ff8440 100%);
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 30rpx;
		font-weight: 700;
		color: #ffffff;
	}
</style>
