<template>
	<view class="teacher-page">
		<teacher-nav :title="pageTitle" background="#ffffff" />

		<view class="teacher-content error-add-page">
			<view class="section-label">错题图片</view>
			<view class="image-upload-row">
				<view v-for="(item, index) in imageList" :key="item" class="image-thumb">
					<image class="image-thumb__img" :src="item" mode="aspectFill" @click="previewImage(index)" />
					<text class="image-thumb__close" @click.stop="removeImage(index)">×</text>
				</view>
				<view class="image-add" @click="chooseImages">
					<text class="image-add__plus">+</text>
					<text class="image-add__text">拍照/上传</text>
				</view>
			</view>
			<view v-if="imageList.length" class="ocr-row">
				<up-button size="small" shape="circle" :loading="ocrLoading" :customStyle="ocrBtn" @click="() => runOcr()">识别题目</up-button>
			</view>

			<view class="section-label">题目内容 (可编辑)</view>
			<view class="teacher-card result-card">
				<textarea v-model="form.title" class="result-card__input" placeholder="请输入错题内容" maxlength="500" />
			</view>

			<view class="picker-grid">
				<view v-for="item in fieldConfigs" :key="item.fieldKey" class="picker-cell teacher-card"
					@click="openPicker(item.fieldKey)">
					<view class="picker-cell__body">
						<view class="picker-cell__label">{{ item.label }}</view>
						<view class="picker-cell__value">{{ fieldValues[item.fieldKey] || '请选择' }}</view>
					</view>
					<up-icon name="arrow-down" size="14" color="#98A2B3" />
				</view>
			</view>

			<view class="student-section">
				<view class="section-label section-label--student">选择学生 (已选择 {{ selectedStudentIds.length }} 人)</view>
				<view class="student-tags">
					<view v-for="item in selectedStudentLabels" :key="item.id" class="student-tag">
						<text>{{ item.name || '--' }}</text>
						<text class="student-tag__close" @click.stop="removeStudent(item.id)">×</text>
					</view>
					<view class="student-tag student-tag--ghost" @click="openStudentPicker">+ 选择学生</view>
				</view>
			</view>
		</view>

		<up-picker :show="pickerVisible" :columns="pickerColumns" keyName="label" @confirm="handlePickerConfirm"
			@cancel="pickerVisible = false" @close="pickerVisible = false" />
		<up-picker :show="studentPickerVisible" :columns="studentPickerColumns" keyName="label"
			@confirm="handleStudentConfirm" @cancel="studentPickerVisible = false" @close="studentPickerVisible = false" />

		<view class="teacher-bottom-bar action-bar">
			<up-button shape="circle" :customStyle="confirmBtn" :loading="submitting" @click="handleSubmit">确认添加</up-button>
		</view>
		<login-required-popup />
	</view>
</template>

<script setup>
import { computed, getCurrentInstance, ref } from 'vue';
import { onLoad } from '@dcloudio/uni-app';
import config from '@/common/config.js';
import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
import { requireLogin } from '@/common/auth.js';
import {
	getSelectedClassId,
	isSuccess,
	loadErrorBookFieldConfigs,
	loadTeacherStudentOptions,
	ocrWrongQuestion,
	updateWrongQuestion
} from '@/common/teacherHostingApi';

const { proxy } = getCurrentInstance();
const pageTitle = ref('添加错题');
const editId = ref('');
const submitting = ref(false);
const ocrLoading = ref(false);
const ocrSource = ref('manual');
const imageList = ref([]);
const studentOptions = ref([]);

const form = ref({
	title: '',
	correctAnswer: '',
	analysis: '',
	imageUrls: ''
});
const fieldConfigs = ref([]);
const fieldValues = ref({});

const selectedStudentIds = ref([]);
const selectedStudentLabels = computed(() => selectedStudentIds.value.map((id) => {
	const target = studentOptions.value.find((item) => `${item.id}` === `${id}`);
	return { id, name: target ? target.name : `学员${id}` };
}));

const pickerVisible = ref(false);
const studentPickerVisible = ref(false);
const activeField = ref('');

const pickerColumns = computed(() => {
	const field = fieldConfigs.value.find((item) => item.fieldKey === activeField.value);
	const options = (field && field.options) || [];
	return [options.map((item) => ({ label: item.value, value: item.value }))];
});

const studentPickerColumns = computed(() => {
	const available = studentOptions.value.filter((item) => !selectedStudentIds.value.includes(item.id));
	return [available.map((item) => ({ label: item.name || '--', value: item.id }))];
});

const confirmBtn = {
	background: '#FFFFFF',
	color: 'var(--teacher-primary)',
	border: '2rpx solid #FFC8A5',
	flex: 1,
	height: '88rpx',
	fontSize: '30rpx',
	fontWeight: '600'
};

const ocrBtn = {
	background: '#FFF7ED',
	color: 'var(--teacher-primary)',
	border: '2rpx solid #FFC9A8'
};

function syncImageUrls() {
	form.value.imageUrls = imageList.value.join(',');
}

function previewImage(current) {
	if (!imageList.value.length) return;
	uni.previewImage({ current: imageList.value[current], urls: imageList.value });
}

function removeImage(index) {
	imageList.value.splice(index, 1);
	syncImageUrls();
}

function resolveUploadUrl(data) {
	if (!data) return '';
	if (typeof data === 'string') return data.replace(/\\/g, '/').trim();
	return (data.fileUrl || data.url || data.src || data.fullPath || data.path || '').replace(/\\/g, '/').trim();
}

function uploadFile(filePath, file) {
	return new Promise((resolve, reject) => {
		uni.uploadFile({
			url: `${config.APIHOST}/file/upload`,
			filePath,
			name: 'file',
			header: { token: uni.getStorageSync('token') || '' },
			success: async (res) => {
				let data;
				try {
					data = JSON.parse(res.data || '{}');
				} catch (error) {
					reject(new Error('上传响应解析失败'));
					return;
				}
				if (!isSuccess(data)) {
					reject(new Error((data && data.msg) || '文件上传失败'));
					return;
				}
				const fileUrl = resolveUploadUrl(data.data);
				if (!fileUrl) {
					reject(new Error('未获取到文件地址'));
					return;
				}
				try {
					await proxy.$http.postJson('/app/hosting/common/file/record', {
						bizType: 'errorbook_image',
						fileName: file?.name || filePath.split('/').pop() || `error_${Date.now()}`,
						fileUrl,
						fileType: file?.type || 'image/jpeg',
						fileSize: file?.size || 0
					});
				} catch (error) {}
				resolve(fileUrl);
			},
			fail: () => reject(new Error('文件上传失败'))
		});
	});
}

function chooseImages() {
	if (!requireLogin()) return;
	uni.chooseImage({
		count: 3,
		sizeType: ['compressed'],
		sourceType: ['album', 'camera'],
		success: async (res) => {
			const filePaths = res.tempFilePaths || [];
			uni.showLoading({ title: '上传中...' });
			try {
				for (let i = 0; i < filePaths.length; i++) {
					const file = res.tempFiles && res.tempFiles[i];
					const fileUrl = await uploadFile(filePaths[i], file);
					if (!imageList.value.includes(fileUrl)) {
						imageList.value.push(fileUrl);
					}
				}
				syncImageUrls();
			} catch (error) {
				uni.showToast({ title: error.message || '图片上传失败', icon: 'none' });
			} finally {
				uni.hideLoading();
			}
		}
	});
}

async function runOcr(imageUrl) {
	const targetUrl = typeof imageUrl === 'string' && imageUrl ? imageUrl : imageList.value[0];
	if (!targetUrl) {
		uni.showToast({ title: '请先上传错题图片', icon: 'none' });
		return;
	}
	ocrLoading.value = true;
	try {
		const res = await ocrWrongQuestion(targetUrl);
		if (!isSuccess(res)) {
			uni.showToast({ title: (res && res.msg) || '识别失败', icon: 'none' });
			return;
		}
		const data = res.data || {};
		if (data.title) {
			form.value.title = data.title;
		}
		ocrSource.value = 'ocr';
		uni.showToast({ title: '识别完成', icon: 'success' });
	} catch (error) {
		uni.showToast({ title: '识别异常，请稍后重试', icon: 'none' });
	} finally {
		ocrLoading.value = false;
	}
}

/** 加载错题动态字段配置（选项以管理端配置为准） */
async function loadFieldConfigs() {
	fieldConfigs.value = await loadErrorBookFieldConfigs();
}

function applyFieldValues(values = {}) {
	const nextValues = { ...fieldValues.value };
	fieldConfigs.value.forEach((field) => {
		if (values[field.fieldKey] !== undefined && values[field.fieldKey] !== null) {
			nextValues[field.fieldKey] = values[field.fieldKey];
		}
	});
	fieldValues.value = nextValues;
}

function buildLegacyFieldPayload() {
	const payload = { ...fieldValues.value };
	const legacyMap = {
		subject: payload.subject,
		grade: payload.grade,
		question_type: payload.question_type,
		knowledge_point: payload.knowledge_point,
		wrong_reason: payload.wrong_reason,
		source: payload.source
	};
	return {
		subject: legacyMap.subject || '',
		grade: legacyMap.grade || '',
		questionType: legacyMap.question_type || '',
		knowledgePoint: legacyMap.knowledge_point || '',
		wrongReason: legacyMap.wrong_reason || '',
		source: legacyMap.source || '',
		fieldValues: payload
	};
}

/** 加载可选学员列表 */
async function loadStudents() {
	try {
		studentOptions.value = await loadTeacherStudentOptions({
			classId: getSelectedClassId()
		});
	} catch (error) {
		studentOptions.value = [];
	}
}

function preselectStudent(studentId) {
	if (!studentId) {
		return;
	}
	if (!selectedStudentIds.value.includes(studentId)) {
		selectedStudentIds.value.push(studentId);
	}
}

/** 编辑模式加载详情 */
async function loadDetail(id) {
	const res = await proxy.$http.getT('/app/hosting/teacher/errorbook/detail', { id });
	if (!res || res.code !== 0) {
		uni.showToast({ title: (res && res.msg) || '加载失败', icon: 'none' });
		return;
	}
	const data = res.data || {};
	form.value = {
		title: data.title || '',
		correctAnswer: data.correctAnswer || '',
		analysis: data.analysis || '',
		imageUrls: data.imageUrls || ''
	};
	applyFieldValues(data.fieldValues || {
		subject: data.subject,
		grade: data.grade,
		question_type: data.questionType,
		knowledge_point: data.knowledgePoint,
		wrong_reason: data.wrongReason,
		source: data.source
	});
	imageList.value = (data.imageUrls || '').split(',').map((item) => item.trim()).filter(Boolean);
	ocrSource.value = data.ocrSource || 'manual';
	selectedStudentIds.value = (data.students || []).map((item) => item.studentId || item.id).filter(Boolean);
}

function openPicker(field) {
	activeField.value = field;
	pickerVisible.value = true;
}

function handlePickerConfirm(e) {
	const selected = e.value && e.value[0];
	if (selected && activeField.value) {
		fieldValues.value = {
			...fieldValues.value,
			[activeField.value]: selected.value
		};
	}
	pickerVisible.value = false;
}

async function openStudentPicker() {
	await loadStudents();
	if (!studentOptions.value.length) {
		uni.showToast({ title: '当前暂无可选学员，请先确认班级下已添加学生', icon: 'none' });
		return;
	}
	if (!studentPickerColumns.value[0].length) {
		uni.showToast({ title: '已选择全部可选学员', icon: 'none' });
		return;
	}
	studentPickerVisible.value = true;
}

function handleStudentConfirm(e) {
	const selected = e.value && e.value[0];
	if (selected && selected.value && !selectedStudentIds.value.includes(selected.value)) {
		selectedStudentIds.value.push(selected.value);
	}
	studentPickerVisible.value = false;
}

function removeStudent(id) {
	selectedStudentIds.value = selectedStudentIds.value.filter((item) => `${item}` !== `${id}`);
}

/** 提交错题保存 */
async function handleSubmit() {
	if (!requireLogin()) return;
	if (!form.value.title || !form.value.title.trim()) {
		uni.showToast({ title: '请输入题目内容', icon: 'none' });
		return;
	}
	syncImageUrls();
	submitting.value = true;
	try {
		const payload = {
			...form.value,
			...buildLegacyFieldPayload(),
			studentIds: selectedStudentIds.value,
			ocrSource: ocrSource.value
		};
		let res;
		if (editId.value) {
			res = await updateWrongQuestion({ ...payload, id: editId.value });
		} else {
			res = await proxy.$http.postJson('/app/hosting/teacher/errorbook/save', payload);
		}
		if (!res || res.code !== 0) {
			uni.showToast({ title: (res && res.msg) || '保存失败', icon: 'none' });
			return;
		}
		uni.showToast({ title: '保存成功', icon: 'success' });
		setTimeout(() => uni.navigateBack(), 800);
	} catch (error) {
		uni.showToast({ title: '网络异常，请稍后重试', icon: 'none' });
	} finally {
		submitting.value = false;
	}
}

onLoad(async (options) => {
	if (!requireLogin()) return;
	await loadFieldConfigs();
	await loadStudents();
	if (options.id) {
		editId.value = options.id;
		pageTitle.value = '编辑错题';
		await loadDetail(options.id);
	}
	if (options.imageUrl) {
		const url = decodeURIComponent(options.imageUrl);
		if (url && !imageList.value.includes(url)) {
			imageList.value.push(url);
			syncImageUrls();
			await runOcr(url);
		}
	}
	if (options.studentId) {
		preselectStudent(Number(options.studentId) || options.studentId);
	}
});
</script>

<style lang="scss">
.error-add-page { padding-top: 8rpx; }
.image-upload-row { display: flex; flex-wrap: wrap; gap: 16rpx; margin-bottom: 12rpx; }
.image-thumb, .image-add { width: 160rpx; height: 160rpx; border-radius: 20rpx; position: relative; overflow: hidden; }
.image-thumb__img { width: 100%; height: 100%; }
.image-thumb__close { position: absolute; top: 6rpx; right: 10rpx; width: 36rpx; height: 36rpx; border-radius: 50%; background: rgba(0,0,0,0.45); color: #fff; text-align: center; line-height: 36rpx; font-size: 28rpx; }
.image-add { border: 2rpx dashed #ffc9a8; background: #fff; display: flex; flex-direction: column; align-items: center; justify-content: center; color: var(--teacher-primary); }
.image-add__plus { font-size: 44rpx; line-height: 1; }
.image-add__text { margin-top: 8rpx; font-size: 22rpx; }
.ocr-row { margin-bottom: 18rpx; }
.section-label { margin: 18rpx 0 12rpx; font-size: 24rpx; color: #98a2b3; }
.section-label--student { margin-top: 28rpx; }
.result-card { padding: 24rpx; min-height: 160rpx; font-size: 28rpx; line-height: 1.7; color: #1f2937; }
.result-card__input { width: 100%; min-height: 120rpx; font-size: 28rpx; line-height: 1.7; }
.picker-grid { margin-top: 20rpx; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 16rpx; }
.picker-cell { padding: 22rpx; display: flex; align-items: center; justify-content: space-between; gap: 12rpx; border: 2rpx solid rgba(255,255,255,0.72); }
.picker-cell__label { font-size: 22rpx; color: #98a2b3; }
.picker-cell__value { margin-top: 8rpx; font-size: 28rpx; font-weight: 600; color: #1f2937; }
.student-tags { display: flex; flex-wrap: wrap; gap: 12rpx; }
.student-tag { display: inline-flex; align-items: center; gap: 8rpx; padding: 10rpx 18rpx; border-radius: 999rpx; background: #fff7ed; color: var(--teacher-primary); font-size: 24rpx; }
.student-tag--ghost { border: 2rpx dashed #ffc9a8; background: #fff; }
.student-tag__close { font-size: 28rpx; line-height: 1; }
.action-bar { display: flex; gap: 16rpx; }
</style>
