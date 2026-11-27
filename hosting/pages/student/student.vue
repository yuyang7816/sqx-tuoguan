<template>
	<view class="student-page">
		<status-bar-spacer />
		<view class="student-header">
			<text class="page-title">我的孩子</text>
			<text class="page-subtitle">您可以查看已绑定孩子，或添加新的孩子信息</text>
		</view>

		<view v-if="childList.length" class="student-list">
			<view v-for="child in childList" :key="child.id" class="student-card" @click="goDetail(child.id)">
				<view class="student-top">
				<image class="avatar" :src="child.avatar" mode="aspectFill" />
					<view class="student-main">
						<view class="student-name-row">
							<text class="student-name">{{ child.name }}</text>
							<text class="status-pill"
								:class="child.status === '在校' ? 'online' : 'offline'">{{ child.status }}</text>
						</view>
						<text class="student-desc">{{ child.grade }} · {{ child.group }}</text>
					</view>
				</view>

				<view class="stats-grid">
					<view class="stat-box">
						<text class="stat-label">今日出勤</text>
						<text class="stat-value accent">{{ child.attendance }}</text>
					</view>
					<view class="stat-box">
						<text class="stat-label">待办作业</text>
						<text class="stat-value" :class="{ accent: child.tasks > 0 }">{{ child.tasks }} 份</text>
					</view>
				</view>

			</view>
		</view>
		<app-empty v-else text="暂时还没有绑定孩子信息" top="90rpx" />
		<view class="bind-btn" @click="goBind">绑定孩子</view>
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
		getStudents,
		isSuccess,
		normalizeStudent,
		setSelectedStudentId
	} from '@/common/hostingApi.js';
	import { runListRequest } from '@/common/pageList.js';
	import { createPageCache } from '@/common/pageCache.js';

	const childList = ref([]);
	const studentCache = createPageCache(45000);

	const resetStudentState = () => {
		childList.value = [];
		studentCache.clear();
	};

	const loadStudents = async ({ showLoading = !childList.value.length, force = false } = {}) => {
		if (!hasLogin()) {
			resetStudentState();
			return;
		}
		await studentCache.run({
			force,
			runner: async () => {
				let ok = false;
				await runListRequest({
					showLoading,
					runner: async () => {
						const res = await getStudents();
						if (!isSuccess(res)) {
							uni.showToast({
								title: getErrorMessage(res),
								icon: 'none'
							});
							return;
						}
						// pendingHomeworkCount 已由 list 接口返回，无需再扫作业列表
						childList.value = (res.data || []).map(normalizeStudent);
						ok = true;
					}
				});
				return ok ? undefined : false;
			}
		});
	};

	onShow(() => {
		loadStudents({ showLoading: !childList.value.length });
	});

	onPullDownRefresh(() => {
		loadStudents({ showLoading: true, force: true });
	});

	onLoad(() => {
		uni.$on(HOSTING_LOGOUT_EVENT, resetStudentState);
	});

	onUnload(() => {
		uni.$off(HOSTING_LOGOUT_EVENT, resetStudentState);
	});

	const goDetail = (id) => {
		if (!requireLogin()) {
			return;
		}
		setSelectedStudentId(id);
		uni.navigateTo({
			url: `/packageCenter/pages/student/detail?id=${id}`
		});
	};

	const goBind = () => {
		if (!requireLogin()) {
			return;
		}
		uni.navigateTo({ url: '/packageCenter/pages/student/bind' });
	};
</script>

<style lang="scss">
	.student-page {
		padding: 12rpx 28rpx 120rpx;
		background: linear-gradient(180deg, #fff8f0 0%, #f5f6f8 360rpx);
		/* #ifdef MP || APP-PLUS */
		padding-bottom: calc(120rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(120rpx + env(safe-area-inset-bottom));
		box-sizing: border-box;
		/* #endif */
	}

	.student-header {
		margin-bottom: 28rpx;
	}

	.page-title {
		display: block;
		font-size: 48rpx;
		font-weight: 700;
		line-height: 1.25;
		color: #273142;
	}

	.page-subtitle {
		display: block;
		margin-top: 10rpx;
		font-size: 26rpx;
		color: #98a2b3;
	}

	.student-list {
		display: flex;
		flex-direction: column;
		gap: 28rpx;
	}

	.student-card {
		padding: 32rpx;
		background: #ffffff;
		border-radius: 38rpx;
		border: 2rpx solid rgba(255, 146, 76, 0.16);
		box-shadow: 0 16rpx 44rpx rgba(42, 53, 75, 0.06);
	}

	.student-top {
		display: flex;
		gap: 22rpx;
	}

	.avatar {
		width: 132rpx;
		height: 132rpx;
		border-radius: 32rpx;
		background: #f6efe7;
		flex-shrink: 0;
	}

	.student-main {
		flex: 1;
		padding-top: 4rpx;
	}

	.student-name-row {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 16rpx;
	}

	.student-name {
		font-size: 40rpx;
		font-weight: 700;
		color: #273142;
	}

	.status-pill {
		padding: 8rpx 18rpx;
		border-radius: 999rpx;
		font-size: 22rpx;
	}

	.status-pill.online {
		color: #17a36b;
		background: rgba(23, 163, 107, 0.1);
	}

	.status-pill.offline {
		color: #98a2b3;
		background: rgba(152, 162, 179, 0.12);
	}

	.student-desc {
		display: block;
		margin-top: 10rpx;
		font-size: 28rpx;
		color: #808b9d;
	}

	.stats-grid {
		display: grid;
		grid-template-columns: repeat(2, 1fr);
		gap: 18rpx;
		margin-top: 28rpx;
	}

	.stat-box {
		padding: 22rpx 18rpx;
		border-radius: 28rpx;
		background: #f8fafc;
		text-align: center;
	}

	.stat-label {
		display: block;
		font-size: 22rpx;
		color: #98a2b3;
	}

	.stat-value {
		display: block;
		margin-top: 12rpx;
		font-size: 34rpx;
		font-weight: 700;
		color: #273142;
	}

	.stat-value.accent {
		color: #ff8d46;
	}

	.stat-value.blue {
		color: #4a7cf7;
	}

	.bind-btn {
		margin-top: 28rpx;
		height: 88rpx;
		border-radius: 999rpx;
		background: #ff8d46;
		color: #ffffff;
		font-size: 30rpx;
		font-weight: 700;
		display: flex;
		align-items: center;
		justify-content: center;
	}

</style>
