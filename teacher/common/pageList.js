/**
 * 列表分页公共能力（家长端 / 教师端通用约定）
 * - limit 固定 20
 * - 仅首屏/下拉刷新展示全屏 loading；tab onShow 静默刷新，避免闪白+遮罩
 * - 触底 onReachBottom、下拉 onPullDownRefresh 由页面接入官方生命周期
 */

export const PAGE_LIMIT = 20;

/** 防止请求挂死导致「一直加载中」 */
const LOADING_SAFETY_MS = 20000;
let loadingSafetyTimer = null;

export const showListLoading = (title = '加载中') => {
	if (loadingSafetyTimer) {
		clearTimeout(loadingSafetyTimer);
		loadingSafetyTimer = null;
	}
	uni.showLoading({
		title,
		mask: true
	});
	loadingSafetyTimer = setTimeout(() => {
		hideListLoading();
	}, LOADING_SAFETY_MS);
};

export const hideListLoading = () => {
	if (loadingSafetyTimer) {
		clearTimeout(loadingSafetyTimer);
		loadingSafetyTimer = null;
	}
	try {
		uni.hideLoading();
	} catch (e) {
		// ignore
	}
};

export const stopListRefresh = () => {
	try {
		uni.stopPullDownRefresh();
	} catch (e) {
		// ignore
	}
};

/**
 * 包装一次列表请求：可选 loading、结束后必定 stopPullDownRefresh / hideLoading
 * @param {object} options
 * @param {boolean} options.showLoading 是否展示全屏 loading（首屏/下拉刷新建议 true；onShow 静默刷新务必 false）
 * @param {string} options.loadingTitle
 * @param {Function} options.runner async () => any
 */
export const runListRequest = async ({
	showLoading: needLoading = true,
	loadingTitle = '加载中',
	runner
} = {}) => {
	if (needLoading) {
		showListLoading(loadingTitle);
	}
	try {
		return await runner();
	} finally {
		if (needLoading) {
			hideListLoading();
		}
		stopListRefresh();
	}
};

export const createPageState = (limit = PAGE_LIMIT) => ({
	page: 1,
	limit,
	loading: false,
	finished: false
});
