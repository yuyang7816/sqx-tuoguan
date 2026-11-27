<template>
	<view class="profile-edit-page">
		<parent-nav title="个人信息" background="#ffffff" />

		<view class="profile-card">
			<view class="avatar-row" @click="changeAvatar">
				<text class="label">头像</text>
				<view class="avatar-row__right">
					<image class="avatar" :src="form.avatar || defaultAvatar" mode="aspectFill" />
					<up-icon name="arrow-right" size="16" color="#d0d5dd" />
				</view>
			</view>
			<view class="field-block field-block--stack">
				<text class="field-label">姓名</text>
				<up-input v-model="form.name" border="none" fontSize="30rpx" placeholder="请输入姓名" />
			</view>
			<view class="field-block field-block--stack">
				<text class="field-label">手机号</text>
				<up-input :modelValue="form.phone" border="none" fontSize="30rpx" placeholder="请输入手机号" disabled disabledColor="transparent" />
			</view>
		</view>

		<view class="save-btn" :class="{ 'save-btn--disabled': saving || uploading }" @click="save">{{ uploading ? '头像上传中...' : saving ? '保存中...' : '保存修改' }}</view>
		<login-required-popup />
	</view>
</template>

<script setup>
	import { ref } from 'vue';
	import { onShow } from '@dcloudio/uni-app';
	import { hasLogin, requireLogin } from '@/common/auth.js';
	import config from '@/common/config.js';
	import { getErrorMessage, getRoleProfile, isSuccess, recordFile, updateRoleProfile } from '@/common/hostingApi.js';

	const defaultAvatar = '/static/logo.png';
	const uploading = ref(false);
	const saving = ref(false);

	const form = ref({
		name: '',
		phone: '',
		avatar: defaultAvatar
	});

	const resolveUploadUrl = (data) => {
		if (!data) {
			return '';
		}
		if (typeof data === 'string') {
			return data;
		}
		return data.fileUrl || data.url || data.src || data.fullPath || data.path || Object.values(data).find((item) => typeof item === 'string' && /^https?:\/\//.test(item)) || '';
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

	const loadProfile = async () => {
		if (!requireLogin()) {
			return;
		}
		let res;
		try {
			res = await getRoleProfile();
		} catch (error) {
			uni.showToast({ title: error?.message || '获取个人信息失败', icon: 'none' });
			return;
		}
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		form.value = {
			name: res.data && res.data.name || '',
			phone: res.data && res.data.phone || '',
			avatar: res.data && res.data.avatar || defaultAvatar
		};
	};

	onShow(() => {
		if (hasLogin()) {
			loadProfile();
		}
	});

	const changeAvatar = () => {
		if (uploading.value || saving.value) {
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
					form.value.avatar = avatarUrl;
					const file = res.tempFiles && res.tempFiles[0];
					try {
						await recordFile({
							bizType: 'avatar',
							fileName: file?.name || `avatar_${Date.now()}.jpg`,
							fileUrl: avatarUrl,
							fileType: file?.type || 'image/jpeg',
							fileSize: file?.size || 0
						});
					} catch (error) {
						// 文件登记为可选能力，不阻断头像上传成功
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
	const save = async () => {
		if (saving.value || uploading.value) {
			return;
		}
		if (!requireLogin()) {
			return;
		}
		if (!form.value.name.trim()) {
			uni.showToast({ title: '请输入姓名', icon: 'none' });
			return;
		}
		saving.value = true;
		try {
			const res = await updateRoleProfile({
				roleType: 1,
				name: form.value.name.trim(),
				avatar: form.value.avatar === defaultAvatar ? '' : form.value.avatar
			});
			if (!isSuccess(res)) {
				uni.showToast({ title: getErrorMessage(res, '保存失败'), icon: 'none' });
				return;
			}
			uni.showToast({ title: '保存成功', icon: 'success' });
			await loadProfile();
		} catch (error) {
			uni.showToast({ title: error?.message || '保存失败', icon: 'none' });
		} finally {
			saving.value = false;
		}
	};
</script>

<style lang="scss">
	.profile-edit-page {
		padding: 28rpx 32rpx calc(40rpx + constant(safe-area-inset-bottom));
		padding: 28rpx 32rpx calc(40rpx + env(safe-area-inset-bottom));
	}

	.profile-card {
		padding: 30rpx;
		background: #ffffff;
		border-radius: 36rpx;
		box-shadow: 0 16rpx 44rpx rgba(43, 53, 71, 0.05);
	}

	.avatar-row,
	.field-block {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 26rpx 0;
		border-bottom: 2rpx solid #f2f4f7;
	}

	.field-block--stack {
		flex-direction: column;
		align-items: flex-start;
		gap: 18rpx;
		padding: 34rpx 0;
	}

	.field-block--stack + .field-block--stack {
		margin-top: 8rpx;
	}

	.field-block:last-child {
		border-bottom: 0;
	}

	.label {
		font-size: 30rpx;
		color: #273142;
		font-weight: 600;
	}

	.field-label {
		font-size: 28rpx;
		color: #98a2b3;
		font-weight: 500;
		line-height: 1.4;
	}

	.field-block--stack :deep(.u-input) {
		width: 100%;
	}

	.avatar-row__right {
		display: flex;
		align-items: center;
		gap: 14rpx;
	}

	.avatar {
		width: 76rpx;
		height: 76rpx;
		border-radius: 24rpx;
		background: #f7efe6;
	}

	.save-btn {
		height: 96rpx;
		margin-top: 34rpx;
		border-radius: 999rpx;
		background: linear-gradient(135deg, #ff9d53 0%, #ff7f3b 100%);
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 34rpx;
		font-weight: 700;
		color: #ffffff;
	}

	.save-btn--disabled {
		opacity: 0.72;
	}
</style>
