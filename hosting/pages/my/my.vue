<template>
	<view class="my-page">
		<status-bar-spacer />
		<view v-if="isLoggedIn" class="profile-top">
			<view class="avatar-wrap" @click="changeAvatar">
				<image class="avatar" :src="profile.avatar || defaultAvatar" mode="aspectFill" />
				<view class="camera-badge">
					<up-icon name="camera" size="14" color="#ffffff" />
				</view>
			</view>
			<text class="name">{{ profile.name || '--' }}</text>
			<text class="mobile">手机号: {{ profile.phone || '--' }}</text>
		</view>
		<view v-else class="guest-card">
			<view class="guest-badge">家长端</view>
			<text class="guest-title">登录后查看完整托管动态</text>
			<text class="guest-desc">包括孩子考勤、作业、账单、消息和老师沟通记录</text>
			<view class="guest-btn" @click="goLogin">立即登录</view>
		</view>

		<view v-if="isLoggedIn" class="service-card service-card--single" @click="callOrg">
			<view class="service-icon blue"><up-icon name="phone" size="22" color="#6aa8ff" /></view>
			<view class="service-card__body">
				<text class="service-title">联系机构</text>
				<text class="service-sub">一键快速拨号</text>
			</view>
			<up-icon name="arrow-right" size="16" color="#d0d5dd" />
		</view>

		<view class="menu-card">
			<view v-for="item in profileMenus" :key="item.key" class="menu-row" @click="openMenu(item)">
				<view class="menu-left">
					<up-icon :name="item.icon" size="18" color="#c0c6d4" />
					<text>{{ item.title }}</text>
				</view>
				<up-icon name="arrow-right" size="16" color="#d0d5dd" />
			</view>
		</view>

		<view v-if="isLoggedIn" class="logout-btn" @click="openLogoutPopup">退出登录</view>
		<login-required-popup />
		<up-popup :show="showLogoutPopup" mode="center" :round="28" @close="closeLogoutPopup">
			<view class="logout-popup">
				<view class="logout-popup__badge">
					<up-icon name="question-circle" size="26" color="#ff9a4d" />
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
	import {
		ref
	} from 'vue';
	import {
		onLoad,
		onShow,
		onUnload
	} from '@dcloudio/uni-app';
	import {
		HOSTING_LOGOUT_EVENT,
		goLoginPage,
		hasLogin,
		logout as authLogout,
		requireLogin
	} from '@/common/auth.js';
	import {
		getErrorMessage,
		getRoleProfile,
		isSuccess
	} from '@/common/hostingApi.js';
	import { createPageCache } from '@/common/pageCache.js';

const defaultAvatar = '/static/logo.png';
const isLoggedIn = ref(hasLogin());
const showLogoutPopup = ref(false);
const profileCache = createPageCache(45000);
const profileMenus = [{
		key: 'account',
		title: '个人信息',
		icon: 'setting',
		page: '/packageCenter/pages/profile/edit',
		requireLogin: true
	}, {
		key: 'changePhone',
		title: '更换手机号',
		icon: 'phone',
		page: '/packageCenter/pages/profile/change-phone',
		requireLogin: true
	}, {
		key: 'feedback',
		title: '意见反馈',
		icon: 'edit-pen',
		page: '/packageCenter/pages/feedback/index',
		requireLogin: true
	}, {
		key: 'complaint',
		title: '服务投诉',
		icon: 'warning',
		page: '/packageCenter/pages/feedback/index?category=2',
		requireLogin: true
	}, {
		key: 'help',
		title: '帮助中心',
		icon: 'question-circle',
		page: '/packageCenter/pages/help/index'
	}, {
		key: 'privacy',
		title: '隐私协议',
		icon: 'lock',
		page: '/packageCenter/pages/article/article?type=privacy'
	}, {
		key: 'about',
		title: '关于我们',
		icon: 'info-circle',
		page: '/packageCenter/pages/article/article?type=about'
	}, {
		key: 'user',
		title: '用户协议',
		icon: 'account',
		page: '/packageCenter/pages/article/article?type=user'
	}];
	const profile = ref({
		name: '',
		phone: '',
		avatar: defaultAvatar,
		teacherPhone: ''
	});

	const resetMyState = () => {
		isLoggedIn.value = false;
		showLogoutPopup.value = false;
		profileCache.clear();
		profile.value = {
			name: '',
			phone: '',
			avatar: defaultAvatar,
			teacherPhone: ''
		};
	};

	const loadProfile = async ({ force = false } = {}) => {
		isLoggedIn.value = hasLogin();
		if (!isLoggedIn.value) {
			resetMyState();
			return;
		}
		await profileCache.run({
			force,
			runner: async () => {
				const meRes = await getRoleProfile();
				if (!isSuccess(meRes)) {
					uni.showToast({
						title: getErrorMessage(meRes),
						icon: 'none'
					});
					return false;
				}
				profile.value = {
					...profile.value,
					name: meRes.data && meRes.data.name || '',
					phone: meRes.data && meRes.data.phone || '',
					avatar: meRes.data && meRes.data.avatar || defaultAvatar
				};
			}
		});
	};

	onShow(() => {
		loadProfile();
	});

	onLoad(() => {
		uni.$on(HOSTING_LOGOUT_EVENT, resetMyState);
	});

	onUnload(() => {
		uni.$off(HOSTING_LOGOUT_EVENT, resetMyState);
	});

	const changeAvatar = () => {
		if (!requireLogin()) {
			return;
		}
		uni.navigateTo({
			url: '/packageCenter/pages/profile/edit'
		});
	};
	const goLogin = () => goLoginPage('/pages/my/my');
	const callOrg = () => {
		if (!requireLogin()) {
			return;
		}
		uni.navigateTo({ url: '/packageCenter/pages/contact/index' });
	};
	const openMenu = (item) => {
		if (item.requireLogin && !requireLogin()) {
			return;
		}
		if (item.page) {
			uni.navigateTo({
				url: item.page
			});
			return;
		}
		if (item.key === 'account') {
			if (!requireLogin()) {
				return;
			}
		}
	};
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
		padding: 12rpx 32rpx 220rpx;
		background: linear-gradient(180deg, #fff8f0 0%, #f5f6f8 360rpx);
		box-sizing: border-box;
		/* #ifdef MP || APP-PLUS */
		padding-bottom: calc(220rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(220rpx + env(safe-area-inset-bottom));
		/* #endif */
	}

	.profile-top {
		display: flex;
		flex-direction: column;
		align-items: center;
		padding-bottom: 8rpx;
	}

	.guest-card {
		padding: 38rpx 34rpx;
		border-radius: 40rpx;
		background: linear-gradient(135deg, #fff4ea 0%, #ffffff 100%);
		box-shadow: 0 16rpx 44rpx rgba(43, 53, 71, 0.05);
	}

	.guest-badge {
		display: inline-flex;
		padding: 8rpx 16rpx;
		border-radius: 999rpx;
		background: rgba(255, 141, 70, 0.12);
		color: #ff8d46;
		font-size: 22rpx;
		font-weight: 700;
	}

	.guest-title {
		display: block;
		margin-top: 24rpx;
		font-size: 46rpx;
		font-weight: 700;
		color: #273142;
	}

	.guest-desc {
		display: block;
		margin-top: 14rpx;
		font-size: 26rpx;
		line-height: 1.7;
		color: #98a2b3;
	}

	.guest-btn {
		height: 88rpx;
		margin-top: 28rpx;
		border-radius: 999rpx;
		background: linear-gradient(135deg, #ff9d53 0%, #ff7f3b 100%);
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 30rpx;
		font-weight: 700;
		color: #ffffff;
	}

	.avatar-wrap {
		position: relative;
	}

	.avatar {
		width: 176rpx;
		height: 176rpx;
		border-radius: 52rpx;
		background: #f7efe6;
	}

	.camera-badge {
		position: absolute;
		right: -6rpx;
		bottom: -6rpx;
		width: 52rpx;
		height: 52rpx;
		border-radius: 50%;
		background: #ff8d46;
		display: flex;
		align-items: center;
		justify-content: center;
		border: 4rpx solid #ffffff;
	}

	.name {
		display: block;
		margin-top: 24rpx;
		font-size: 48rpx;
		font-weight: 700;
		line-height: 1.2;
		color: #273142;
	}

	.mobile {
		display: block;
		margin-top: 10rpx;
		font-size: 26rpx;
		line-height: 1.4;
		color: #98a2b3;
	}

	.service-card,
	.menu-card {
		background: #ffffff;
		border-radius: 36rpx;
		box-shadow: 0 16rpx 44rpx rgba(43, 53, 71, 0.05);
	}

	.service-card {
		padding: 34rpx 28rpx;
		min-height: 210rpx;
	}

	/* 横排快捷入口：与菜单卡片保持同一垂直节奏，上下内边距对称 */
	.service-card--single {
		display: flex;
		align-items: center;
		gap: 20rpx;
		min-height: 0;
		margin-top: 28rpx;
		padding: 28rpx;
	}

	.service-card__body {
		flex: 1;
		min-width: 0;
		display: flex;
		flex-direction: column;
		justify-content: center;
		gap: 6rpx;
	}

	.service-icon {
		width: 72rpx;
		height: 72rpx;
		border-radius: 20rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
	}

	.service-icon.gold {
		background: rgba(201, 151, 0, 0.1);
	}

	.service-icon.blue {
		background: rgba(106, 168, 255, 0.12);
	}

	.service-title {
		display: block;
		margin-top: 42rpx;
		font-size: 38rpx;
		font-weight: 700;
		color: #273142;
	}

	.service-sub {
		display: block;
		margin-top: 10rpx;
		font-size: 24rpx;
		color: #98a2b3;
	}

	.service-card--single .service-title {
		margin-top: 0;
		font-size: 30rpx;
		line-height: 1.3;
	}

	.service-card--single .service-sub {
		margin-top: 0;
		font-size: 24rpx;
		line-height: 1.35;
	}

	.menu-card {
		margin-top: 28rpx;
		overflow: hidden;
	}

	.menu-row,
	.menu-left {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.menu-row {
		padding: 30rpx 28rpx;
		border-bottom: 2rpx solid #f2f4f7;
	}

	.menu-row:last-child {
		border-bottom: 0;
	}

	.menu-left {
		justify-content: flex-start;
		gap: 18rpx;
		font-size: 30rpx;
		color: #475467;
	}

	.logout-btn {
		height: 98rpx;
		margin-top: 48rpx;
		margin-bottom: 24rpx;
		border-radius: 999rpx;
		background: rgba(255, 93, 93, 0.08);
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 34rpx;
		font-weight: 700;
		color: #ef4444;
	}

	.logout-popup {
		width: 560rpx;
		padding: 40rpx 34rpx 34rpx;
		background: linear-gradient(180deg, #fffaf5 0%, #ffffff 100%);
		border-radius: 34rpx;
		text-align: center;
	}

	.logout-popup__badge {
		width: 96rpx;
		height: 96rpx;
		margin: 0 auto;
		border-radius: 28rpx;
		background: rgba(255, 154, 77, 0.12);
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.logout-popup__title {
		display: block;
		margin-top: 24rpx;
		font-size: 38rpx;
		font-weight: 700;
		color: #273142;
	}

	.logout-popup__desc {
		display: block;
		margin-top: 16rpx;
		font-size: 26rpx;
		line-height: 1.7;
		color: #98a2b3;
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
		background: #f5f7fb;
		color: #667085;
	}

	.logout-popup__btn--primary {
		background: linear-gradient(135deg, #ff9d53 0%, #ff7f3b 100%);
		color: #ffffff;
		box-shadow: 0 16rpx 34rpx rgba(255, 141, 70, 0.2);
	}
</style>
