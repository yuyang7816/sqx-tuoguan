<template>
	<view class="home-page" :style="safeAreaVars">
		<status-bar-spacer />
		<view class="home-header">
			<text class="date-text">{{ currentDate }}</text>
			<text class="greeting">{{ periodGreeting }}，{{ greetingName }}</text>
		</view>

		<view v-if="needBindChild" class="bind-guide-card" @click="goBindChild">
			<view class="bind-guide-card__main">
				<text class="bind-guide-card__title">请先绑定孩子</text>
				<text class="bind-guide-card__desc">绑定后即可查看考勤、作业与缴费信息</text>
			</view>
			<view class="bind-guide-card__btn">
				<text>去绑定</text>
				<up-icon name="arrow-right" size="12" color="#ffffff" />
			</view>
		</view>

		<view v-else-if="needSelectPackage" class="bind-guide-card bind-guide-card--package" @click="goPayment">
			<view class="bind-guide-card__main">
				<text class="bind-guide-card__title">请为孩子选择套餐</text>
				<text class="bind-guide-card__desc">选择套餐并完成支付后即可开通托管服务</text>
			</view>
			<view class="bind-guide-card__btn">
				<text>去开通</text>
				<up-icon name="arrow-right" size="12" color="#ffffff" />
			</view>
		</view>

		<swiper v-if="bannerList.length" class="banner-swiper" circular autoplay indicator-dots indicator-color="rgba(255,255,255,0.4)" indicator-active-color="#ffffff" @change="onBannerChange">
			<swiper-item v-for="item in bannerList" :key="item.id" @click="openBanner(item)">
				<view class="banner">
					<image class="banner-image" :src="item.imageUrl || '/static/logo.png'" mode="aspectFill" />
					<view class="banner-mask">
						<text class="banner-tag">{{ item.tag || '每周精选' }}</text>
						<text class="banner-title">{{ item.title || '托管中心' }}</text>
					</view>
				</view>
			</swiper-item>
		</swiper>
		<view v-else-if="bannerLoaded" class="banner-empty">
			<app-empty text="暂无轮播内容" top="40rpx" />
		</view>

		<view class="action-hub">
			<view
				class="action-primary"
				:class="attendanceInactive ? 'action-primary--locked' : 'action-primary--active'"
				@click="openAttendancePage"
			>
				<view class="action-primary__head">
					<view class="action-primary__icon">
						<up-icon
							:name="attendanceInactive ? 'lock-fill' : 'clock-fill'"
							size="20"
							color="#e07a2e"
						/>
					</view>
					<up-icon name="arrow-right" size="14" color="#c0c4cc" />
				</view>
				<text class="action-primary__label">今日考勤</text>
				<text
					class="action-primary__status"
					:class="attendanceInactive ? 'action-primary__status--warn' : 'action-primary__status--ok'"
				>
					{{ attendanceStatusText }}
				</text>
				<text class="action-primary__hint">
					{{ attendanceInactive ? inactiveHintText : (attendanceEntry.note || '查看出勤明细') }}
				</text>
				<view v-if="attendanceInactive" class="action-primary__cta" @click.stop="handleInactiveAction">
					<text>{{ inactiveActionText }}</text>
					<up-icon name="arrow-right" size="12" color="#ffffff" />
				</view>
			</view>

			<view class="action-side">
				<view class="action-mini action-mini--warm" @click="goPage(leaveEntry.page)">
					<view class="action-mini__icon">
						<up-icon name="calendar" size="20" color="#e07a2e" />
					</view>
					<text class="action-mini__title">请假申请</text>
				</view>
				<view class="action-mini action-mini--cool" @click="goPage(paymentEntry.page)">
					<view class="action-mini__icon">
						<up-icon name="coupon" size="20" color="#4d8ef7" />
					</view>
					<text class="action-mini__title">缴费中心</text>
				</view>
			</view>
		</view>

		<view class="service-shortcuts">
			<view class="action-mini action-mini--violet" @click="openErrorBook">
				<view class="action-mini__icon">
					<up-icon name="file-text" size="20" color="#9b6dff" />
				</view>
				<view class="action-mini__body">
					<text class="action-mini__title">错题本</text>
					<text class="action-mini__desc">待订正与订正结果</text>
				</view>
				<up-icon name="arrow-right" size="14" color="#d0d5dd" />
			</view>
		</view>

		<view class="meal-card">
			<image class="meal-image" :src="mealInfo.imageUrl || '/static/logo.png'" mode="aspectFill" />
			<view class="meal-main">
				<view class="meal-text">
					<text class="meal-title">今日午餐</text>
					<text class="meal-desc">{{ mealInfo.title || '暂无餐食信息' }}</text>
				</view>
				<view v-if="mealInfo.desc" class="meal-tag">
					<up-icon name="heart-fill" size="14" color="#f06292" />
					<text>{{ mealInfo.desc }}</text>
				</view>
			</view>
		</view>

		<view class="notice-section">
			<view class="section-head">
				<text class="section-title">最新通知</text>
				<view class="section-actions" @click="goMessage">
					<view class="notify-entry">
						<up-icon name="bell" size="18" color="#98a2b3" />
						<view v-if="unreadBadgeText" class="notify-badge">{{ unreadBadgeText }}</view>
					</view>
					<text class="section-link">查看全部</text>
					<up-icon name="arrow-right" size="12" color="#c0c4cc" />
				</view>
			</view>
			<view v-if="notices.length" class="notice-card" @click="openNotice">
				<view class="notice-icon">
					<up-icon name="file-text" size="22" color="#6aa8ff" />
				</view>
				<view class="notice-main">
					<text class="notice-title">{{ currentNotice.title || '暂无标题' }}</text>
					<text class="notice-desc">{{ currentNotice.desc || '暂无内容' }}</text>
				</view>
			</view>
			<app-empty v-else text="暂无最新通知" top="40rpx" />
		</view>
		<login-required-popup />
	</view>
</template>

<script setup>
	import {
		computed,
		getCurrentInstance,
		ref
	} from 'vue'
	import {
		onLoad,
		onShow,
		onPullDownRefresh,
		onUnload
	} from '@dcloudio/uni-app'
	import { HOSTING_LOGOUT_EVENT, hasLogin, requireLogin } from '@/common/auth.js';
	import {
		canViewAttendance,
		getBannerList,
		getErrorMessage,
		getSelectedStudentId,
		isSuccess,
		normalizeStudent,
		normalizeHomeStudent,
		buildHomeLatestNotices,
		setSelectedStudentId
	} from '@/common/hostingApi.js';
	import { runListRequest } from '@/common/pageList.js';
	import { createPageCache } from '@/common/pageCache.js';
	import { getSafeAreaCssVars } from '@/common/safeArea.js';
	import { getPeriodGreeting } from '@/common/dateUtil.js';

	const { proxy } = getCurrentInstance();
	const safeAreaVars = getSafeAreaCssVars({ pagePaddingPx: 16 });
	const homeCache = createPageCache(30000);
	const bannerCache = createPageCache(120000);
	const homeData = ref({});
	const unreadBadgeText = computed(() => {
		const count = Number(homeData.value.unreadCount || 0);
		if (count <= 0) {
			return '';
		}
		return count > 99 ? '99+' : String(count);
	});
	const notices = ref([]);
	const bannerList = ref([]);
	const bannerIndex = ref(0);
	const bannerLoaded = ref(false);
	const resetHomeState = () => {
		homeData.value = {};
		notices.value = [];
		bannerList.value = [];
		homeCache.clear();
		bannerCache.clear();
	};
	const currentDate = computed(() => {
		const now = new Date();
		const weekMap = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'];
		return `${now.getFullYear()}年${String(now.getMonth() + 1).padStart(2, '0')}月${String(now.getDate()).padStart(2, '0')}日 · ${weekMap[now.getDay()]}`;
	});
	const periodGreeting = ref(getPeriodGreeting());
	const currentStudent = computed(() => normalizeHomeStudent(homeData.value.defaultStudent || {}));
	const attendanceStudents = computed(() => ((homeData.value.students || []).map(normalizeStudent)).filter((item) => canViewAttendance(item)));
	const greetingName = computed(() => homeData.value.parentName || '家长');
	const needBindChild = computed(() => !!homeData.value.needBindChild
		|| (!(homeData.value.students || []).length && hasLogin()));
	const needSelectPackage = computed(() => !needBindChild.value && !!homeData.value.needSelectPackage);
	const currentNotice = computed(() => notices.value[0] || {});
	const mealInfo = computed(() => homeData.value.mealInfo || {});
	const leaveEntry = computed(() => {
		const studentId = currentStudent.value.id || '';
		return {
			page: `/packageCenter/pages/leave/apply?studentId=${studentId}`
		};
	});
	const paymentEntry = computed(() => ({
		page: '/packageCenter/pages/payment/center'
	}));
	const attendanceEntry = computed(() => ({
		value: currentStudent.value.attendanceText || '暂无记录',
		note: currentStudent.value.statusText || '查看出勤明细'
	}));
	const attendanceInactive = computed(() => !!currentStudent.value.id && !canViewAttendance(currentStudent.value));
	const attendanceStudentStatus = computed(() => Number(currentStudent.value.studentStatus || 0));
	const attendanceStatusText = computed(() => {
		if (attendanceInactive.value) {
			return attendanceStudentStatus.value === 11 ? '未入托' : '未缴费';
		}
		return attendanceEntry.value.value || '暂无记录';
	});
	const inactiveHintText = computed(() => {
		if (attendanceStudentStatus.value === 11) {
			return '入托后即可查看每日出勤';
		}
		return '缴费后即可查看出入校记录';
	});
	const inactiveActionText = computed(() => {
		if (attendanceStudentStatus.value === 11) {
			return '查看孩子';
		}
		const pendingCount = Number(homeData.value.pendingBillCount || 0);
		return pendingCount ? `去缴费（${pendingCount}笔）` : '去缴费';
	});

	const handleInactiveAction = () => {
		if (!requireLogin()) {
			return;
		}
		if (attendanceStudentStatus.value === 11) {
			uni.switchTab({ url: '/pages/student/student' });
			return;
		}
		uni.navigateTo({ url: '/packageCenter/pages/payment/center' });
	};

	const goBindChild = () => {
		if (!requireLogin()) {
			return;
		}
		uni.navigateTo({ url: '/packageCenter/pages/student/bind' });
	};

	const goPayment = () => {
		if (!requireLogin()) {
			return;
		}
		uni.navigateTo({ url: '/packageCenter/pages/payment/center' });
	};

	const openAttendancePage = () => {
		if (!requireLogin()) {
			return;
		}
		if (attendanceInactive.value) {
			handleInactiveAction();
			return;
		}
		const currentAvailable = canViewAttendance(currentStudent.value) ? currentStudent.value : null;
		const targetStudent = currentAvailable || attendanceStudents.value[0];
		if (!targetStudent || !targetStudent.id) {
			uni.showToast({
				title: '当前孩子未缴费或未入托',
				icon: 'none'
			});
			return;
		}
		setSelectedStudentId(targetStudent.id);
		uni.navigateTo({
			url: `/packageCenter/pages/attendance/query?studentId=${targetStudent.id}`
		});
	};
	const goPage = (url) => {
		if (!requireLogin()) {
			return;
		}
		uni.navigateTo({ url });
	};
	const openErrorBook = () => {
		if (!requireLogin()) {
			return;
		}
		const studentId = currentStudent.value.id || getSelectedStudentId();
		if (!studentId) {
			uni.showToast({
				title: '请先绑定孩子',
				icon: 'none'
			});
			return;
		}
		setSelectedStudentId(studentId);
		uni.navigateTo({
			url: `/packageCenter/pages/errorbook/list?studentId=${studentId}`
		});
	};
	const goMessage = () => {
		if (!requireLogin()) {
			return;
		}
		uni.navigateTo({ url: '/packageCenter/pages/message/list' });
	};
	const goHomework = () => {
		if (!requireLogin()) {
			return;
		}
		uni.switchTab({ url: '/pages/task/task' });
	};
	const openNotice = () => {
		if (!requireLogin()) {
			return;
		}
		const notice = notices.value[0];
		if (notice && notice.page) {
			uni.navigateTo({ url: notice.page });
			return;
		}
		if (notice && notice.id && notice.source === 'notice') {
			uni.navigateTo({ url: `/packageCenter/pages/notice/detail?id=${notice.id}` });
			return;
		}
		goMessage();
	};

	const loadBanners = async ({ force = false } = {}) => {
		await bannerCache.run({
			force,
			runner: async () => {
				const res = await getBannerList({
					page: 1,
					limit: 10,
					classify: 1,
					state: 1,
					name: '',
					needAuth: false
				});
				bannerLoaded.value = true;
				if (!isSuccess(res)) {
					if (!bannerList.value.length) {
						bannerList.value = [];
					}
					return false;
				}
				const page = res.data || {};
				const records = page.records || page.list || [];
				bannerList.value = records.map((item, index) => ({
					id: item.id || index,
					imageUrl: item.imageUrl || item.image || '',
					title: item.name || item.describes || item.title || '托管中心',
					tag: item.describes || '每周精选',
					url: item.url || ''
				})).filter((item) => item.imageUrl || item.title);
			}
		});
		if (!bannerLoaded.value && bannerList.value.length) {
			bannerLoaded.value = true;
		}
	};

	const onBannerChange = (event) => {
		bannerIndex.value = event.detail?.current || 0;
	};

	const openBanner = (item) => {
		if (!item.url) {
			goHomework();
			return;
		}
		if (/^https?:\/\//i.test(item.url)) {
			uni.navigateTo({ url: `/pages/webView/webView?url=${encodeURIComponent(item.url)}` });
			return;
		}
		uni.navigateTo({ url: item.url });
	};

	const loadHome = async ({ showLoading = false, force = false } = {}) => {
		if (!hasLogin()) {
			resetHomeState();
			return;
		}
		await homeCache.run({
			force,
			runner: async () => {
				let ok = false;
				await runListRequest({
					showLoading,
					runner: async () => {
						const res = await proxy.$http.getT('/app/hosting/parent/home/index', {});
						if (!isSuccess(res)) {
							uni.showToast({
								title: getErrorMessage(res),
								icon: 'none'
							});
							return;
						}
						homeData.value = res.data || {};
						notices.value = buildHomeLatestNotices(res.data || {});
						if (currentStudent.value.id) {
							setSelectedStudentId(currentStudent.value.id);
						} else if (getSelectedStudentId()) {
							setSelectedStudentId(getSelectedStudentId());
						}
						ok = true;
					}
				});
				return ok ? undefined : false;
			}
		});
	};

	onLoad(() => {
		uni.$on(HOSTING_LOGOUT_EVENT, resetHomeState);
		loadBanners({ force: true });
		loadHome({ showLoading: true, force: true });
	});
	onShow(() => {
		periodGreeting.value = getPeriodGreeting();
		// 避免 onLoad 后立刻再打一遍；TTL 内静默跳过
		loadBanners();
		loadHome({ showLoading: false });
	});
	onUnload(() => {
		uni.$off(HOSTING_LOGOUT_EVENT, resetHomeState);
	});
	onPullDownRefresh(() => {
		loadBanners({ force: true });
		loadHome({ showLoading: true, force: true });
	});
</script>

<style lang="scss">
	.home-page {
		padding: 8rpx 32rpx 120rpx;
		background: linear-gradient(180deg, #fff8f0 0%, #f5f6f8 420rpx);
		box-sizing: border-box;
		/* #ifdef MP || APP-PLUS */
		padding-bottom: calc(120rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(120rpx + env(safe-area-inset-bottom));
		/* #endif */
	}

	.home-header {
		display: flex;
		flex-direction: column;
		align-items: flex-start;
		margin-bottom: 28rpx;
		box-sizing: border-box;
	}

	.date-text {
		display: block;
		font-size: 24rpx;
		line-height: 1.5;
		letter-spacing: 0.5rpx;
		color: #98a2b3;
	}

	.greeting {
		display: block;
		margin-top: 18rpx;
		font-size: 44rpx;
		font-weight: 700;
		line-height: 1.35;
		color: var(--brand-text);
	}

	.bind-guide-card {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 24rpx;
		margin-bottom: 24rpx;
		padding: 28rpx 30rpx;
		border-radius: 28rpx;
		background: linear-gradient(135deg, #ff9d53 0%, #ff7f3b 100%);
		box-shadow: 0 16rpx 36rpx rgba(255, 127, 59, 0.22);
	}

	.bind-guide-card--package {
		background: linear-gradient(135deg, #6aa8ff 0%, #4d8ef7 100%);
		box-shadow: 0 16rpx 36rpx rgba(77, 142, 247, 0.22);
	}

	.bind-guide-card__main {
		flex: 1;
		min-width: 0;
	}

	.bind-guide-card__title {
		display: block;
		font-size: 32rpx;
		font-weight: 700;
		color: #ffffff;
	}

	.bind-guide-card__desc {
		display: block;
		margin-top: 8rpx;
		font-size: 24rpx;
		line-height: 1.5;
		color: rgba(255, 255, 255, 0.9);
	}

	.bind-guide-card__btn {
		display: inline-flex;
		align-items: center;
		gap: 6rpx;
		flex-shrink: 0;
		padding: 12rpx 20rpx;
		border-radius: 999rpx;
		background: rgba(255, 255, 255, 0.22);
		font-size: 24rpx;
		color: #ffffff;
	}

	.meal-card,
	.section-head,
	.notice-card,
	.meal-main {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.banner-swiper {
		height: 320rpx;
		margin-bottom: 24rpx;
	}

	.banner-swiper .banner {
		margin-bottom: 0;
	}

	.banner-empty {
		height: 290rpx;
		margin-bottom: 24rpx;
		border-radius: 36rpx;
		background: #ffffff;
		box-shadow: 0 18rpx 48rpx rgba(42, 53, 75, 0.08);
		overflow: hidden;
	}

	.banner {
		position: relative;
		height: 290rpx;
		border-radius: 36rpx;
		overflow: hidden;
		box-shadow: 0 18rpx 48rpx rgba(42, 53, 75, 0.08);
	}

	.banner-image {
		width: 100%;
		height: 100%;
		background: #f7efe6;
	}

	.banner-mask {
		position: absolute;
		left: 0;
		right: 0;
		bottom: 0;
		padding: 28rpx;
		background: linear-gradient(180deg, transparent 0%, rgba(35, 45, 63, 0.74) 100%);
	}

	.banner-tag {
		display: inline-block;
		padding: 8rpx 16rpx;
		border-radius: 999rpx;
		font-size: 22rpx;
		color: #ffffff;
		background: rgba(255, 255, 255, 0.18);
	}

	.banner-title {
		display: block;
		margin-top: 14rpx;
		font-size: 34rpx;
		font-weight: 700;
		line-height: 1.45;
		color: #ffffff;
	}

	.action-hub {
		margin-top: 24rpx;
		display: flex;
		align-items: stretch;
		gap: 18rpx;
	}

	.action-primary {
		flex: 1.05;
		position: relative;
		overflow: hidden;
		min-height: 280rpx;
		padding: 24rpx 22rpx 22rpx;
		border-radius: 28rpx;
		background: #ffffff;
		box-shadow: 0 12rpx 32rpx rgba(42, 53, 75, 0.06);
		box-sizing: border-box;
		display: flex;
		flex-direction: column;
	}

	.action-primary--locked {
		background: linear-gradient(180deg, #ffffff 0%, #fff8f2 100%);
		border: 1rpx solid rgba(255, 141, 70, 0.18);
	}

	.action-primary--active {
		background: #ffffff;
		border: 1rpx solid rgba(42, 53, 75, 0.04);
	}

	.action-primary__head {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.action-primary__icon {
		width: 56rpx;
		height: 56rpx;
		border-radius: 16rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
		background: rgba(255, 141, 70, 0.12);
	}

	.action-primary__label {
		display: block;
		margin-top: 28rpx;
		font-size: 24rpx;
		font-weight: 500;
		color: #98a2b3;
	}

	.action-primary__status {
		display: block;
		margin-top: 10rpx;
		font-size: 40rpx;
		font-weight: 700;
		line-height: 1.25;
		color: #273142;
	}

	.action-primary__status--warn {
		color: #e07a2e;
	}

	.action-primary__status--ok {
		color: #273142;
	}

	.action-primary__cta {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 6rpx;
		margin-top: 18rpx;
		padding: 14rpx 22rpx;
		border-radius: 999rpx;
		background: linear-gradient(135deg, #ff9f4a 0%, #ff7a2f 100%);
		box-shadow: 0 10rpx 24rpx rgba(255, 122, 47, 0.28);
		flex-shrink: 0;
	}

	.action-primary__cta text {
		font-size: 24rpx;
		font-weight: 600;
		color: #ffffff;
		white-space: nowrap;
	}

	.action-primary__hint {
		display: block;
		margin-top: auto;
		padding-top: 16rpx;
		font-size: 22rpx;
		line-height: 1.5;
		color: #6aa8ff;
	}

	.action-primary--locked .action-primary__hint {
		color: #b0b8c6;
	}

	.action-side {
		flex: 1.18;
		display: flex;
		flex-direction: column;
		justify-content: space-between;
		gap: 18rpx;
	}

	.action-mini {
		flex: 1;
		display: flex;
		align-items: center;
		gap: 18rpx;
		padding: 0 28rpx;
		border-radius: 24rpx;
		background: #ffffff;
		box-shadow: 0 10rpx 28rpx rgba(42, 53, 75, 0.05);
		box-sizing: border-box;
	}

	.action-mini--warm {
		background: linear-gradient(180deg, #ffffff 0%, #fffaf5 100%);
		border: 1rpx solid rgba(255, 141, 70, 0.22);
	}

	.action-mini--cool {
		background: linear-gradient(180deg, #ffffff 0%, #f5f9ff 100%);
		border: 1rpx solid rgba(77, 142, 247, 0.22);
	}

	.action-mini__icon {
		width: 64rpx;
		height: 64rpx;
		border-radius: 50%;
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
	}

	.action-mini--warm .action-mini__icon {
		background: rgba(255, 141, 70, 0.12);
	}

	.action-mini--cool .action-mini__icon {
		background: rgba(77, 142, 247, 0.12);
	}

	.action-mini__title {
		font-size: 30rpx;
		font-weight: 700;
		color: #273142;
	}

	.action-mini__body {
		flex: 1;
		min-width: 0;
	}

	.action-mini__body .action-mini__title {
		display: block;
		font-size: 30rpx;
		font-weight: 700;
	}

	.action-mini__desc {
		display: block;
		margin-top: 6rpx;
		font-size: 22rpx;
		color: #98a2b3;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.action-mini--violet {
		background: linear-gradient(180deg, #ffffff 0%, #f9f5ff 100%);
		border: 1rpx solid rgba(155, 109, 255, 0.1);
	}

	.action-mini--violet .action-mini__icon {
		background: rgba(155, 109, 255, 0.12);
	}

	.service-shortcuts {
		margin-top: 16rpx;
	}

	.service-shortcuts .action-mini {
		padding: 24rpx 22rpx;
	}

	.meal-card,
	.notice-card {
		gap: 18rpx;
		padding: 28rpx;
		margin-top: 26rpx;
		border-radius: 34rpx;
		background: #ffffff;
		box-shadow: 0 14rpx 40rpx rgba(42, 53, 75, 0.05);
		border: 2rpx solid #f4f5f8;
	}

	.meal-image {
		width: 86rpx;
		height: 86rpx;
		border-radius: 22rpx;
		background: #f7efe6;
		flex-shrink: 0;
	}

	.meal-main,
	.notice-main {
		flex: 1;
		min-width: 0;
	}

	.meal-text {
		flex: 1;
		min-width: 0;
	}

	.meal-title {
		display: block;
		font-size: 30rpx;
		font-weight: 700;
		color: #273142;
	}

	.meal-desc {
		display: block;
		margin-top: 8rpx;
		font-size: 22rpx;
		line-height: 1.45;
		color: #98a2b3;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.meal-tag {
		display: flex;
		align-items: center;
		gap: 8rpx;
		flex-shrink: 0;
		font-size: 22rpx;
		color: #98a2b3;
	}

	.notice-section {
		margin-top: 34rpx;
	}

	.section-head {
		margin-bottom: 20rpx;
	}

	.section-title {
		font-size: 42rpx;
		font-weight: 700;
		color: var(--brand-text);
	}

	.section-actions {
		display: flex;
		align-items: center;
		gap: 12rpx;
		flex-shrink: 0;
		min-height: 56rpx;
		padding-left: 16rpx;
	}

	.notify-entry {
		position: relative;
		width: 40rpx;
		height: 40rpx;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.notify-badge {
		position: absolute;
		top: -8rpx;
		right: -12rpx;
		min-width: 28rpx;
		height: 28rpx;
		padding: 0 6rpx;
		border-radius: 14rpx;
		background: #ff5d5d;
		color: #ffffff;
		font-size: 18rpx;
		line-height: 28rpx;
		text-align: center;
		border: 3rpx solid #f5f6f8;
		box-sizing: border-box;
	}

	.section-link {
		font-size: 24rpx;
		color: #98a2b3;
	}

	.notice-icon {
		width: 76rpx;
		height: 76rpx;
		border-radius: 22rpx;
		background: rgba(106, 168, 255, 0.12);
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
	}

	.notice-title {
		display: block;
		font-size: 30rpx;
		font-weight: 700;
		color: #273142;
	}

	.notice-desc {
		display: block;
		margin-top: 8rpx;
		font-size: 22rpx;
		line-height: 1.6;
		color: #98a2b3;
	}
</style>
