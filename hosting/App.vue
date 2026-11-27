<script setup>
	import {
		getCurrentInstance
	} from 'vue';
	import {
		onLaunch,
		onShow,
		onHide
	} from '@dcloudio/uni-app';
	import {
		hasLogin,
		syncWechatOpenId
	} from '@/common/auth.js';
	import { refreshParentTabBadges } from '@/common/tabBadge.js';

	onLaunch(() => {
		if (hasLogin()) {
			syncWechatOpenId();
		}
	});
	onShow(() => {
		refreshParentTabBadges();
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
		--brand-primary: #ff8c42;
		--brand-primary-deep: #f07830;
		--brand-primary-weak: #fff1e6;
		--brand-bg: #f5f6f8;
		--brand-card: #ffffff;
		--brand-text: #1f2937;
		--brand-subtext: #667085;
		--brand-muted: #98a2b3;
		--brand-border: #eef1f5;
		--brand-shadow: 0 16rpx 40rpx rgba(31, 41, 55, 0.06);
		--brand-shadow-soft: 0 10rpx 28rpx rgba(148, 163, 184, 0.1);
		--brand-radius-xl: 32rpx;
		--brand-radius-lg: 28rpx;
		--brand-radius-md: 22rpx;
		--fortune-bg: #f5f6f8;
		--fortune-surface: #fffaf5;
		--fortune-card: #ffffff;
		--fortune-primary: #ff8c42;
		--fortune-primary-deep: #f07830;
		--fortune-accent: #ff8c42;
		--fortune-text: #1f2937;
		--fortune-muted: #98a2b3;
		--fortune-border: #eef1f5;
		--fortune-shadow: 0 16rpx 40rpx rgba(31, 41, 55, 0.06);
		--capsule-safe-right: 0px;
		--safe-status-bar: 0px;
		--safe-custom-nav: 0px;
		--safe-bottom: 0px;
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

	page {
		min-height: 100vh;
		background-color: var(--brand-bg);
		color: var(--brand-text);
		font-family: 'PingFang SC', 'Hiragino Sans GB', 'Helvetica Neue', sans-serif;
		box-sizing: border-box;
	}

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
		box-shadow: 0 8rpx 20rpx rgba(42, 53, 75, 0.04);
		box-sizing: border-box;
		flex-shrink: 0;
	}

	.header-action__text {
		font-size: 24rpx;
		font-weight: 600;
		color: var(--brand-primary);
		line-height: 1;
		white-space: nowrap;
	}

	.header-action--soft {
		background: var(--brand-primary-weak);
		border-color: transparent;
		box-shadow: none;
	}

	.metric-badge {
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		min-width: 112rpx;
		padding: 18rpx 20rpx;
		border-radius: 24rpx;
		background: var(--brand-primary-weak);
		box-sizing: border-box;
		flex-shrink: 0;
	}

	.metric-badge__value {
		font-size: 36rpx;
		font-weight: 700;
		line-height: 1.1;
		color: var(--brand-primary);
	}

	.metric-badge__label {
		margin-top: 6rpx;
		font-size: 20rpx;
		font-weight: 600;
		line-height: 1.2;
		color: var(--brand-primary);
		opacity: 0.85;
		white-space: nowrap;
	}

	.page-safe-bottom {
		padding-bottom: calc(40rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(40rpx + env(safe-area-inset-bottom));
	}

	.page-tabbar-safe {
		padding-bottom: calc(120rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(120rpx + env(safe-area-inset-bottom));
	}

	.page-fixed-footer {
		padding-bottom: calc(24rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
	}
</style>
