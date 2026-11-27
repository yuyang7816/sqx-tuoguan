<template>
	<view class="teacher-page">
		<teacher-nav title="更换关联手机" background="#ffffff" />
		<view class="teacher-content change-phone-page">
			<view class="teacher-card intro-card">
				<view class="intro-card__title">更换绑定手机号</view>
				<view class="intro-card__desc">请输入新手机号并完成短信验证，提交后将立即更新登录账号。</view>
			</view>
			<view class="teacher-card form-card">
				<view class="field-row">
					<text class="field-label">当前手机号</text>
					<input :value="form.currentPhone" class="field-input field-input--disabled" disabled />
				</view>
				<view class="field-row">
					<text class="field-label">新手机号</text>
					<input v-model="form.nextPhone" class="field-input" type="number" maxlength="11" placeholder="请输入新手机号" placeholder-class="field-placeholder" />
				</view>
				<view class="field-row code-row">
					<input v-model="form.verifyCode" class="field-input code-input" type="number" maxlength="6" placeholder="短信验证码" placeholder-class="field-placeholder" />
					<view class="code-btn" @click="sendCode">{{ codeText }}</view>
				</view>
				<view class="submit-btn" @click="submitRequest">确认更换</view>
			</view>
			<login-required-popup />
		</view>
	</view>
</template>

<script setup>
	import { reactive, ref } from 'vue';
	import { onShow, onUnload } from '@dcloudio/uni-app';
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import { requireLogin, sendPhoneCode } from '@/common/auth.js';
	import { changePhoneApi, getErrorMessage, getRoleProfile, isSuccess } from '@/common/teacherHostingApi';

	const form = reactive({
		currentPhone: '',
		nextPhone: '',
		verifyCode: ''
	});
	const countdown = ref(0);
	let timer = null;
	const codeText = ref('获取验证码');

	async function loadProfile() {
		if (!requireLogin()) return;
		const res = await getRoleProfile();
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		form.currentPhone = res.data && res.data.phone || '';
	}

	onShow(() => {
		loadProfile();
	});

	onUnload(() => {
		if (timer) clearInterval(timer);
	});

	async function sendCode() {
		if (countdown.value > 0) return;
		if (!/^1\d{10}$/.test(form.nextPhone)) {
			uni.showToast({ title: '请输入正确的新手机号', icon: 'none' });
			return;
		}
		try {
			await sendPhoneCode({ phone: form.nextPhone, bizCode: 'changePhone', roleType: 2 });
			countdown.value = 60;
			codeText.value = `${countdown.value}s`;
			timer = setInterval(() => {
				countdown.value -= 1;
				codeText.value = countdown.value > 0 ? `${countdown.value}s` : '获取验证码';
				if (countdown.value <= 0) clearInterval(timer);
			}, 1000);
			uni.showToast({ title: '验证码已发送', icon: 'none' });
		} catch (error) {
			uni.showToast({ title: error?.msg || '验证码发送失败', icon: 'none' });
		}
	}

	async function submitRequest() {
		if (!requireLogin()) return;
		if (!/^1\d{10}$/.test(form.nextPhone)) {
			uni.showToast({ title: '请输入正确的新手机号', icon: 'none' });
			return;
		}
		if (!form.verifyCode.trim()) {
			uni.showToast({ title: '请输入验证码', icon: 'none' });
			return;
		}
		const res = await changePhoneApi({
			roleType: 2,
			phone: form.nextPhone,
			verifyCode: form.verifyCode.trim()
		});
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		uni.showToast({ title: '手机号已更换', icon: 'success' });
		setTimeout(() => uni.navigateBack(), 600);
	}
</script>

<style lang="scss">
	.change-phone-page {
		display: flex;
		flex-direction: column;
		gap: 22rpx;
		padding-top: 18rpx;
	}

	.intro-card,
	.form-card {
		padding: 30rpx;
	}

	.intro-card__title {
		font-size: 32rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.intro-card__desc {
		margin-top: 14rpx;
		font-size: 26rpx;
		line-height: 1.8;
		color: var(--teacher-subtext);
	}

	.field-row + .field-row {
		margin-top: 22rpx;
	}

	.field-label {
		display: block;
		margin-bottom: 12rpx;
		font-size: 24rpx;
		color: var(--teacher-muted);
	}

	.field-input {
		width: 100%;
		height: 84rpx;
		padding: 0 22rpx;
		border-radius: 24rpx;
		background: #f7f9fc;
		font-size: 28rpx;
		color: var(--teacher-text);
	}

	.field-input--disabled {
		color: var(--teacher-subtext);
	}

	.code-row {
		display: flex;
		gap: 16rpx;
		align-items: center;
	}

	.code-input {
		flex: 1;
	}

	.code-btn,
	.submit-btn {
		display: flex;
		align-items: center;
		justify-content: center;
		border-radius: 999rpx;
		font-weight: 700;
	}

	.code-btn {
		min-width: 200rpx;
		height: 84rpx;
		background: #fff4eb;
		color: var(--teacher-primary);
		font-size: 24rpx;
	}

	.submit-btn {
		height: 88rpx;
		margin-top: 30rpx;
		background: linear-gradient(135deg, #ff9b57 0%, #ff8440 100%);
		font-size: 30rpx;
		color: #ffffff;
	}

	.field-placeholder {
		color: #b5beca;
	}
</style>
