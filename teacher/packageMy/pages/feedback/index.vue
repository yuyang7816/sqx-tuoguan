<template>
	<view class="teacher-page">
		<teacher-nav title="意见反馈" background="#ffffff" />
		<view class="teacher-content support-page">
			<view class="teacher-card feedback-card">
				<view class="section-title">反馈类型</view>
				<view class="type-grid">
					<view v-for="item in feedbackTypes" :key="item" class="type-pill" :class="{ 'type-pill--active': form.type === item }" @click="form.type = item">{{ item }}</view>
				</view>
				<view class="section-title section-title--spacer">问题描述</view>
				<textarea v-model="form.content" class="feedback-textarea" maxlength="300" placeholder="请尽量描述出现问题的页面、操作步骤和期望结果，方便我们快速定位。" placeholder-class="feedback-placeholder" />
				<view class="field-row">
					<text class="field-label">联系方式</text>
					<input v-model="form.contact" class="field-input" type="text" maxlength="30" placeholder="选填，方便我们回访" placeholder-class="field-placeholder" />
				</view>
			</view>
			<view class="submit-btn" @click="submitFeedback">提交反馈</view>
		</view>
	</view>
</template>

<script setup>
	import { reactive } from 'vue';
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import { requireLogin } from '@/common/auth.js';
	import { getErrorMessage, getDict, isSuccess, normalizeDictItem, submitFeedbackApi } from '@/common/teacherHostingApi';

	const defaultTypes = ['功能建议', '使用问题', '学员管理', '其他'];
	const form = reactive({
		type: defaultTypes[0],
		content: '',
		contact: ''
	});
	const feedbackTypes = reactive([...defaultTypes]);

	const loadFeedbackTypes = async () => {
		const res = await getDict('hosting_feedback_type');
		if (isSuccess(res) && Array.isArray(res.data) && res.data.length) {
			feedbackTypes.splice(0, feedbackTypes.length, ...res.data.map((item) => normalizeDictItem(item).value).filter(Boolean));
			form.type = feedbackTypes[0] || defaultTypes[0];
		}
	};

	loadFeedbackTypes();

	async function submitFeedback() {
		if (!requireLogin()) return;
		if (!form.content.trim()) {
			uni.showToast({ title: '请先填写问题描述', icon: 'none' });
			return;
		}
		const res = await submitFeedbackApi({
			roleType: 2,
			category: 1,
			type: form.type,
			content: form.content.trim(),
			contact: form.contact.trim()
		});
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		form.content = '';
		form.contact = '';
		uni.showToast({ title: '反馈已提交', icon: 'success' });
	}
</script>

<style lang="scss">
	.support-page {
		display: flex;
		flex-direction: column;
		gap: 22rpx;
		padding-top: 18rpx;
	}

	.feedback-card {
		padding: 30rpx;
	}

	.section-title {
		font-size: 30rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.section-title--spacer {
		margin-top: 28rpx;
	}

	.type-grid {
		display: flex;
		flex-wrap: wrap;
		gap: 18rpx;
		margin-top: 22rpx;
	}

	.type-pill {
		padding: 16rpx 24rpx;
		border-radius: 999rpx;
		background: #f7f9fc;
		font-size: 26rpx;
		color: var(--teacher-muted);
	}

	.type-pill--active {
		background: var(--teacher-primary-weak);
		color: var(--teacher-primary);
		font-weight: 700;
	}

	.feedback-textarea {
		width: 100%;
		min-height: 240rpx;
		margin-top: 22rpx;
		padding: 22rpx;
		border-radius: 24rpx;
		background: #f7f9fc;
		font-size: 28rpx;
		line-height: 1.7;
		color: var(--teacher-text);
	}

	.feedback-placeholder,
	.field-placeholder {
		color: #b5beca;
	}

	.field-row {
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

	.submit-btn {
		height: 88rpx;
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
