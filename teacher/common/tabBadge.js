import { getUnreadChatCount, getUnreadMessageCount, isSuccess } from './teacherHostingApi.js';
import { hasLogin } from './auth.js';

/** 教师端 tab：0工作台 1学员 2消息 3聊天 4我的 */
export const TEACHER_TAB = {
	HOME: 0,
	STUDENT: 1,
	MESSAGE: 2,
	CHAT: 3,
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

/** 刷新教师端底部未读角标（消息 + 聊天），带节流 */
export const refreshTeacherTabBadges = async ({ force = false } = {}) => {
	if (!hasLogin()) {
		applyBadge(TEACHER_TAB.MESSAGE, 0);
		applyBadge(TEACHER_TAB.CHAT, 0);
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
			const [msgRes, chatRes] = await Promise.all([
				getUnreadMessageCount(),
				getUnreadChatCount(2)
			]);
			const msgCount = isSuccess(msgRes) ? (msgRes.data?.count ?? msgRes.data ?? 0) : 0;
			const chatCount = isSuccess(chatRes) ? (chatRes.data?.count ?? chatRes.data ?? 0) : 0;
			applyBadge(TEACHER_TAB.MESSAGE, msgCount);
			applyBadge(TEACHER_TAB.CHAT, chatCount);
			lastBadgeAt = Date.now();
		} catch (error) {
			// ignore
		} finally {
			badgeInFlight = null;
		}
	})();
	return badgeInFlight;
};
