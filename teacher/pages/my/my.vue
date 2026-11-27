<template>
	<view class="my-page" :style="safeAreaVars">
		<status-bar-spacer :background="isLoggedIn ? '#ff8740' : 'transparent'" />
		<view v-if="isLoggedIn" class="my-hero">
			<view class="my-hero__glow" />
			<view class="my-hero__user safe-header-row">
				<view class="avatar-ring">
					<image class="avatar" :src="profile.avatar || defaultAvatar" mode="aspectFill" />
				</view>
				<view class="my-hero__meta">
					<view class="my-hero__name">{{ profile.name || '--' }}</view>
					<view class="my-hero__role">{{ profile.roleText }}</view>
				</view>
			</view>
			<view class="stat-panel">
				<view
					v-for="item in stats"
					:key="item.label"
					class="stat-item"
					:class="{ 'stat-item--clickable': item.page }"
					@click="handleStatClick(item)"
				>
					<view class="stat-item__value">{{ item.value }}</view>
					<view class="stat-item__label">{{ item.label }}</view>
				</view>
			</view>
		</view>
		<view v-else class="guest-wrap">
			<view class="guest-card">
				<view class="guest-badge">教师端</view>
				<view class="guest-title">登录后进入工作台</view>
				<view class="guest-desc">处理考勤、接送、作业批改与家长沟通事项</view>
				<view class="guest-btn" @click="goLogin">立即登录</view>
			</view>
		</view>

		<view class="content">
			<view class="menu-card">
				<view v-for="(item, index) in profileMenus" :key="item.title" class="menu-item" @click="handleMenu(item)">
					<view class="menu-item__left">
						<view class="menu-item__icon" :style="{ background: item.color }">
							<image class="menu-item__img" :src="item.icon" mode="aspectFit" />
						</view>
						<text class="menu-item__title">{{ item.title }}</text>
					</view>
					<up-icon name="arrow-right" size="14" color="#C9D0DA" />
					<view v-if="index < profileMenus.length - 1" class="menu-item__line" />
				</view>
			</view>
			<view v-if="isLoggedIn" class="logout-btn" @click="openLogoutPopup">退出登录</view>
			<view class="page-footer">
				<view class="page-footer__tips">
					<view class="tip-item">
						<view class="tip-item__dot" />
						<text>作业、接送、请假消息可在「消息」页统一处理</text>
					</view>
					<view class="tip-item">
						<view class="tip-item__dot" />
						<text>班级与学员数据变更后，下拉首页即可同步最新状态</text>
					</view>
				</view>
				<text class="page-footer__version">托管教师端 · 安心服务每一天</text>
			</view>
		</view>
		<login-required-popup />
		<up-popup :show="showLogoutPopup" mode="center" :round="28" @close="closeLogoutPopup">
			<view class="logout-popup">
				<view class="logout-popup__badge">
					<up-icon name="question-circle" size="26" color="#ff8c42" />
				</view>
				<text class="logout-popup__title">确认退出登录</text>
				<text class="logout-popup__desc">退出后将停留在当前页面，并重置为未登录状态，避免误触后直接离开当前页。</text>
				<view class="logout-popup__actions">
					<view class="logout-popup__btn logout-popup__btn--ghost" @click="closeLogoutPopup">取消</view>
					<view class="logout-popup__btn logout-popup__btn--primary" @click="confirmLogout">确认退出</view>
				</view>
			</view>
		</up-popup>
	</view>
</template>

<script setup>
import { ref } from 'vue';
	import { onLoad, onShow, onUnload } from '@dcloudio/uni-app';
import { TEACHER_LOGOUT_EVENT, goLoginPage, hasLogin, logout as authLogout, requireLogin } from '@/common/auth.js';
	import {
		getDashboard,
		getErrorMessage,
		getRoleProfile,
		isSuccess
	} from '@/common/teacherHostingApi';
	import { profileMenus } from '@/common/teacherMenus';
	import { getSafeAreaCssVars } from '@/common/safeArea.js';
	import { createPageCache } from '@/common/pageCache.js';

	const safeAreaVars = getSafeAreaCssVars({ pagePaddingPx: 14 });
	const defaultAvatar = '/static/logo.png';
	const myCache = createPageCache(45000);
	const isLoggedIn = ref(hasLogin());
	const showLogoutPopup = ref(false);
	const profile = ref({
		name: '',
		roleText: '教师',
		avatar: defaultAvatar
	});
	const createDefaultStats = () => ([{
		label: '管理班级',
		page: '/packageMy/pages/class-manage/index',
		value: 0
	}, {
		label: '在托学生',
		value: 0
	}, {
		label: '未读消息',
		value: 0
	}]);
	const stats = ref(createDefaultStats());

	function resetMyState() {
		isLoggedIn.value = false;
		showLogoutPopup.value = false;
		myCache.clear();
		profile.value = {
			name: '',
			roleText: '教师',
			avatar: defaultAvatar
		};
		stats.value = createDefaultStats();
	}

	onShow(async () => {
		isLoggedIn.value = hasLogin();
		if (!isLoggedIn.value) {
			resetMyState();
			return;
		}
		await myCache.run({
			runner: async () => {
				const [meRes, dashboardRes] = await Promise.all([getRoleProfile(), getDashboard()]);
				if (isSuccess(meRes)) {
					profile.value = {
						name: meRes.data && meRes.data.name || '',
						roleText: `教师 · 工号 ${meRes.data && meRes.data.userId || '--'}`,
						avatar: meRes.data && meRes.data.avatar || defaultAvatar
					};
				}
				if (isSuccess(dashboardRes)) {
					stats.value = [{
						label: '管理班级',
						page: '/packageMy/pages/class-manage/index',
						value: (dashboardRes.data && dashboardRes.data.classes || []).length
					}, {
						label: '在托学生',
						value: dashboardRes.data && dashboardRes.data.totalStudents || 0
					}, {
						label: '未读消息',
						value: dashboardRes.data && dashboardRes.data.unreadCount || 0
					}];
				} else if (dashboardRes) {
					uni.showToast({ title: getErrorMessage(dashboardRes), icon: 'none' });
				}
				if (!isSuccess(meRes) && !isSuccess(dashboardRes)) {
					return false;
				}
			}
		});
	});

	onLoad(() => {
		uni.$on(TEACHER_LOGOUT_EVENT, resetMyState);
	});

	onUnload(() => {
		uni.$off(TEACHER_LOGOUT_EVENT, resetMyState);
	});

	function handleMenu(item) {
		if (!requireLogin()) {
			return;
		}
		if (item.page) {
			uni.navigateTo({
				url: item.page
			});
			return;
		}
		toast(`${item.title} 功能演示中`);
	}

	function handleStatClick(item) {
		if (!item.page) {
			return;
		}
		if (!requireLogin()) {
			return;
		}
		uni.navigateTo({
			url: item.page
		});
	}

	function toast(title) {
		uni.showToast({
			title,
			icon: 'none'
		});
	}

const goLogin = () => goLoginPage('/pages/my/my');
const openLogoutPopup = () => {
	showLogoutPopup.value = true;
};
const closeLogoutPopup = () => {
	showLogoutPopup.value = false;
};
const confirmLogout = () => {
	closeLogoutPopup();
	authLogout({ silent: true });
};
</script>

<style lang="scss">
	.my-page {
		min-height: 100vh;
		padding-bottom: calc(120rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(120rpx + env(safe-area-inset-bottom));
		background: #f4f6fa;
		display: flex;
		flex-direction: column;
	}

	.my-hero {
		position: relative;
		padding: 120rpx 28rpx 0;
		/* #ifdef MP || APP-PLUS */
		padding-top: 28rpx;
		/* #endif */
		overflow: visible;
		background:
			radial-gradient(ellipse 80% 60% at 15% 0%, rgba(255, 255, 255, 0.28), transparent 55%),
			linear-gradient(165deg, #ff9e5c 0%, #ff8740 48%, #ff7a38 100%);
	}

	.my-hero__glow {
		position: absolute;
		right: -60rpx;
		top: 40rpx;
		width: 260rpx;
		height: 260rpx;
		border-radius: 50%;
		background: rgba(255, 255, 255, 0.14);
		filter: blur(8rpx);
		pointer-events: none;
		overflow: hidden;
	}

	.my-hero__user {
		position: relative;
		z-index: 1;
		display: flex;
		align-items: center;
		gap: 22rpx;
		padding: 0 8rpx;
	}

	.avatar-ring {
		padding: 6rpx;
		border-radius: 50%;
		background: rgba(255, 255, 255, 0.35);
		box-shadow: 0 8rpx 24rpx rgba(140, 60, 10, 0.18);
	}

	.avatar {
		width: 112rpx;
		height: 112rpx;
		border-radius: 50%;
		background: #fff;
		display: block;
	}

	.my-hero__meta {
		flex: 1;
		min-width: 0;
		color: #fff;
	}

	.my-hero__name {
		font-size: 44rpx;
		font-weight: 700;
		letter-spacing: 1rpx;
	}

	.my-hero__role {
		margin-top: 10rpx;
		font-size: 24rpx;
		opacity: 0.9;
	}

	.stat-panel {
		position: relative;
		z-index: 2;
		display: grid;
		grid-template-columns: repeat(3, 1fr);
		gap: 0;
		margin-top: 36rpx;
		margin-bottom: -40rpx;
		padding: 30rpx 8rpx 34rpx;
		border-radius: 28rpx;
		background: #ffffff;
		box-shadow: 0 16rpx 40rpx rgba(31, 41, 55, 0.08);
	}

	.stat-item {
		text-align: center;
		position: relative;
		padding: 0 8rpx 4rpx;
		overflow: visible;
	}

	.stat-item + .stat-item::before {
		content: '';
		position: absolute;
		left: 0;
		top: 16rpx;
		bottom: 16rpx;
		width: 1rpx;
		background: #eef1f6;
	}

	.stat-item--clickable:active {
		opacity: 0.75;
	}

	.stat-item__value {
		font-size: 44rpx;
		font-weight: 700;
		color: #1f2937;
		line-height: 1.2;
	}

	.stat-item__label {
		margin-top: 12rpx;
		font-size: 22rpx;
		line-height: 1.45;
		color: #8b95a5;
		white-space: nowrap;
	}

	.guest-wrap {
		padding: 120rpx 28rpx 0;
		/* #ifdef MP || APP-PLUS */
		padding-top: 28rpx;
		/* #endif */
	}

	.guest-card {
		padding: 38rpx 34rpx;
		border-radius: 28rpx;
		background: linear-gradient(180deg, #fff8f1 0%, #ffffff 100%);
		box-shadow: 0 12rpx 32rpx rgba(31, 41, 55, 0.06);
	}

	.guest-badge {
		display: inline-flex;
		padding: 10rpx 18rpx;
		border-radius: 999rpx;
		background: var(--teacher-primary-weak);
		color: var(--teacher-primary);
		font-size: 22rpx;
		font-weight: 700;
	}

	.guest-title {
		margin-top: 24rpx;
		font-size: 42rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.guest-desc {
		margin-top: 14rpx;
		font-size: 26rpx;
		line-height: 1.7;
		color: var(--teacher-subtext);
	}

	.guest-btn {
		height: 88rpx;
		margin-top: 28rpx;
		border-radius: 999rpx;
		background: linear-gradient(135deg, #ff9b57 0%, #ff8440 100%);
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 30rpx;
		font-weight: 700;
		color: #ffffff;
	}

	.content {
		flex: 1;
		display: flex;
		flex-direction: column;
		padding: 68rpx 28rpx 24rpx;
		position: relative;
		z-index: 1;
	}

	.menu-card {
		border-radius: 28rpx;
		background: #ffffff;
		overflow: hidden;
		box-shadow: 0 10rpx 28rpx rgba(31, 41, 55, 0.05);
	}

	.menu-item {
		position: relative;
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 28rpx 26rpx;
	}

	.menu-item:active {
		background: #fafbfc;
	}

	.menu-item__line {
		position: absolute;
		left: 106rpx;
		right: 26rpx;
		bottom: 0;
		height: 1rpx;
		background: #f0f2f6;
	}

	.menu-item__left {
		display: flex;
		align-items: center;
		gap: 20rpx;
	}

	.menu-item__icon {
		width: 68rpx;
		height: 68rpx;
		border-radius: 20rpx;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.menu-item__img {
		width: 36rpx;
		height: 36rpx;
	}

	.menu-item__title {
		font-size: 30rpx;
		color: #243042;
		font-weight: 500;
	}

	.logout-btn {
		margin-top: 28rpx;
		height: 96rpx;
		border-radius: 28rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 30rpx;
		font-weight: 600;
		color: #e85d57;
		background: #ffffff;
		box-shadow: 0 10rpx 28rpx rgba(31, 41, 55, 0.05);
	}

	.page-footer {
		margin-top: auto;
		padding: 36rpx 8rpx 8rpx;
	}

	.page-footer__tips {
		padding: 28rpx 26rpx;
		border-radius: 24rpx;
		background: rgba(255, 255, 255, 0.88);
		border: 1rpx solid rgba(226, 232, 240, 0.9);
	}

	.tip-item {
		display: flex;
		align-items: flex-start;
		gap: 14rpx;
		font-size: 24rpx;
		line-height: 1.6;
		color: #8b95a5;
	}

	.tip-item + .tip-item {
		margin-top: 14rpx;
	}

	.tip-item__dot {
		width: 10rpx;
		height: 10rpx;
		margin-top: 12rpx;
		border-radius: 50%;
		background: #ffb07a;
		flex-shrink: 0;
	}

	.page-footer__version {
		display: block;
		margin-top: 22rpx;
		text-align: center;
		font-size: 22rpx;
		color: #b6bfcb;
		letter-spacing: 1rpx;
	}

	.logout-popup {
		width: 560rpx;
		padding: 40rpx 34rpx 34rpx;
		background: linear-gradient(180deg, #fff8f1 0%, #ffffff 100%);
		border-radius: 34rpx;
		text-align: center;
	}

	.logout-popup__badge {
		width: 96rpx;
		height: 96rpx;
		margin: 0 auto;
		border-radius: 28rpx;
		background: var(--teacher-primary-weak);
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.logout-popup__title {
		display: block;
		margin-top: 24rpx;
		font-size: 38rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.logout-popup__desc {
		display: block;
		margin-top: 16rpx;
		font-size: 26rpx;
		line-height: 1.7;
		color: var(--teacher-subtext);
	}

	.logout-popup__actions {
		display: grid;
		grid-template-columns: repeat(2, 1fr);
		gap: 18rpx;
		margin-top: 34rpx;
	}

	.logout-popup__btn {
		height: 88rpx;
		border-radius: 999rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 30rpx;
		font-weight: 700;
	}

	.logout-popup__btn--ghost {
		background: #f4f6fa;
		color: var(--teacher-subtext);
	}

	.logout-popup__btn--primary {
		background: linear-gradient(135deg, #ff9b57 0%, #ff8440 100%);
		color: #ffffff;
		box-shadow: 0 16rpx 34rpx rgba(255, 140, 66, 0.2);
	}
</style>
