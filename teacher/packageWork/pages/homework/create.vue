<template>
	<view class="teacher-page">
		<teacher-nav :title="pageTitle" background="#ffffff" />
		<view class="teacher-content form-page">
			<view class="teacher-grid-2">
				<view class="teacher-card field-card" @click="openClassPicker">
					<view class="teacher-desc">目标班级</view>
					<view class="field-card__value">{{ selectedClassName || '请选择班级' }} <up-icon name="arrow-down" size="14" color="#94A3B8" /></view>
				</view>
				<view class="teacher-card field-card" @click="openDatePicker">
					<view class="teacher-desc">截止日期</view>
					<view class="field-card__value">{{ deadlineText }} <up-icon name="calendar" size="16" color="#94A3B8" />
					</view>
				</view>
			</view>

			<view class="teacher-card field-card full-card">
				<view class="teacher-desc">作业标题</view>
				<input v-model="title" class="time-input" placeholder="请输入作业标题" />
			</view>

			<view class="teacher-card picker-cell" @click="openSubjectPicker">
				<view class="picker-cell__body">
					<view class="picker-cell__label">科目</view>
					<view class="picker-cell__value">{{ subject || '请选择' }}</view>
				</view>
				<up-icon name="arrow-down" size="14" color="#98A2B3" />
			</view>

			<view class="teacher-card block-card">
				<view class="field-title">作业内容</view>
				<textarea v-model="content" class="content-area" placeholder="请输入作业具体要求..." maxlength="300"></textarea>
				<view class="photo-entry" @click="choosePhotos">
					<up-icon name="camera" size="20" color="#64748B" />
					{{ attachmentList.length ? `已上传 ${attachmentList.length} 张` : '拍照录入' }}
				</view>
				<view v-if="attachmentList.length" class="photo-preview-row">
					<view v-for="(url, index) in attachmentList" :key="url" class="photo-preview-item">
						<image class="photo-preview-item__img" :src="url" mode="aspectFill" />
						<view class="photo-preview-item__remove" @click.stop="removePhoto(index)">×</view>
					</view>
				</view>
			</view>

			<view class="teacher-card block-card">
				<view class="field-title">布置学员</view>
				<text class="student-tip">不选择则默认全班；选择后仅指定学员可见</text>
				<view class="student-tags">
					<view v-for="item in selectedStudentLabels" :key="item.id" class="student-tag">
						<text>{{ item.name || '--' }}</text>
						<text class="student-tag__close" @click.stop="removeStudent(item.id)">×</text>
					</view>
					<view class="student-tag student-tag--ghost" @click="openStudentPicker">+ 选择学员</view>
				</view>
			</view>

			<view class="teacher-card field-card full-card">
				<view class="teacher-desc">预计用时 (分钟)</view>
				<input v-model="time" class="time-input" type="number" placeholder="请输入预计用时" />
			</view>
			<up-datetime-picker v-model="pickerValue" :show="showDatePicker" mode="datetime" @confirm="handleDateConfirm"
				@cancel="showDatePicker = false" @close="showDatePicker = false"></up-datetime-picker>
			<up-picker :show="showClassPicker" :columns="classPickerColumns" keyName="label" @confirm="handleClassConfirm"
				@cancel="showClassPicker = false" @close="showClassPicker = false" />
			<up-picker :show="showSubjectPicker" :columns="subjectPickerColumns" keyName="label"
				@confirm="handleSubjectConfirm" @cancel="showSubjectPicker = false" @close="showSubjectPicker = false" />
			<up-picker :show="showStudentPicker" :columns="studentPickerColumns" keyName="label"
				@confirm="handleStudentConfirm" @cancel="showStudentPicker = false" @close="showStudentPicker = false" />
			<login-required-popup />
		</view>
		<view class="teacher-bottom-bar action-row">
			<up-button shape="circle" :customStyle="ghostBtn" :loading="submitting" @click="submitHomework(true)">存草稿</up-button>
			<up-button type="primary" shape="circle" :customStyle="primaryBtn" :loading="submitting" @click="submitHomework(false)">发布作业</up-button>
		</view>
	</view>
</template>

<script setup>
	import { computed, getCurrentInstance, ref } from 'vue';
	import { onLoad } from '@dcloudio/uni-app';
	import config from '@/common/config.js';
	import { requireLogin } from '@/common/auth.js';
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import { createHomework, getErrorMessage, getSelectedClassId, isSuccess, loadHostingConfigNames, loadTeacherStudentOptions, updateHomework } from '@/common/teacherHostingApi';
	import { formatDateTime, formatHomeworkDeadline, resolvePickerTimestamp, toTimestamp } from '@/common/dateUtil.js';

	const { proxy } = getCurrentInstance();

	const homeworkId = ref('');
	const submitting = ref(false);
	const subjects = ref([]);
	const subject = ref('');
	const showSubjectPicker = ref(false);
	const title = ref('');
	const content = ref('');
	const time = ref('');
	const classOptions = ref([]);
	const selectedClassId = ref('');
	const attachmentList = ref([]);
	const uploading = ref(false);
	const studentOptions = ref([]);
	const selectedStudentIds = ref([]);
	const showStudentPicker = ref(false);
	const today = new Date();
	const defaultDeadline = new Date(today.getFullYear(), today.getMonth(), today.getDate(), 20, 0, 0);
	if (defaultDeadline.getTime() <= today.getTime()) {
		defaultDeadline.setDate(defaultDeadline.getDate() + 1);
	}
	const pickerValue = ref(defaultDeadline.getTime());
	const showDatePicker = ref(false);
	const showClassPicker = ref(false);
	const ghostBtn = { background: '#FFFFFF', color: '#64748B', border: '2rpx solid #E6EAF2', flex: 1, height: '88rpx' };
	const primaryBtn = { background: 'var(--teacher-primary)', border: 'none', flex: 1, height: '88rpx', boxShadow: '0 16rpx 28rpx rgba(255,140,66,0.22)' };

	const pageTitle = computed(() => (homeworkId.value ? '编辑作业' : '发布新作业'));
	const deadlineText = computed(() => formatHomeworkDeadline(pickerValue.value));

	const selectedClassName = computed(() => {
		const target = classOptions.value.find((item) => `${item.classId}` === `${selectedClassId.value}`);
		return target ? target.label : '';
	});

	const classPickerColumns = computed(() => [classOptions.value]);

	const subjectPickerColumns = computed(() => [
		subjects.value.map((name) => ({ label: name, value: name }))
	]);

	const selectedStudentLabels = computed(() => selectedStudentIds.value.map((id) => {
		const target = studentOptions.value.find((item) => `${item.id}` === `${id}`);
		return { id, name: target ? target.name : `学员${id}` };
	}));

	const studentPickerColumns = computed(() => {
		const available = studentOptions.value.filter((item) => !selectedStudentIds.value.includes(item.id));
		return [available.map((item) => ({ label: item.name || '--', value: item.id }))];
	});

	const openDatePicker = () => {
		showDatePicker.value = true;
	};

	const handleDateConfirm = (event) => {
		const timestamp = resolvePickerTimestamp(event);
		if (timestamp == null) {
			return;
		}
		pickerValue.value = timestamp;
		showDatePicker.value = false;
	};

	function toast(titleText) {
		uni.showToast({
			title: titleText,
			icon: 'none'
		});
	}

	function flattenClassOptions(groups = []) {
		const options = [];
		groups.forEach((group) => {
			(group.classes || []).forEach((item) => {
				const classId = item.classId || item.id || '';
				const className = item.className || item.name || '未命名班级';
				const gradeName = item.gradeName || group.gradeName || '';
				options.push({
					classId,
					label: gradeName ? `${gradeName} · ${className}` : className,
					current: !!item.current
				});
			});
		});
		return options;
	}

	async function loadClasses() {
		const res = await proxy.$http.getT('/app/hosting/teacher/home/class/list', {});
		if (!isSuccess(res)) {
			toast(getErrorMessage(res, '获取班级列表失败'));
			return;
		}
		classOptions.value = flattenClassOptions(res.data || []);
		const storedClassId = getSelectedClassId();
		const current = classOptions.value.find((item) => item.current) || classOptions.value.find((item) => `${item.classId}` === `${storedClassId}`);
		if (current) {
			selectedClassId.value = current.classId;
		} else if (classOptions.value.length) {
			selectedClassId.value = classOptions.value[0].classId;
		}
	}

	function openClassPicker() {
		if (!classOptions.value.length) {
			toast('暂无可选班级');
			return;
		}
		showClassPicker.value = true;
	}

	function handleClassConfirm({ value }) {
		const item = (value || [])[0];
		if (item && item.classId) {
			selectedClassId.value = item.classId;
			selectedStudentIds.value = [];
			loadStudents();
		}
		showClassPicker.value = false;
	}

	async function loadStudents() {
		if (!selectedClassId.value) {
			studentOptions.value = [];
			return;
		}
		try {
			studentOptions.value = await loadTeacherStudentOptions({
				classId: selectedClassId.value
			});
		} catch (error) {
			studentOptions.value = [];
		}
	}

	function openStudentPicker() {
		if (!studentOptions.value.length) {
			toast('当前班级暂无可选学员');
			return;
		}
		if (!studentPickerColumns.value[0].length) {
			toast('已选择全部可选学员');
			return;
		}
		showStudentPicker.value = true;
	}

	function handleStudentConfirm({ value }) {
		const item = (value || [])[0];
		if (item && item.value && !selectedStudentIds.value.includes(item.value)) {
			selectedStudentIds.value = [...selectedStudentIds.value, item.value];
		}
		showStudentPicker.value = false;
	}

	function removeStudent(id) {
		selectedStudentIds.value = selectedStudentIds.value.filter((item) => `${item}` !== `${id}`);
	}

	function resolveUploadUrl(data) {
		if (!data) {
			return '';
		}
		if (typeof data === 'string') {
			return data.replace(/\\/g, '/').trim();
		}
		return (data.fileUrl || data.url || data.src || data.fullPath || data.path || '').replace(/\\/g, '/').trim();
	}

	function uploadPhoto(filePath, file) {
		return new Promise((resolve, reject) => {
			uni.uploadFile({
				url: `${config.APIHOST}/file/upload`,
				filePath,
				name: 'file',
				header: {
					token: uni.getStorageSync('token') || ''
				},
				success: async (res) => {
					let data;
					try {
						data = JSON.parse(res.data || '{}');
					} catch (error) {
						reject(new Error('上传响应解析失败'));
						return;
					}
					if (!isSuccess(data)) {
						reject(new Error(getErrorMessage(data, '图片上传失败')));
						return;
					}
					const fileUrl = resolveUploadUrl(data.data);
					if (!fileUrl) {
						reject(new Error('未获取到照片地址'));
						return;
					}
					try {
						await proxy.$http.postJson('/app/hosting/common/file/record', {
							bizType: 'homework_attachment',
							fileName: file?.name || filePath.split('/').pop() || `homework_${Date.now()}.jpg`,
							fileUrl,
							fileType: file?.type || 'image/jpeg',
							fileSize: file?.size || 0
						});
					} catch (error) {}
					resolve(fileUrl);
				},
				fail: () => reject(new Error('图片上传失败'))
			});
		});
	}

	function choosePhotos() {
		if (!requireLogin() || uploading.value) {
			return;
		}
		uni.chooseImage({
			count: 9 - attachmentList.value.length,
			sizeType: ['compressed'],
			sourceType: ['camera', 'album'],
			success: async (res) => {
				const filePaths = res.tempFilePaths || [];
				if (!filePaths.length) {
					return;
				}
				uploading.value = true;
				try {
					for (let index = 0; index < filePaths.length; index += 1) {
						const file = res.tempFiles && res.tempFiles[index];
						const fileUrl = await uploadPhoto(filePaths[index], file);
						attachmentList.value.push(fileUrl);
					}
				} catch (error) {
					toast(error.message || '图片上传失败');
				} finally {
					uploading.value = false;
				}
			}
		});
	}

	function removePhoto(index) {
		attachmentList.value.splice(index, 1);
	}

	function buildPayload(saveDraft) {
		const deadline = saveDraft && !pickerValue.value
			? null
			: `${formatDateTime(pickerValue.value)}:00`;
		return {
			classId: selectedClassId.value,
			subject: subject.value,
			title: title.value.trim(),
			description: content.value.trim(),
			attachmentUrls: attachmentList.value.join(','),
			deadline,
			allowLateSubmit: 0,
			studentIds: [...selectedStudentIds.value],
			saveDraft
		};
	}

	async function submitHomework(saveDraft = false) {
		if (!requireLogin() || submitting.value) {
			return;
		}
		if (!selectedClassId.value) {
			toast('请选择目标班级');
			return;
		}
		if (!title.value.trim()) {
			toast('请输入作业标题');
			return;
		}
		if (!subject.value) {
			toast('请选择科目');
			return;
		}
		if (!saveDraft && !content.value.trim()) {
			toast('请输入作业内容');
			return;
		}
		submitting.value = true;
		try {
			const payload = buildPayload(saveDraft);
			const res = homeworkId.value
				? await updateHomework({ ...payload, homeworkId: homeworkId.value })
				: await createHomework(payload);
			if (!isSuccess(res)) {
				uni.showToast({ title: getErrorMessage(res), icon: 'none' });
				return;
			}
			uni.showToast({
				title: saveDraft ? '草稿已保存' : (homeworkId.value ? '作业已更新' : '作业已发布'),
				icon: 'success'
			});
			setTimeout(() => {
				uni.navigateBack();
			}, 500);
		} finally {
			submitting.value = false;
		}
	}

	async function loadHomeworkDetail(id) {
		const res = await proxy.$http.postJson('/app/hosting/teacher/homework/meta', { homeworkId: id });
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		const data = res.data || {};
		title.value = data.title || title.value;
		content.value = data.description || data.content || content.value;
		subject.value = data.subject || subject.value;
		if (data.classId) {
			selectedClassId.value = data.classId;
			await loadStudents();
		}
		if (data.deadline) {
			pickerValue.value = toTimestamp(data.deadline);
		}
		if (data.attachmentUrls) {
			attachmentList.value = String(data.attachmentUrls).split(',').map((item) => item.trim()).filter(Boolean);
		}
		selectedStudentIds.value = (data.studentIds || []).filter(Boolean);
	}

	async function loadSubjects() {
		const names = await loadHostingConfigNames('subject');
		subjects.value = names;
		if (!subject.value && names.length) {
			subject.value = names[0];
		} else if (subject.value && names.length && !names.includes(subject.value)) {
			subjects.value = [subject.value, ...names];
		}
	}

	function openSubjectPicker() {
		if (!subjects.value.length) {
			toast('暂无科目配置，请先在管理端「配置管理-科目配置」中添加');
			return;
		}
		showSubjectPicker.value = true;
	}

	function handleSubjectConfirm({ value }) {
		const item = (value || [])[0];
		if (item && item.value) {
			subject.value = item.value;
		}
		showSubjectPicker.value = false;
	}

	onLoad(async (options) => {
		if (!requireLogin()) {
			return;
		}
		await loadSubjects();
		await loadClasses();
		await loadStudents();
		if (options.homeworkId) {
			homeworkId.value = options.homeworkId;
			await loadHomeworkDetail(options.homeworkId);
			if (subject.value && subjects.value.length && !subjects.value.includes(subject.value)) {
				subjects.value = [subject.value, ...subjects.value];
			}
		}
	});
</script>

<style lang="scss">
	.form-page {
		display: flex;
		flex-direction: column;
		gap: 22rpx;
	}

	.field-card {
		padding: 26rpx;
		border: 2rpx solid rgba(255, 255, 255, 0.7);
	}

	.field-card__value {
		margin-top: 14rpx;
		font-size: 32rpx;
		font-weight: 600;
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.block-card {
		padding: 28rpx;
		position: relative;
		border: 2rpx solid rgba(255, 255, 255, 0.72);
	}

	.picker-cell {
		padding: 22rpx 26rpx;
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 12rpx;
		border: 2rpx solid rgba(255, 255, 255, 0.72);
	}

	.picker-cell__label {
		font-size: 22rpx;
		color: #98a2b3;
	}

	.picker-cell__value {
		margin-top: 8rpx;
		font-size: 28rpx;
		font-weight: 600;
		color: #1f2937;
	}

	.student-tip {
		display: block;
		margin-top: 10rpx;
		font-size: 24rpx;
		color: #98a2b3;
	}

	.student-tags {
		display: flex;
		flex-wrap: wrap;
		gap: 12rpx;
		margin-top: 20rpx;
	}

	.student-tag {
		display: inline-flex;
		align-items: center;
		gap: 8rpx;
		padding: 10rpx 18rpx;
		border-radius: 999rpx;
		background: #fff7ed;
		color: var(--teacher-primary);
		font-size: 24rpx;
	}

	.student-tag--ghost {
		border: 2rpx dashed #ffc9a8;
		background: #fff;
	}

	.student-tag__close {
		font-size: 28rpx;
		line-height: 1;
	}

	.content-area {
		min-height: 240rpx;
		margin-top: 24rpx;
		font-size: 28rpx;
		background: #fbfcff;
		border-radius: 26rpx;
		padding: 24rpx;
		line-height: 1.7;
	}

	.photo-entry {
		margin-top: 18rpx;
		background: #F5F7FB;
		border-radius: 24rpx;
		text-align: center;
		padding: 26rpx 0;
		color: #64748B;
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 10rpx;
	}

	.photo-preview-row {
		display: flex;
		flex-wrap: wrap;
		gap: 16rpx;
		margin-top: 18rpx;
	}

	.photo-preview-item {
		position: relative;
		width: 148rpx;
		height: 148rpx;
		border-radius: 18rpx;
		overflow: hidden;
	}

	.photo-preview-item__img {
		width: 100%;
		height: 100%;
	}

	.photo-preview-item__remove {
		position: absolute;
		top: 8rpx;
		right: 8rpx;
		width: 36rpx;
		height: 36rpx;
		border-radius: 50%;
		background: rgba(0, 0, 0, 0.45);
		color: #fff;
		font-size: 28rpx;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.time-input {
		width: 100%;
		height: 72rpx;
		margin-top: 16rpx;
		font-size: 32rpx;
		font-weight: 600;
		color: #1f2937;
	}

	.full-card {
		// width: 100%;
	}

	.action-row {
		display: flex;
		gap: 16rpx;
	}
</style>
