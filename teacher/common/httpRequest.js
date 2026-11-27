import config from './config';

let refreshingPromise = null;

const clearAuthStorage = () => {
	['token', 'userId', 'phone', 'userName', 'openId', 'hostingRoleType', 'hosting-teacher:selectedClassId', 'hosting-teacher:selectedSchoolId'].forEach((key) => {
		uni.removeStorageSync(key);
	});
};

const handle401 = () => {
	clearAuthStorage();
	uni.showToast({
		title: '用户信息失效，请重新登录！',
		icon: 'none'
	});
	const pages = getCurrentPages();
	const current = pages[pages.length - 1];
	if (!current || current.route !== 'pages/login/login') {
		uni.navigateTo({
			url: '/pages/login/login'
		});
	}
};

const tryRefreshToken = () => {
	if (refreshingPromise) {
		return refreshingPromise;
	}
	refreshingPromise = new Promise((resolve) => {
		const roleType = Number(uni.getStorageSync('hostingRoleType') || 2);
		const apiHost = config.APIHOST;
		uni.request({
			url: `${apiHost}/app/hosting/auth/refresh?roleType=${roleType}`,
			method: 'POST',
			header: {
				'content-type': 'application/json',
				token: uni.getStorageSync('token') || ''
			},
			success: (result) => {
				const body = result.data || {};
				if (body.code === 0 && body.data && body.data.token) {
					uni.setStorageSync('token', body.data.token);
					if (body.data.phone) {
						uni.setStorageSync('phone', body.data.phone);
					}
					resolve(true);
					return;
				}
				resolve(false);
			},
			fail: () => resolve(false),
			complete: () => {
				refreshingPromise = null;
			}
		});
	});
	return refreshingPromise;
};

const sendRequest = (url, data, method, header, hasToken = true, extraHeaders = {}, retryOnAuth = true) => {
	return new Promise((succ, error) => {
		const token = hasToken ? uni.getStorageSync('token') : null;
		uni.request({
			url,
			data,
			method,
			timeout: 15000,
			header: {
				'content-type': header,
				...extraHeaders,
				...(hasToken && {
					token
				})
			},
			success: async (result) => {
				const body = result.data || {};
				const authExpired = (body.code === 401 || body.code === 50002) && token;
				if (authExpired && retryOnAuth && hasToken) {
					const refreshed = await tryRefreshToken();
					if (refreshed) {
						try {
							const retryResult = await sendRequest(url, data, method, header, hasToken, extraHeaders, false);
							succ(retryResult);
						} catch (retryError) {
							error(retryError);
						}
						return;
					}
					handle401();
				} else if (authExpired) {
					handle401();
				}
				succ(body);
			},
			fail: (e) => {
				error(e);
			}
		});
	});
};

export const post = (url, data, header = 'application/x-www-form-urlencoded', hasToken = true, extraHeaders = {}) => {
	const fullUrl = config.APIHOST + url;
	return sendRequest(fullUrl, data, 'POST', header, hasToken, extraHeaders);
};

export const postT = (url, data, header = 'application/x-www-form-urlencoded', hasToken = true, extraHeaders = {}) => {
	const fullUrl = config.APIHOST + url;
	return sendRequest(fullUrl, data, 'POST', header, hasToken, extraHeaders);
};

export const postJson = (url, data, header = 'application/json', hasToken = true, extraHeaders = {}) => {
	const fullUrl = config.APIHOST + url;
	return sendRequest(fullUrl, data, 'POST', header, hasToken, extraHeaders);
};

export const getT = (url, data, header = 'application/x-www-form-urlencoded', hasToken = true, extraHeaders = {}) => {
	const fullUrl = config.APIHOST + url;
	return sendRequest(fullUrl, data, 'GET', header, hasToken, extraHeaders);
};

export const get = (url, data, header = 'application/x-www-form-urlencoded', hasToken = true, extraHeaders = {}) => {
	const fullUrl = config.APIHOST + url;
	return sendRequest(fullUrl, data, 'GET', header, hasToken, extraHeaders);
};
