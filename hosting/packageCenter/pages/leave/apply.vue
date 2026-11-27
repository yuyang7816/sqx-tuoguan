<template>
	<view class="leave-page">
		<parent-nav title="请假申请" background="#ffffff"
			:rightActions="[{ name: 'records', text: '记录' }]" @action="goRecords" />

		<view class="section-block">
			<text class="label-title">请选择孩子</text>
			<view class="child-selector" @click="toggleChild">
				<image class="avatar" :src="activeChild.avatar || '/static/logo.png'" mode="aspectFill" />
				<text class="child-name">{{ activeChild.name }}</text>
				<up-icon name="checkmark-circle-fill" size="18" color="#ff8d46" />
			</view>
		</view>

		<view class="section-block">
			<text class="label-title">请假类型</text>
			<view class="type-row">
				<view v-for="item in types" :key="item" class="type-pill" :class="type === item ? 'active' : ''"
					@click="type = item">{{ item }}</view>
			</view>
		</view>

		<view class="section-block">
			<text class="label-title">起止时间</text>
			<view class="time-panel">
				<view class="time-row" @click="pick('start')"><text class="time-label">开始时间</text><text
						class="time-value">{{ form.start }}</text></view>
				<view class="time-line"></view>
				<view class="time-row" @click="pick('end')"><text class="time-label">结束时间</text><text
						class="time-value">{{ form.end }}</text></view>
			</view>
		</view>

		<view class="section-block">
			<text class="label-title">请假理由</text>
			<textarea v-model="form.reason" class="reason-box" maxlength="120" placeholder="请详细说明请假原因..." />
		</view>

		<view class="section-block">
			<text class="label-title">证明材料 (可选)</text>
			<view class="proof-list">
				<view v-for="(item, index) in proofFiles" :key="item + index" class="proof-item">
					<image class="proof-item__img" :src="item" mode="aspectFill" />
				</view>
				<view v-if="proofFiles.length < 3" class="upload-box" @click="uploadProof">
					<up-icon name="plus-circle" size="24" color="#c2cad7" />
				</view>
			</view>
		</view>

		<view class="submit-btn" @click="submit">提交申请</view>
		<up-datetime-picker v-model="pickerValue" :show="showDatePicker" mode="datetime" @confirm="handleDateConfirm"
			@cancel="showDatePicker = false" @close="showDatePicker = false"></up-datetime-picker>
		<login-required-popup />
	</view>
</template>

<script setup>
	import {
		computed,
		ref
	} from 'vue';
	import {
		onLoad
	} from '@dcloudio/uni-app';
	import config from '@/common/config.js';
	import { requireLogin } from '@/common/auth.js';
	import {
		applyLeave,
		getDict,
		getErrorMessage,
		getSelectedStudentId,
		getStudents,
		isSuccess,
		normalizeStudent,
		recordFile,
		setSelectedStudentId
	} from '@/common/hostingApi.js';
	import {
		formatDateTime,
		resolvePickerTimestamp,
		toTimestamp
	} from '@/common/dateUtil.js';

	const now = new Date();

	const childList = ref([]);
	const activeIndex = ref(0);
	const activeChild = computed(() => childList.value[activeIndex.value] || {});
	const types = ref(['事假', '病假', '其他']);
	const type = ref('事假');
	const form = ref({
		start: formatDateTime(now),
		end: formatDateTime(now.getTime() + 2 * 60 * 60 * 1000),
		reason: ''
	});
	const proofFiles = ref([]);
	const showDatePicker = ref(false);
	const pickerField = ref('start');
	const pickerValue = ref(Date.now());

	const leaveTypeMap = {
		事假: 1,
		病假: 2,
		其他: 3
	};

	const loadBaseData = async (routeStudentId) => {
		if (!requireLogin()) {
			return;
		}
		const [studentRes, dictRes] = await Promise.all([
			getStudents(),
			getDict('hosting_leave_type')
		]);
		if (isSuccess(studentRes)) {
			childList.value = (studentRes.data || []).map(normalizeStudent);
			const selectedId = routeStudentId || getSelectedStudentId();
			const index = childList.value.findIndex((item) => String(item.id) === String(selectedId));
			activeIndex.value = index > -1 ? index : 0;
		}
		if (isSuccess(dictRes) && Array.isArray(dictRes.data) && dictRes.data.length) {
			types.value = dictRes.data.map((item) => item.value);
			type.value = types.value[0];
		}
	};

	onLoad((options) => {
		if (!requireLogin()) {
			return;
		}
		loadBaseData(options.studentId);
	});

	const goRecords = () => {
		uni.navigateTo({
			url: `/packageCenter/pages/leave/list?studentId=${activeChild.value.id || getSelectedStudentId() || ''}`
		});
	};

	const toggleChild = () => {
		if (!childList.value.length) {
			return;
		}
		uni.showActionSheet({
			itemList: childList.value.map((item) => item.name),
			success: ({ tapIndex }) => {
				activeIndex.value = tapIndex;
				setSelectedStudentId(activeChild.value.id);
			}
		});
	};
	const pick = (field) => {
		pickerField.value = field;
		pickerValue.value = toTimestamp(form.value[field]);
		showDatePicker.value = true;
	};
	const handleDateConfirm = (event) => {
		const timestamp = resolvePickerTimestamp(event);
		if (timestamp == null) {
			return;
		}
		form.value[pickerField.value] = formatDateTime(timestamp);
		showDatePicker.value = false;
	};
	const resolveUploadUrl = (data) => {
		if (!data) {
			return '';
		}
		if (typeof data === 'string') {
			return data.replace(/\\/g, '/').trim();
		}
		return (data.fileUrl || data.url || data.src || data.fullPath || data.path || '').replace(/\\/g, '/').trim();
	};
	const uploadFile = (filePath) => new Promise((resolve, reject) => {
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
					reject(new Error(getErrorMessage(data, '上传失败')));
					return;
				}
				const fileUrl = resolveUploadUrl(data.data);
				if (!fileUrl) {
					reject(new Error('未获取到文件地址'));
					return;
				}
				resolve(fileUrl);
			},
			fail: () => reject(new Error('上传失败'))
		});
	});
	const uploadProof = () => {
		if (!requireLogin()) {
			return;
		}
		uni.chooseImage({
			count: 3 - proofFiles.value.length,
			sizeType: ['compressed'],
			sourceType: ['album', 'camera'],
			success: async (res) => {
				const filePaths = res.tempFilePaths || [];
				if (!filePaths.length) {
					return;
				}
				try {
					const uploaded = [];
					for (let index = 0; index < filePaths.length; index += 1) {
						const fileUrl = await uploadFile(filePaths[index]);
						uploaded.push(fileUrl);
						const file = res.tempFiles && res.tempFiles[index];
						try {
							await recordFile({
								bizType: 'leave_attachment',
								fileName: file?.name || `leave_${Date.now()}_${index}.jpg`,
								fileUrl,
								fileType: file?.type || 'image/jpeg',
								fileSize: file?.size || 0
							});
						} catch (error) {}
					}
					proofFiles.value = [...proofFiles.value, ...uploaded].slice(0, 3);
					uni.showToast({ title: '材料上传成功', icon: 'success' });
				} catch (error) {
					uni.showToast({ title: error?.message || '材料上传失败', icon: 'none' });
				}
			}
		});
	};
	const submit = async () => {
		if (!requireLogin()) {
			return;
		}
		if (!activeChild.value || !activeChild.value.id) {
			uni.showToast({ title: '请选择孩子', icon: 'none' });
			return;
		}
		if (!form.value.reason.trim()) {
			uni.showToast({ title: '请输入请假原因', icon: 'none' });
			return;
		}
		if (new Date(form.value.end.replace(/-/g, '/')).getTime() < new Date(form.value.start.replace(/-/g, '/')).getTime()) {
			uni.showToast({ title: '结束时间不能早于开始时间', icon: 'none' });
			return;
		}
		setSelectedStudentId(activeChild.value.id);
		const res = await applyLeave({
			studentId: activeChild.value.id,
			leaveType: leaveTypeMap[type.value] || 3,
			startTime: form.value.start,
			endTime: form.value.end,
			reason: form.value.reason,
			attachmentUrls: proofFiles.value.join(',')
		});
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res),
				icon: 'none'
			});
			return;
		}
		uni.showToast({ title: `${type.value}申请已提交`, icon: 'success' });
		proofFiles.value = [];
		form.value.reason = '';
		setTimeout(() => {
			uni.redirectTo({
				url: `/packageCenter/pages/leave/list?studentId=${activeChild.value.id}`
			});
		}, 800);
	};
</script>

<style lang="scss">
	.leave-page {
		padding: 28rpx 32rpx calc(40rpx + constant(safe-area-inset-bottom));
		padding: 28rpx 32rpx calc(40rpx + env(safe-area-inset-bottom));
	}

	.section-block {
		margin-bottom: 34rpx;
	}

	.label-title {
		display: block;
		margin-bottom: 20rpx;
		font-size: 26rpx;
		font-weight: 600;
		color: #98a2b3;
	}

	.child-selector {
		display: inline-flex;
		align-items: center;
		gap: 18rpx;
		padding: 18rpx 22rpx;
		border-radius: 26rpx;
		background: #ffffff;
		border: 2rpx solid rgba(255, 146, 76, 0.8);
	}

	.avatar {
		width: 72rpx;
		height: 72rpx;
		border-radius: 20rpx;
		background: #f7efe6;
	}

	.child-name {
		font-size: 32rpx;
		font-weight: 700;
		color: #273142;
	}

	.type-row {
		display: grid;
		grid-template-columns: repeat(3, 1fr);
		gap: 20rpx;
	}

	.type-pill {
		height: 86rpx;
		border-radius: 24rpx;
		background: #ffffff;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 30rpx;
		color: #667085;
	}

	.type-pill.active {
		background: #ffffff;
		border: 2rpx solid rgba(255, 146, 76, 0.8);
		color: #ff8d46;
	}

	.time-panel,
	.reason-box {
		width: calc(100% - 56rpx);
		padding: 10rpx 28rpx;
		border-radius: 30rpx;
		background: #ffffff;
	}

	.time-row {
		display: flex;
		justify-content: space-between;
		align-items: center;
		height: 90rpx;
	}

	.time-label {
		font-size: 30rpx;
		color: #667085;
	}

	.time-value {
		font-size: 32rpx;
		font-weight: 600;
		color: #273142;
	}

	.time-line {
		height: 2rpx;
		background: #eef2f7;
	}

	.reason-box {
		height: 260rpx;
		padding: 28rpx;
		font-size: 28rpx;
		color: #273142;
	}

	.proof-list {
		display: flex;
		gap: 18rpx;
		flex-wrap: wrap;
	}

	.proof-item,
	.upload-box {
		width: 150rpx;
		height: 150rpx;
		border-radius: 28rpx;
		overflow: hidden;
	}

	.proof-item__img {
		width: 100%;
		height: 100%;
	}

	.upload-box {
		border: 2rpx dashed #d7dde8;
		display: flex;
		align-items: center;
		justify-content: center;
		background: #ffffff;
	}

	.submit-btn {
		height: 98rpx;
		border-radius: 999rpx;
		background: linear-gradient(135deg, #ff9d53 0%, #ff7f3b 100%);
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 34rpx;
		font-weight: 700;
		color: #ffffff;
		margin-top: 28rpx;
	}
</style>
