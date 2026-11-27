<template>
	<view class="teacher-page">
		<teacher-nav title="考勤详情" background="#ffffff" />
		<view class="teacher-content detail-page">
			<view class="teacher-card profile-card">
				<up-avatar :src="detail.avatar" size="72" />
				<view class="profile-card__body">
					<view class="profile-card__name-row">
						<view class="profile-card__name">{{ detail.name || '学员' }}</view>
						<view v-if="detail.sexText" class="teacher-pill" :class="detail.sex === 1 ? 'pill-boy' : 'pill-girl'">
							{{ detail.sexText }}
						</view>
					</view>
					<view class="tag-row">
						<view class="teacher-pill pill-xh">学号: {{ detail.code || '--' }}</view>
						<view class="teacher-pill pill-gray">{{ detail.className || '--' }}</view>
					</view>
				</view>
			</view>

			<view class="teacher-card time-card">
				<view class="teacher-desc time-card__label">打卡时间</view>
				<view class="time-card__value">{{ detail.time || '--' }}</view>
				<view class="time-card__date">{{ detail.date || '--' }}</view>
			</view>

			<view class="field-title">考勤状态</view>
			<view class="teacher-card status-select" @click="showStatusPicker = true">
				<text class="status-select__value">{{ status }}</text>
				<up-icon name="arrow-down" size="16" color="#94A3B8" />
			</view>

			<view class="field-title">补签/异常</view>
			<view class="teacher-card textarea-box">
				<textarea v-model="remark" placeholder="输入说明..." auto-height maxlength="120"></textarea>
			</view>

			<view class="field-title history-head">历史考勤记录 <up-icon name="clock" size="18" color="#5B9DFF" /></view>
			<view class="history-list">
				<view v-for="item in history" :key="item.id" class="teacher-card history-item">
					<view>{{ item.date }}</view>
					<view :class="resolveHistoryClass(item)">
						<text v-if="item.isLeave">{{ item.type }}</text>
						<text v-if="item.isLeave && item.time"> · {{ item.time }}</text>
						<text v-else-if="!item.isLeave">{{ item.time }} {{ item.type }}</text>
					</view>
				</view>
				<view v-if="!history.length" class="teacher-card history-empty">暂无历史记录</view>
			</view>
		</view>

		<up-picker :show="showStatusPicker" :columns="statusColumns" keyName="label" @confirm="handleStatusConfirm"
			@cancel="showStatusPicker = false" @close="showStatusPicker = false"></up-picker>

		<view class="teacher-bottom-bar action-bar">
			<up-button shape="circle" :customStyle="cancelBtn" @click="goBack">取消</up-button>
			<up-button type="primary" shape="circle" :customStyle="saveBtn" @click="save">保存修改</up-button>
		</view>
		<login-required-popup />
	</view>
</template>

<script setup>
	import {
		ref
	} from 'vue';
	import { onLoad } from '@dcloudio/uni-app';
	import { requireLogin } from '@/common/auth.js';
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import { formatLeaveTimeRange } from '@/common/dateUtil.js';
	import {
		getStudentDetail,
		getAttendanceDetail,
		getErrorMessage,
		getSelectedClassId,
		isSuccess,
		saveAttendance
	} from '@/common/teacherHostingApi';

	const statusOptions = [{
		label: '未入托',
		studentStatus: 11
	}, {
		label: '未缴费',
		studentStatus: 10
	}, {
		label: '待签到',
		studentStatus: 20
	}, {
		label: '在校',
		studentStatus: 21
	}, {
		label: '已离校',
		studentStatus: 22
	}, {
		label: '请假申请中',
		studentStatus: 30
	}, {
		label: '请假中',
		studentStatus: 31
	}, {
		label: '缺勤',
		studentStatus: 40
	}, {
		label: '超时待接',
		studentStatus: 50
	}];
	const studentStatusMap = statusOptions.reduce((acc, item) => ({
		...acc,
		[item.label]: item.studentStatus
	}), {});
	const statusColumns = [statusOptions.map((item) => ({
		label: item.label,
		value: item.label
	}))];
	const status = ref('待签到');
	const showStatusPicker = ref(false);
	const remark = ref('');
	const detail = ref({
		studentId: '',
		avatar: '/static/logo.png',
		name: '',
		sex: 0,
		sexText: '',
		code: '',
		className: '',
		time: '',
		date: ''
	});
	const history = ref([]);

	function formatAttendanceTime(value) {
		const text = `${value || ''}`.trim();
		if (!text) {
			return {
				time: '--',
				date: '--'
			};
		}
		const normalized = text.replace('T', ' ');
		const parts = normalized.split(' ');
		if (parts.length >= 2) {
			return {
				time: parts[1].slice(0, 8) || '--',
				date: parts[0] || '--'
			};
		}
		if (/^\d{2}:\d{2}(:\d{2})?$/.test(normalized)) {
			return {
				time: normalized,
				date: '--'
			};
		}
		return {
			time: normalized,
			date: '--'
		};
	}

	function formatHistoryDate(value) {
		const text = `${value || ''}`.trim();
		if (!text) {
			return '--';
		}
		const dateText = text.replace(/T.*/, '');
		const parts = dateText.split('-');
		if (parts.length === 3) {
			return `${parts[1]}月${parts[2]}日`;
		}
		return text;
	}

	function isLeaveStatus(status) {
		const code = Number(status);
		return code === 30 || code === 31;
	}

	function normalizeHistoryRecord(item = {}, index = 0) {
		const leave = isLeaveStatus(item.studentStatus);
		const date = item.dateLabel || formatHistoryDate(item.date || item.attendanceDate);
		if (leave) {
			const leaveTime = formatLeaveTimeRange(item.leaveStartTime, item.leaveEndTime);
			return {
				id: item.recordId || `${date}-${index}`,
				date,
				time: leaveTime,
				type: item.leaveTypeText || '请假',
				isLeave: true
			};
		}
		const checkInText = item.checkInTime || '';
		const parsedTime = formatAttendanceTime(checkInText);
		return {
			id: item.recordId || `${date}-${index}`,
			date,
			time: item.timeLabel || parsedTime.time,
			type: item.studentStatusText || '暂无记录',
			isLeave: false
		};
	}

	function resolveHistoryClass(item) {
		if (item.isLeave) {
			return 'warn';
		}
		return item.type === '正常' ? 'ok' : 'warn';
	}

	onLoad(async (options) => {
		if (!requireLogin()) {
			return;
		}
		if (!options.studentId) {
			return;
		}
		const attendanceDate = new Date().toISOString().slice(0, 10);
		const [attendanceRes, studentRes] = await Promise.all([
			getAttendanceDetail({
				studentId: options.studentId,
				classId: getSelectedClassId(),
				attendanceDate
			}),
			getStudentDetail(options.studentId)
		]);
		if (!isSuccess(attendanceRes)) {
			uni.showToast({ title: getErrorMessage(attendanceRes), icon: 'none' });
			return;
		}
		const data = attendanceRes.data || {};
		const studentData = isSuccess(studentRes) ? (studentRes.data || {}) : {};
		const studentSex = Number(studentData.sex) || 0;
		const checkInText = data.checkInTime || data.inSchoolTime || '';
		const parsedTime = formatAttendanceTime(checkInText);
		detail.value = {
			studentId: data.studentId || options.studentId || '',
			avatar: studentData.avatar || studentData.avatarUrl || studentData.headImg || data.avatar || '/static/logo.png',
			name: studentData.name || studentData.studentName || data.studentName || data.name || '',
			sex: studentSex,
			sexText: studentSex === 1 ? '男' : (studentSex === 2 ? '女' : ''),
			code: studentData.studentNo || studentData.studentCode || data.studentNo || data.studentCode || data.code || '--',
			className: studentData.className || data.className || '--',
			time: parsedTime.time,
			date: parsedTime.date !== '--' ? parsedTime.date : (data.attendanceDate || attendanceDate)
		};
		status.value = data.studentStatusText || status.value;
		remark.value = data.remark || '';
		history.value = (data.historyRecords || []).map((item, index) => normalizeHistoryRecord(item, index));
	});

	const cancelBtn = {
		background: '#EEF2F7',
		color: '#64748B',
		border: 'none',
		flex: 1,
		height: '88rpx'
	};
	const saveBtn = {
		background: 'var(--teacher-primary)',
		border: 'none',
		flex: 2,
		height: '88rpx',
		boxShadow: '0 16rpx 28rpx rgba(255,140,66,0.24)'
	};

	async function save() {
		if (!requireLogin()) {
			return;
		}
		const res = await saveAttendance({
			studentId: detail.value.studentId,
			classId: getSelectedClassId(),
			attendanceDate: detail.value.date,
			studentStatus: studentStatusMap[status.value] || 20,
			remark: remark.value,
			temperature: '',
			healthNote: ''
		});
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		uni.showToast({
			title: '已保存考勤记录',
			icon: 'none'
		});
		setTimeout(() => {
			uni.navigateBack();
		}, 1500);
	}

	function handleStatusConfirm(e) {
		const selected = e.value && e.value[0];
		status.value = selected ? selected.value : status.value;
		showStatusPicker.value = false;
	}

	function goBack() {
		uni.navigateBack();
	}
</script>

<style lang="scss">
	.detail-page {
		padding-top: 20rpx;
	}

	.profile-card,
	.tag-row,
	.status-box,
	.action-bar,
	.history-item {
		display: flex;
		align-items: center;
	}

	.profile-card {
		gap: 20rpx;
		padding: 30rpx;
	}

	.profile-card__body {
		flex: 1;
	}

	.profile-card__name-row {
		display: flex;
		align-items: center;
		gap: 12rpx;
		flex-wrap: wrap;
	}

	.profile-card__name {
		font-size: 42rpx;
		font-weight: 700;
	}

	.tag-row {
		gap: 12rpx;
		margin-top: 14rpx;
	}

	.pill-gray {
		background: #F4F6FA;
		color: var(--teacher-muted);
	}

	.pill-boy {
		background: #E0F2FE;
		color: #0284C7;
	}

	.pill-girl {
		background: #FCE7F3;
		color: #DB2777;
	}

	.clock-grid {
		margin-top: 22rpx;
	}

	.time-card {
		margin-top: 22rpx;
		padding: 32rpx 26rpx;
		display: flex;
		flex-direction: column;
		align-items: center;
		text-align: center;
	}

	.time-card__label {
		width: 100%;
	}

	.time-card__value {
		margin-top: 16rpx;
		font-size: 64rpx;
		font-weight: 700;
		line-height: 1.1;
		color: #1E293B;
	}

	.time-card__date {
		margin-top: 10rpx;
		font-size: 26rpx;
		color: #16A34A;
	}

	.field-title {
		margin: 30rpx 0 16rpx;
		font-size: 32rpx;
		font-weight: 700;
	}

	.status-select {
		padding: 26rpx 24rpx;
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.status-select__value {
		font-size: 32rpx;
		color: #374151;
	}

	.textarea-box {
		padding: 24rpx;
		border: 2rpx solid rgba(255, 255, 255, 0.7);
	}

	.textarea-box textarea {
		width: 100%;
		min-height: 180rpx;
		font-size: 28rpx;
	}

	.history-head {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.history-list {
		display: flex;
		flex-direction: column;
		gap: 16rpx;
	}

	.history-item {
		justify-content: space-between;
		padding: 24rpx 26rpx;
	}

	.history-empty {
		justify-content: center;
		padding: 28rpx 26rpx;
		color: var(--teacher-muted);
		font-size: 26rpx;
	}

	.ok {
		color: var(--teacher-success);
	}

	.warn {
		color: var(--teacher-primary);
	}

	.action-bar {
		gap: 16rpx;
	}

	.pill-xh {
		background-color: #EFF6FF;
		color: #5BA0E8;
	}
</style>
