<template>
	<view class="teacher-page class-page">
		<teacher-nav title="班级管理" background="#ffffff" />
		<view class="teacher-content class-content">
			<view class="teacher-card class-hero">
				<view class="class-hero__top">
					<view class="class-hero__main">
						<view class="class-hero__kicker">负责班级</view>
						<view class="class-hero__title">{{ schoolName }}</view>
						<view class="class-hero__desc">统一查看当前校区班级、在托人数与业务状态，支持快速进入对应学员页。</view>
					</view>
					<view class="metric-badge">
						<text class="metric-badge__value">{{ classList.length }}</text>
						<text class="metric-badge__label">个班级</text>
					</view>
				</view>
				<view class="teacher-grid-3 summary-grid">
					<view class="summary-box">
						<view class="summary-box__value">{{ classList.length }}</view>
						<view class="summary-box__label">班级管理</view>
					</view>
					<view class="summary-box">
						<view class="summary-box__value">{{ totalStudents }}</view>
						<view class="summary-box__label">在托学生</view>
					</view>
					<view class="summary-box">
						<view class="summary-box__value">{{ activeClasses }}</view>
						<view class="summary-box__label">进行中</view>
					</view>
				</view>
			</view>

			<view class="section-head">
				<view class="section-head__title">班级列表</view>
				<view class="section-head__desc">按年级分组展示，查看学员将进入本班独立列表</view>
			</view>

			<view v-if="classList.length" class="class-list">
				<view v-for="group in classGroups" :key="group.gradeId || group.gradeName" class="class-group">
					<view class="class-group__title">{{ group.gradeName || '未分年级' }}</view>
					<view class="class-group__list">
						<view v-for="item in group.classes" :key="item.id" class="teacher-card class-card">
							<view class="class-card__head">
								<view>
									<view class="class-card__title">{{ item.title }}</view>
									<view class="class-card__sub">{{ item.grade || '未设置年级' }} · {{ item.count }} 位学员</view>
								</view>
								<view class="teacher-pill" :class="item.badgeColor === 'orange' ? 'pill-orange' : 'pill-blue'">{{ item.status }}</view>
							</view>
							<view class="class-card__toolbar">
								<view class="class-card__tag">已绑定班级</view>
								<view class="class-card__add" @click.stop="goAddStudent(item)">
									<up-icon name="plus" size="14" color="#ff8c42" />
									<text>新增学员</text>
								</view>
							</view>
							<view class="class-card__body">
								<view class="class-metric">
									<text class="class-metric__label">班主任</text>
									<text class="class-metric__value">{{ item.teacher }}</text>
								</view>
								<view class="class-metric">
									<text class="class-metric__label">班级说明</text>
									<text class="class-metric__value">{{ item.note }}</text>
								</view>
							</view>
							<view class="class-card__action" @click="openClassStudents(item)">
								<text>查看学员</text>
								<up-icon name="arrow-right" size="16" color="#CBD5E1" />
							</view>
						</view>
					</view>
				</view>
			</view>
			<app-empty v-else text="当前账号暂未分配负责班级" top="80rpx" />
			<login-required-popup />
		</view>
	</view>
</template>

<script setup>
	import { computed, ref } from 'vue';
	import { onPullDownRefresh, onShow } from '@dcloudio/uni-app';
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import { requireLogin } from '@/common/auth.js';
	import { getDashboard, getErrorMessage, getTeacherBindInfo, getTeacherClassList, isSuccess } from '@/common/teacherHostingApi';
	import { runListRequest } from '@/common/pageList.js';

	const schoolName = ref('未设置校区');
	const classList = ref([]);
	const teacherName = ref('老师');

	const totalStudents = computed(() => classList.value.reduce((sum, item) => sum + Number(item.count || 0), 0));
	const activeClasses = computed(() => classList.value.filter((item) => item.badgeColor === 'orange').length);
	const classGroups = computed(() => {
		const groups = classList.value.reduce((acc, item) => {
			const key = `${item.gradeId || ''}-${item.grade || '未分年级'}`;
			if (!acc[key]) {
				acc[key] = {
					gradeId: item.gradeId || '',
					gradeName: item.grade || '未分年级',
					classes: []
				};
			}
			acc[key].classes.push(item);
			return acc;
		}, {});
		return Object.values(groups);
	});

	function normalizeClassList(rawList = []) {
		if (!rawList.length) {
			return [];
		}
		if (rawList[0] && Array.isArray(rawList[0].classes)) {
			return rawList.flatMap((group) => (group.classes || []).map((item) => ({
				...item,
				gradeId: item.gradeId || group.gradeId || '',
				gradeName: item.gradeName || group.gradeName || ''
			})));
		}
		return rawList;
	}

	async function loadClasses({ showLoading = !classList.value.length } = {}) {
		if (!requireLogin()) {
			return;
		}
		await runListRequest({
			showLoading,
			runner: async () => {
				const [dashboardRes, bindRes, classRes] = await Promise.all([getDashboard(), getTeacherBindInfo(), getTeacherClassList()]);
				if (!isSuccess(dashboardRes)) {
					uni.showToast({ title: getErrorMessage(dashboardRes), icon: 'none' });
					return;
				}
				teacherName.value = dashboardRes.data && (dashboardRes.data.teacherName || dashboardRes.data.name) || '老师';
				schoolName.value = dashboardRes.data && dashboardRes.data.schoolName || (bindRes.data && bindRes.data.schoolName) || '未设置校区';
				const dashboardClassMap = ((dashboardRes.data && dashboardRes.data.classes) || []).reduce((acc, item) => {
					const classId = item.classId || item.id || item.class_id;
					if (classId) {
						acc[classId] = item;
					}
					return acc;
				}, {});
				const bindData = isSuccess(bindRes) ? bindRes.data || {} : {};
				const classListData = isSuccess(classRes) ? (classRes.data || []) : [];
				const bindList = normalizeClassList(classListData.length ? classListData : (bindData.bindDetails && bindData.bindDetails.length ? bindData.bindDetails : (bindData.classes && bindData.classes.length ? bindData.classes : ((dashboardRes.data && dashboardRes.data.classes) || []))));
				if (!bindList.length && !isSuccess(bindRes)) {
					uni.showToast({ title: getErrorMessage(bindRes, '获取绑定班级失败'), icon: 'none' });
				}
				classList.value = bindList.map((item) => {
					const classId = item.classId || item.id || '';
					const dashboardItem = dashboardClassMap[classId] || {};
					const gradeName = item.gradeName || item.grade || dashboardItem.gradeName || dashboardItem.grade || '';
					const campusText = item.schoolName || bindData.schoolName || dashboardRes.data?.schoolName || '';
					return {
						id: classId,
						title: item.className || item.name || dashboardItem.className || dashboardItem.name || '未命名班级',
						gradeId: item.gradeId || dashboardItem.gradeId || '',
						grade: gradeName,
						count: dashboardItem.studentCount || item.studentCount || 0,
						status: dashboardItem.statusText || (Number(dashboardItem.status) === 1 ? '启用' : Number(dashboardItem.status) === 2 ? '停用' : '未知'),
						badgeColor: Number(dashboardItem.status) === 1 ? 'orange' : 'blue',
						teacher: item.teacherName || bindData.teacherName || teacherName.value,
						note: campusText ? `${campusText}${gradeName ? ` · ${gradeName}` : ''}` : (gradeName ? `${gradeName} 学员管理` : '进入班级学员页继续查看'),
						classId
					};
				});
			}
		});
	}

	onShow(() => {
		loadClasses({ showLoading: !classList.value.length });
	});

	onPullDownRefresh(() => {
		if (!requireLogin()) {
			return;
		}
		loadClasses({ showLoading: true });
	});

	function openClassStudents(item) {
		if (!requireLogin() || !item?.classId) {
			return;
		}
		uni.navigateTo({
			url: `/packageMy/pages/class-students/index?classId=${item.classId}&className=${encodeURIComponent(item.title || '')}&grade=${encodeURIComponent(item.grade || '')}&schoolName=${encodeURIComponent(schoolName.value || '')}`
		});
	}

	function goAddStudent(item) {
		if (!requireLogin()) {
			return;
		}
		uni.navigateTo({
			url: `/packageStudent/pages/addStudent/index?classId=${item.classId || ''}&className=${encodeURIComponent(item.title || '')}&grade=${encodeURIComponent(item.grade || '')}`
		});
	}
</script>

<style lang="scss">
	.class-page {
		background: linear-gradient(180deg, #fff9f2 0%, #f8fbff 300rpx, var(--teacher-bg) 100%);
	}

	.class-content {
		padding-top: 18rpx;
		padding-bottom: calc(40rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(40rpx + env(safe-area-inset-bottom));
	}

	.class-hero {
		padding: 32rpx;
	}

	.class-hero__top,
	.class-card__head,
	.class-card__action,
	.section-head {
		display: flex;
		align-items: flex-start;
		justify-content: space-between;
		gap: 20rpx;
	}

	.class-hero__main {
		flex: 1;
		min-width: 0;
	}

	.class-hero__kicker {
		display: inline-flex;
		padding: 10rpx 18rpx;
		border-radius: 999rpx;
		background: var(--teacher-primary-weak);
		font-size: 22rpx;
		font-weight: 700;
		color: var(--teacher-primary);
	}

	.class-hero__title,
	.class-card__title,
	.summary-box__value,
	.section-head__title,
	.class-metric__value {
		color: var(--teacher-text);
	}

	.class-hero__title {
		margin-top: 20rpx;
		font-size: 42rpx;
		font-weight: 700;
		line-height: 1.3;
	}

	.class-hero__desc,
	.class-card__sub,
	.section-head__desc,
	.class-metric__label,
	.class-card__action {
		color: var(--teacher-subtext);
	}

	.class-hero__desc {
		margin-top: 12rpx;
		font-size: 26rpx;
		line-height: 1.7;
	}

	.class-card__action {
		align-items: center;
	}

	.section-head {
		align-items: center;
	}

	.summary-grid {
		margin-top: 28rpx;
	}

	.summary-box {
		padding: 22rpx 12rpx;
		border-radius: 24rpx;
		background: #f7f9fc;
		text-align: center;
	}

	.summary-box__value {
		font-size: 44rpx;
		font-weight: 700;
	}

	.summary-box__label {
		margin-top: 12rpx;
		font-size: 24rpx;
		color: var(--teacher-muted);
	}

	.section-head {
		margin: 28rpx 6rpx 16rpx;
	}

	.section-head__title {
		font-size: 30rpx;
		font-weight: 700;
	}

	.section-head__desc,
	.class-card__sub,
	.class-metric__label,
	.class-card__action {
		font-size: 24rpx;
	}

	.class-list {
		display: flex;
		flex-direction: column;
		gap: 20rpx;
	}

	.class-group + .class-group {
		margin-top: 12rpx;
	}

	.class-group__title {
		margin: 0 6rpx 14rpx;
		font-size: 26rpx;
		font-weight: 700;
		color: var(--teacher-primary);
	}

	.class-group__list {
		display: flex;
		flex-direction: column;
		gap: 20rpx;
	}

	.class-card {
		padding: 28rpx;
	}

	.class-card__title {
		font-size: 34rpx;
		font-weight: 700;
	}

	.class-card__sub {
		margin-top: 10rpx;
		line-height: 1.7;
	}

	.class-card__body {
		display: grid;
		grid-template-columns: repeat(2, 1fr);
		gap: 18rpx;
		margin-top: 24rpx;
	}

	.class-card__toolbar {
		display: flex;
		align-items: center;
		justify-content: space-between;
		margin-top: 22rpx;
	}

	.class-card__tag {
		padding: 12rpx 18rpx;
		border-radius: 999rpx;
		background: #f7f9fc;
		font-size: 22rpx;
		font-weight: 600;
		color: var(--teacher-muted);
	}

	.class-card__add {
		display: inline-flex;
		align-items: center;
		gap: 8rpx;
		padding: 14rpx 20rpx;
		border-radius: 999rpx;
		background: #fff4eb;
		font-size: 24rpx;
		font-weight: 700;
		color: var(--teacher-primary);
	}

	.class-metric {
		padding: 20rpx;
		border-radius: 22rpx;
		background: #f7f9fc;
	}

	.class-metric__label {
		display: block;
	}

	.class-metric__value {
		display: block;
		margin-top: 10rpx;
		font-size: 28rpx;
		font-weight: 700;
		line-height: 1.6;
	}

	.class-card__action {
		margin-top: 24rpx;
		font-weight: 600;
	}
</style>
