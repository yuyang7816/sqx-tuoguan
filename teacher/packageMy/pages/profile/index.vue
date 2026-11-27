<template>
  <view class="teacher-page">
    <teacher-nav title="个人信息" background="#ffffff" />
    <view class="teacher-content">
      <view class="info-list teacher-card">
	        <view class="info-row" @click="chooseAvatar">
	          <text>头像</text>
	          <view class="info-row__right">
	          	<up-avatar :src="form.avatar || defaultAvatar" size="42" />
	          	<up-icon name="arrow-right" size="16" color="#CBD5E1" />
	          </view>
	        </view>
	        <view class="info-row info-row--input">
	        	<text>姓名</text>
	        	<view class="info-row__right info-row__right--grow">
	        		<input class="name-input" v-model="form.name" maxlength="20" placeholder="请输入姓名" />
	        	</view>
	        </view>
	        <view class="info-row"><text>手机号</text><view class="info-row__right"><text class="muted">{{ form.phone || '--' }}</text></view></view>
	        <view class="info-row"><text>角色</text><view class="info-row__right"><text class="muted">{{ form.roleText }}</text></view></view>
      </view>
	  <view class="save-btn" :class="{ 'save-btn--disabled': saving || uploading }" @click="saveProfile">{{ uploading ? '头像上传中...' : saving ? '保存中...' : '保存修改' }}</view>
	  <login-required-popup />
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
import config from '@/common/config.js';
import { requireLogin } from '@/common/auth.js';
import { getErrorMessage, getRoleProfile, isSuccess, recordFile, updateRoleProfile } from '@/common/teacherHostingApi';

const defaultAvatar = '/static/logo.png';
const uploading = ref(false);
const saving = ref(false);
const form = ref({
	name: '',
	phone: '',
	roleText: '教师',
	avatar: defaultAvatar
});

function resolveUploadUrl(data) {
	if (!data) {
		return '';
	}
	const normalizeUrl = (value) => typeof value === 'string' ? value.replace(/\\/g, '/').trim() : '';
	if (typeof data === 'string') {
		return normalizeUrl(data);
	}
	return normalizeUrl(data.fileUrl || data.url || data.src || data.fullPath || data.path || Object.values(data).find((item) => typeof item === 'string' && /^https?:\/\//.test(item)) || '');
}

function uploadAvatarFile(filePath) {
	return new Promise((resolve, reject) => {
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
}

async function loadProfile() {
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
		roleText: '教师账号',
		avatar: res.data && res.data.avatar || defaultAvatar
	};
}

onShow(async () => {
	await loadProfile();
});

async function chooseAvatar() {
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
					// 文件登记是可选能力，不阻断头像上传成功结果
				}
				uni.showToast({ title: '头像上传成功', icon: 'success' });
			} catch (error) {
				uni.showToast({ title: error.message || '头像上传失败', icon: 'none' });
			} finally {
				uploading.value = false;
			}
		}
	});
}

async function saveProfile() {
	if (saving.value || uploading.value) {
		return;
	}
	if (!requireLogin()) {
		return;
	}
	const name = (form.value.name || '').trim();
	if (!name) {
		uni.showToast({ title: '请输入姓名', icon: 'none' });
		return;
	}
	saving.value = true;
	try {
		const res = await updateRoleProfile({
			roleType: 2,
			name,
			avatar: form.value.avatar === defaultAvatar ? '' : form.value.avatar
		});
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res, '保存失败'), icon: 'none' });
			return;
		}
		form.value.name = name;
		uni.showToast({ title: '保存成功', icon: 'success' });
		setTimeout(() => {
			uni.navigateBack();
		}, 300);
	} catch (error) {
		uni.showToast({ title: error?.message || '保存失败', icon: 'none' });
	} finally {
		saving.value = false;
	}
}
</script>

<style lang="scss">
.info-list { overflow: hidden; border: 2rpx solid rgba(255,255,255,0.72); }
.info-row { display: flex; align-items: center; justify-content: space-between; padding: 30rpx 22rpx; border-bottom: 1rpx solid var(--teacher-border); font-size: 30rpx; }
.info-row:last-child { border-bottom: 0; }
.info-row__right { display: flex; align-items: center; gap: 14rpx; }
.info-row__right--grow { flex: 1; justify-content: flex-end; min-width: 0; }
.name-input { flex: 1; text-align: right; font-size: 30rpx; color: #1f2937; }
.muted { color: var(--teacher-muted); }
.save-btn { height: 88rpx; margin-top: 28rpx; border-radius: 999rpx; background: linear-gradient(135deg, #ff9b57 0%, #ff8440 100%); color: #fff; display: flex; align-items: center; justify-content: center; font-size: 30rpx; font-weight: 700; }
.save-btn--disabled { opacity: 0.72; }
</style>
