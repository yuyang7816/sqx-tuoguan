<template>
  <view class="teacher-page">
    <teacher-nav title="离托核验确认" background="#ffffff" />
    <view class="teacher-content verify-page">
      <view class="verify-time"><up-icon name="clock" size="14" color="#FF8C42" /> {{ currentTime }}</view>

      <view class="teacher-card verify-student">
        <up-avatar :src="studentAvatar" size="72" />
        <view>
			<view class="verify-student__name">{{ pickupInfo.studentName || '学员' }}</view>
			<view class="teacher-desc">{{ pickupInfo.className || '--' }} <text v-if="pickupInfo.overtimeMinutes" class="delay">超时 {{ pickupInfo.overtimeMinutes }}min</text><text v-else class="delay">{{ verifyMethodText }}</text></view>
		</view>
	  </view>

      <view class="teacher-card method-card">
        <view class="teacher-section-title small-title">核验方式</view>
        <view class="method-grid">
          <view v-for="item in verifyMethods" :key="item.value" class="method-pill" :class="{ active: verifyMethod === item.value }" @click="verifyMethod = item.value">{{ item.label }}</view>
        </view>
        <view v-if="verifyMethod === 1" class="method-action" @click="scanPickupQr">
          <up-icon name="scan" size="18" color="#FF8C42" /> {{ qrCode ? '已识别，点击重新扫描' : '扫描接送二维码' }}
        </view>
      </view>

      <view class="teacher-card guardian-card">
        <view class="teacher-section-title small-title guardian-card__head">
          <text>核验接送人信息</text>
          <view class="teacher-pill" :class="authPillClass">{{ authTypeLabel }}</view>
        </view>
        <view class="guardian-card__body">
          <up-avatar :src="guardianAvatar" size="64" />
          <view class="guardian-card__main">
				<view class="guardian-card__name">{{ pickupInfo.guardianName || '未设置' }} <text>{{ pickupInfo.guardianRelation || '接送人' }}</text></view>
				<view class="teacher-desc">{{ guardianDesc }}</view>
			</view>
        </view>
        <view class="guardian-card__actions">
          <view class="action-wide" @click="contactParent"><up-icon name="phone" size="18" color="#5B9DFF" /> 联系家长</view>
          <view class="action-icon" @click="openChat"><up-icon name="chat" size="18" color="#94A3B8" /></view>
        </view>
      </view>

      <view class="teacher-grid-2 action-grid">
			<view class="teacher-card action-block" @click="choosePhoto">
          <view class="action-block__icon orange"><up-icon name="camera" size="24" color="#FF8C42" /></view>
          <view>{{ photoUrls.length ? `已上传 ${photoUrls.length} 张` : '拍照存档' }}</view>
        </view>
        <view class="teacher-card action-block" @click="openRemarkDialog">
          <view class="action-block__icon blue"><up-icon name="edit-pen" size="24" color="#5B9DFF" /></view>
          <view>{{ remarkText ? '已填写备注' : '补全备注' }}</view>
        </view>
      </view>

      <view class="success-card">
        <view class="success-card__title"><up-icon name="checkmark-circle" size="18" color="#FFFFFF" /> {{ verifySuccessText }}</view>
        <view class="teacher-desc success-card__desc">{{ verifySuccessDesc }}</view>
      </view>
    </view>

	    <view class="teacher-bottom-bar">
	      <up-button type="primary" shape="circle" :customStyle="bottomBtn" :loading="submitting" @click="confirm">确认放行并归档</up-button>
	    </view>
		<login-required-popup />
  </view>
</template>

<script setup>
	import { computed, getCurrentInstance, onUnmounted, ref } from 'vue';
	import { onLoad } from '@dcloudio/uni-app';
	import config from '@/common/config.js';
	import { requireLogin } from '@/common/auth.js';
	import { formatDateTimeSeconds } from '@/common/dateUtil.js';
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import { getErrorMessage, isSuccess } from '@/common/teacherHostingApi';

	const { proxy } = getCurrentInstance();

const defaultAvatar = '/static/logo.png';
const bottomBtn = { background: 'var(--teacher-primary)', border: 'none', height: '88rpx' };
const currentTime = ref(formatDateTimeSeconds(Date.now()));
let timeTimer = null;
const photoUrls = ref([]);
const verifyMethod = ref(3);
const qrCode = ref('');
const remarkText = ref('');
const submitting = ref(false);
const verifyMethods = [{
	label: '二维码',
	value: 1
}, {
	label: '人工',
	value: 3
}];
const verifyMethodText = computed(() => ({
	1: '二维码核验',
	3: '人工核验'
}[verifyMethod.value] || '待核验'));
const verifySuccessText = computed(() => ({
	1: '二维码核验通过',
	3: '人工核验通过'
}[verifyMethod.value] || '身份核验成功'));
const verifySuccessDesc = computed(() => ({
	1: '已扫描接送二维码并完成关系校验，请确认照片存档后放行。',
	3: '教师已完成人工核验，请确认接送人信息与存档照片后放行。'
}[verifyMethod.value] || '请确认接送人信息无误后放行。'));
const pickupInfo = ref({
	pickupRequestId: '',
	studentId: '',
	studentName: '',
	className: '',
	guardianName: '',
	guardianPhone: '',
	guardianRelation: '',
	authTypeLabel: '',
	parentUserId: '',
	parentPhone: '',
	overtimeMinutes: 0
});

const studentAvatar = computed(() => pickupInfo.value.studentAvatar || defaultAvatar);
const guardianAvatar = computed(() => pickupInfo.value.guardianAvatar || defaultAvatar);
const authTypeLabel = computed(() => pickupInfo.value.authTypeLabel || '未授权');
const authPillClass = computed(() => (pickupInfo.value.authTypeLabel && pickupInfo.value.authTypeLabel !== '未授权') ? 'pill-green' : 'pill-warn');

const guardianDesc = computed(() => {
	const phone = pickupInfo.value.guardianPhone || pickupInfo.value.parentPhone;
	return phone ? `联系电话：${phone}` : '暂无联系电话';
});

function refreshCurrentTime() {
	currentTime.value = formatDateTimeSeconds(Date.now());
}

onLoad(async (options) => {
	if (!requireLogin()) {
		return;
	}
	refreshCurrentTime();
	timeTimer = setInterval(refreshCurrentTime, 30000);
	pickupInfo.value.pickupRequestId = options.pickupRequestId || '';
	if (options.qrCode) {
		try {
			qrCode.value = decodeURIComponent(options.qrCode);
		} catch (error) {
			qrCode.value = options.qrCode;
		}
		verifyMethod.value = 1;
	}
	if (options.autoQr === '1') {
		verifyMethod.value = 1;
	}
	if (options.pickupRequestId) {
		await loadPickupDetail(options.pickupRequestId);
	} else {
		pickupInfo.value = {
			...pickupInfo.value,
			studentName: options.studentName || '',
			className: options.className || '',
			guardianName: options.guardian || ''
		};
	}
});

onUnmounted(() => {
	if (timeTimer) {
		clearInterval(timeTimer);
		timeTimer = null;
	}
});

async function loadPickupDetail(pickupRequestId) {
	const res = await proxy.$http.getT('/app/hosting/teacher/pickup/detail', { pickupRequestId });
	if (!isSuccess(res)) {
		uni.showToast({ title: getErrorMessage(res, '加载接送详情失败'), icon: 'none' });
		return;
	}
	const data = res.data || {};
	pickupInfo.value = {
		pickupRequestId: data.pickupRequestId || pickupRequestId,
		studentId: data.studentId || '',
		studentName: data.studentName || '',
		studentAvatar: data.studentAvatar || '',
		className: data.className || '',
		guardianName: data.guardianName || '',
		guardianAvatar: data.guardianAvatar || '',
		guardianPhone: data.guardianPhone || '',
		guardianRelation: data.guardianRelation || '',
		authTypeLabel: data.authTypeLabel || '',
		parentUserId: data.parentUserId || '',
		parentPhone: data.parentPhone || '',
		overtimeMinutes: Number(data.overtimeMinutes || 0)
	};
}

function toast(title) {
  uni.showToast({ title, icon: 'none' });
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
				const url = resolveUploadUrl(data.data);
				if (!url) {
					reject(new Error('未获取到照片地址'));
					return;
				}
				try {
					await proxy.$http.postJson('/app/hosting/common/file/record', {
						bizType: 'pickup_verify_photo',
						fileName: file?.name || filePath.split('/').pop() || `pickup_${Date.now()}.jpg`,
						fileUrl: url,
						fileType: file?.type || 'image/jpeg',
						fileSize: file?.size || 0
					});
				} catch (error) {}
				resolve(url);
			},
			fail: () => reject(new Error('图片上传失败'))
		});
	});
}

function contactParent() {
	const phone = pickupInfo.value.parentPhone || pickupInfo.value.guardianPhone;
	if (!phone) {
		toast('暂无联系电话');
		return;
	}
	uni.makePhoneCall({ phoneNumber: String(phone) });
}

function openChat() {
	if (!requireLogin()) {
		return;
	}
	const parentUserId = pickupInfo.value.parentUserId;
	const studentId = pickupInfo.value.studentId;
	if (!parentUserId && !studentId) {
		toast('暂无法发起聊天，缺少家长信息');
		return;
	}
	const params = [
		parentUserId ? `parentUserId=${parentUserId}` : '',
		studentId ? `studentId=${studentId}` : '',
		pickupInfo.value.studentName ? `studentName=${encodeURIComponent(pickupInfo.value.studentName)}` : '',
		pickupInfo.value.guardianName ? `targetName=${encodeURIComponent(pickupInfo.value.guardianName)}` : ''
	].filter(Boolean).join('&');
	uni.navigateTo({
		url: `/packageMessage/pages/chat/index${params ? `?${params}` : ''}`
	});
}

function openRemarkDialog() {
	uni.showModal({
		title: '补全备注',
		editable: true,
		placeholderText: '请输入核验备注',
		content: remarkText.value,
		success: (res) => {
			if (res.confirm) {
				remarkText.value = (res.content || '').trim();
				toast(remarkText.value ? '备注已保存' : '备注已清空');
			}
		}
	});
}

function applyQrResult(result) {
	qrCode.value = String(result || '').trim();
	verifyMethod.value = 1;
	toast(qrCode.value ? '二维码识别成功' : '未识别到有效二维码');
}

function promptManualQrInput() {
	uni.showModal({
		title: '粘贴接送码',
		editable: true,
		placeholderText: '粘贴 SQX_PICKUP|... 完整内容',
		success: (res) => {
			if (res.confirm) {
				applyQrResult(res.content || '');
			}
		}
	});
}

async function decodeQrFromFile(file) {
	if (!file || typeof window === 'undefined' || !('BarcodeDetector' in window)) {
		return '';
	}
	try {
		const detector = new window.BarcodeDetector({ formats: ['qr_code'] });
		const bitmap = await createImageBitmap(file);
		const codes = await detector.detect(bitmap);
		bitmap.close && bitmap.close();
		return (codes && codes[0] && codes[0].rawValue) || '';
	} catch (error) {
		return '';
	}
}

function chooseQrFromAlbum() {
	uni.chooseImage({
		count: 1,
		sizeType: ['compressed'],
		sourceType: ['album', 'camera'],
		success: async (res) => {
			const file = (res.tempFiles && res.tempFiles[0]) || null;
			const path = (res.tempFilePaths && res.tempFilePaths[0]) || '';
			let raw = '';
			if (file) {
				raw = await decodeQrFromFile(file);
			}
			if (!raw && path && typeof fetch === 'function') {
				try {
					const blob = await fetch(path).then((r) => r.blob());
					raw = await decodeQrFromFile(blob);
				} catch (error) {
					raw = '';
				}
			}
			if (raw) {
				applyQrResult(raw);
				return;
			}
			toast('未能识别图片中的二维码，请改用粘贴');
			promptManualQrInput();
		},
		fail: () => toast('已取消选择')
	});
}

function scanPickupQr() {
	if (!requireLogin()) {
		return;
	}
	// #ifdef H5
	uni.showActionSheet({
		itemList: ['粘贴接送码内容', '从相册/拍照识别二维码'],
		success: ({ tapIndex }) => {
			if (tapIndex === 0) {
				promptManualQrInput();
				return;
			}
			if (tapIndex === 1) {
				chooseQrFromAlbum();
			}
		}
	});
	return;
	// #endif
	uni.scanCode({
		onlyFromCamera: false,
		scanType: ['qrCode'],
		success: (res) => applyQrResult(res.result),
		fail: (err) => {
			const msg = String(err?.errMsg || err?.message || '');
			if (/cancel|取消/i.test(msg)) {
				toast('扫码已取消');
				return;
			}
			toast('扫码失败，可手动录入');
			promptManualQrInput();
		}
	});
}

function choosePhoto() {
	if (!requireLogin()) {
		return;
	}
	uni.chooseImage({
		count: 3,
		sizeType: ['compressed'],
		sourceType: ['camera', 'album'],
		success: async (res) => {
			const filePaths = res.tempFilePaths || [];
			if (!filePaths.length) {
				return;
			}
			try {
				const urls = [];
				for (let index = 0; index < filePaths.length; index += 1) {
					const file = res.tempFiles && res.tempFiles[index];
					const photoUrl = await uploadPhoto(filePaths[index], file);
					urls.push(photoUrl);
				}
				photoUrls.value = urls;
				toast('照片上传成功');
			} catch (error) {
				toast(error.message || '照片上传失败');
			}
		}
	});
}

async function confirm() {
	if (!requireLogin() || submitting.value) {
		return;
	}
	if (!photoUrls.value.length) {
		toast('请先上传存档照片');
		return;
	}
	if (verifyMethod.value === 1 && !qrCode.value) {
		toast('请先扫描接送二维码');
		return;
	}
	const remarkParts = [remarkText.value, qrCode.value ? `二维码:${qrCode.value}` : ''].filter(Boolean);
	submitting.value = true;
	try {
		const res = await proxy.$http.postJson('/app/hosting/teacher/pickup/verify', {
			pickupRequestId: pickupInfo.value.pickupRequestId,
			verifyMethod: verifyMethod.value,
			photoUrl: photoUrls.value[0],
			photoUrls: photoUrls.value,
			remark: remarkParts.join('；') || verifyMethodText.value
		});
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res, '操作失败'), icon: 'none' });
			return;
		}
		uni.showToast({ title: '已确认放行', icon: 'none' });
		setTimeout(() => {
		  uni.navigateBack();
		}, 500);
	} catch (error) {
		uni.showToast({ title: (error && error.message) || '操作失败', icon: 'none' });
	} finally {
		submitting.value = false;
	}
}
</script>

<style lang="scss">
.verify-page { padding-top: 10rpx; }
.verify-time { display: flex; align-items: center; justify-content: center; gap: 8rpx; color: var(--teacher-primary); margin-bottom: 22rpx; }
.verify-student, .guardian-card__body, .guardian-card__actions, .action-block { display: flex; align-items: center; }
.verify-student { gap: 18rpx; padding: 30rpx; box-shadow: 0 16rpx 34rpx rgba(31,41,55,0.08); }
.verify-student__name { font-size: 44rpx; font-weight: 700; }
.delay { color: #FF5A5F; margin-left: 10rpx; }
.small-title { font-size: 30rpx; margin-bottom: 18rpx; }
.guardian-card__head { display: flex; align-items: center; justify-content: space-between; gap: 16rpx; }
.method-card { padding: 28rpx; margin-top: 20rpx; }
.method-grid { display: flex; gap: 16rpx; margin-top: 16rpx; }
.method-pill { flex: 1; height: 72rpx; border-radius: 999rpx; background: #f7f9fc; display: flex; align-items: center; justify-content: center; font-size: 26rpx; color: #64748b; }
.method-pill.active { background: var(--teacher-primary-weak); color: var(--teacher-primary); font-weight: 700; }
.method-action { margin-top: 20rpx; height: 80rpx; border-radius: 20rpx; background: #f7f9fc; display: flex; align-items: center; justify-content: center; gap: 10rpx; color: #475569; font-size: 26rpx; }
.guardian-card { padding: 28rpx; margin-top: 20rpx; }
.guardian-card__main { margin-left: 16rpx; }
.guardian-card__name { font-size: 34rpx; font-weight: 700; }
.guardian-card__name text { color: var(--teacher-muted); font-size: 24rpx; margin-left: 10rpx; }
.guardian-card__actions { gap: 16rpx; margin-top: 24rpx; }
.action-wide, .action-icon { background: var(--teacher-secondary-weak); border-radius: 24rpx; display: flex; align-items: center; justify-content: center; }
.action-wide { flex: 1; height: 88rpx; color: var(--teacher-secondary); gap: 10rpx; }
.action-icon { width: 88rpx; height: 88rpx; background: #F4F6FA; }
.pill-green { background: #ECFDF3; color: #16A34A; }
.pill-warn { background: rgba(255, 90, 95, 0.12); color: #ff5a5f; }
.action-grid { margin-top: 22rpx; }
.action-block { justify-content: center; flex-direction: column; gap: 18rpx; padding: 34rpx 0; }
.action-block__icon { width: 88rpx; height: 88rpx; border-radius: 24rpx; display: flex; align-items: center; justify-content: center; }
.action-block__icon.orange { background: var(--teacher-primary-weak); }
.action-block__icon.blue { background: var(--teacher-secondary-weak); }
.success-card { margin-top: 24rpx; background: linear-gradient(135deg, #3d79ff 0%, #2959e3 100%); border-radius: 32rpx; padding: 30rpx; color: #fff; box-shadow: 0 18rpx 36rpx rgba(41,89,227,0.24); }
.success-card__title { font-size: 34rpx; font-weight: 700; display: flex; align-items: center; gap: 10rpx; }
.success-card__desc { margin-top: 14rpx; color: rgba(255, 255, 255, 0.88); }
</style>
