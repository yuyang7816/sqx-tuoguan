<template>
	<view class="leave-detail-page">
		<parent-nav title="请假详情" background="#ffffff" />
		<view v-if="detail.id" class="detail-card">
			<view class="detail-head">
				<text class="detail-type">{{ detail.leaveType || '--' }}</text>
				<text class="detail-status" :class="statusClass(detail.status)">{{ detail.statusText || '--' }}</text>
			</view>
			<view class="detail-row">
				<text class="detail-label">学员姓名</text>
				<text class="detail-value">{{ detail.studentName || '--' }}</text>
			</view>
			<view class="detail-row">
				<text class="detail-label">学籍号</text>
				<text class="detail-value">{{ detail.studentNo || '--' }}</text>
			</view>
			<view class="detail-row">
				<text class="detail-label">班级</text>
				<text class="detail-value">{{ detail.className || '--' }}</text>
			</view>
			<view class="detail-row">
				<text class="detail-label">开始时间</text>
				<text class="detail-value">{{ detail.startTime || '--' }}</text>
			</view>
			<view class="detail-row">
				<text class="detail-label">结束时间</text>
				<text class="detail-value">{{ detail.endTime || '--' }}</text>
			</view>
			<view class="detail-row">
				<text class="detail-label">请假理由</text>
				<text class="detail-value">{{ detail.reason || '--' }}</text>
			</view>
			<view class="detail-row">
				<text class="detail-label">审批备注</text>
				<text class="detail-value">{{ detail.approveRemark || '--' }}</text>
			</view>
			<view class="detail-row">
				<text class="detail-label">审批时间</text>
				<text class="detail-value">{{ detail.approveTime || '--' }}</text>
			</view>
			<view v-if="detail.attachmentUrls && detail.attachmentUrls.length" class="proof-section">
				<text class="detail-label">证明材料</text>
				<view class="proof-list">
					<image v-for="(url, index) in detail.attachmentUrls" :key="url + index" class="proof-item"
						:src="url" mode="aspectFill" @click="previewImage(url)" />
				</view>
			</view>
		</view>
		<app-empty v-else text="请假记录不存在或已删除" top="90rpx" />
		<view v-if="detail.id && Number(detail.status) === 1" class="cancel-bar">
			<up-button shape="circle" :customStyle="cancelBtn" @click="cancelLeave">撤销申请</up-button>
		</view>
		<login-required-popup />
	</view>
</template>

<script setup>
	import { ref } from 'vue';
	import { onLoad } from '@dcloudio/uni-app';
	import { requireLogin } from '@/common/auth.js';
	import {
		cancelLeave as cancelLeaveApi,
		getErrorMessage,
		getLeaveDetail,
		isSuccess,
		normalizeLeaveDetail
	} from '@/common/hostingApi.js';

	const detail = ref(normalizeLeaveDetail());
	const cancelBtn = {
		background: '#ffffff',
		color: '#ef4444',
		border: '2rpx solid #fecaca',
		height: '84rpx'
	};

	const statusClass = (status) => {
		const code = Number(status);
		if (code === 2 || status === '已通过') return 'approved';
		if (code === 3 || status === '已拒绝' || status === '已驳回') return 'rejected';
		return 'pending';
	};

	const previewImage = (url) => {
		if (!url) {
			return;
		}
		uni.previewImage({
			current: url,
			urls: detail.value.attachmentUrls || [url]
		});
	};

	const loadDetail = async (leaveId) => {
		const res = await getLeaveDetail(leaveId);
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		detail.value = normalizeLeaveDetail(res.data || {});
	};

	const cancelLeave = async () => {
		if (!detail.value.id) {
			return;
		}
		const confirmRes = await new Promise((resolve) => {
			uni.showModal({
				title: '撤销请假',
				content: '确定撤销该请假申请吗？',
				success: resolve
			});
		});
		if (!confirmRes.confirm) {
			return;
		}
		const res = await cancelLeaveApi(detail.value.id);
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		uni.showToast({ title: '已撤销', icon: 'success' });
		await loadDetail(detail.value.id);
	};

	onLoad((options) => {
		if (!requireLogin() || !options.leaveId) {
			return;
		}
		loadDetail(options.leaveId);
	});
</script>

<style lang="scss">
	.leave-detail-page {
		padding: 24rpx 28rpx calc(40rpx + constant(safe-area-inset-bottom));
		padding: 24rpx 28rpx calc(40rpx + env(safe-area-inset-bottom));
	}

	.detail-card {
		padding: 32rpx;
		border-radius: 28rpx;
		background: #ffffff;
		box-shadow: 0 12rpx 36rpx rgba(42, 53, 75, 0.06);
	}

	.detail-head {
		display: flex;
		align-items: center;
		justify-content: space-between;
		margin-bottom: 28rpx;
	}

	.detail-type {
		font-size: 40rpx;
		font-weight: 700;
		color: #273142;
	}

	.detail-status {
		font-size: 24rpx;
		padding: 8rpx 18rpx;
		border-radius: 999rpx;
	}

	.detail-status.pending {
		color: #ff8d46;
		background: rgba(255, 141, 70, 0.12);
	}

	.detail-status.approved {
		color: #17a36b;
		background: rgba(23, 163, 107, 0.12);
	}

	.detail-status.rejected {
		color: #ef4444;
		background: rgba(239, 68, 68, 0.12);
	}

	.detail-row {
		display: flex;
		justify-content: space-between;
		gap: 24rpx;
		padding: 18rpx 0;
		border-bottom: 2rpx solid #f2f4f7;
	}

	.detail-row:last-child {
		border-bottom: none;
	}

	.detail-label {
		flex-shrink: 0;
		font-size: 26rpx;
		color: #98a2b3;
	}

	.detail-value {
		flex: 1;
		text-align: right;
		font-size: 28rpx;
		line-height: 1.6;
		color: #475467;
		word-break: break-all;
	}

	.proof-section {
		margin-top: 24rpx;
	}

	.proof-list {
		display: flex;
		flex-wrap: wrap;
		gap: 16rpx;
		margin-top: 16rpx;
	}

	.proof-item {
		width: 160rpx;
		height: 160rpx;
		border-radius: 18rpx;
		background: #f3f6fa;
	}

	.cancel-bar {
		margin-top: 28rpx;
		padding: 0 4rpx;
	}
</style>
