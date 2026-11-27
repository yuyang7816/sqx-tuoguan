import { getUnreadChatCount, isSuccess } from './hostingApi.js';
import { hasLogin } from './auth.js';

/** 家长端 tab：0首页 1作业 2聊天 3孩子 4我的 */
export const PARENT_TAB = {
	HOME: 0,
	HOMEWORK: 1,
	CHAT: 2,
	STUDENT: 3,
	MY: 4
};

const BADGE_TTL_MS = 30000;
let lastBadgeAt = 0;
let badgeInFlight = null;

const applyBadge = (index, count) => {
	const n = Number(count) || 0;
	if (n > 0) {
		uni.setTabBarBadge({
			index,
			text: n > 99 ? '99+' : String(n)
		});
		return;
	}
	uni.removeTabBarBadge({ index });
};

/** 刷新家长端底部未读角标（聊天），带节流避免 App.onShow 与页面重复打接口 */
export const refreshParentTabBadges = async ({ force = false } = {}) => {
	if (!hasLogin()) {
		applyBadge(PARENT_TAB.CHAT, 0);
		lastBadgeAt = 0;
		return;
	}
	const now = Date.now();
	if (!force && now - lastBadgeAt < BADGE_TTL_MS) {
		return;
	}
	if (badgeInFlight) {
		return badgeInFlight;
	}
	badgeInFlight = (async () => {
		try {
			const res = await getUnreadChatCount(1);
			const count = isSuccess(res) ? (res.data?.count ?? res.data ?? 0) : 0;
			applyBadge(PARENT_TAB.CHAT, count);
			lastBadgeAt = Date.now();
		} catch (error) {
			// ignore
		} finally {
			badgeInFlight = null;
		}
	})();
	return badgeInFlight;
};
