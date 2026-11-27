<script setup>
	import {
		getCurrentInstance
	} from 'vue';
	const {
		proxy
	} = getCurrentInstance();
	import {
		onLaunch,
		onShow,
		onHide
	} from '@dcloudio/uni-app';
	import { applyTeacherTheme } from '@/common/teacherTheme.js';
	import { refreshTeacherTabBadges } from '@/common/tabBadge.js';

	onLaunch(() => {
		applyTeacherTheme();
		// #ifdef MP-WEIXIN
		uni.onThemeChange(({ theme }) => {
			applyTeacherTheme(theme);
		});
		// #endif
	});
	onShow(() => {
		applyTeacherTheme();
		refreshTeacherTabBadges();
	});
	onHide(() => {
		console.log('onHide')
	});
</script>

<style lang="scss">
	/*每个页面公共css */
	//uview-plus公共样式
	@import "@/uni_modules/uview-plus/index.scss";
	//自定义公共样式
	@import "@/static/css/main.css";

	page {
		min-height: 100%;
		background: var(--teacher-bg);
		color: var(--teacher-text);
		font-family: 'PingFang SC', 'Hiragino Sans GB', 'Helvetica Neue', sans-serif;
		/* uView 主题色对齐橙色品牌 */
		--u-primary: #ff8c42;
		--u-primary-dark: #f07830;
		--u-primary-disabled: #ffc9a8;
		--u-primary-light: #fff1e6;
		--up-primary: #ff8c42;
		--up-primary-dark: #f07830;
		--up-primary-disabled: #ffc9a8;
		--up-primary-light: #fff1e6;
	}

	:root,
	page {
		--teacher-bg: #f5f6f8;
		--teacher-card: #ffffff;
		--teacher-soft: #fff5ed;
		--teacher-primary: #ff8c42;
		--teacher-primary-deep: #f07830;
		--teacher-primary-weak: #fff1e6;
		--teacher-secondary: #ff8c42;
		--teacher-secondary-weak: #fff1e6;
		--teacher-success: #43c593;
		--teacher-success-weak: #eafbf4;
		--teacher-gold: #ff8c42;
		--teacher-gold-weak: #fff1e6;
		--teacher-violet: #ff8c42;
		--teacher-violet-weak: #fff1e6;
		--teacher-mint: #ff8c42;
		--teacher-pink: #ff8fa3;
		--teacher-border: #eef1f5;
		--teacher-text: #1f2937;
		--teacher-subtext: #667085;
		--teacher-muted: #98a2b3;
		--teacher-nav-bg: #ffffff;
		--teacher-bottom-bar-bg: linear-gradient(180deg, rgba(245, 246, 248, 0) 0%, rgba(245, 246, 248, 0.96) 22%, rgba(245, 246, 248, 0.98) 100%);
		--teacher-search-bg: #ffffff;
		--teacher-shadow: 0 16rpx 40rpx rgba(31, 41, 55, 0.06);
		--teacher-shadow-soft: 0 10rpx 28rpx rgba(148, 163, 184, 0.1);
		--teacher-radius-xl: 32rpx;
		--teacher-radius-lg: 28rpx;
		--teacher-radius-md: 22rpx;
		--teacher-space-page: 32rpx;
		--teacher-space-section: 28rpx;
	}

	/* #ifdef H5 */
	html,
	body,
	#app,
	uni-app {
		height: 100%;
		min-height: 100%;
		background: var(--teacher-bg);
	}

	uni-page,
	uni-page-wrapper,
	uni-page-body {
		min-height: 100vh;
		min-height: 100dvh;
		background: var(--teacher-bg);
	}

	/* #endif */

	page[data-teacher-theme='dark'],
	.teacher-theme-dark,
	.teacher-theme-dark page,
	.teacher-page.teacher-theme-dark {
		--teacher-bg: #0f172a;
		--teacher-card: #111827;
		--teacher-soft: #1f2937;
		--teacher-primary: #ff9a57;
		--teacher-primary-weak: rgba(255, 154, 87, 0.16);
		--teacher-secondary: #ff9a57;
		--teacher-secondary-weak: rgba(255, 154, 87, 0.16);
		--teacher-success: #43c593;
		--teacher-success-weak: rgba(67, 197, 147, 0.14);
		--teacher-gold: #ff9a57;
		--teacher-gold-weak: rgba(255, 154, 87, 0.16);
		--teacher-violet: #ff9a57;
		--teacher-violet-weak: rgba(255, 154, 87, 0.16);
		--teacher-mint: #ff9a57;
		--teacher-pink: #ff8fa3;
		--teacher-border: #243041;
		--teacher-text: #f8fafc;
		--teacher-subtext: #cbd5e1;
		--teacher-muted: #94a3b8;
		--teacher-nav-bg: #111827;
		--teacher-bottom-bar-bg: linear-gradient(180deg, rgba(15, 23, 42, 0) 0%, rgba(15, 23, 42, 0.96) 22%, rgba(15, 23, 42, 0.98) 100%);
		--teacher-search-bg: #1f2937;
		--teacher-shadow: 0 14rpx 40rpx rgba(0, 0, 0, 0.28);
		--teacher-shadow-soft: 0 10rpx 26rpx rgba(0, 0, 0, 0.22);
	}

	.teacher-page {
		min-height: 100vh;
		background: var(--teacher-bg);
		--capsule-safe-right: 0px;
		--safe-status-bar: 0px;
		--safe-custom-nav: 0px;
		--safe-bottom: 0px;
	}

	/* #ifdef H5 */
	.teacher-page {
		min-height: 100dvh;
	}
	/* #endif */

	.teacher-content {
		padding: 24rpx var(--teacher-space-page) calc(36rpx + constant(safe-area-inset-bottom));
		padding: 24rpx var(--teacher-space-page) calc(36rpx + env(safe-area-inset-bottom));
	}

	/* Tab 页内容区：预留原生 tabBar + 底部安全区 */
	.teacher-content--tab {
		padding-bottom: calc(120rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(120rpx + env(safe-area-inset-bottom));
	}

	/* 自定义顶栏右侧操作：避开小程序胶囊 */
	.safe-header-row {
		padding-right: var(--capsule-safe-right, 0px);
		box-sizing: border-box;
	}

	/* H5：navbar / 状态栏统一顶距，避免全站贴顶（勿逐页乱改） */
	/* #ifdef H5 */
	.u-status-bar.u-safe-area-inset-top {
		min-height: 20px;
		height: 20px;
		padding-top: 0;
		box-sizing: border-box;
	}
	/* 与固定顶栏实际高度对齐：inline 仅含 44px，用 padding 补 H5 顶距 */
	.u-navbar__placeholder {
		padding-top: 20px !important;
		box-sizing: content-box !important;
	}
	/* #endif */

	/* 顶栏文字/操作按钮：统一可点按形态，避免裸文字贴胶囊 */
	.header-action {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		gap: 8rpx;
		min-height: 64rpx;
		padding: 0 24rpx;
		border-radius: 999rpx;
		background: #ffffff;
		border: 1rpx solid rgba(255, 140, 66, 0.18);
		box-shadow: 0 8rpx 20rpx rgba(31, 41, 55, 0.04);
		box-sizing: border-box;
		flex-shrink: 0;
	}

	.header-action__text {
		font-size: 24rpx;
		font-weight: 600;
		color: var(--teacher-primary);
		line-height: 1;
		white-space: nowrap;
	}

	.header-action--soft {
		background: var(--teacher-primary-weak);
		border-color: transparent;
		box-shadow: none;
	}

	.page-safe-bottom {
		padding-bottom: calc(40rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(40rpx + env(safe-area-inset-bottom));
	}

	.page-fixed-footer {
		padding-bottom: calc(24rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
	}

	.teacher-card {
		background: var(--teacher-card);
		border-radius: var(--teacher-radius-xl);
		box-shadow: var(--teacher-shadow-soft);
	}

	.teacher-section-title {
		display: flex;
		align-items: center;
		justify-content: space-between;
		margin-bottom: 22rpx;
		font-size: 34rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.page-title {
		font-size: 48rpx;
		font-weight: 700;
		letter-spacing: 0.5rpx;
		line-height: 1.25;
		color: var(--teacher-text);
	}

	.teacher-pill {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		padding: 10rpx 20rpx;
		border-radius: 999rpx;
		font-size: 22rpx;
		font-weight: 600;
		white-space: nowrap;
		line-height: 1.2;
	}

	.teacher-desc {
		font-size: 24rpx;
		line-height: 1.6;
		color: var(--teacher-subtext);
	}

	/* 统计角标：数字 + 标签垂直分层，避免挤成方块 */
	.metric-badge {
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		min-width: 112rpx;
		padding: 18rpx 20rpx;
		border-radius: 24rpx;
		background: var(--teacher-primary-weak);
		box-sizing: border-box;
		flex-shrink: 0;
	}

	.metric-badge__value {
		font-size: 36rpx;
		font-weight: 700;
		line-height: 1.1;
		color: var(--teacher-primary);
	}

	.metric-badge__label {
		margin-top: 6rpx;
		font-size: 20rpx;
		font-weight: 600;
		line-height: 1.2;
		color: var(--teacher-primary);
		opacity: 0.85;
		white-space: nowrap;
	}

	.teacher-grid-2 {
		display: grid;
		grid-template-columns: repeat(2, minmax(0, 1fr));
		gap: 20rpx;
	}

	.teacher-grid-3 {
		display: grid;
		grid-template-columns: repeat(3, minmax(0, 1fr));
		gap: 20rpx;
	}

	.teacher-bottom-bar {
		position: sticky;
		bottom: 0;
		padding: 20rpx 28rpx calc(20rpx + constant(safe-area-inset-bottom));
		padding: 20rpx 28rpx calc(20rpx + env(safe-area-inset-bottom));
		background: var(--teacher-bottom-bar-bg);
		backdrop-filter: blur(12px);
	}

	.teacher-search-shell {
		padding: 10rpx 18rpx;
		border-radius: 28rpx;
		background: var(--teacher-search-bg);
		box-shadow: var(--teacher-shadow-soft);
	}

	.teacher-avatar {
		border-radius: 24rpx;
		overflow: hidden;
	}
</style>
