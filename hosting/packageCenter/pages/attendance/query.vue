<template>
	<view class="attendance-page">
		<parent-nav title="" background="#FF8C42" titleColor="#ffffff" subtitleColor="rgba(255, 255, 255, 0.85)"
			iconColor="#ffffff" buttonBackground="rgba(255, 255, 255, 0.22)"
			:rightActions="[{ name: 'calendar', icon: 'calendar', color: '#ffffff' }]" @action="handleNavAction" />
		<view class="hero">
			<view class="student-row">
				<image class="avatar" :src="activeChild.avatar || '/static/logo.png'" mode="aspectFill" />
				<view class="student-info" @click="toggleChild">
					<view class="student-info__head">
						<text class="name">{{ activeChild.name || studentName }}</text>
						<up-icon name="arrow-down" size="14" color="#ffffff" />
					</view>
					<text class="sub">{{ activeChild.status || '请选择已缴费孩子' }}</text>
					<text class="sub">本月累计出勤: {{ monthAttendanceDays || attendanceDays.length }}天</text>
				</view>
			</view>
		</view>

		<view class="calendar-card">
			<view class="calendar-head">
				<text class="month">{{ monthLabel }}</text>
				<view class="arrow-group">
					<up-icon name="arrow-left" size="14" color="#98a2b3" />
					<up-icon name="arrow-right" size="14" color="#98a2b3" />
				</view>
			</view>
			<view class="week-row">
				<text v-for="week in weeks" :key="week">{{ week }}</text>
			</view>
			<view class="day-grid">
				<view v-for="day in days" :key="day.value" class="day-cell"
					:class="{ active: selectedDay === day.value, muted: day.muted }" @click="selectDay(day.value)">
					<text>{{ day.value }}</text>
					<view v-if="day.hasDot" class="dot"></view>
				</view>
			</view>
		</view>

		<view class="detail-head">
			<text class="detail-title">今日明细</text>
			<text class="detail-date">{{ detailDateLabel }}</text>
		</view>

		<view class="timeline">
			<view v-for="item in attendanceTimeline" :key="item.id" class="timeline-item">
				<view class="dot-wrap" :class="item.type"></view>
				<view class="timeline-card">
					<view class="timeline-head">
						<text class="timeline-title">{{ item.status }}</text>
						<text class="timeline-time">{{ item.time }}</text>
					</view>
					<view v-if="item.desc || item.teacher" class="timeline-content">
						<text v-if="item.desc" class="timeline-desc">备注：{{ item.desc }}</text>
						<text v-if="item.teacher" class="timeline-operator">操作人：{{ item.teacher }}</text>
					</view>
				</view>
			</view>
		</view>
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
		onLoad
	} from '@dcloudio/uni-app';
	import {
		requireLogin
	} from '@/common/auth.js';
	import {
		canViewAttendance,
		getAttendanceDetail,
		getAttendanceMonth,
		getAttendanceSummary,
		getErrorMessage,
		getSelectedStudentId,
		getStudents,
		isSuccess,
		normalizeAttendanceDetail,
		normalizeAttendanceMonth,
		normalizeStudent,
		setSelectedStudentId
	} from '@/common/hostingApi.js';
	import {
		resolvePickerTimestamp
	} from '@/common/dateUtil.js';

	const weeks = ['日', '一', '二', '三', '四', '五', '六'];
	const now = new Date();
	const studentId = ref('');
	const studentName = ref('学员');
	const childList = ref([]);
	const activeIndex = ref(0);
	const attendanceDays = ref([]);
	const monthAttendanceDays = ref(0);
	const attendanceTimeline = ref([]);
	const selectedDay = ref(now.getDate());
	const selectedYear = ref(now.getFullYear());
	const selectedMonth = ref(now.getMonth() + 1);
	const showDatePicker = ref(false);
	const pickerValue = ref(now.getTime());
	const activeChild = computed(() => childList.value[activeIndex.value] || {});
	const monthLabel = computed(() => `${selectedYear.value}年${selectedMonth.value}月`);
	const detailDateLabel = computed(() =>
		`${String(selectedMonth.value).padStart(2, '0')}.${String(selectedDay.value).padStart(2, '0')}`);
	const days = computed(() => {
		const currentMonthDays = new Date(selectedYear.value, selectedMonth.value, 0).getDate();
		return Array.from({
			length: currentMonthDays
		}, (_, index) => ({
			value: index + 1,
			muted: false,
			hasDot: attendanceDays.value.includes(index + 1) && selectedDay.value !== index + 1
		}));
	});

	const findFirstAvailableIndex = () => childList.value.findIndex((item) => canViewAttendance(item));

	const resolveSelectedIndex = (preferredId) => {
		const preferredIndex = childList.value.findIndex((item) => String(item.id) === String(preferredId));
		if (preferredIndex > -1 && canViewAttendance(childList.value[preferredIndex])) {
			return preferredIndex;
		}
		return findFirstAvailableIndex();
	};

	const ensureAvailableChild = (preferredId = '') => {
		if (!childList.value.length) {
			uni.showToast({
				title: '暂无可查看学员',
				icon: 'none'
			});
			setTimeout(() => {
				uni.navigateBack();
			}, 1200);
			return false;
		}
		const selectedIndex = resolveSelectedIndex(preferredId || studentId.value || getSelectedStudentId());
		if (selectedIndex < 0) {
			uni.showToast({
				title: '当前孩子均未缴费或未入托',
				icon: 'none'
			});
			setTimeout(() => {
				uni.navigateBack();
			}, 1200);
			return false;
		}
		activeIndex.value = selectedIndex;
		studentId.value = childList.value[selectedIndex].id;
		studentName.value = childList.value[selectedIndex].name || '学员';
		setSelectedStudentId(studentId.value);
		return true;
	};

	const loadChildren = async (preferredId) => {
		const res = await getStudents();
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res),
				icon: 'none'
			});
			return false;
		}
		childList.value = (res.data || []).map(normalizeStudent);
		return ensureAvailableChild(preferredId);
	};

	const loadSummary = async () => {
		const monthText = `${selectedYear.value}-${String(selectedMonth.value).padStart(2, '0')}`;
		const res = await getAttendanceSummary({
			studentId: studentId.value,
			month: monthText
		});
		if (!isSuccess(res)) {
			return;
		}
		const data = res.data || {};
		monthAttendanceDays.value = data.monthAttendanceDays || 0;
		if (Array.isArray(data.calendarDays) && data.calendarDays.length) {
			attendanceDays.value = data.calendarDays
				.filter((item) => item.attended || item.hasRecord || item.status)
				.map((item) => Number(String(item.day || item.date || '').slice(-2)) || item.day);
		}
	};

	const loadMonth = async () => {
		const res = await getAttendanceMonth(studentId.value, selectedYear.value, selectedMonth.value);
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res),
				icon: 'none'
			});
			return;
		}
		attendanceDays.value = normalizeAttendanceMonth(res.data);
	};

	const loadDetail = async () => {
		const dateText =
			`${selectedYear.value}-${String(selectedMonth.value).padStart(2, '0')}-${String(selectedDay.value).padStart(2, '0')}`;
		const res = await getAttendanceDetail(studentId.value, dateText);
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res),
				icon: 'none'
			});
			return;
		}
		const detailData = Array.isArray(res.data) ? (res.data[0] || {}) : (res.data || {});
		attendanceTimeline.value = normalizeAttendanceDetail(detailData);
		studentName.value = detailData && (detailData.studentName || detailData.name) || activeChild.value.name ||
			studentName.value;
	};

	const refreshAttendance = async () => {
		attendanceDays.value = [];
		attendanceTimeline.value = [];
		await loadSummary();
		await loadMonth();
		await loadDetail();
	};

	onLoad(async (options) => {
		if (!requireLogin()) {
			return;
		}
		const ready = await loadChildren(options.studentId || getSelectedStudentId());
		if (ready) {
			refreshAttendance();
		}
	});

	const toggleChild = () => {
		if (!childList.value.length) {
			return;
		}
		uni.showActionSheet({
			itemList: childList.value.map((item) => `${item.name}（${item.status || '未知状态'}）`),
			success: ({
				tapIndex
			}) => {
				const nextChild = childList.value[tapIndex];
				if (!canViewAttendance(nextChild)) {
					uni.showToast({
						title: nextChild.status || '该孩子未缴费/未入托，暂不可查看',
						icon: 'none'
					});
					return;
				}
				activeIndex.value = tapIndex;
				studentId.value = nextChild.id;
				studentName.value = nextChild.name || '学员';
				setSelectedStudentId(studentId.value);
				refreshAttendance();
			}
		});
	};

	const handleNavAction = (name) => {
		if (name === 'calendar') {
			pickDate();
		}
	};
	const pickDate = () => {
		pickerValue.value = new Date(selectedYear.value, selectedMonth.value - 1, selectedDay.value).getTime();
		showDatePicker.value = true;
	};
	const handleDateConfirm = (event) => {
		const timestamp = resolvePickerTimestamp(event);
		if (timestamp == null) {
			return;
		}
		const date = new Date(timestamp);
		selectedYear.value = date.getFullYear();
		selectedMonth.value = date.getMonth() + 1;
		selectedDay.value = date.getDate();
		showDatePicker.value = false;
		loadMonth();
		loadDetail();
	};
	const selectDay = (value) => {
		selectedDay.value = value;
		loadDetail();
	};
</script>

<style lang="scss">
	.attendance-page {}

	.hero {
		padding: 24rpx 30rpx calc(120rpx + constant(safe-area-inset-bottom));
		padding: 24rpx 30rpx calc(120rpx + env(safe-area-inset-bottom));
		background: linear-gradient(180deg, #ff9347 0%, #ff8a3d 100%);
	}

	.student-row,
	.calendar-head,
	.timeline-head,
	.detail-head {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.student-row {
		justify-content: flex-start;
		gap: 22rpx;
		margin-top: 24rpx;
	}

	.student-info {
		min-width: 0;
		flex: 1;
	}

	.student-info__head {
		display: flex;
		align-items: center;
		gap: 10rpx;
	}

	.avatar {
		width: 150rpx;
		height: 150rpx;
		border-radius: 28rpx;
		background: rgba(255, 255, 255, 0.3);
	}

	.name {
		display: block;
		font-size: 48rpx;
		font-weight: 700;
		color: #ffffff;
	}

	.sub {
		display: block;
		margin-top: 8rpx;
		font-size: 26rpx;
		color: rgba(255, 255, 255, 0.85);
	}

	.calendar-card {
		margin-top: -72rpx;
		padding: 34rpx 28rpx;
		border-radius: 42rpx 42rpx 0 0;
		background: #ffffff;
	}

	.month,
	.detail-title {
		font-size: 40rpx;
		font-weight: 700;
		color: #273142;
	}

	.arrow-group {
		display: flex;
		gap: 14rpx;
	}

	.week-row,
	.day-grid {
		display: grid;
		grid-template-columns: repeat(7, 1fr);
		text-align: center;
	}

	.week-row {
		margin-top: 28rpx;
		font-size: 24rpx;
		color: #98a2b3;
	}

	.day-grid {
		gap: 16rpx 0;
		margin-top: 24rpx;
	}

	.day-cell {
		position: relative;
		height: 68rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 34rpx;
		color: #273142;
	}

	.day-cell.muted {
		color: #d0d5dd;
	}

	.day-cell.active {
		width: 68rpx;
		margin: 0 auto;
		border-radius: 22rpx;
		background: #ff8d46;
		color: #ffffff;
	}

	.dot {
		position: absolute;
		bottom: 4rpx;
		left: 50%;
		transform: translateX(-50%);
		width: 8rpx;
		height: 8rpx;
		border-radius: 50%;
		background: #ff8d46;
	}

	.detail-head {
		padding: 30rpx 28rpx 0;
		justify-content: flex-start;
		gap: 14rpx;
	}

	.detail-date {
		font-size: 24rpx;
		color: #98a2b3;
	}

	.timeline {
		padding: 18rpx 28rpx 40rpx;
	}

	.timeline-item {
		display: flex;
		gap: 20rpx;
		margin-top: 26rpx;
	}

	.dot-wrap {
		width: 26rpx;
		height: 26rpx;
		margin-top: 24rpx;
		border-radius: 50%;
		position: relative;
		flex-shrink: 0;
	}

	.dot-wrap::after {
		content: '';
		position: absolute;
		top: 30rpx;
		left: 12rpx;
		width: 2rpx;
		height: 220rpx;
		background: repeating-linear-gradient(to bottom, #d8dde6 0 10rpx, transparent 10rpx 18rpx);
	}

	.timeline-item:last-child .dot-wrap::after {
		display: none;
	}

	.dot-wrap.in {
		background: rgba(255, 141, 70, 0.22);
	}

	.dot-wrap.out {
		background: rgba(106, 168, 255, 0.22);
	}

	.timeline-card {
		flex: 1;
		padding: 28rpx;
		border-radius: 30rpx;
		background: #f8fafc;
	}

	.timeline-title {
		font-size: 30rpx;
		font-weight: 700;
		color: #273142;
		flex: 1;
	}

	.timeline-time {
		font-size: 24rpx;
		color: #98a2b3;
		white-space: nowrap;
	}

	.timeline-content {
		display: flex;
		flex-direction: column;
		gap: 8rpx;
		margin-top: 18rpx;
	}

	.timeline-desc,
	.timeline-operator {
		font-size: 24rpx;
		line-height: 1.7;
		color: #667085;
	}
</style>
