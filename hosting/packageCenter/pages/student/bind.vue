<template>
	<view class="bind-page">
		<parent-nav title="绑定孩子" background="#ffffff" />
		<view class="form-card">
			<view class="avatar-field" @click="changeAvatar">
				<image class="avatar-field__img" :src="form.avatar || defaultAvatar" mode="aspectFill" />
				<view class="avatar-field__meta">
					<text class="avatar-field__title">{{ form.avatar ? '点击更换头像' : '上传孩子头像' }}</text>
					<text class="avatar-field__hint">{{ uploading ? '上传中...' : '建议上传清晰正面照' }}</text>
				</view>
				<up-icon name="arrow-right" size="16" color="#98a2b3" />
			</view>
			<view class="field">
				<text class="label">孩子姓名</text>
				<input v-model="form.studentName" class="input" placeholder="请输入孩子姓名" />
			</view>
			<view class="field">
				<text class="label">学籍号（选填）</text>
				<input v-model="form.studentNo" class="input" placeholder="请输入学籍号" />
			</view>
			<view class="field">
				<text class="label">与孩子关系</text>
				<input v-model="form.relation" class="input" placeholder="如：母亲、父亲" />
			</view>
			<view class="field field--picker" @click="pickSchool">
				<text class="label">所在学校</text>
				<view class="picker-box">
					<text class="picker-value" :class="{ 'is-placeholder': !schoolName }">{{ schoolName || '请选择学校' }}</text>
					<up-icon name="arrow-down" size="14" color="#98a2b3" />
				</view>
			</view>
			<view class="field field--picker" @click="pickGrade">
				<text class="label">所在年级</text>
				<view class="picker-box">
					<text class="picker-value" :class="{ 'is-placeholder': !gradeName }">{{ gradeName || '请选择年级' }}</text>
					<up-icon name="arrow-down" size="14" color="#98a2b3" />
				</view>
			</view>
			<view class="field field--picker" @click="pickClass">
				<text class="label">所在班级</text>
				<view class="picker-box">
					<text class="picker-value" :class="{ 'is-placeholder': !className }">{{ className || '请选择班级' }}</text>
					<up-icon name="arrow-down" size="14" color="#98a2b3" />
				</view>
			</view>
			<view class="submit-btn" :class="{ 'submit-btn--disabled': uploading }" @click="submitBind">确认绑定</view>
		</view>
		<login-required-popup />
	</view>
</template>

<script setup>
	import { reactive, ref } from 'vue';
	import { onLoad } from '@dcloudio/uni-app';
	import { requireLogin } from '@/common/auth.js';
	import config from '@/common/config.js';
	import {
		bindStudent,
		getErrorMessage,
		getOrgClassList,
		getOrgGradeList,
		getOrgSchoolList,
		isSuccess,
		recordFile
	} from '@/common/hostingApi.js';

	const defaultAvatar = '/static/logo.png';
	const uploading = ref(false);
	const form = reactive({
		studentName: '',
		studentNo: '',
		relation: '',
		classId: '',
		avatar: ''
	});
	const schoolName = ref('');
	const gradeName = ref('');
	const className = ref('');
	const schoolId = ref('');
	const gradeId = ref('');
	const schools = ref([]);
	const grades = ref([]);
	const classes = ref([]);

	const resolveUploadUrl = (data) => {
		if (!data) {
			return '';
		}
		if (typeof data === 'string') {
			return data;
		}
		return data.fileUrl || data.url || data.src || data.fullPath || data.path
			|| Object.values(data).find((item) => typeof item === 'string' && /^https?:\/\//.test(item))
			|| '';
	};

	const uploadAvatarFile = (filePath) => new Promise((resolve, reject) => {
		uni.uploadFile({
			url: `${config.APIHOST}/file/upload`,
			filePath,
			name: 'file',
			header: {
				token: uni.getStorageSync('token') || ''
			},
			success: (res) => {
				let data;
				try {
					data = JSON.parse(res.data || '{}');
				} catch (error) {
					reject(new Error('上传响应解析失败'));
					return;
				}
				if (!isSuccess(data)) {
					reject(new Error(getErrorMessage(data, '头像上传失败')));
					return;
				}
				const url = resolveUploadUrl(data.data);
				if (!url) {
					reject(new Error('未获取到头像地址'));
					return;
				}
				resolve(url);
			},
			fail: () => reject(new Error('头像上传失败'))
		});
	});

	const changeAvatar = () => {
		if (uploading.value) {
			return;
		}
		if (!requireLogin()) {
			return;
		}
		uni.chooseImage({
			count: 1,
			sizeType: ['compressed'],
			sourceType: ['album', 'camera'],
			success: async (res) => {
				const filePath = res.tempFilePaths && res.tempFilePaths[0];
				if (!filePath) {
					return;
				}
				uploading.value = true;
				try {
					const avatarUrl = await uploadAvatarFile(filePath);
					form.avatar = avatarUrl;
					const file = res.tempFiles && res.tempFiles[0];
					try {
						await recordFile({
							bizType: 'avatar',
							fileName: file?.name || `student_avatar_${Date.now()}.jpg`,
							fileUrl: avatarUrl,
							fileType: file?.type || 'image/jpeg',
							fileSize: file?.size || 0
						});
					} catch (error) {
						// 文件登记为可选能力
					}
					uni.showToast({ title: '头像上传成功', icon: 'success' });
				} catch (error) {
					uni.showToast({ title: error.message || '头像上传失败', icon: 'none' });
				} finally {
					uploading.value = false;
				}
			}
		});
	};

	const loadSchools = async () => {
		const res = await getOrgSchoolList({});
		if (isSuccess(res)) {
			schools.value = res.data || [];
		}
	};

	const pickSchool = () => {
		if (!schools.value.length) {
			uni.showToast({ title: '暂无可选学校', icon: 'none' });
			return;
		}
		uni.showActionSheet({
			itemList: schools.value.map((item) => item.schoolName || item.name || '未命名学校'),
			success: async ({ tapIndex }) => {
				const target = schools.value[tapIndex];
				schoolId.value = target.schoolId || target.id || '';
				schoolName.value = target.schoolName || target.name || '';
				gradeId.value = '';
				gradeName.value = '';
				form.classId = '';
				className.value = '';
				const res = await getOrgGradeList({ schoolId: schoolId.value });
				grades.value = isSuccess(res) ? (res.data || []) : [];
			}
		});
	};

	const pickGrade = () => {
		if (!schoolId.value) {
			uni.showToast({ title: '请先选择学校', icon: 'none' });
			return;
		}
		if (!grades.value.length) {
			uni.showToast({ title: '暂无可选年级', icon: 'none' });
			return;
		}
		uni.showActionSheet({
			itemList: grades.value.map((item) => item.gradeName || item.name || '未命名年级'),
			success: async ({ tapIndex }) => {
				const target = grades.value[tapIndex];
				gradeId.value = target.gradeId || target.id || '';
				gradeName.value = target.gradeName || target.name || '';
				form.classId = '';
				className.value = '';
				const res = await getOrgClassList({ schoolId: schoolId.value, gradeId: gradeId.value });
				classes.value = isSuccess(res) ? (res.data || []) : [];
			}
		});
	};

	const pickClass = () => {
		if (!gradeId.value) {
			uni.showToast({ title: '请先选择年级', icon: 'none' });
			return;
		}
		if (!classes.value.length) {
			uni.showToast({ title: '暂无可选班级', icon: 'none' });
			return;
		}
		uni.showActionSheet({
			itemList: classes.value.map((item) => item.className || item.name || '未命名班级'),
			success: ({ tapIndex }) => {
				const target = classes.value[tapIndex];
				form.classId = target.classId || target.id || '';
				className.value = target.className || target.name || '';
			}
		});
	};

	const submitBind = async () => {
		if (!requireLogin()) return;
		if (uploading.value) {
			uni.showToast({ title: '头像上传中，请稍候', icon: 'none' });
			return;
		}
		if (!form.studentName.trim()) {
			uni.showToast({ title: '请输入孩子姓名', icon: 'none' });
			return;
		}
		if (!form.classId) {
			uni.showToast({ title: '请选择班级', icon: 'none' });
			return;
		}
		const payload = {
			studentName: form.studentName.trim(),
			studentNo: form.studentNo.trim(),
			relation: form.relation.trim(),
			classId: form.classId
		};
		if (form.avatar) {
			payload.avatar = form.avatar;
		}
		const res = await bindStudent(payload);
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		uni.showToast({ title: '绑定成功', icon: 'success' });
		setTimeout(() => uni.navigateBack(), 600);
	};

	onLoad(() => {
		if (!requireLogin()) return;
		loadSchools();
	});
</script>

<style lang="scss">
	.bind-page {
		padding: 24rpx 28rpx calc(40rpx + constant(safe-area-inset-bottom));
		padding: 24rpx 28rpx calc(40rpx + env(safe-area-inset-bottom));
	}

	.form-card {
		padding: 28rpx;
		border-radius: 28rpx;
		background: #ffffff;
	}

	.avatar-field {
		display: flex;
		align-items: center;
		gap: 20rpx;
		padding-bottom: 28rpx;
		margin-bottom: 8rpx;
		border-bottom: 1rpx solid #f2f4f7;
	}

	.avatar-field__img {
		width: 112rpx;
		height: 112rpx;
		border-radius: 28rpx;
		background: #f2f4f7;
		flex-shrink: 0;
	}

	.avatar-field__meta {
		flex: 1;
		min-width: 0;
	}

	.avatar-field__title {
		display: block;
		font-size: 30rpx;
		font-weight: 600;
		color: #1f2937;
	}

	.avatar-field__hint {
		display: block;
		margin-top: 8rpx;
		font-size: 24rpx;
		color: #98a2b3;
	}

	.field + .field {
		margin-top: 24rpx;
	}

	.label {
		display: block;
		margin-bottom: 12rpx;
		font-size: 24rpx;
		color: #98a2b3;
	}

	.input,
	.picker-box {
		width: 100%;
		min-height: 84rpx;
		padding: 0 22rpx;
		border-radius: 20rpx;
		background: #f7f8fc;
		box-sizing: border-box;
		font-size: 30rpx;
		color: #1f2937;
	}

	.picker-box {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.picker-value.is-placeholder {
		color: #98a2b3;
	}

	.submit-btn {
		margin-top: 40rpx;
		height: 92rpx;
		border-radius: 999rpx;
		background: linear-gradient(135deg, #ff9a4d 0%, #ff7a2f 100%);
		color: #ffffff;
		font-size: 32rpx;
		font-weight: 600;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.submit-btn--disabled {
		opacity: 0.6;
	}
</style>
