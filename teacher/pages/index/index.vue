<template>
	<view class="teacher-page workbench-page" :style="safeAreaVars">
		<status-bar-spacer background="transparent" />
		<view class="hero">
			<view class="hero__top safe-header-row">
				<view>
					<view class="hero__title">{{ periodGreeting }}，{{ dashboardData.teacher.name }}</view>
					<view class="hero__meta-row">
						<view class="hero__campus" @click="openCampusPopup">
							<up-icon name="map" size="14" color="#FFB58B" />
							<text>{{ currentSchoolName || '未设置校区' }}</text>
							<up-icon name="arrow-down" size="12" color="#94A3B8" />
						</view>
						<view class="hero__class" @click="switchClass">
							<up-icon name="account" size="14" color="#FFB58B" />
							<text>{{ currentClassName }}</text>
							<up-icon name="arrow-down" size="12" color="#94A3B8" />
						</view>
					</view>
				</view>
				<view class="hero__avatar" @click="switchTab('/pages/my/my')">
					<up-avatar :src="dashboardData.teacher.avatar" size="52" />
					<view class="hero__badge"></view>
				</view>
			</view>

			<view class="hero__stats teacher-card">
				<view class="hero__stat-main">
					<text class="hero__label">今日应到学员</text>
					<text class="hero__value">{{ dashboardData.todayStats.arrived }}<text
							class="hero__unit">人</text></text>
				</view>
				<view class="hero__divider"></view>
				<view class="hero__stat-side">
					<view>
						<text class="hero__label">已签到</text>
						<text class="hero__value hero__value--small">{{ dashboardData.todayStats.signed }}</text>
					</view>
					<view>
						<text class="hero__label">请假</text>
						<text class="hero__value hero__value--small">{{ dashboardData.todayStats.leaveCount }}</text>
					</view>
				</view>
			</view>

			<view class="teacher-grid-2 quick-metrics">
				<view class="metric-card teacher-card" @click="navigate('/packageWork/pages/pickup/index')">
					<view class="metric-card__title flex align-center justify-between">
						待接送
						<image src="/static/image/index/djs.png" mode=""></image>
					</view>
					<view class="metric-card__value">{{ dashboardData.todayStats.pendingPickup }}</view>
					<view class="metric-card__desc">需确认身份</view>
				</view>
				<view class="metric-card teacher-card metric-card--orange"
					@click="navigate(dashboardData.todayStats.pendingCorrect > 0 ? '/packageWork/pages/error/pending' : '/packageWork/pages/homework/list')">
					<view class="metric-card__title flex align-center justify-between">
						{{ dashboardData.todayStats.pendingCorrect > 0 ? '待核销错题' : '待改作业' }}
						<image src="/static/image/index/dgzy.png" mode=""></image>
					</view>
					<view class="metric-card__value">
						{{ dashboardData.todayStats.pendingCorrect > 0 ? dashboardData.todayStats.pendingCorrect : dashboardData.todayStats.pendingHomework }}
					</view>
					<view class="metric-card__desc" @click.stop="navigate('/packageWork/pages/homework/list')">
						{{ dashboardData.todayStats.pendingCorrect > 0
							? `作业待改 ${dashboardData.todayStats.pendingHomework}`
							: (classOptions.length ? `${classOptions.length} 个班级可切换` : '待选择班级') }}
					</view>
				</view>
			</view>
		</view>

		<view class="teacher-content teacher-content--tab">
			<view class="teacher-section-title">
				<text>待办提醒</text>
				<text v-if="dashboardData.reminders.length" class="teacher-more" @click="navigate('/packageWork/pages/leave/list')">查看全部</text>
			</view>
			<view v-if="dashboardData.reminders.length" class="reminder-list">
				<view v-for="item in dashboardData.reminders" :key="item.id" class="reminder teacher-card"
					:class="`reminder--${item.accent}`" @click="navigate(item.page)">
					<view class="reminder__icon" :class="`reminder__icon--${item.accent}`">
						<up-icon :name="item.icon" size="20" :color="iconColor(item.accent)" />
					</view>
					<view class="reminder__body">
						<view class="reminder__title">{{ item.title }}</view>
						<view class="teacher-desc reminder__desc">{{ item.desc }}</view>
					</view>
					<view class="reminder__action" :class="`reminder__action--${item.accent}`">{{ item.action }}</view>
				</view>
			</view>
			<view v-else class="reminder-empty teacher-card">
				<text class="reminder-empty__text">今日暂无待办</text>
			</view>

			<view class="teacher-section-title section-spacer">
				<text>常用功能</text>
			</view>
			<view class="shortcut-grid">
				<view v-for="item in dashboardData.shortcuts" :key="item.title" class="shortcut teacher-card"
					@click="navigate(item.page)">
					<view class="shortcut__icon" :style="{ background: item.color + '18', color: item.color }">
						<up-icon :name="item.icon" size="28" :color="item.color" />
					</view>
					<text class="shortcut__label">{{ item.title }}</text>
				</view>
			</view>

			<view class="teacher-section-title section-spacer">
				<text>负责班级</text>
			</view>
			<view class="class-list">
				<view v-for="item in dashboardData.classes" :key="item.id"
					class="class-card teacher-card class-card--orange"
					@click="openClass(item)">
					<view class="class-card__head">
						<view class="class-card__title">{{ item.title }}</view>
						<view class="class-status class-status--orange">
							{{ item.status }}
						</view>
					</view>
					<view class="class-card__meta">班主任：{{ item.teacher }} · {{ item.count }}位学员</view>
					<view v-if="item.showAvatars && item.avatars && item.avatars.length" class="class-card__foot">
						<up-avatar-group :urls="item.avatars" size="22" gap="0.45"></up-avatar-group>
						<text class="class-card__note">{{ item.note }}</text>
					</view>
					<view v-else class="class-card__foot class-card__foot--plain">
						<text class="class-card__schedule">{{ item.note }}</text>
					</view>
				</view>
			</view>
		</view>
		<login-required-popup />
		<up-popup :show="showClassPopup" mode="bottom" :round="32" @close="closeClassPopup">
			<view class="class-popup">
				<view class="class-popup__head">
					<view>
						<view class="class-popup__title">切换班级</view>
						<view class="class-popup__desc">{{ currentSchoolName }}</view>
					</view>
					<view class="class-popup__close" @click="closeClassPopup">
						<up-icon name="close" size="16" color="#98A2B3" />
					</view>
				</view>
				<scroll-view scroll-y enable-flex class="class-popup__body">
					<view v-for="group in classGroupOptions" :key="group.gradeId || group.gradeName"
						class="class-group">
						<view class="class-group__title">{{ group.gradeName || '未分年级' }}</view>
						<view class="class-group__list">
							<view v-for="item in group.classes" :key="item.classId" class="class-option"
								:class="{ 'class-option--active': `${item.classId}` === `${currentClassId}` }"
								@click="chooseClass(item)">
								<view>
									<view class="class-option__name">{{ item.className }}</view>
									<view class="class-option__meta">{{ item.studentCount || 0 }} 位学员</view>
								</view>
								<up-icon
									:name="`${item.classId}` === `${currentClassId}` ? 'checkmark-circle-fill' : 'arrow-right'"
									size="18"
									:color="`${item.classId}` === `${currentClassId}` ? '#FF8C42' : '#CBD5E1'" />
							</view>
						</view>
					</view>
				</scroll-view>
			</view>
		</up-popup>
		<up-popup :show="showCampusPopup" mode="bottom" :round="32" @close="closeCampusPopup">
			<view class="class-popup">
				<view class="class-popup__head">
					<view>
						<view class="class-popup__title">切换校区</view>
						<view class="class-popup__desc">选择当前工作校区</view>
					</view>
					<view class="class-popup__close" @click="closeCampusPopup">
						<up-icon name="close" size="16" color="#98A2B3" />
					</view>
				</view>
				<scroll-view scroll-y enable-flex class="class-popup__body">
					<view v-if="campusOptions.length" class="class-group__list">
						<view v-for="item in campusOptions" :key="item.campusId" class="class-option"
							:class="{ 'class-option--active': `${item.campusId}` === `${currentCampusId}` }"
							@click="chooseCampus(item)">
							<view>
								<view class="class-option__name">{{ item.campusName || '--' }}</view>
								<view class="class-option__meta">{{ item.schoolName || '' }}</view>
							</view>
							<up-icon
								:name="`${item.campusId}` === `${currentCampusId}` ? 'checkmark-circle-fill' : 'arrow-right'"
								size="18"
								:color="`${item.campusId}` === `${currentCampusId}` ? '#FF8C42' : '#CBD5E1'" />
						</view>
					</view>
					<app-empty v-else text="暂无可切换校区" top="40rpx" />
				</scroll-view>
			</view>
		</up-popup>
	</view>
</template>

<script setup>
	import {
		ref,
		reactive
	} from 'vue';
	import {
		onLoad,
		onShow,
		onUnload
	} from '@dcloudio/uni-app';
	import {
		TEACHER_LOGOUT_EVENT,
		hasLogin,
		requireLogin
	} from '@/common/auth.js';
	import {
		getDashboard,
		getErrorMessage,
		getOrgCampusList,
		getSelectedClassId,
		getTeacherClassList,
		getTeacherBindInfo,
		isSuccess,
		normalizeDashboard,
		openTeacherPage,
		setSelectedSchoolId,
		setSelectedClassId,
		switchCampus,
		switchTeacherClass
	} from '@/common/teacherHostingApi';
	import { getSafeAreaCssVars } from '@/common/safeArea.js';
	import { getPeriodGreeting } from '@/common/dateUtil.js';
	import { createPageCache } from '@/common/pageCache.js';

	const safeAreaVars = getSafeAreaCssVars({ pagePaddingPx: 16 });
	const dashboardCache = createPageCache(30000);
	const periodGreeting = ref(getPeriodGreeting());
	const classOptions = ref([]);
	const classGroupOptions = ref([]);
	const showClassPopup = ref(false);
	const showCampusPopup = ref(false);
	const campusOptions = ref([]);
	const currentCampusId = ref('');
	const currentSchoolName = ref('未设置校区');
	const currentClassId = ref('');
	const currentClassName = ref('请选择班级');
	const resetDashboard = () => {
		dashboardCache.clear();
		dashboardData.teacher = {
			name: '老师',
			avatar: '/static/logo.png'
		};
		dashboardData.todayStats = {
			arrived: 0,
			signed: 0,
			leaveCount: 0,
			pendingPickup: 0,
			pendingHomework: 0,
			pendingCorrect: 0
		};
		dashboardData.classes = [];
		dashboardData.reminders = [];
		dashboardData.shortcuts = [];
		currentSchoolName.value = '未设置校区';
		classOptions.value = [];
		classGroupOptions.value = [];
		showClassPopup.value = false;
		currentClassId.value = '';
		currentClassName.value = '请选择班级';
	};
	const dashboardData = reactive({
		teacher: {
			name: '老师',
			avatar: '/static/logo.png'
		},
		todayStats: {
			arrived: 0,
			signed: 0,
			leaveCount: 0,
			pendingPickup: 0,
			pendingHomework: 0,
			pendingCorrect: 0
		},
		reminders: [],
		shortcuts: [{
			title: '学生考勤',
			icon: 'checkmark-circle',
			color: 'var(--teacher-primary)',
			page: '/packageWork/pages/attendance/list'
		}, {
			title: '接送管理',
			icon: 'car',
			color: 'var(--teacher-primary)',
			page: '/packageWork/pages/pickup/index'
		}, {
			title: '作业',
			icon: 'file-text',
			color: 'var(--teacher-primary)',
			page: '/packageWork/pages/homework/list'
		}, {
			title: '学员档案',
			icon: 'account',
			color: 'var(--teacher-primary)',
			page: '/pages/student/list'
		}, {
			title: '错题本',
			icon: 'edit-pen',
			color: 'var(--teacher-primary)',
			page: '/packageStudent/pages/errorbook/index'
		}],
		classes: []
	});

	function selectClassById(classId = '') {
		const target = classOptions.value.find((item) => `${item.classId}` === `${classId}`) || classOptions.value.find((
			item) => item.current) || classOptions.value[0];
		if (!target) {
			currentClassId.value = '';
			currentClassName.value = '请选择班级';
			return;
		}
		currentClassId.value = target.classId;
		currentClassName.value = target.className;
		setSelectedClassId(target.classId);
	}

	function normalizeClassGroups(rawList = []) {
		if (!rawList.length) {
			return [];
		}
		if (rawList[0] && Array.isArray(rawList[0].classes)) {
			return rawList.map((group) => ({
				gradeId: group.gradeId || '',
				gradeName: group.gradeName || '未分年级',
				classes: (group.classes || []).map((item) => ({
					classId: item.classId || item.id || '',
					className: item.className || item.name || '未命名班级',
					schoolName: item.schoolName || currentSchoolName.value,
					gradeId: item.gradeId || group.gradeId || '',
					gradeName: item.gradeName || group.gradeName || '',
					studentCount: item.studentCount || 0,
					status: item.status,
					current: !!item.current
				}))
			})).filter((group) => group.classes.length);
		}
		const groups = rawList.reduce((acc, item) => {
			const key = `${item.gradeId || ''}-${item.gradeName || '未分年级'}`;
			if (!acc[key]) {
				acc[key] = {
					gradeId: item.gradeId || '',
					gradeName: item.gradeName || '未分年级',
					classes: []
				};
			}
			acc[key].classes.push({
				classId: item.classId || item.id || '',
				className: item.className || item.name || item.title || '未命名班级',
				schoolName: item.schoolName || currentSchoolName.value,
				gradeId: item.gradeId || '',
				gradeName: item.gradeName || '',
				studentCount: item.studentCount || item.count || 0,
				status: item.status,
				current: !!item.current
			});
			return acc;
		}, {});
		return Object.values(groups);
	}

	async function loadDashboard({ force = false } = {}) {
		if (!hasLogin()) {
			resetDashboard();
			return;
		}
		await dashboardCache.run({
			force,
			runner: async () => {
				// 首屏需要班级选择器数据；TTL 内再次进入只刷 dashboard，避免 bindInfo/classList 叠加
				const needClassMeta = force || !classOptions.value.length;
				const requests = needClassMeta
					? [getDashboard(), getTeacherBindInfo(), getTeacherClassList()]
					: [getDashboard()];
				const [dashboardRes, bindRes, classRes] = await Promise.all(requests);
				if (!isSuccess(dashboardRes)) {
					uni.showToast({
						title: getErrorMessage(dashboardRes),
						icon: 'none'
					});
					return false;
				}
				const normalized = normalizeDashboard(dashboardRes.data || {});
				dashboardData.teacher = normalized.teacher;
				dashboardData.todayStats = normalized.todayStats;
				dashboardData.classes = normalized.classes;
				dashboardData.reminders = normalized.reminders || [];
				if (normalized.shortcuts && normalized.shortcuts.length) {
					dashboardData.shortcuts = normalized.shortcuts;
				}
				if (needClassMeta) {
					const bindData = isSuccess(bindRes) ? bindRes.data || {} : {};
					currentCampusId.value = bindData.campusId || normalized.currentSchool.schoolId || '';
					currentSchoolName.value = bindData.campusName || bindData.schoolName || normalized.currentSchool.schoolName || '未设置校区';
					if (normalized.currentSchool.schoolId) {
						setSelectedSchoolId(normalized.currentSchool.schoolId);
					}
					const classListData = isSuccess(classRes) ? (classRes.data || []) : [];
					const bindList = classListData.length ? classListData : (bindData.bindDetails && bindData.bindDetails.length
						? bindData.bindDetails
						: (bindData.classes && bindData.classes.length ? bindData.classes : toClassOptions(normalized.classes)));
					classGroupOptions.value = normalizeClassGroups(bindList);
					classOptions.value = flattenClassGroups(classGroupOptions.value);
					if (!classOptions.value.length && normalized.classes.length) {
						classGroupOptions.value = normalizeClassGroups(normalized.classes);
						classOptions.value = toClassOptions(normalized.classes);
					}
					const preferredClassId = normalized.currentClass?.classId
						|| bindData.currentClassId
						|| getSelectedClassId()
						|| '';
					selectClassById(preferredClassId);
				} else if (normalized.currentSchool.schoolId) {
					setSelectedSchoolId(normalized.currentSchool.schoolId);
				}
				return true;
			}
		});
	}

	function toClassOptions(list = []) {
		return list.map((item) => ({
			classId: item.id || item.classId || '',
			className: item.title || item.className || item.name || '未命名班级',
			gradeName: item.gradeName || item.grade || '',
			schoolName: item.schoolName || currentSchoolName.value,
			current: !!item.current
		})).filter((item) => item.classId);
	}

	function flattenClassGroups(groups = []) {
		return groups.flatMap((group) => group.classes || []).map((item) => ({
			classId: item.classId || item.id || '',
			className: item.className || item.name || item.title || '未命名班级',
			gradeName: item.gradeName || item.grade || '',
			schoolName: item.schoolName || currentSchoolName.value,
			studentCount: item.studentCount || 0,
			status: item.status,
			current: !!item.current
		})).filter((item) => item.classId);
	}

	onShow(() => {
		periodGreeting.value = getPeriodGreeting();
		loadDashboard();
	});

	onLoad(() => {
		uni.$on(TEACHER_LOGOUT_EVENT, resetDashboard);
		loadDashboard({ force: true });
	});

	onUnload(() => {
		uni.$off(TEACHER_LOGOUT_EVENT, resetDashboard);
	});

	function navigate(url) {
		if (!requireLogin()) {
			return;
		}
		openTeacherPage(url);
	}

	function switchTab(url) {
		if (!requireLogin()) {
			return;
		}
		uni.switchTab({
			url
		});
	}

	async function openClass(item) {
		if (!requireLogin()) {
			return;
		}
		if (item.id) {
			const res = await switchTeacherClass(item.id);
			if (!isSuccess(res)) {
				uni.showToast({
					title: getErrorMessage(res, '切换班级失败'),
					icon: 'none'
				});
				return;
			}
			selectClassById(item.id);
		}
		openTeacherPage(item.page || '/pages/student/list');
	}

	function switchClass() {
		if (!requireLogin()) {
			return;
		}
		if (!classOptions.value.length) {
			return;
		}
		showClassPopup.value = true;
	}

	async function openCampusPopup() {
		if (!requireLogin()) {
			return;
		}
		const res = await getOrgCampusList({});
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res, '加载校区失败'),
				icon: 'none'
			});
			return;
		}
		campusOptions.value = (res.data || []).map((item) => ({
			campusId: item.campusId || item.id || '',
			campusName: item.campusName || item.name || '未命名校区',
			schoolName: item.schoolName || ''
		})).filter((item) => item.campusId);
		if (!campusOptions.value.length) {
			uni.showToast({ title: '暂无可切换校区', icon: 'none' });
			return;
		}
		showCampusPopup.value = true;
	}

	function closeCampusPopup() {
		showCampusPopup.value = false;
	}

	async function chooseCampus(target) {
		if (!target || !target.campusId) {
			return;
		}
		if (`${target.campusId}` === `${currentCampusId.value}`) {
			closeCampusPopup();
			return;
		}
		const res = await switchCampus(target.campusId);
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res, '切换校区失败'),
				icon: 'none'
			});
			return;
		}
		currentCampusId.value = target.campusId;
		currentSchoolName.value = target.campusName || '未设置校区';
		closeCampusPopup();
		uni.showToast({
			title: `已切换到${target.campusName || '新校区'}`,
			icon: 'none'
		});
		await loadDashboard({ force: true });
	}

	function closeClassPopup() {
		showClassPopup.value = false;
	}

	async function chooseClass(target) {
		if (!target) {
			return;
		}
		if (`${target.classId}` === `${currentClassId.value}`) {
			closeClassPopup();
			return;
		}
		const res = await switchTeacherClass(target.classId);
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res, '切换班级失败'),
				icon: 'none'
			});
			return;
		}
		selectClassById(target.classId);
		closeClassPopup();
		uni.showToast({
			title: `已切换到${target.className}`,
			icon: 'none'
		});
		await loadDashboard({ force: true });
	}

	function iconColor(type) {
		return '#FF8C42';
	}
</script>

<style lang="scss">
	.workbench-page {
		background: linear-gradient(180deg, #fff9f2 0%, #f8fbff 360rpx, var(--teacher-bg) 100%);
	}

	.hero {
		padding: 8rpx 32rpx 0;
	}

	.hero__top {
		display: flex;
		align-items: flex-start;
		justify-content: space-between;
		gap: 24rpx;
		/* #ifdef MP-WEIXIN */
		min-height: 64rpx;
		/* #endif */
	}

	.hero__top > view:first-child {
		flex: 1;
		min-width: 0;
		padding-top: 4rpx;
	}

	.hero__title {
		font-size: 48rpx;
		font-weight: 700;
		line-height: 1.25;
		color: var(--teacher-text);
	}

	.hero__campus {
		display: inline-flex;
		align-items: center;
		gap: 8rpx;
		color: var(--teacher-subtext);
		font-size: 24rpx;
	}

	.hero__meta-row {
		margin-top: 14rpx;
		display: flex;
		align-items: center;
		flex-wrap: wrap;
		gap: 14rpx;
	}

	.hero__class {
		display: inline-flex;
		align-items: center;
		gap: 8rpx;
		padding: 10rpx 18rpx;
		border-radius: 999rpx;
		background: rgba(255, 255, 255, 0.88);
		border: 1rpx solid rgba(255, 140, 66, 0.12);
		font-size: 24rpx;
		color: var(--teacher-subtext);
	}

	.class-popup {
		padding: 28rpx 28rpx calc(28rpx + env(safe-area-inset-bottom));
		background: #ffffff;
		border-top-left-radius: 32rpx;
		border-top-right-radius: 32rpx;
		box-sizing: border-box;
	}

	.class-popup__head {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 20rpx;
	}

	.class-popup__title {
		font-size: 34rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.class-popup__desc {
		margin-top: 8rpx;
		font-size: 24rpx;
		color: var(--teacher-muted);
	}

	.class-popup__close {
		width: 56rpx;
		height: 56rpx;
		border-radius: 18rpx;
		background: #f7f9fc;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.class-popup__body {
		margin-top: 24rpx;
		height: 500rpx;
		box-sizing: border-box;
	}

	.class-group+.class-group {
		margin-top: 28rpx;
	}

	.class-group__title {
		font-size: 26rpx;
		font-weight: 700;
		color: var(--teacher-primary);
	}

	.class-group__list {
		display: flex;
		flex-direction: column;
		gap: 16rpx;
		margin-top: 16rpx;
	}

	.class-option {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 24rpx 22rpx;
		border-radius: 24rpx;
		background: #f7f9fc;
		border: 2rpx solid transparent;
	}

	.class-option--active {
		background: #fff4eb;
		border-color: rgba(255, 140, 66, 0.22);
	}

	.class-option__name {
		font-size: 30rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.class-option__meta {
		margin-top: 8rpx;
		font-size: 24rpx;
		color: var(--teacher-muted);
	}

	.hero__avatar {
		position: relative;
		flex-shrink: 0;
		align-self: flex-start;
		width: 104rpx;
		height: 104rpx;
		margin-top: 2rpx;
		border-radius: 50%;
		overflow: visible;
		box-shadow: 0 10rpx 24rpx rgba(255, 140, 66, 0.18);
	}

	.hero__avatar :deep(.u-avatar),
	.hero__avatar :deep(.up-avatar) {
		width: 104rpx !important;
		height: 104rpx !important;
	}

	.hero__badge {
		position: absolute;
		top: 2rpx;
		right: 2rpx;
		width: 18rpx;
		height: 18rpx;
		border-radius: 50%;
		background: #ff5a5f;
		border: 4rpx solid #fff9f2;
		box-sizing: content-box;
	}

	.hero__stats {
		margin-top: 28rpx;
		padding: 34rpx 36rpx;
		background: linear-gradient(135deg, #ff974d 0%, #ff7f38 100%);
		color: #fff;
		display: flex;
		align-items: center;
		box-shadow: 0 20rpx 44rpx rgba(255, 140, 66, 0.24);
	}

	.hero__stat-main {
		flex: 1;
	}

	.hero__divider {
		width: 2rpx;
		height: 84rpx;
		background: rgba(255, 255, 255, 0.3);
	}

	.hero__stat-side {
		// flex: 1;
		display: flex;
		justify-content: flex-end;

		view:nth-of-type(1) {
			margin: 0 40rpx;
		}
	}

	.hero__label {
		display: block;
		font-size: 22rpx;
		opacity: 0.88;
	}

	.hero__value {
		display: block;
		margin-top: 10rpx;
		font-size: 66rpx;
		font-weight: 700;
	}

	.hero__value--small {
		font-size: 46rpx;
	}

	.hero__unit {
		font-size: 24rpx;
		margin-left: 8rpx;
	}

	.quick-metrics {
		margin-top: 22rpx;
	}

	.metric-card {
		padding: 30rpx;
		border: 2rpx solid rgba(255, 140, 66, 0.18);
	}

	.metric-card--orange {
		border-color: rgba(255, 140, 66, 0.28);
	}

	.metric-card__title {
		color: var(--teacher-subtext);
		font-size: 28rpx;

		image {
			width: 32rpx;
			height: 32rpx;
		}
	}

	.metric-card__value {
		margin-top: 18rpx;
		font-size: 52rpx;
		font-weight: 700;
	}

	.metric-card__desc,
	.teacher-more {
		font-size: 24rpx;
		color: var(--teacher-muted);
	}

	.teacher-more {
		font-weight: 600;
	}

	.section-spacer {
		margin-top: 36rpx;
	}

	.reminder-list,
	.class-list {
		display: flex;
		flex-direction: column;
		gap: 18rpx;
	}

	.reminder {
		padding: 24rpx 26rpx;
		display: flex;
		align-items: center;
		gap: 18rpx;
	}

	.reminder-empty {
		padding: 36rpx 26rpx;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.reminder-empty__text {
		font-size: 26rpx;
		color: var(--teacher-muted);
		line-height: 1.4;
	}

	.reminder--orange,
	.reminder--blue,
	.reminder--pink {
		border: 2rpx solid rgba(255, 140, 66, 0.18);
	}

	.reminder__body {
		flex: 1;
		min-width: 0;
	}

	.reminder__icon {
		flex: 0 0 76rpx;
		width: 76rpx;
		height: 76rpx;
		border-radius: 24rpx;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.reminder__icon--orange,
	.reminder__icon--blue,
	.reminder__icon--pink {
		background: #fff4ea;
	}

	.reminder__title,
	.class-card__title {
		font-size: 30rpx;
		font-weight: 700;
	}

	.reminder__desc {
		margin-top: 6rpx;
	}

	.reminder__action {
		flex: 0 0 auto;
		min-width: 132rpx;
		height: 64rpx;
		padding: 0 26rpx;
		border-radius: 999rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		color: #fff;
		font-size: 24rpx;
		font-weight: 600;
	}

	.reminder__action--orange,
	.reminder__action--blue,
	.reminder__action--pink {
		background: linear-gradient(135deg, #ff9b57 0%, #ff8440 100%);
	}

	.shortcut-grid {
		display: grid;
		grid-template-columns: repeat(3, minmax(0, 1fr));
		gap: 18rpx;
	}

	.shortcut {
		padding: 28rpx 12rpx 24rpx;
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: 16rpx;
	}

	.shortcut__icon {
		width: 88rpx;
		height: 88rpx;
		border-radius: 28rpx;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.shortcut__label {
		font-size: 26rpx;
	}

	.class-list {
		display: flex;
		flex-direction: column;
		gap: 20rpx;
	}

	.class-card {
		padding: 28rpx 30rpx;
		border-radius: 28rpx;
		background: #ffffff;
		box-shadow: none;
	}

	.class-card--orange {
		border: 2rpx solid rgba(255, 140, 66, 0.35);
	}

	.class-card__head {
		display: flex;
		align-items: flex-start;
		justify-content: space-between;
		gap: 16rpx;
	}

	.class-card__title {
		flex: 1;
		min-width: 0;
		font-size: 34rpx;
		font-weight: 700;
		color: #1f2937;
		line-height: 1.35;
	}

	.class-status {
		flex-shrink: 0;
		padding: 8rpx 18rpx;
		border-radius: 999rpx;
		font-size: 22rpx;
		font-weight: 600;
		line-height: 1.2;
	}

	.class-status--orange {
		color: #FF8C42;
		background: rgba(255, 140, 66, 0.12);
	}

	.class-card__meta {
		margin-top: 10rpx;
		font-size: 24rpx;
		color: #98A2B3;
		line-height: 1.5;
	}

	.class-card__foot {
		display: flex;
		align-items: center;
		gap: 14rpx;
		margin-top: 22rpx;
	}

	.class-card__foot--plain {
		margin-top: 18rpx;
	}

	.class-card__note {
		flex: 1;
		min-width: 0;
		font-size: 24rpx;
		color: #667085;
		line-height: 1.4;
	}

	.class-card__schedule {
		font-size: 24rpx;
		color: #98A2B3;
		font-style: italic;
		line-height: 1.5;
	}

	.pill-orange {
		background: var(--teacher-primary-weak);
		color: var(--teacher-primary);
	}

	.pill-blue {
		background: var(--teacher-secondary-weak);
		color: var(--teacher-secondary);
	}
</style>
