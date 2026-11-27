<template>
	<view class="teacher-page class-students-page">
		<teacher-nav :title="pageTitle" background="transparent" />

		<view class="hero-panel">
			<view class="hero-panel__glow" />
			<view class="hero-panel__content">
				<view class="hero-panel__kicker">
					<up-icon name="home" size="14" color="#FF8C42" />
					<text>班级学员 · 独立查看</text>
				</view>
				<view class="hero-panel__title">{{ className }}</view>
				<view class="hero-panel__meta">
					<text>{{ gradeName || '未分年级' }}</text>
					<text v-if="schoolName" class="hero-panel__dot">·</text>
					<text v-if="schoolName">{{ schoolName }}</text>
				</view>
				<view class="hero-panel__hint">仅浏览本班学员，不会切换工作台当前班级</view>
				<view class="hero-panel__stats">
					<view class="stat-chip">
						<text class="stat-chip__value">{{ summary.total }}</text>
						<text class="stat-chip__label">在班学员</text>
					</view>
					<view class="stat-chip">
						<text class="stat-chip__value">{{ summary.boys }}</text>
						<text class="stat-chip__label">男生</text>
					</view>
					<view class="stat-chip">
						<text class="stat-chip__value">{{ summary.girls }}</text>
						<text class="stat-chip__label">女生</text>
					</view>
				</view>
			</view>
		</view>

		<view class="content-panel">
			<view class="toolbar teacher-search-shell">
				<up-search v-model="keyword" placeholder="搜索本班学员姓名" :showAction="false" bgColor="#FFFFFF"
					searchIconColor="#94A3B8" placeholderColor="#B5BECA" @search="handleSearch" @clear="handleClear" />
			</view>

			<view v-if="loading" class="loading-tip">加载中...</view>
			<view v-else-if="groups.length" class="student-groups">
				<view v-for="group in groups" :key="group.letter" class="student-group">
					<view class="student-group__letter">{{ group.letter }}</view>
					<view class="student-group__list">
						<view v-for="item in group.items" :key="item.id" class="student-card" @click="openProfile(item)">
							<view class="student-card__avatar-wrap">
								<up-avatar :src="item.avatar || defaultAvatar" size="50" mode="aspectFill" />
								<view v-if="item.sex === 1 || item.sex === 2" class="student-card__sex"
									:class="item.sex === 1 ? 'student-card__sex--boy' : 'student-card__sex--girl'">
									{{ item.sex === 1 ? '男' : '女' }}
								</view>
							</view>
							<view class="student-card__main">
								<view class="student-card__name-row">
									<text class="student-card__name">{{ item.name }}</text>
									<view class="teacher-pill" :class="resolveStatusClass(item.statusCode)">{{ item.status }}</view>
								</view>
								<view class="student-card__desc">{{ item.className || className }} · {{ item.area || '本班学员' }}</view>
								<view v-if="item.feeTip" class="student-card__fee"
									:class="`student-card__fee--${item.feeTone || 'warn'}`">
									{{ item.packageName ? `${item.packageName} · ` : '' }}{{ item.feeTip }}
								</view>
							</view>
							<up-icon name="arrow-right" size="16" color="#CBD5E1" />
						</view>
					</view>
				</view>
			</view>
			<app-empty v-else text="该班级暂无学员" top="80rpx" />
		</view>

		<view class="floating-actions">
			<view class="floating-actions__btn floating-actions__btn--ghost" @click="goAddStudent">
				<up-icon name="plus" size="16" color="#FF8C42" />
				<text>新增学员</text>
			</view>
		</view>

		<login-required-popup />
	</view>
</template>

<script setup>
	import {
		ref
	} from 'vue';
	import {
		onLoad,
		onPullDownRefresh,
		onShow
	} from '@dcloudio/uni-app';
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import AppEmpty from '@/components/app-empty/app-empty.vue';
	import {
		requireLogin
	} from '@/common/auth.js';
	import {
		getErrorMessage,
		getStudents,
		isSuccess,
		normalizeTeacherStudent
	} from '@/common/teacherHostingApi';
	import {
		runListRequest
	} from '@/common/pageList.js';

	const defaultAvatar = '/static/logo.png';
	const classId = ref('');
	const className = ref('班级学员');
	const gradeName = ref('');
	const schoolName = ref('');
	const pageTitle = ref('班级学员');
	const keyword = ref('');
	const searchKeyword = ref('');
	const loading = ref(false);
	const groups = ref([]);
	const summary = ref({
		total: 0,
		boys: 0,
		girls: 0
	});

	async function loadStudents({ showLoading = !groups.value.length } = {}) {
		if (!requireLogin() || !classId.value) {
			groups.value = [];
			return;
		}
		loading.value = true;
		try {
			await runListRequest({
				showLoading,
				runner: async () => {
					const res = await getStudents({
						classId: classId.value,
						keyword: searchKeyword.value
					});
					if (!isSuccess(res)) {
						uni.showToast({
							title: getErrorMessage(res),
							icon: 'none'
						});
						groups.value = [];
						return;
					}
					const data = res.data || {};
					className.value = data.className || className.value || '班级学员';
					pageTitle.value = className.value;
					summary.value = {
						total: data.summary?.total || 0,
						boys: data.summary?.boys || 0,
						girls: data.summary?.girls || 0
					};
					groups.value = (data.groups || []).map((group) => ({
						letter: group.letter || '#',
						items: (group.students || []).map(normalizeTeacherStudent)
					}));
				}
			});
		} finally {
			loading.value = false;
		}
	}

	function handleSearch() {
		searchKeyword.value = keyword.value.trim();
		loadStudents({ showLoading: true });
	}

	function handleClear() {
		keyword.value = '';
		searchKeyword.value = '';
		loadStudents({ showLoading: true });
	}

	function resolveStatusClass(statusCode) {
		if ([21, 22].includes(Number(statusCode))) return 'pill-blue';
		if ([30, 31, 40, 50].includes(Number(statusCode))) return 'pill-pink';
		if ([10, 11].includes(Number(statusCode))) return 'pill-gray';
		return 'pill-green';
	}

	function openProfile(item) {
		if (!item?.id) return;
		uni.navigateTo({
			url: `/packageStudent/pages/profile/index?studentId=${item.id}`
		});
	}

	function goAddStudent() {
		uni.navigateTo({
			url: `/packageStudent/pages/addStudent/index?classId=${classId.value}&className=${encodeURIComponent(className.value)}&grade=${encodeURIComponent(gradeName.value)}`
		});
	}

	onLoad((options) => {
		classId.value = options.classId || '';
		className.value = options.className ? decodeURIComponent(options.className) : '班级学员';
		gradeName.value = options.grade ? decodeURIComponent(options.grade) : '';
		schoolName.value = options.schoolName ? decodeURIComponent(options.schoolName) : '';
		pageTitle.value = className.value;
	});

	onShow(() => loadStudents({ showLoading: !groups.value.length }));

	onPullDownRefresh(() => loadStudents({ showLoading: true }));
</script>

<style lang="scss">
	.class-students-page {
		min-height: 100vh;
		background: #f3f6fb;
	}

	.hero-panel {
		position: relative;
		margin: 0 24rpx;
		padding: 28rpx 28rpx 32rpx;
		border-radius: 32rpx;
		overflow: hidden;
		background: linear-gradient(135deg, #fff7ed 0%, #ffffff 48%, #f0f7ff 100%);
		box-shadow: 0 18rpx 48rpx rgba(255, 140, 66, 0.12);
	}

	.hero-panel__glow {
		position: absolute;
		top: -80rpx;
		right: -40rpx;
		width: 220rpx;
		height: 220rpx;
		border-radius: 50%;
		background: radial-gradient(circle, rgba(255, 140, 66, 0.18) 0%, rgba(255, 140, 66, 0) 70%);
	}

	.hero-panel__content {
		position: relative;
		z-index: 1;
	}

	.hero-panel__kicker {
		display: inline-flex;
		align-items: center;
		gap: 8rpx;
		padding: 10rpx 18rpx;
		border-radius: 999rpx;
		background: rgba(255, 255, 255, 0.82);
		font-size: 22rpx;
		font-weight: 700;
		color: #ff8c42;
	}

	.hero-panel__title {
		margin-top: 22rpx;
		font-size: 48rpx;
		font-weight: 800;
		color: #1f2937;
		letter-spacing: 1rpx;
	}

	.hero-panel__meta {
		margin-top: 12rpx;
		font-size: 26rpx;
		color: #64748b;
	}

	.hero-panel__dot {
		margin: 0 8rpx;
	}

	.hero-panel__hint {
		margin-top: 14rpx;
		font-size: 22rpx;
		line-height: 1.6;
		color: #94a3b8;
	}

	.hero-panel__stats {
		display: grid;
		grid-template-columns: repeat(3, 1fr);
		gap: 14rpx;
		margin-top: 28rpx;
	}

	.stat-chip {
		padding: 20rpx 12rpx;
		border-radius: 24rpx;
		background: rgba(255, 255, 255, 0.88);
		text-align: center;
		border: 2rpx solid rgba(255, 255, 255, 0.9);
	}

	.stat-chip__value {
		display: block;
		font-size: 40rpx;
		font-weight: 800;
		color: #1f2937;
	}

	.stat-chip__label {
		display: block;
		margin-top: 8rpx;
		font-size: 22rpx;
		color: #94a3b8;
	}

	.content-panel {
		margin-top: 24rpx;
		padding: 0 24rpx 160rpx;
	}

	.toolbar {
		margin-bottom: 20rpx;
	}

	.loading-tip {
		padding: 60rpx 0;
		text-align: center;
		font-size: 26rpx;
		color: #98a2b3;
	}

	.student-groups {
		display: flex;
		flex-direction: column;
		gap: 18rpx;
	}

	.student-group__letter {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		min-width: 44rpx;
		height: 44rpx;
		padding: 0 14rpx;
		margin: 8rpx 8rpx 14rpx;
		border-radius: 14rpx;
		background: #fff1e6;
		font-size: 22rpx;
		font-weight: 700;
		line-height: 1;
		color: #ff8c42;
	}

	.student-group__list {
		display: flex;
		flex-direction: column;
		gap: 16rpx;
	}

	.student-card {
		display: flex;
		align-items: center;
		gap: 18rpx;
		padding: 24rpx;
		border-radius: 28rpx;
		background: #ffffff;
		box-shadow: 0 10rpx 30rpx rgba(15, 23, 42, 0.05);
		border: 2rpx solid rgba(255, 255, 255, 0.92);
	}

	.student-card__avatar-wrap {
		position: relative;
		flex-shrink: 0;
	}

	.student-card__sex {
		position: absolute;
		right: -4rpx;
		bottom: -4rpx;
		min-width: 34rpx;
		height: 34rpx;
		padding: 0 8rpx;
		border-radius: 999rpx;
		font-size: 18rpx;
		font-weight: 700;
		color: #fff;
		display: flex;
		align-items: center;
		justify-content: center;
		border: 3rpx solid #fff;
	}

	.student-card__sex--boy {
		background: #5b9dff;
	}

	.student-card__sex--girl {
		background: #ff8fb1;
	}

	.student-card__main {
		flex: 1;
		min-width: 0;
	}

	.student-card__name-row {
		display: flex;
		align-items: center;
		gap: 12rpx;
	}

	.student-card__name {
		font-size: 32rpx;
		font-weight: 700;
		color: #1f2937;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.student-card__desc {
		margin-top: 10rpx;
		font-size: 24rpx;
		color: #94a3b8;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.student-card__fee {
		margin-top: 8rpx;
		font-size: 22rpx;
		font-weight: 600;
	}

	.student-card__fee--warn {
		color: #f59e0b;
	}

	.student-card__fee--danger {
		color: #ef4444;
	}


	.pill-gray {
		background: #f2f4f7;
		color: #667085;
	}

	.floating-actions {
		position: fixed;
		left: 24rpx;
		right: 24rpx;
		bottom: calc(24rpx + constant(safe-area-inset-bottom));
		bottom: calc(24rpx + env(safe-area-inset-bottom));
		z-index: 20;
	}

	.floating-actions__btn {
		height: 92rpx;
		border-radius: 999rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 10rpx;
		font-size: 30rpx;
		font-weight: 700;
		box-shadow: 0 16rpx 36rpx rgba(255, 140, 66, 0.22);
	}

	.floating-actions__btn--ghost {
		background: #ffffff;
		color: #ff8c42;
		border: 2rpx solid #ffd4b8;
	}
</style>