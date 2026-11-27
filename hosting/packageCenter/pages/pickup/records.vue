<template>
	<view class="pickup-records-page">
		<parent-nav title="接送记录" background="#ffffff" />
		<view class="pickup-records-body">
			<view class="filter-row" @click="openDatePicker">
				<up-icon name="calendar" size="18" color="#98A2B3" />
				<text>{{ selectedDate || '全部日期' }}</text>
				<text v-if="selectedDate" class="filter-clear" @click.stop="clearDate">清除</text>
			</view>

			<view v-if="recordList.length" class="record-list">
				<view v-for="item in recordList" :key="item.id" class="record-card">
					<view class="record-card__head">
						<view>
							<text class="record-card__name">{{ item.studentName || '--' }}</text>
							<text class="record-card__meta">{{ item.className || '--' }} · {{ item.studentNo || '--' }}</text>
						</view>
						<text class="record-card__status" :class="'record-card__status--' + (item.status || 0)">
							{{ item.statusText || '--' }}
						</text>
					</view>
					<view class="record-card__row">接送人：{{ item.guardianName || '--' }}</view>
					<view class="record-card__row">申请时间：{{ item.requestTime || item.time || '--' }}</view>
					<view v-if="item.verifyTime" class="record-card__row">完成时间：{{ item.verifyTime }}</view>
					<view v-if="item.operatorText" class="record-card__row">离校方式：{{ item.operatorText }}</view>
					<view v-if="item.verifyTeacherName" class="record-card__row">核验方：{{ item.verifyTeacherName }}</view>
				</view>
			</view>
			<app-empty v-else text="暂时没有接送记录" top="120rpx" />
		</view>
		<up-datetime-picker
			v-model="pickerValue"
			:show="showDatePicker"
			mode="date"
			@confirm="handleDateConfirm"
			@cancel="showDatePicker = false"
			@close="showDatePicker = false"
		/>
		<login-required-popup />
	</view>
</template>

<script setup>
	import { getCurrentInstance, ref } from 'vue';
	import { onLoad, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app';
	import { requireLogin } from '@/common/auth.js';
	import { getErrorMessage, isPageFinished, isSuccess, unwrapPageRecords } from '@/common/hostingApi.js';
	import { formatDate, resolvePickerTimestamp, toTimestamp } from '@/common/dateUtil.js';
	import { PAGE_LIMIT, runListRequest } from '@/common/pageList.js';

	const { proxy } = getCurrentInstance();
	const studentId = ref('');
	const recordList = ref([]);
	const page = ref(1);
	const loading = ref(false);
	const finished = ref(false);
	const selectedDate = ref('');
	const showDatePicker = ref(false);
	const pickerValue = ref(Date.now());

	const normalizeRecord = (item = {}) => {
		const status = Number(item.status || 0);
		const statusText = item.statusText
			|| ({ 1: '待接送', 2: '已核验', 3: '已拒绝', 4: '已过期' }[status] || '--');
		const verifyTeacherName = item.verifyTeacherName || '';
		let operatorText = '';
		if (status === 2) {
			operatorText = verifyTeacherName === '家长确认' ? '家长确认接走' : '教师核验放行';
		} else if (status === 1) {
			operatorText = '等待接送确认';
		}
		return {
			id: item.id || item.pickupRequestId || '',
			studentName: item.studentName || '--',
			studentNo: item.studentNo || '--',
			className: item.className || '--',
			guardianName: item.guardianName || '--',
			verifyTeacherName,
			status,
			statusText,
			operatorText,
			requestTime: item.requestTime || item.createTime || '',
			verifyTime: item.verifyTime || '',
			time: item.verifyTime || item.requestTime || item.createTime || ''
		};
	};

	const loadRecords = async (reset = false, { showLoading = reset } = {}) => {
		if (!requireLogin()) {
			recordList.value = [];
			return;
		}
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
				const payload = {
					page: page.value,
					limit: PAGE_LIMIT
				};
				if (studentId.value) {
					payload.studentId = Number(studentId.value);
				}
				if (selectedDate.value) {
					payload.recordDate = selectedDate.value;
				}
				const res = await proxy.$http.postJson('/app/hosting/parent/pickup/records', payload);
				if (!isSuccess(res)) {
					uni.showToast({ title: getErrorMessage(res), icon: 'none' });
					return;
				}
				const list = unwrapPageRecords(res.data).map(normalizeRecord);
				recordList.value = reset ? list : [...recordList.value, ...list];
				finished.value = isPageFinished(res.data, recordList.value.length);
				if (!finished.value) {
					page.value += 1;
				}
			}
		});
		} finally {
			loading.value = false;
		}
	};

	const openDatePicker = () => {
		pickerValue.value = toTimestamp(selectedDate.value || Date.now());
		showDatePicker.value = true;
	};

	const clearDate = () => {
		selectedDate.value = '';
		loadRecords(true, { showLoading: true });
	};

	const handleDateConfirm = (event) => {
		const timestamp = resolvePickerTimestamp(event);
		if (timestamp == null) return;
		selectedDate.value = formatDate(timestamp);
		showDatePicker.value = false;
		loadRecords(true, { showLoading: true });
	};

	onLoad((options) => {
		studentId.value = options.studentId || '';
		loadRecords(true, { showLoading: !recordList.value.length });
	});

	onPullDownRefresh(() => loadRecords(true, { showLoading: true }));
	onReachBottom(() => loadRecords(false, { showLoading: false }));
</script>

<style lang="scss">
	.pickup-records-page {
		min-height: 100vh;
		background: #f5f7fa;
		/* #ifdef MP || APP-PLUS */
		padding-bottom: constant(safe-area-inset-bottom);
		padding-bottom: env(safe-area-inset-bottom);
		box-sizing: border-box;
		/* #endif */
	}

	.pickup-records-body {
		padding: 24rpx;
	}

	.filter-row {
		display: flex;
		align-items: center;
		gap: 12rpx;
		padding: 22rpx 24rpx;
		margin-bottom: 20rpx;
		border-radius: 24rpx;
		background: #ffffff;
		color: #667085;
		font-size: 26rpx;
	}

	.filter-clear {
		margin-left: auto;
		color: #ff8c42;
	}

	.record-list {
		display: flex;
		flex-direction: column;
		gap: 16rpx;
	}

	.record-card {
		padding: 28rpx;
		border-radius: 28rpx;
		background: #ffffff;
	}

	.record-card__head {
		display: flex;
		justify-content: space-between;
		gap: 16rpx;
		margin-bottom: 16rpx;
	}

	.record-card__name {
		display: block;
		font-size: 32rpx;
		font-weight: 700;
		color: #1f2937;
	}

	.record-card__meta,
	.record-card__row,
	.record-card__time {
		font-size: 24rpx;
		color: #667085;
	}

	.record-card__meta {
		display: block;
		margin-top: 6rpx;
	}

	.record-card__status {
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
		min-height: 52rpx;
		padding: 0 16rpx;
		border-radius: 999rpx;
		font-size: 22rpx;
		font-weight: 600;
		line-height: 1;
		box-sizing: border-box;
		background: #f2f4f7;
		color: #667085;
	}

	.record-card__status--1 {
		background: #fff4e8;
		color: #e07a2e;
	}

	.record-card__status--2 {
		background: #e8f8ef;
		color: #12b76a;
	}

	.record-card__status--3,
	.record-card__status--4 {
		background: #f2f4f7;
		color: #98a2b3;
	}

	.record-card__row {
		margin-top: 6rpx;
		color: #667085;
		line-height: 1.6;
	}
</style>
