<template>
	<view class="teacher-page" :style="safeAreaVars">
		<status-bar-spacer />
		<view class="teacher-content teacher-content--tab student-page">
			<view class="title-row safe-header-row">
				<view class="title-meta">
					<view class="page-title">{{ currentClassName }}</view>
					<view class="page-subtitle">共 {{ studentSummary.total }} 位学员</view>
				</view>
				<view class="header-action header-action--soft" @click="openWrongBook">
					<up-icon name="file-text" size="14" color="#FF8C42" />
					<text class="header-action__text">错题本</text>
				</view>
			</view>
			<view class="search-wrap teacher-search-shell">
				<up-search v-model="keyword" placeholder="搜索全班学生" :showAction="false" bgColor="#FFFFFF"
					searchIconColor="#94A3B8" placeholderColor="#B5BECA" @search="handleSearch" @custom="handleSearch"
					@clear="handleClear" />
			</view>

			<view class="teacher-grid-2 summary-grid">
				<view class="teacher-card summary-box">
					<view class="summary-box__label">男生人数</view>
					<view class="summary-box__value">{{ studentSummary.boys }}
						<text>{{ studentSummary.boyRate }}%</text>
					</view>
				</view>
				<view class="teacher-card summary-box">
					<view class="summary-box__label">女生人数</view>
					<view class="summary-box__value">{{ studentSummary.girls }} <text
							class="pink">{{ studentSummary.girlRate }}%</text></view>
				</view>
			</view>

			<view v-if="groups.length">
				<view v-for="group in groups" :key="group.letter" class="group-section">
					<view class="group-letter">{{ group.letter }}</view>
					<view class="group-list">
						<view v-for="item in group.items" :key="item.id" class="student-card teacher-card"
							@click="openDetail(item)">
							<view class="student-card__left">
								<up-avatar :src="item.avatar?item.avatar:'/static/logo.png'" size="44" />
								<view>
									<view class="student-card__name-row">
										<view class="student-card__name">{{ item.name }}</view>
										<view v-if="item.sex === 1 || item.sex === 2" class="gender-badge"
											:class="item.sex === 1 ? 'gender-badge--male' : 'gender-badge--female'">
											{{ item.sex === 1 ? '男' : '女' }}
										</view>
									</view>
									<view class="teacher-desc">{{ item.className }} · {{ item.area }}</view>
									<view v-if="item.feeTip" class="fee-tip" :class="`fee-tip--${item.feeTone || 'warn'}`">
										{{ item.packageName ? `${item.packageName} · ` : '' }}{{ item.feeTip }}
									</view>
								</view>
							</view>
							<view class="student-card__right">
								<view class="teacher-pill" :class="resolveStatusClass(item.statusCode)">
									{{ item.status }}
								</view>
								<up-icon name="arrow-right" size="16" color="#CBD5E1" />
							</view>
						</view>
					</view>
				</view>
			</view>
			<app-empty v-else text="当前班级还没有学员数据" top="90rpx" />
			<login-required-popup />
		</view>
	</view>

	<!-- 悬浮添加按钮 -->
	<view class="floating-add-btn" @click="openAddStudent">
		<up-icon name="plus" size="18" color="white" />
		<text class="btn-text">添加</text>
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
		onShow,
		onUnload
	} from '@dcloudio/uni-app';
	import {
		TEACHER_LOGOUT_EVENT,
		hasLogin,
		requireLogin
	} from '@/common/auth.js';
	import {
		getErrorMessage,
		getSelectedClassId,
		getTeacherClassList,
		getStudents,
		isSuccess,
		normalizeTeacherStudent
	} from '@/common/teacherHostingApi';
	import { runListRequest } from '@/common/pageList.js';
	import { getSafeAreaCssVars } from '@/common/safeArea.js';
	const safeAreaVars = getSafeAreaCssVars({ pagePaddingPx: 16 });
	const currentClassName = ref('班级成员');
	const keyword = ref('');
	const searchKeyword = ref('');
	const students = ref([]);
	const studentSummary = ref({
		total: 0,
		boys: 0,
		girls: 0,
		boyRate: 0,
		girlRate: 0
	});

	function resetStudentState() {
		currentClassName.value = '班级成员';
		students.value = [];
		studentSummary.value = {
			total: 0,
			boys: 0,
			girls: 0,
			boyRate: 0,
			girlRate: 0
		};
		keyword.value = '';
		searchKeyword.value = '';
	}

	async function loadCurrentClassName() {
		const selectedClassId = getSelectedClassId();
		if (!selectedClassId) {
			currentClassName.value = '班级成员';
			return;
		}
		const res = await getTeacherClassList();
		if (!isSuccess(res)) {
			currentClassName.value = '班级成员';
			return;
		}
		const groups = Array.isArray(res.data) ? res.data : [];
		const classes = groups.flatMap((group) => Array.isArray(group.classes) ? group.classes : []);
		const target = classes.find((item) => `${item.classId}` === `${selectedClassId}`);
		currentClassName.value = target && target.className || '班级成员';
	}

	const groups = computed(() => {
		return students.value;
	});

	async function loadStudents({ showLoading = !students.value.length } = {}) {
		if (!hasLogin()) {
			resetStudentState();
			return;
		}
		await runListRequest({
			showLoading,
			runner: async () => {
				const res = await getStudents({
					classId: getSelectedClassId(),
					keyword: searchKeyword.value
				});
				if (!isSuccess(res)) {
					uni.showToast({
						title: getErrorMessage(res),
						icon: 'none'
					});
					return;
				}
				const data = res.data || {};
				currentClassName.value = data.className || currentClassName.value || '班级成员';
				if (!data.className) {
					await loadCurrentClassName();
				}
				studentSummary.value = {
					total: data.summary && data.summary.total || 0,
					boys: data.summary && data.summary.boys || 0,
					girls: data.summary && data.summary.girls || 0,
					boyRate: data.summary && data.summary.boyRate || 0,
					girlRate: data.summary && data.summary.girlRate || 0
				};
				students.value = (data.groups || []).map((group) => ({
					letter: group.letter || '#',
					items: (group.students || []).map(normalizeTeacherStudent)
				}));
			}
		});
	}

	onShow(() => {
		if (!requireLogin()) {
			resetStudentState();
			return;
		}
		loadStudents({ showLoading: !students.value.length });
	});

	onPullDownRefresh(() => {
		if (!requireLogin()) {
			resetStudentState();
			uni.stopPullDownRefresh();
			return;
		}
		loadStudents({ showLoading: true });
	});

	onLoad(() => {
		uni.$on(TEACHER_LOGOUT_EVENT, resetStudentState);
	});

	onUnload(() => {
		uni.$off(TEACHER_LOGOUT_EVENT, resetStudentState);
	});

	function openDetail(item) {
		if (!requireLogin()) {
			return;
		}
		uni.navigateTo({
			url: `/packageStudent/pages/profile/index?studentId=${item.id}`
		});
	}

	function openWrongBook() {
		if (!requireLogin()) {
			return;
		}
		uni.navigateTo({
			url: '/packageStudent/pages/errorbook/index'
		});
	}

	function resolveStatusClass(statusCode) {
		if ([21, 22].includes(Number(statusCode))) {
			return 'pill-blue';
		}
		if ([30, 31, 40, 50].includes(Number(statusCode))) {
			return 'pill-pink';
		}
		return 'pill-green';
	}

	function handleSearch() {
		if (!requireLogin()) {
			resetStudentState();
			return;
		}
		searchKeyword.value = keyword.value.trim();
		loadStudents({ showLoading: true });
	}

	function handleClear() {
		keyword.value = '';
		searchKeyword.value = '';
		if (!requireLogin()) {
			resetStudentState();
			return;
		}
		loadStudents({ showLoading: true });
	}

	function openAddStudent() {
		if (!requireLogin()) {
			return;
		}
		uni.navigateTo({
			url: '/packageStudent/pages/addStudent/index'
		});
	}
</script>

<style lang="scss">
	.student-page {
		padding-top: 8rpx;
	}

	.title-row {
		display: flex;
		align-items: flex-start;
		justify-content: space-between;
		gap: 20rpx;
	}

	.title-meta {
		flex: 1;
		min-width: 0;
		display: flex;
		flex-direction: column;
		gap: 10rpx;
	}

	.page-subtitle {
		font-size: 24rpx;
		color: var(--teacher-muted);
	}

	.button-group {
		display: flex;
		align-items: center;
		gap: 16rpx;
	}

	.floating-add-btn {
		position: fixed;
		bottom: calc(120rpx + constant(safe-area-inset-bottom));
		bottom: calc(120rpx + env(safe-area-inset-bottom));
		right: 40rpx;
		width: auto;
		height: 80rpx;
		padding: 0 32rpx;
		background: linear-gradient(135deg, #ff9b57 0%, #ff8c42 100%);
		border-radius: 40rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 8rpx;
		box-shadow: 0 12rpx 28rpx rgba(255, 140, 66, 0.32);
		z-index: 100;
	}

	.btn-text {
		color: white;
		font-size: 28rpx;
		font-weight: 600;
	}

	.page-title {
		font-size: 48rpx;
		font-weight: 700;
		line-height: 1.25;
	}

	.search-wrap {
		margin-top: 24rpx;
	}

	.summary-grid {
		margin-top: 20rpx;
	}

	.summary-box {
		padding: 28rpx;
		border: 1rpx solid rgba(255, 255, 255, 0.7);
	}

	.summary-box__label {
		color: var(--teacher-muted);
		font-size: 24rpx;
	}

	.summary-box__value {
		margin-top: 18rpx;
		font-size: 48rpx;
		font-weight: 700;
		line-height: 1.15;
	}

	.summary-box__value text {
		margin-left: 10rpx;
		font-size: 22rpx;
		font-weight: 600;
		color: var(--teacher-primary);
	}

	.summary-box__value .pink {
		color: var(--teacher-pink);
	}

	.group-section {
		margin-top: 28rpx;
	}

	.group-letter {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		min-width: 44rpx;
		height: 44rpx;
		padding: 0 14rpx;
		margin-bottom: 4rpx;
		border-radius: 14rpx;
		background: #eef1f5;
		color: var(--teacher-muted);
		font-size: 22rpx;
		font-weight: 700;
		line-height: 1;
	}

	.group-list {
		display: flex;
		flex-direction: column;
		gap: 16rpx;
		margin-top: 14rpx;
	}

	.student-card__name-row {
		display: flex;
		align-items: center;
		gap: 10rpx;
	}

	.student-card {
		padding: 24rpx;
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.student-card__right {
		display: flex;
		align-items: center;
		gap: 14rpx;
	}

	.student-card__left {
		display: flex;
		align-items: center;
		gap: 18rpx;
	}

	.student-card__name {
		font-size: 32rpx;
		font-weight: 700;
		margin-bottom: 6rpx;
	}

	.fee-tip {
		margin-top: 8rpx;
		font-size: 22rpx;
		font-weight: 600;
	}

	.fee-tip--warn {
		color: #f59e0b;
	}

	.fee-tip--danger {
		color: #ef4444;
	}

	.gender-badge {
		min-width: 40rpx;
		height: 40rpx;
		padding: 0 12rpx;
		border-radius: 20rpx;
		display: inline-flex;
		align-items: center;
		justify-content: center;
		font-size: 22rpx;
		font-weight: 700;
	}

	.gender-badge--male {
		background: #DBEAFE;
		color: #3B82F6;
	}

	.gender-badge--female {
		background: #FCE7F3;
		color: #EC4899;
	}

	.pill-green {
		background: var(--teacher-success-weak);
		color: var(--teacher-success);
	}

	.pill-blue {
		background: #DBEAFE;
		color: #3B82F6;
	}

	.pill-pink {
		background: #FEE2E2;
		color: #EF4444;
	}
</style>