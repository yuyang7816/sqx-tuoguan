<template>
	<view class="task-page">
		<status-bar-spacer />
		<view class="task-header">
			<text class="page-title">作业中心</text>
			<view v-if="childList.length" class="child-selector" @click="toggleChild">
				<image class="child-selector__avatar" :src="(viewAllChildren ? '/static/logo.png' : activeChild.avatar) || '/static/logo.png'" mode="aspectFill" />
				<view class="child-selector__main">
					<text class="child-selector__label">当前查看</text>
					<text class="child-selector__name">{{ selectorLabel }}</text>
				</view>
				<up-icon name="arrow-down" size="14" color="#98a2b3" />
			</view>
			<view class="range-bar">
				<view class="range-item range-item--ghost" @click="clearDateFilter">
					<text>{{ range.start && range.end ? '清除筛选' : '全部日期' }}</text>
				</view>
				<view class="range-item" @click="openDatePicker('start')">
					<up-icon name="calendar" size="18" color="#98a2b3" />
					<text>{{ range.start || '开始日期' }}</text>
				</view>
				<text class="range-split">-</text>
				<view class="range-item" @click="openDatePicker('end')">
					<up-icon name="calendar" size="18" color="#98a2b3" />
					<text>{{ range.end || '结束日期' }}</text>
				</view>
			</view>
		</view>
		<view v-if="homeworkList.length" class="task-list">
			<view v-for="item in homeworkList" :key="item.id + '-' + item.studentId" class="task-card" :class="item.statusType"
				@click="goPage(item)">
				<view class="task-top">
					<view class="task-icon" :class="item.statusType">
						<up-icon :name="item.submitted ? 'checkmark-circle' : 'edit-pen'" size="20"
							:color="item.submitted ? '#5c9df6' : '#ff8d46'" />
					</view>
					<view class="task-main">
						<view class="task-headline">
							<text class="task-title">{{ item.subject }}：{{ item.title }}</text>
							<text class="task-badge" :class="item.statusType">{{ item.status }}</text>
						</view>
						<text v-if="item.studentName" class="task-student">{{ item.studentName }} 的作业</text>
						<text class="task-deadline">截止日期：{{ item.deadline }}</text>
					</view>
				</view>

				<view class="task-body">
					<text>{{ item.desc }}</text>
				</view>

				<view class="task-foot">
					<text class="task-count">{{ item.submitted ? '可查看详情与批改' : '待家长跟进' }}</text>
					<text class="task-submitted">{{ item.submitted ? '点击查看详情' : '点击提交作业' }}</text>
				</view>
			</view>
		</view>
		<app-empty v-else text="暂无作业记录，可切换孩子或调整日期筛选" top="80rpx" />
		<up-datetime-picker v-model="pickerValue" :show="showDatePicker" mode="date" @confirm="handleDateConfirm"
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
		onLoad,
		onPullDownRefresh,
		onReachBottom,
		onShow,
		onUnload
	} from '@dcloudio/uni-app';
	import {
		HOSTING_LOGOUT_EVENT,
		hasLogin,
		requireLogin
	} from '@/common/auth.js';
	import {
		getErrorMessage,
		getHomeworkList,
		getSelectedStudentId,
		getStudents,
		isPageFinished,
		isSuccess,
		normalizeHomework,
		normalizeStudent,
		setSelectedStudentId,
		unwrapPageRecords
	} from '@/common/hostingApi.js';
	import {
		formatDate,
		resolvePickerTimestamp,
		toTimestamp
	} from '@/common/dateUtil.js';
	import { PAGE_LIMIT, runListRequest } from '@/common/pageList.js';
	import { createPageCache } from '@/common/pageCache.js';

	const createDefaultRange = () => ({
		start: '',
		end: ''
	});

	const range = ref(createDefaultRange());
	const homeworkList = ref([]);
	const childList = ref([]);
	const activeIndex = ref(0);
	const viewAllChildren = ref(false);
	const showDatePicker = ref(false);
	const pickerField = ref('start');
	const pickerValue = ref(Date.now());
	const page = ref(1);
	const loading = ref(false);
	const finished = ref(false);
	const taskPageCache = createPageCache(30000);
	const activeChild = computed(() => childList.value[activeIndex.value] || {});
	const selectorLabel = computed(() => {
		if (viewAllChildren.value) {
			return '全部孩子';
		}
		return activeChild.value.name || '请选择孩子';
	});

	const buildHomeworkQuery = (studentId, pageNo = 1) => {
		const query = {
			page: pageNo,
			limit: PAGE_LIMIT,
			studentId
		};
		if (range.value.start) {
			query.startTime = range.value.start;
		}
		if (range.value.end) {
			query.endTime = range.value.end;
		}
		return query;
	};

	const fetchHomeworkByStudent = async (studentId, studentName, pageNo = 1) => {
		const res = await getHomeworkList(buildHomeworkQuery(studentId, pageNo));
		if (!isSuccess(res)) {
			throw new Error(getErrorMessage(res));
		}
		const records = unwrapPageRecords(res.data);
		return {
			records: records.map((item) => normalizeHomework(item, studentId, studentName)),
			pageData: res.data
		};
	};

	const resetHomeworkState = () => {
		homeworkList.value = [];
		childList.value = [];
		activeIndex.value = 0;
		showDatePicker.value = false;
		taskPageCache.clear();
	};

	const resolveActiveIndex = (preferredId = '') => {
		if (!childList.value.length) {
			return -1;
		}
		const preferredIndex = childList.value.findIndex((item) => String(item.id) === String(preferredId));
		return preferredIndex > -1 ? preferredIndex : 0;
	};

	const loadChildren = async () => {
		if (!hasLogin()) {
			resetHomeworkState();
			return false;
		}
		const res = await getStudents();
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res),
				icon: 'none'
			});
			return false;
		}
		childList.value = (res.data || []).map(normalizeStudent);
		const selectedIndex = resolveActiveIndex(getSelectedStudentId());
		if (selectedIndex < 0) {
			return false;
		}
		activeIndex.value = selectedIndex;
		setSelectedStudentId(activeChild.value.id);
		return true;
	};

	const openDatePicker = (field) => {
		pickerField.value = field;
		pickerValue.value = toTimestamp(range.value[field] || Date.now());
		showDatePicker.value = true;
	};

	const clearDateFilter = async () => {
		range.value = createDefaultRange();
		await loadHomework(true);
	};

	const normalizeRange = () => {
		const start = toTimestamp(range.value.start);
		const end = toTimestamp(range.value.end);
		if (start > end) {
			range.value = {
				start: range.value.end,
				end: range.value.start
			};
		}
	};

	const handleDateConfirm = async (event) => {
		const timestamp = resolvePickerTimestamp(event);
		if (timestamp == null) {
			return;
		}
		range.value[pickerField.value] = formatDate(timestamp);
		normalizeRange();
		showDatePicker.value = false;
		await loadHomework(true);
	};

	const loadHomework = async (reset = false, { showLoading = reset } = {}) => {
		if (!hasLogin()) {
			resetHomeworkState();
			return;
		}
		if (!childList.value.length) {
			homeworkList.value = [];
			return;
		}
		if (loading.value) {
			return;
		}
		if (!reset && finished.value) {
			return;
		}
		loading.value = true;
		try {
			await runListRequest({
				showLoading,
				runner: async () => {
					try {
						if (viewAllChildren.value) {
							if (!reset) {
								return;
							}
							const groups = await Promise.all(childList.value.map(async (child) => {
								try {
									const result = await fetchHomeworkByStudent(child.id, child.name, 1);
									return result.records;
								} catch (error) {
									return [];
								}
							}));
							const merged = groups.flat();
							const uniqueMap = new Map();
							merged.forEach((item) => {
								const key = `${item.id}-${item.studentId}`;
								if (!uniqueMap.has(key)) {
									uniqueMap.set(key, item);
								}
							});
							homeworkList.value = Array.from(uniqueMap.values());
							finished.value = true;
							return;
						}
						if (reset) {
							page.value = 1;
							finished.value = false;
							// 不先清空，避免切换 tab 闪白
						}
						const studentId = activeChild.value.id || getSelectedStudentId();
						if (!studentId) {
							homeworkList.value = [];
							return;
						}
						const result = await fetchHomeworkByStudent(studentId, activeChild.value.name || '', page.value);
						homeworkList.value = reset ? result.records : [...homeworkList.value, ...result.records];
						finished.value = isPageFinished(result.pageData, homeworkList.value.length);
						if (!finished.value) {
							page.value += 1;
						}
					} catch (error) {
						uni.showToast({
							title: error?.message || '作业加载失败',
							icon: 'none'
						});
					}
				}
			});
		} finally {
			loading.value = false;
		}
	};

	const toggleChild = () => {
		if (!childList.value.length) {
			uni.showToast({
				title: '请先绑定孩子',
				icon: 'none'
			});
			return;
		}
		const options = ['全部孩子', ...childList.value.map((item) => item.name)];
		uni.showActionSheet({
			itemList: options,
			success: async ({ tapIndex }) => {
				if (tapIndex === 0) {
					viewAllChildren.value = true;
				} else {
					viewAllChildren.value = false;
					activeIndex.value = tapIndex - 1;
					setSelectedStudentId(activeChild.value.id);
				}
				await loadHomework(true);
			}
		});
	};

	onShow(async () => {
		if (taskPageCache.isFresh() && homeworkList.value.length) {
			return;
		}
		const ready = await loadChildren();
		if (!ready) {
			return;
		}
		try {
			await loadHomework(true, { showLoading: !homeworkList.value.length });
			taskPageCache.mark();
		} catch (error) {
			// 失败不 mark，下次 onShow 可重试
		}
	});

	onPullDownRefresh(async () => {
		const ready = await loadChildren();
		if (!ready) {
			return;
		}
		try {
			await loadHomework(true, { showLoading: true });
			taskPageCache.mark();
		} catch (error) {
			// ignore
		}
	});

	onReachBottom(() => {
		if (!viewAllChildren.value) {
			loadHomework(false, { showLoading: false });
		}
	});

	onLoad(() => {
		uni.$on(HOSTING_LOGOUT_EVENT, resetHomeworkState);
	});

	onUnload(() => {
		uni.$off(HOSTING_LOGOUT_EVENT, resetHomeworkState);
	});

	const goPage = (item) => {
		if (!requireLogin()) {
			return;
		}
		const target = typeof item === 'string' ? item : item?.page;
		if (item?.studentId) {
			setSelectedStudentId(item.studentId);
		}
		if (!target) {
			return;
		}
		uni.navigateTo({
			url: target
		});
	};
</script>

<style lang="scss">
	.task-page {
		padding: 12rpx 32rpx 120rpx;
		background: linear-gradient(180deg, #fff8f0 0%, #f5f6f8 360rpx);
		/* #ifdef MP || APP-PLUS */
		padding-bottom: calc(120rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(120rpx + env(safe-area-inset-bottom));
		box-sizing: border-box;
		/* #endif */
	}

	.task-header {
		display: flex;
		flex-direction: column;
		gap: 24rpx;
		margin-bottom: 28rpx;
	}

	.page-title {
		font-size: 48rpx;
		font-weight: 700;
		line-height: 1.25;
		color: #273142;
	}

	.child-selector {
		display: flex;
		align-items: center;
		gap: 18rpx;
		padding: 20rpx 24rpx;
		border-radius: 28rpx;
		background: #ffffff;
		border: 2rpx solid rgba(255, 146, 76, 0.18);
		box-shadow: 0 12rpx 32rpx rgba(42, 53, 75, 0.04);
	}

	.child-selector__avatar {
		width: 72rpx;
		height: 72rpx;
		border-radius: 20rpx;
		background: #f7efe6;
		flex-shrink: 0;
	}

	.child-selector__main {
		flex: 1;
		min-width: 0;
	}

	.child-selector__label {
		display: block;
		font-size: 22rpx;
		color: #98a2b3;
	}

	.child-selector__name {
		display: block;
		margin-top: 4rpx;
		font-size: 30rpx;
		font-weight: 700;
		color: #273142;
	}

	.range-bar {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 20rpx 24rpx;
		border-radius: 28rpx;
		background: #f7f8fb;
		box-shadow: inset 0 0 0 2rpx rgba(38, 55, 77, 0.04);
	}

	.range-item {
		display: flex;
		align-items: center;
		gap: 12rpx;
		font-size: 28rpx;
		color: #667085;
	}

	.range-item--ghost {
		padding: 8rpx 16rpx;
		border-radius: 999rpx;
		background: #ffffff;
		color: #ff8d46;
		font-size: 24rpx;
	}

	.range-split {
		color: #98a2b3;
		font-size: 28rpx;
	}

	.task-list {
		display: flex;
		flex-direction: column;
		gap: 24rpx;
	}

	.task-card {
		padding: 30rpx;
		border-radius: 40rpx;
		background: #ffffff;
		border: 2rpx solid #eef2f7;
		box-shadow: 0 18rpx 48rpx rgba(35, 48, 74, 0.06);
	}

	.task-card.warn {
		border-color: rgba(255, 146, 76, 0.28);
	}

	.task-card.info {
		border-color: rgba(106, 168, 255, 0.28);
	}

	.task-top {
		display: flex;
		gap: 20rpx;
	}

	.task-icon {
		width: 68rpx;
		height: 68rpx;
		border-radius: 20rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
	}

	.task-icon.warn {
		background: rgba(255, 141, 70, 0.16);
	}

	.task-icon.info {
		background: rgba(106, 168, 255, 0.16);
	}

	.task-main {
		flex: 1;
	}

	.task-headline {
		display: flex;
		align-items: flex-start;
		justify-content: space-between;
		gap: 16rpx;
	}

	.task-title {
		flex: 1;
		font-size: 34rpx;
		font-weight: 700;
		color: #273142;
	}

	.task-badge {
		padding: 8rpx 16rpx;
		border-radius: 999rpx;
		font-size: 22rpx;
		font-weight: 600;
	}

	.task-badge.warn {
		color: #ff8d46;
		background: rgba(255, 141, 70, 0.12);
	}

	.task-badge.info {
		color: #5c9df6;
		background: rgba(92, 157, 246, 0.12);
	}

	.task-student {
		display: block;
		margin-top: 8rpx;
		font-size: 24rpx;
		color: #667085;
	}

	.task-deadline {
		display: block;
		margin-top: 8rpx;
		font-size: 24rpx;
		color: #98a2b3;
	}

	.task-body {
		margin: 28rpx 0 24rpx;
		padding: 26rpx;
		border-radius: 24rpx;
		background: #f8fafc;
		font-size: 27rpx;
		line-height: 1.7;
		color: #667085;
	}

	.task-foot {
		display: flex;
		align-items: center;
		justify-content: space-between;
		font-size: 22rpx;
	}

	.task-count {
		padding: 6rpx 14rpx;
		border-radius: 999rpx;
		background: #f2f4f7;
		color: #98a2b3;
	}

	.task-submitted {
		color: #98a2b3;
	}
</style>
