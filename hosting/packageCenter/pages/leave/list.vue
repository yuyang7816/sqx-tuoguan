<template>
	<view class="leave-list-page">
		<parent-nav title="请假记录" background="#ffffff"
			:rightActions="[{ name: 'apply', text: '申请' }]" @action="goApply" />
		<view v-if="records.length" class="record-list">
			<view v-for="item in records" :key="item.id" class="record-card" @click="goDetail(item)">
				<view class="record-head">
					<text class="record-type">{{ item.leaveType || item.type || '请假' }}</text>
					<text class="record-status" :class="statusClass(item.status)">{{ item.statusText || item.status || '待审批' }}</text>
				</view>
				<text class="record-time">{{ item.startTime || item.start }} 至 {{ item.endTime || item.end }}</text>
				<text class="record-reason">{{ item.reason || '暂无说明' }}</text>
			</view>
		</view>
		<app-empty v-else text="暂无请假记录" top="90rpx" />
		<login-required-popup />
	</view>
</template>

<script setup>
	import { ref } from 'vue';
	import { onLoad, onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app';
	import { requireLogin } from '@/common/auth.js';
	import {
		getErrorMessage,
		getLeaveList,
		getSelectedStudentId,
		isPageFinished,
		isSuccess,
		unwrapPageRecords
	} from '@/common/hostingApi.js';
	import { PAGE_LIMIT, runListRequest } from '@/common/pageList.js';

	const studentId = ref('');
	const records = ref([]);
	const page = ref(1);
	const loading = ref(false);
	const finished = ref(false);

	const statusClass = (status) => {
		const code = Number(status);
		if (code === 2 || status === '已通过') return 'approved';
		if (code === 3 || status === '已驳回') return 'rejected';
		return 'pending';
	};

	const loadRecords = async (reset = false, { showLoading = reset } = {}) => {
		if (!requireLogin()) return;
		if (loading.value) return;
		if (!reset && finished.value) return;
		loading.value = true;
		try {
			await runListRequest({
				showLoading,
				runner: async () => {
					if (reset) {
						page.value = 1;
						finished.value = false;
					}
					const res = await getLeaveList({
						page: page.value,
						limit: PAGE_LIMIT,
						studentId: studentId.value || getSelectedStudentId()
					});
					if (!isSuccess(res)) {
						uni.showToast({ title: getErrorMessage(res), icon: 'none' });
						return;
					}
					const list = unwrapPageRecords(res.data);
					records.value = reset ? list : [...records.value, ...list];
					finished.value = isPageFinished(res.data, records.value.length);
					if (!finished.value) {
						page.value += 1;
					}
				}
			});
		} finally {
			loading.value = false;
		}
	};

	const goApply = () => {
		uni.navigateTo({
			url: `/packageCenter/pages/leave/apply?studentId=${studentId.value || getSelectedStudentId() || ''}`
		});
	};

	const goDetail = (item) => {
		const leaveId = item.id || item.leaveId;
		if (!leaveId) {
			return;
		}
		uni.navigateTo({
			url: `/packageCenter/pages/leave/detail?leaveId=${leaveId}`
		});
	};

	onLoad((options) => {
		studentId.value = options.studentId || getSelectedStudentId() || '';
	});

	onShow(() => {
		loadRecords(true, { showLoading: !records.value.length });
	});

	onPullDownRefresh(() => {
		loadRecords(true, { showLoading: true });
	});

	onReachBottom(() => {
		loadRecords(false, { showLoading: false });
	});
</script>

<style lang="scss">
	.leave-list-page {
		padding: 24rpx 28rpx calc(40rpx + constant(safe-area-inset-bottom));
		padding: 24rpx 28rpx calc(40rpx + env(safe-area-inset-bottom));
	}

	.record-list {
		display: flex;
		flex-direction: column;
		gap: 22rpx;
	}

	.record-card {
		padding: 28rpx;
		border-radius: 28rpx;
		background: #ffffff;
		box-shadow: 0 12rpx 36rpx rgba(42, 53, 75, 0.06);
	}

	.record-head {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.record-type {
		font-size: 32rpx;
		font-weight: 700;
		color: #273142;
	}

	.record-status {
		font-size: 24rpx;
		padding: 8rpx 18rpx;
		border-radius: 999rpx;
	}

	.record-status.pending {
		color: #ff8d46;
		background: rgba(255, 141, 70, 0.12);
	}

	.record-status.approved {
		color: #17a36b;
		background: rgba(23, 163, 107, 0.12);
	}

	.record-status.rejected {
		color: #ef4444;
		background: rgba(239, 68, 68, 0.12);
	}

	.record-time,
	.record-reason {
		display: block;
		margin-top: 14rpx;
		font-size: 26rpx;
		line-height: 1.7;
		color: #667085;
	}
</style>
