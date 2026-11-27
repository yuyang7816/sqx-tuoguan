import { reactive } from 'vue';
import { postJson } from './httpRequest.js';

export const LOGIN_PAGE = '/pages/login/login';
export const TEACHER_LOGOUT_EVENT = 'teacher:logout';

export const loginPopupState = reactive({
	show: false,
	title: '请先登录教师账号',
	desc: '当前操作涉及学员档案、考勤、接送或家校沟通，请先登录后继续处理。',
	confirmText: '去登录'
});

const clearAuthStorage = () => {
	['token', 'userId', 'phone', 'userName', 'openId', 'hosting-teacher:selectedClassId', 'hosting-teacher:selectedSchoolId'].forEach((key) => uni.removeStorageSync(key));
};

export const hasLogin = () => !!uni.getStorageSync('token');

export const showLoginPopup = (options = {}) => {
	loginPopupState.title = options.title || '请先登录教师账号';
	loginPopupState.desc = options.desc || '当前操作涉及学员档案、考勤、接送或家校沟通，请先登录后继续处理。';
	loginPopupState.confirmText = options.confirmText || '去登录';
	loginPopupState.show = true;
};

export const hideLoginPopup = () => {
	loginPopupState.show = false;
};

export const goLoginPage = () => {
	hideLoginPopup();
	uni.navigateTo({ url: LOGIN_PAGE });
};

export const requireLogin = (options = {}) => {
	if (hasLogin()) {
		return true;
	}
	showLoginPopup(options);
	return false;
};

export const saveLoginInfo = (data = {}) => {
	uni.setStorageSync('token', data.token || '');
	uni.setStorageSync('userId', data.userId || '');
	uni.setStorageSync('phone', data.phone || '');
	uni.setStorageSync('hostingRoleType', data.roleType || 2);
	if (data.openId) {
		uni.setStorageSync('openId', data.openId);
	}
	if (data.schoolId) {
		uni.setStorageSync('hosting-teacher:selectedSchoolId', data.schoolId);
	}
	if (data.currentClassId) {
		uni.setStorageSync('hosting-teacher:selectedClassId', data.currentClassId);
	}
	if (data.name) {
		uni.setStorageSync('userName', data.name);
	}
	if (data.avatar) {
		uni.setStorageSync('avatar', data.avatar);
	}
};

export const syncWechatOpenId = async () => {
	// #ifdef MP-WEIXIN
	try {
		const loginRes = await new Promise((resolve, reject) => {
			uni.login({
				provider: 'weixin',
				success: resolve,
				fail: reject
			});
		});
		if (!loginRes || !loginRes.code) {
			return;
		}
		const res = await postJson('/app/hosting/auth/bindWechat', {
			code: loginRes.code
		}, 'application/json', true);
		if (res && res.code === 0 && res.data && res.data.openId) {
			uni.setStorageSync('openId', res.data.openId);
		}
	} catch (error) {
		// 绑定失败不影响登录主流程
	}
	// #endif
};

export const loginByPassword = (payload) => postJson('/app/hosting/auth/login', payload, 'application/json', false);

export const phoneCodeLogin = (payload) => postJson('/app/hosting/auth/phoneCodeLogin', payload, 'application/json', false);

/** 微信小程序手机号一键登录 */
export const wxPhoneLogin = (payload) => postJson('/app/hosting/auth/wxPhoneLogin', payload, 'application/json', false);

export const resetPasswordByCode = (payload) => postJson('/app/hosting/auth/resetPassword', payload, 'application/json', false);

export const sendPhoneCode = (payload) => {
	if (typeof payload === 'string') {
		return postJson('/app/base/verifyCode/sendPhoneCode', {
			phone: payload,
			bizCode: 'login',
			roleType: 2
		}, 'application/json', false);
	}
	return postJson('/app/base/verifyCode/sendPhoneCode', {
		bizCode: 'login',
		roleType: 2,
		...payload
	}, 'application/json', false);
};

export const afterLoginRedirect = () => {
	const pages = getCurrentPages();
	if (pages.length > 1) {
		uni.navigateBack();
		return;
	}
	uni.switchTab({ url: '/pages/index/index' });
};

export const logout = async (options = {}) => {
	try {
		if (hasLogin()) {
			await postJson('/app/hosting/auth/logout', {}, 'application/json', true);
		}
	} catch (error) {
		// 忽略登出接口异常，仍清理本地登录态
	}
	clearAuthStorage();
	uni.$emit(TEACHER_LOGOUT_EVENT);
	if (options.silent) {
		return;
	}
	if (options.redirectToLogin) {
		uni.reLaunch({ url: LOGIN_PAGE });
	}
};
