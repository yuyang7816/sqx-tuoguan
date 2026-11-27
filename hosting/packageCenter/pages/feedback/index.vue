<template>
	<view class="feedback-page">
		<parent-nav :title="pageTitle" background="#ffffff" />
		<view class="feedback-card">
			<view class="section-title">{{ isComplaint ? '投诉类型' : '反馈类型' }}</view>
			<view class="type-grid">
				<view
					v-for="item in feedbackTypes"
					:key="item"
					class="type-pill"
					:class="{ active: form.type === item }"
					@click="selectType(item)"
				>{{ item }}</view>
			</view>
			<view v-if="needSelectTeacher" class="field-row field-row--picker" @click="pickTeacher">
				<text class="field-label">选择教师</text>
				<view class="picker-box">
					<text class="picker-value" :class="{ 'is-placeholder': !form.targetUserName }">
						{{ form.targetUserName || '请选择要投诉的教师' }}
					</text>
					<up-icon name="arrow-right" size="14" color="#98a2b3" />
				</view>
			</view>
			<view class="section-title section-title--spacer">{{ isComplaint ? '投诉描述' : '问题描述' }}</view>
			<textarea
				v-model="form.content"
				class="feedback-textarea"
				maxlength="300"
				:placeholder="isComplaint ? '请描述投诉相关情况、发生时间与期望处理结果。' : '请描述出现问题的页面、操作步骤和期望结果。'"
			/>
			<view class="field-row">
				<text class="field-label">联系方式</text>
				<input v-model="form.contact" class="field-input" type="text" maxlength="30" placeholder="选填，方便我们回访" />
			</view>
		</view>
		<view class="submit-btn" @click="submitFeedback">{{ isComplaint ? '提交投诉' : '提交反馈' }}</view>
		<login-required-popup />
	</view>
</template>

<script setup>
	import { computed, reactive, ref } from 'vue';
	import { onLoad } from '@dcloudio/uni-app';
	import { requireLogin } from '@/common/auth.js';
	import {
		getErrorMessage,
		getDict,
		getStudents,
		isSuccess,
		normalizeDictItem,
		normalizeStudent,
		submitFeedbackApi
	} from '@/common/hostingApi.js';

	/** 投诉时需要选择教师的类型 */
	const TEACHER_REQUIRED_TYPES = ['教师态度', '教学质量'];

	const category = ref(1);
	const isComplaint = computed(() => Number(category.value) === 2);
	const pageTitle = computed(() => (isComplaint.value ? '服务投诉' : '意见反馈'));
	const defaultFeedbackTypes = ['功能建议', '使用问题', '缴费相关', '其他'];
	const defaultComplaintTypes = ['服务质量', '教师态度', '接送相关', '收费问题', '其他'];
	const form = reactive({
		type: defaultFeedbackTypes[0],
		content: '',
		contact: '',
		targetUserId: '',
		targetUserName: ''
	});
	const feedbackTypes = reactive([...defaultFeedbackTypes]);
	const teacherOptions = ref([]);

	const needSelectTeacher = computed(
		() => isComplaint.value && TEACHER_REQUIRED_TYPES.includes(form.type)
	);

	const clearTeacher = () => {
		form.targetUserId = '';
		form.targetUserName = '';
	};

	const selectType = (item) => {
		form.type = item;
		if (!TEACHER_REQUIRED_TYPES.includes(item)) {
			clearTeacher();
		}
	};

	const loadTypes = async () => {
		const dictType = isComplaint.value ? 'hosting_complaint_type' : 'hosting_feedback_type';
		const defaults = isComplaint.value ? defaultComplaintTypes : defaultFeedbackTypes;
		feedbackTypes.splice(0, feedbackTypes.length, ...defaults);
		form.type = defaults[0];
		clearTeacher();
		const res = await getDict(dictType);
		if (isSuccess(res) && Array.isArray(res.data) && res.data.length) {
			feedbackTypes.splice(0, feedbackTypes.length, ...res.data.map((item) => normalizeDictItem(item).value).filter(Boolean));
			form.type = feedbackTypes[0] || defaults[0];
		}
	};

	const loadTeachers = async () => {
		const res = await getStudents();
		if (!isSuccess(res)) {
			teacherOptions.value = [];
			return;
		}
		const map = new Map();
		(res.data || []).map(normalizeStudent).forEach((student) => {
			const list = student.teachers && student.teachers.length
				? student.teachers
				: (student.teacherUserId && student.teacherName
					? [{ userId: student.teacherUserId, name: student.teacherName }]
					: []);
			list.forEach((teacher) => {
				if (!teacher.userId || !teacher.name) return;
				const key = String(teacher.userId);
				if (!map.has(key)) {
					map.set(key, {
						userId: teacher.userId,
						name: teacher.name
					});
				}
			});
		});
		teacherOptions.value = Array.from(map.values());
	};

	const pickTeacher = () => {
		if (!teacherOptions.value.length) {
			uni.showToast({ title: '暂无可投诉的教师，请先绑定孩子班级', icon: 'none' });
			return;
		}
		uni.showActionSheet({
			itemList: teacherOptions.value.map((item) => item.name),
			success: (res) => {
				const teacher = teacherOptions.value[res.tapIndex];
				if (!teacher) return;
				form.targetUserId = teacher.userId;
				form.targetUserName = teacher.name;
			}
		});
	};

	onLoad((query) => {
		const mode = String((query && (query.category || query.mode)) || '1');
		category.value = mode === '2' || mode === 'complaint' ? 2 : 1;
		loadTypes();
		if (Number(category.value) === 2) {
			loadTeachers();
		}
	});

	async function submitFeedback() {
		if (!requireLogin()) return;
		if (needSelectTeacher.value && !form.targetUserId) {
			uni.showToast({ title: '请选择要投诉的教师', icon: 'none' });
			return;
		}
		if (!form.content.trim()) {
			uni.showToast({ title: isComplaint.value ? '请先填写投诉描述' : '请先填写问题描述', icon: 'none' });
			return;
		}
		const payload = {
			roleType: 1,
			category: category.value,
			type: form.type,
			content: form.content.trim(),
			contact: form.contact.trim()
		};
		if (needSelectTeacher.value && form.targetUserId) {
			payload.targetUserId = form.targetUserId;
			payload.targetUserName = form.targetUserName;
		}
		const res = await submitFeedbackApi(payload);
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		form.content = '';
		form.contact = '';
		clearTeacher();
		uni.showToast({ title: isComplaint.value ? '投诉已提交' : '反馈已提交', icon: 'success' });
	}
</script>

<style lang="scss">
	.feedback-page {
		padding: 24rpx 28rpx calc(120rpx + constant(safe-area-inset-bottom));
		padding: 24rpx 28rpx calc(120rpx + env(safe-area-inset-bottom));
	}

	.feedback-card {
		padding: 30rpx;
		border-radius: 28rpx;
		background: #ffffff;
		box-shadow: 0 12rpx 32rpx rgba(43, 53, 71, 0.05);
	}

	.section-title {
		font-size: 30rpx;
		font-weight: 700;
		color: #273142;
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
		color: #98a2b3;
	}

	.type-pill.active {
		background: #fff4eb;
		color: #ff8d46;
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
		color: #273142;
		box-sizing: border-box;
	}

	.field-row {
		margin-top: 22rpx;
	}

	.field-label {
		display: block;
		margin-bottom: 12rpx;
		font-size: 24rpx;
		color: #98a2b3;
	}

	.field-input {
		width: 100%;
		height: 84rpx;
		padding: 0 22rpx;
		border-radius: 24rpx;
		background: #f7f9fc;
		font-size: 28rpx;
		color: #273142;
		box-sizing: border-box;
	}

	.picker-box {
		display: flex;
		align-items: center;
		justify-content: space-between;
		height: 84rpx;
		padding: 0 22rpx;
		border-radius: 24rpx;
		background: #f7f9fc;
		box-sizing: border-box;
	}

	.picker-value {
		flex: 1;
		font-size: 28rpx;
		color: #273142;
	}

	.picker-value.is-placeholder {
		color: #98a2b3;
	}

	.submit-btn {
		height: 88rpx;
		margin-top: 28rpx;
		border-radius: 999rpx;
		background: linear-gradient(135deg, #ff9d53 0%, #ff7f3b 100%);
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 30rpx;
		font-weight: 700;
		color: #ffffff;
	}
</style>
