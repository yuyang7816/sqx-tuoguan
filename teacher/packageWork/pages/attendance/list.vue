<template>
	<view class="teacher-page">
		<teacher-nav title="学生考勤" background="#ffffff" />
		<view class="teacher-content">
			<view class="tab-row">
				<view v-for="(item, index) in attendanceTabs" :key="item" class="tab-chip"
					:class="{ active: activeTab === index }" @click="switchTab(index)">
					{{ item }}
				</view>
			</view>

			<view class="filter-row">
				<view class="search-card teacher-search-shell">
					<up-search v-model="keyword" placeholder="搜索学生姓名..." :showAction="false" bgColor="#FFFFFF"
						@search="loadAttendance(true)" @clear="loadAttendance(true)" @change="() => {}" />
				</view>
			</view>

			<view v-if="filteredList.length" class="card-list">
				<view v-for="item in filteredList" :key="item.id" class="teacher-card attendance-card" :class="{
						'attendance-card--disabled': isUnavailableStudent(item),
						'attendance-card--clickable': !isUnavailableStudent(item)
					}" @click="openDetail(item)">
					<view class="attendance-card__left">
						<image class="attendance-avatar__img" :src="item.avatar?item.avatar:'/static/logo.png'"
							mode="aspectFill" />
						<view class="attendance-card__main">
							<view class="attendance-card__name-row">
								<view class="attendance-card__name">{{ item.name }}</view>
								<view class="teacher-pill attendance-status-pill"
									:class="resolveStatusClass(item.studentStatus)">{{ item.status }}</view>
								<text class="code">学号: {{ item.code }}</text>
							</view>
							<view class="teacher-desc">{{ item.time ? `签到时间: ${item.time}` : item.status }}</view>
						</view>
					</view>
					<view class="attendance-card__actions">
						<view v-if="isUnavailableStudent(item)" class="teacher-pill attendance-card__disabled-tag">不可考勤
						</view>
						<view v-else-if="item.action === 'sign'" class="action-row">
							<up-button type="primary" size="mini" shape="circle" :customStyle="primaryMini"
								@click.stop="signIn(item)">签到</up-button>
							<up-button size="mini" shape="circle" :customStyle="ghostMini"
								@click.stop="leave(item)">请假</up-button>
						</view>
						<view v-else-if="item.action === 'info'" class="teacher-pill pill-orange">{{ item.status }}
						</view>
						<view v-else class="action-row">
							<view class="icon-btn"><up-icon name="phone" size="18" color="#94A3B8" /></view>
						</view>
					</view>
				</view>
			</view>
			<app-empty v-else text="当前条件下没有考勤记录" top="90rpx" />
		</view>

		<view v-if="showBatchSign" class="teacher-bottom-bar bottombtn">
			<up-button type="primary" shape="circle" :customStyle="bottomBtn" @click="batchSign">
				<view class="teacher-bottom-bar-icon">
					<up-icon name="/packageWork/static/image/allqd.png" size="22" color="#5B9DFF" />
				</view>
				一键完成全班签到
			</up-button>
		</view>
		<login-required-popup />
	</view>
</template>

<script setup>
	import {
		computed,
		ref
	} from 'vue';
	import {
		onPullDownRefresh,
		onReachBottom,
		onShow
	} from '@dcloudio/uni-app';
	import {
		requireLogin
	} from '@/common/auth.js';
	import { PAGE_LIMIT, runListRequest } from '@/common/pageList.js';
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import {
		batchSignAttendance,
		getAttendanceClassList,
		getErrorMessage,
		getSelectedClassId,
		isPageFinished,
		isSuccess,
		normalizeAttendanceItem,
		registerAttendanceLeave,
		signAttendance,
		unwrapPageRecords
	} from '@/common/teacherHostingApi';
	const keyword = ref('');
	const activeTab = ref(0);
	const list = ref([]);
	const page = ref(1);
	const loading = ref(false);
	const finished = ref(false);
	const summary = ref({
		totalCount: 0,
		checkedInCount: 0,
		absentCount: 0,
		leaveCount: 0
	});
	const tabStatusMap = {
		1: 21,
		2: 40,
		3: 31
	};
	const attendanceTabs = computed(() => [`全部(${summary.value.totalCount})`, `已出勤(${summary.value.checkedInCount})`,
		`缺勤(${summary.value.absentCount})`, `请假(${summary.value.leaveCount})`
	]);

	const filteredList = computed(() => list.value);
	const showBatchSign = computed(() => list.value.length > 0 && list.value.some((item) => item.action === 'sign'));

	function isUnavailableStudent(item) {
		return [10, 11].includes(Number(item.studentStatus));
	}

	function resolveStatusClass(status) {
		if ([10, 11].includes(Number(status))) {
			return 'attendance-status-pill--muted';
		}
		if ([20].includes(Number(status))) {
			return 'attendance-status-pill--pending';
		}
		if ([21, 22, 50].includes(Number(status))) {
			return 'attendance-status-pill--info';
		}
		if ([30, 31, 40].includes(Number(status))) {
			return 'attendance-status-pill--warn';
		}
		return 'attendance-status-pill--muted';
	}

	function switchTab(index) {
		if (activeTab.value === index) {
			return;
		}
		activeTab.value = index;
		loadAttendance(true);
	}

	const loadAttendance = async (reset = false, { showLoading = reset } = {}) => {
		if (!requireLogin()) {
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
					if (reset) {
						page.value = 1;
						finished.value = false;
					}
					const res = await getAttendanceClassList({
						classId: getSelectedClassId(),
						attendanceDate: new Date().toISOString().slice(0, 10),
						studentStatus: tabStatusMap[activeTab.value] || null,
						keyword: keyword.value || undefined,
						page: page.value,
						limit: PAGE_LIMIT
					});
					if (!isSuccess(res)) {
						uni.showToast({
							title: getErrorMessage(res),
							icon: 'none'
						});
						return;
					}
					const data = res.data || {};
					summary.value = {
						totalCount: data.totalCount || 0,
						checkedInCount: data.checkedInCount || 0,
						absentCount: data.absentCount || 0,
						leaveCount: data.leaveCount || 0
					};
					const itemsPage = data.items && typeof data.items === 'object' && !Array.isArray(data.items)
						? data.items
						: data;
					const records = unwrapPageRecords(data.items != null ? data.items : data).map(normalizeAttendanceItem);
					list.value = reset ? records : [...list.value, ...records];
					finished.value = isPageFinished(itemsPage, list.value.length);
					if (!finished.value) {
						page.value += 1;
					}
				}
			});
		} finally {
			loading.value = false;
		}
	};
	onShow(() => {
		loadAttendance(true, { showLoading: !list.value.length });
	});

	onPullDownRefresh(() => {
		loadAttendance(true, { showLoading: true });
	});

	onReachBottom(() => {
		loadAttendance(false, { showLoading: false });
	});

	const primaryMini = {
		background: 'var(--teacher-primary)',
		border: 'none',
		padding: '0 26rpx',
		height: '60rpx'
	};
	const ghostMini = {
		background: '#F4F6FA',
		color: '#475569',
		border: 'none',
		padding: '0 26rpx',
		height: '60rpx'
	};
	const bottomBtn = {
		background: 'var(--teacher-secondary)',
		border: 'none',
		height: '88rpx',
		boxShadow: '0 18rpx 30rpx rgba(91,157,255,0.26)'
	};

	function openDetail(item) {
		if (!requireLogin()) {
			return;
		}
		if (isUnavailableStudent(item)) {
			toast(item.status || '当前学员暂不可查看考勤详情');
			return;
		}
		uni.navigateTo({
			url: `/packageWork/pages/attendance/detail?studentId=${item.studentId}`
		});
	}

	async function signIn(item) {
		if (!requireLogin()) {
			return;
		}
		const res = await signAttendance({
			studentId: item.studentId,
			classId: getSelectedClassId(),
			attendanceDate: new Date().toISOString().slice(0, 10),
			status: 2,
			temperature: 36.5,
			healthNote: '精神状态良好'
		});
		if (!isSuccess(res)) {
			toast(getErrorMessage(res));
			return;
		}
		loadAttendance(true);
		toast(`已为${item.name}签到`);
	}

	async function leave(item) {
		if (!requireLogin()) {
			return;
		}
		const res = await registerAttendanceLeave({
			studentId: item.studentId,
			classId: getSelectedClassId(),
			leaveType: 1,
			leaveDate: new Date().toISOString().slice(0, 10),
			reason: '教师登记请假'
		});
		if (!isSuccess(res)) {
			toast(getErrorMessage(res));
			return;
		}
		loadAttendance(true);
		toast(`已登记${item.name}请假`);
	}

	function toast(title) {
		uni.showToast({
			title,
			icon: 'none'
		});
	}

	async function batchSign() {
		if (!requireLogin()) {
			return;
		}
		const unsignedIds = list.value.filter((item) => item.action === 'sign').map((item) => item.studentId);
		if (!unsignedIds.length) {
			toast('当前没有待签到学员');
			return;
		}
		const res = await batchSignAttendance({
			classId: getSelectedClassId(),
			attendanceDate: new Date().toISOString().slice(0, 10),
			status: 2,
			studentIds: unsignedIds
		});
		if (!isSuccess(res)) {
			toast(getErrorMessage(res));
			return;
		}
		loadAttendance(true);
		toast('已完成全班签到');
	}
</script>

<style lang="scss">
	.teacher-search-shell {
		width: calc(100% - 36rpx) !important;
	}

	.tab-row {
		display: flex;
		gap: 16rpx;
		overflow-x: auto;
		padding-bottom: 6rpx;
	}

	.tab-chip {
		font-size: 26rpx;
		padding: 18rpx 26rpx;
		border-radius: 999rpx;
		color: var(--teacher-subtext);
		white-space: nowrap;
		background: rgba(255, 255, 255, 0.58);
	}

	.tab-chip.active {
		background: var(--teacher-primary);
		color: #fff;
		box-shadow: 0 12rpx 24rpx rgba(255, 140, 66, 0.22);
	}

	.filter-row {
		margin-top: 24rpx;
		width: 100%;
	}

	.search-card {
		width: 100%;
		display: block;
	}

	.icon-btn {
		width: 84rpx;
		height: 84rpx;
		border-radius: 24rpx;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.card-list {
		margin-top: 24rpx;
		display: flex;
		flex-direction: column;
		gap: 18rpx;
	}

	.attendance-card {
		padding: 24rpx 26rpx;
		display: flex;
		align-items: center;
		justify-content: space-between;
		border: 2rpx solid rgba(255, 255, 255, 0.72);
		transition: opacity 0.2s ease, transform 0.2s ease;
	}

	.attendance-card--clickable {
		cursor: pointer;
	}

	.attendance-card--disabled {
		opacity: 0.76;
		background: #F8FAFC;
		border-color: #E2E8F0;
	}

	.attendance-card__left,
	.action-row {
		display: flex;
		align-items: center;
		gap: 16rpx;
	}

	.attendance-card__left {
		flex: 1;
		min-width: 0;
	}

	.attendance-card__main {
		min-width: 0;
	}

	.attendance-card__actions {
		margin-left: 16rpx;
	}

	.attendance-avatar__img {
		width: 80rpx;
		height: 80rpx;
		border-radius: 50%;
	}

	.attendance-card__name-row {
		display: flex;
		align-items: center;
		gap: 10rpx;
		flex-wrap: wrap;
	}

	.attendance-card__name {
		font-size: 32rpx;
		font-weight: 700;
		white-space: nowrap;
	}

	.code {
		font-size: 22rpx;
		color: var(--teacher-secondary);
	}

	.attendance-status-pill {
		padding: 8rpx 18rpx;
		font-size: 22rpx;
		line-height: 1;
	}

	.attendance-status-pill--muted {
		background: #E2E8F0;
		color: #64748B;
	}

	.attendance-status-pill--pending {
		background: #FEF3C7;
		color: #D97706;
	}

	.attendance-status-pill--info {
		background: #DBEAFE;
		color: #2563EB;
	}

	.attendance-status-pill--warn {
		background: #FEE2E2;
		color: #DC2626;
	}

	.attendance-card__disabled-tag {
		background: #E2E8F0;
		color: #64748B;
	}

	.icon-btn {
		background: #f8fafc;
	}

	.bottombtn {
		width: 440rpx;
		height: auto;
		padding: 0;
		// margin: 0 32rpx calc(20rpx + env(safe-area-inset-bottom));
		margin: 0 auto;
		background: transparent !important;
		backdrop-filter: none;
	}

	.teacher-bottom-bar-icon {
		margin-right: 20rpx;
	}
</style>
