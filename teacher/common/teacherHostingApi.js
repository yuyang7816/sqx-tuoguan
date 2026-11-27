import {
	getT,
	postJson
} from './httpRequest.js';
import config from './config.js';
import { formatDateTime, formatLeaveTimeRange, formatServicePeriod } from './dateUtil.js';

const CLASS_KEY = 'hosting-teacher:selectedClassId';
const SCHOOL_KEY = 'hosting-teacher:selectedSchoolId';
const TAB_BAR_PATHS = new Set([
	'/pages/index/index',
	'/pages/student/list',
	'/pages/message/index',
	'/pages/chat/list',
	'/pages/my/my'
]);

const toArray = (value) => Array.isArray(value) ? value : [];
/** 解析后端 IPage / AdminPageVo / 兼容数组 */
export const unwrapPageRecords = (data) => {
	if (Array.isArray(data)) {
		return data;
	}
	if (!data || typeof data !== 'object') {
		return [];
	}
	if (Array.isArray(data.records)) {
		return data.records;
	}
	if (Array.isArray(data.list)) {
		return data.list;
	}
	if (data.items && typeof data.items === 'object') {
		if (Array.isArray(data.items.records)) {
			return data.items.records;
		}
		if (Array.isArray(data.items.list)) {
			return data.items.list;
		}
		if (Array.isArray(data.items)) {
			return data.items;
		}
	}
	return [];
};
export const isPageFinished = (data, loadedCount = 0) => {
	if (Array.isArray(data)) {
		return true;
	}
	if (!data || typeof data !== 'object') {
		return true;
	}
	const current = Number(data.current || data.page || 1);
	const pages = Number(data.pages || 0);
	if (pages > 0) {
		return current >= pages;
	}
	const total = Number(data.total ?? data.count);
	if (!Number.isNaN(total) && total >= 0) {
		return loadedCount >= total;
	}
	const records = unwrapPageRecords(data);
	const size = Number(data.size || data.limit || records.length || 0);
	return !records.length || (size > 0 && records.length < size);
};
const toNumber = (value, fallback = 0) => {
	const next = Number(value);
	return Number.isNaN(next) ? fallback : next;
};
const firstText = (...values) => values.find((item) => item !== undefined && item !== null && item !== '') || '';
const getStudentStatusText = (status) => ({
	10: '未缴费',
	11: '未入托',
	20: '待签到',
	21: '在校',
	22: '已离校',
	30: '请假申请中',
	31: '请假中',
	40: '缺勤',
	50: '超时待接'
}[Number(status)] || '未知');
const getAttendanceStatusText = (status) => ({
	1: '待签到',
	2: '已签到',
	3: '已离校',
	4: '请假中',
	5: '病假',
	6: '缺勤',
	7: '异常'
}[Number(status)] || '未知');
const getResolvedStatusText = (studentStatusText, statusText, studentStatus, status) => {
	const studentText = firstText(studentStatusText, '');
	if (studentText && studentText !== '未知') {
		return studentText;
	}
	const resolvedStudentText = getStudentStatusText(studentStatus);
	if (resolvedStudentText !== '未知') {
		return resolvedStudentText;
	}
	return '未知';
};
const getStudentSexText = (sex) => {
	if (Number(sex) === 1) {
		return '男';
	}
	if (Number(sex) === 2) {
		return '女';
	}
	return '--';
};

export const isSuccess = (res) => res && res.code === 0;

/** 反复 decode，兼容 H5 navigateTo 二次编码后的 query */
export const decodeRouteParam = (value) => {
	let text = value == null ? '' : String(value);
	for (let i = 0; i < 5; i += 1) {
		try {
			const next = decodeURIComponent(text.replace(/\+/g, ' '));
			if (next === text) {
				break;
			}
			text = next;
		} catch (error) {
			break;
		}
	}
	return text;
};

/**
 * 组装页面 URL。H5 的 navigateTo/router 会再 encode 一次，故 H5 传原文；
 * 小程序/App 需要自行 encodeURIComponent。
 */
export const encodeRouteParam = (value) => {
	if (value == null || value === '') {
		return '';
	}
	const text = decodeRouteParam(value);
	// H5：runtime 为浏览器环境时勿预编码，否则会出现 %25E6... 二次编码
	if (typeof window !== 'undefined' && typeof document !== 'undefined') {
		return text;
	}
	return encodeURIComponent(text);
};

export const buildPageUrl = (path, query = {}) => {
	const qs = Object.keys(query)
		.filter((key) => query[key] !== undefined && query[key] !== null && query[key] !== '')
		.map((key) => `${key}=${encodeRouteParam(query[key])}`)
		.join('&');
	return qs ? `${path}?${qs}` : path;
};

const resolveAbsoluteFileUrl = (fileUrl = '') => {
	if (!fileUrl) {
		return '';
	}
	if (/^(https?:|blob:|data:)/i.test(fileUrl)) {
		return fileUrl;
	}
	const base = (config.APIHOST || '').replace(/\/$/, '');
	if (!base) {
		return fileUrl;
	}
	if (fileUrl.startsWith('/')) {
		try {
			return `${new URL(base).origin}${fileUrl}`;
		} catch (error) {
			return `${base}${fileUrl}`;
		}
	}
	return `${base}/${fileUrl}`;
};

export const isTabBarPage = (url = '') => TAB_BAR_PATHS.has((url || '').split('?')[0]);

export const openTeacherPage = (url = '') => {
	if (!url) {
		return false;
	}
	const path = url.split('?')[0];
	if (TAB_BAR_PATHS.has(path)) {
		uni.switchTab({ url: path });
		return true;
	}
	uni.navigateTo({ url });
	return true;
};

export const getErrorMessage = (res, fallback = '请求失败') => {
	if (res && res.msg) {
		return res.msg;
	}
	return fallback;
};

export const getSelectedClassId = () => uni.getStorageSync(CLASS_KEY) || '';

export const setSelectedClassId = (classId) => {
	if (classId) {
		uni.setStorageSync(CLASS_KEY, classId);
	}
};

export const getSelectedSchoolId = () => uni.getStorageSync(SCHOOL_KEY) || '';

export const setSelectedSchoolId = (schoolId) => {
	if (schoolId) {
		uni.setStorageSync(SCHOOL_KEY, schoolId);
	}
};

export const getRoleProfile = () => getT('/app/hosting/auth/me', {
	roleType: 2
});

export const updateRoleProfile = (payload) => postJson('/app/hosting/auth/profile/update', payload);

export const getDashboard = () => getT('/app/hosting/teacher/home/dashboard', {});

export const getTeacherClassList = () => getT('/app/hosting/teacher/home/class/list', {});

export const getTeacherBindInfo = () => getT('/app/hosting/teacher/home/bindInfo', {});

export const switchTeacherClass = (classId) => postJson('/app/hosting/teacher/home/switchClass', {
	classId
});

export const getOrgCampusList = (payload) => postJson('/app/hosting/common/org/campus/list', payload || {});

export const getOrgGradeList = (payload) => postJson('/app/hosting/common/org/grade/list', payload || {});

export const getOrgClassList = (payload) => postJson('/app/hosting/common/org/class/list', payload || {});

export const switchCampus = (campusId) => postJson('/app/hosting/teacher/home/switchCampus', {
	campusId
});

export const getStudents = (payload) => getT('/app/hosting/teacher/student/list', payload);

export const extractStudentsFromListResponse = (data = {}) => {
	const seen = new Set();
	const students = [];
	(data.groups || []).forEach((group) => {
		(group.students || []).forEach((item) => {
			const normalized = normalizeTeacherStudent(item);
			if (!normalized.id || seen.has(String(normalized.id))) {
				return;
			}
			seen.add(String(normalized.id));
			students.push(normalized);
		});
	});
	return students;
};

export const loadTeacherStudentOptions = async ({ classId = '', keyword = '' } = {}) => {
	const seen = new Set();
	const merged = [];

	const appendStudents = (students = []) => {
		students.forEach((item) => {
			if (!item.id || seen.has(String(item.id))) {
				return;
			}
			seen.add(String(item.id));
			merged.push(item);
		});
	};

	if (classId) {
		const res = await getStudents({ classId, keyword });
		if (isSuccess(res)) {
			appendStudents(extractStudentsFromListResponse(res.data || {}));
		}
		return merged;
	}

	const classRes = await getTeacherClassList();
	if (isSuccess(classRes)) {
		const classGroups = Array.isArray(classRes.data) ? classRes.data : [];
		const classIds = classGroups.flatMap((group) => (group.classes || []).map((item) => item.classId || item.id)).filter(Boolean);
		if (classIds.length) {
			const responses = await Promise.all(classIds.map((id) => getStudents({ classId: id, keyword })));
			responses.forEach((res) => {
				if (isSuccess(res)) {
					appendStudents(extractStudentsFromListResponse(res.data || {}));
				}
			});
		}
	}

	if (!merged.length) {
		const res = await getStudents({ keyword });
		if (isSuccess(res)) {
			appendStudents(extractStudentsFromListResponse(res.data || {}));
		}
	}

	merged.sort((left, right) => (left.name || '').localeCompare(right.name || '', 'zh-CN'));
	return merged;
};

export const addStudent = (payload) => postJson('/app/hosting/teacher/student/create', payload);

export const updateStudent = (payload) => postJson('/app/hosting/teacher/student/update', payload);

export const removeStudentFromClass = (payload) => postJson('/app/hosting/teacher/student/class/remove', payload);

export const updateStudentHealth = (payload) => postJson('/app/hosting/teacher/student/health/update', payload);

export const saveStudentGuardian = (payload) => postJson('/app/hosting/teacher/student/guardian/save', payload);

export const deleteStudentGuardian = (payload) => postJson('/app/hosting/teacher/student/guardian/delete', payload);

export const assignStudentPackage = (payload) => postJson('/app/hosting/teacher/student/contract/assign', payload);

export const getStudentPackageList = (payload) => getT('/app/hosting/teacher/student/package/list', payload || {});

export const getStudentPackageDetail = (payload) => postJson('/app/hosting/teacher/student/package/detail', payload);

export const getStudentDetail = (studentId) => postJson('/app/hosting/teacher/student/detail', {
	studentId
});

export const getAttendanceList = (payload) => postJson('/app/hosting/teacher/attendance/list', payload);

export const getAttendanceClassList = (payload) => postJson('/app/hosting/teacher/attendance/classList', payload);

export const signAttendance = (payload) => postJson('/app/hosting/teacher/attendance/sign', payload);

export const batchSignAttendance = (payload) => postJson('/app/hosting/teacher/attendance/batchSign', payload);

export const registerAttendanceLeave = (payload) => postJson('/app/hosting/teacher/attendance/registerLeave', payload);

export const getAttendanceDetail = (payload) => postJson('/app/hosting/teacher/attendance/detail', payload);

export const saveAttendance = (payload) => postJson('/app/hosting/teacher/attendance/save', payload);

export const getLeaveList = (payload) => postJson('/app/hosting/teacher/leave/list', payload);

export const getLeaveDetail = (leaveId) => postJson('/app/hosting/teacher/leave/detail', { leaveId });

export const approveLeave = (payload) => postJson('/app/hosting/teacher/leave/approve', payload);

export const getPendingPickup = (payload = {}) => {
	const body = typeof payload === 'object' && payload !== null && !Array.isArray(payload)
		? payload
		: { classId: payload };
	return postJson('/app/hosting/teacher/pickup/pending', {
		classId: body.classId || undefined,
		keyword: body.keyword || undefined,
		page: body.page || 1,
		limit: body.limit || 20
	});
};

export const pickStudents = (payload = {}) => postJson('/app/hosting/teacher/student/picker', {
	classId: payload.classId || undefined,
	keyword: payload.keyword || undefined,
	scope: payload.scope || undefined,
	page: payload.page || 1,
	limit: payload.limit || 50
});

export const getChatSessionPage = (payload = {}) => postJson('/app/hosting/chat/session/page', {
	roleType: payload.roleType || 2,
	keyword: payload.keyword || undefined,
	page: payload.page || 1,
	limit: payload.limit || 20
});

export const verifyPickup = (payload) => postJson('/app/hosting/teacher/pickup/verify', payload);

export const batchVerifyPickup = (payload) => postJson('/app/hosting/teacher/pickup/batchVerify', payload);

export const getPickupRecords = (payload) => postJson('/app/hosting/teacher/pickup/records', payload);

export const createTempPickup = (payload) => postJson('/app/hosting/teacher/pickup/temp', payload);

export const createHomework = (payload) => postJson('/app/hosting/teacher/homework/create', payload);

export const getHomeworkList = (payload) => postJson('/app/hosting/teacher/homework/list', payload);

export const getHomeworkDetail = (payload) => postJson('/app/hosting/teacher/homework/detail', payload);

export const getHomeworkSubmissions = (payload) => postJson('/app/hosting/teacher/homework/submission/list', payload);

export const reviewHomework = (payload) => postJson('/app/hosting/teacher/homework/review', payload);

export const updateHomework = (payload) => postJson('/app/hosting/teacher/homework/update', payload);

export const publishHomework = (homeworkId) => postJson('/app/hosting/teacher/homework/publish', { homeworkId });

export const deleteHomework = (homeworkId) => postJson('/app/hosting/teacher/homework/delete', { homeworkId });

export const getNoticeList = (payload) => postJson('/app/hosting/notice/list', payload);

export const getNoticeDetail = (id, roleType = 2) => getT('/app/hosting/notice/detail', { id, roleType });

export const readNotice = (payload) => postJson('/app/hosting/notice/read', payload);

export const logoutApi = () => postJson('/app/hosting/auth/logout', {});

export const changePhoneApi = (payload) => postJson('/app/hosting/auth/changePhone', payload);

export const getSupportContact = () => getT('/app/hosting/common/support/contact', {});

export const getTeacherSettings = () => getT('/app/hosting/teacher/home/settings', {});

export const updateTeacherSettings = (payload) => postJson('/app/hosting/teacher/home/settings/update', payload);

export const getTeacherShareInfo = () => getT('/app/hosting/teacher/home/shareInfo', {});

export const submitFeedbackApi = (payload) => postJson('/app/hosting/common/feedback/submit', payload);

export const saveWrongQuestion = (payload) => postJson('/app/hosting/teacher/errorbook/save', payload);

export const getWrongQuestionList = (payload) => postJson('/app/hosting/teacher/errorbook/list', payload);

export const getPendingCorrectPage = (payload) => postJson('/app/hosting/teacher/errorbook/pendingCorrect/page', payload);

export const reviewWrongQuestionCorrect = (payload) => postJson('/app/hosting/teacher/errorbook/reviewCorrect', payload);

export const getPendingCorrectCount = () => getT('/app/hosting/teacher/errorbook/pendingCorrect/count', {});

export const resolveCorrectStatusText = (status) => {
	const map = { 1: '待订正', 2: '已提交', 3: '已通过', 4: '再订正' };
	return map[Number(status)] || '待订正';
};

export const getWrongQuestionDetail = (id, studentId) => getT('/app/hosting/teacher/errorbook/detail', {
	id,
	...(studentId ? { studentId } : {})
});

export const ocrWrongQuestion = (imageUrl) => postJson('/app/hosting/teacher/errorbook/ocr', { imageUrl });

export const updateWrongQuestion = (payload) => postJson('/app/hosting/teacher/errorbook/update', payload);

export const deleteWrongQuestion = (id) => postJson('/app/hosting/teacher/errorbook/delete', { id });

export const archiveWrongQuestion = (id, status) => postJson('/app/hosting/teacher/errorbook/archive', { id, status });

export const retryWrongQuestion = (wrongQuestionId, studentId) => postJson('/app/hosting/teacher/errorbook/retry', {
	wrongQuestionId,
	studentId
});

export const getStudentErrorBookStats = (studentId) => getT('/app/hosting/teacher/errorbook/student/stats', {
	studentId
});

export const exportErrorBook = (payload) => postJson('/app/hosting/teacher/errorbook/export', payload);

export const sharePrintErrorBook = (payload) => postJson('/app/hosting/teacher/errorbook/sharePrint', payload);

export const getShareParents = (wrongQuestionId) => getT('/app/hosting/teacher/errorbook/shareParents', {
	wrongQuestionId
});

export const downloadExportFile = (fileUrl, tip = '已保存文件', htmlContent = '', fileName = 'export.html') => new Promise((resolve, reject) => {
	// #ifdef H5
	if (htmlContent) {
		try {
			const blob = new Blob([htmlContent], { type: 'text/html;charset=utf-8' });
			const blobUrl = URL.createObjectURL(blob);
			const link = document.createElement('a');
			link.href = blobUrl;
			link.download = fileName || 'export.html';
			document.body.appendChild(link);
			link.click();
			document.body.removeChild(link);
			setTimeout(() => URL.revokeObjectURL(blobUrl), 1000);
			uni.showToast({ title: tip, icon: 'none' });
			resolve(fileName);
			return;
		} catch (error) {
			// fall through to open url
		}
	}
	const absoluteH5 = resolveAbsoluteFileUrl(fileUrl);
	if (absoluteH5) {
		window.open(absoluteH5, '_blank');
		uni.showToast({ title: tip, icon: 'none' });
		resolve(absoluteH5);
		return;
	}
	reject(new Error('缺少可下载内容'));
	return;
	// #endif

	const absolute = resolveAbsoluteFileUrl(fileUrl);
	if (!absolute && !htmlContent) {
		reject(new Error('缺少文件地址'));
		return;
	}
	if (!absolute) {
		reject(new Error('缺少文件地址'));
		return;
	}
	uni.showLoading({ title: '下载中...' });
	uni.downloadFile({
		url: absolute,
		success: (res) => {
			if (res.statusCode !== 200 || !res.tempFilePath) {
				reject(new Error('下载失败'));
				return;
			}
			uni.saveFile({
				tempFilePath: res.tempFilePath,
				success: (saveRes) => {
					uni.showToast({ title: tip, icon: 'none' });
					resolve(saveRes.savedFilePath || res.tempFilePath);
				},
				fail: () => {
					uni.showToast({ title: '已下载，请在文件管理中查看', icon: 'none' });
					resolve(res.tempFilePath);
				}
			});
		},
		fail: () => reject(new Error('下载失败')),
		complete: () => uni.hideLoading()
	});
});

export const openPrintWebView = (fileUrl, htmlContent = '') => {
	const absolute = resolveAbsoluteFileUrl(fileUrl);
	// H5：优先用 HTML 内容直接打开，不依赖文件外链是否可访问
	// #ifdef H5
	if (htmlContent) {
		try {
			const blob = new Blob([htmlContent], { type: 'text/html;charset=utf-8' });
			const blobUrl = URL.createObjectURL(blob);
			window.open(blobUrl, '_blank');
			return;
		} catch (e) {
			// fall through
		}
	}
	if (absolute) {
		window.open(absolute, '_blank');
		return;
	}
	uni.showToast({ title: '缺少打印内容', icon: 'none' });
	return;
	// #endif

	// App / 小程序：有可访问外链则进 web-view；否则写入本地临时 HTML 再打开
	if (absolute) {
		uni.navigateTo({
			url: `/pages/webView/webView?url=${encodeURIComponent(absolute)}`
		});
		return;
	}
	if (htmlContent && typeof uni.getFileSystemManager === 'function') {
		try {
			const fs = uni.getFileSystemManager();
			const basePath = (uni.env && uni.env.USER_DATA_PATH)
				|| (typeof wx !== 'undefined' && wx.env && wx.env.USER_DATA_PATH)
				|| '';
			if (!basePath) {
				uni.showToast({ title: '当前端不支持本地预览，请配置文件域名后重试', icon: 'none' });
				return;
			}
			const filePath = `${basePath}/errorbook_print_${Date.now()}.html`;
			fs.writeFile({
				filePath,
				data: htmlContent,
				encoding: 'utf8',
				success: () => {
					uni.navigateTo({
						url: `/pages/webView/webView?url=${encodeURIComponent(filePath)}`
					});
				},
				fail: () => uni.showToast({ title: '无法打开打印页', icon: 'none' })
			});
			return;
		} catch (e) {
			uni.showToast({ title: '无法打开打印页', icon: 'none' });
			return;
		}
	}
	uni.showToast({ title: '缺少打印地址', icon: 'none' });
};

export const getMessages = (payload) => postJson('/app/hosting/teacher/message/list', payload);

export const markMessageRead = (id) => postJson(`/app/hosting/teacher/message/read?messageId=${id}`, {});

export const markAllMessagesRead = () => postJson('/app/hosting/teacher/message/readAll', {});

export const getUnreadMessageCount = () => getT('/app/hosting/teacher/message/unreadCount', {});

export const getUnreadChatCount = (roleType = 2) => getT('/app/hosting/chat/unread/count', { roleType });

export const getChatSessions = (payload = {}) => getChatSessionPage({
	roleType: 2,
	...payload
});

export const getChatHistory = (payload, roleType = 2) => postJson(`/app/hosting/chat/message/history?roleType=${roleType}`, payload);

export const sendChatMessage = (payload) => {
	const roleType = payload.roleType || 2;
	const body = { ...payload };
	delete body.roleType;
	return postJson(`/app/hosting/chat/message/send?roleType=${roleType}`, body);
};

export const getDict = (type) => postJson('/app/hosting/common/dict', {
	type
}, 'application/json', false);

export const getErrorBookFields = () => postJson('/app/hosting/common/errorbook/fields', {}, 'application/json', false);

/** 管理端 hosting_config 配置项（科目/年级/题型等） */
export const getHostingConfigs = (configType) => getT('/app/hosting/common/configs', { configType }, 'application/x-www-form-urlencoded', false);

/** 错题本/作业共用字段定义（与管理端配置管理 tab 对齐） */
export const HOSTING_CONFIG_FIELD_DEFS = [
	{ configType: 'subject', fieldKey: 'subject', label: '学科' },
	{ configType: 'grade', fieldKey: 'grade', label: '年级' },
	{ configType: 'questionType', fieldKey: 'question_type', label: '题型' },
	{ configType: 'knowledge', fieldKey: 'knowledge_point', label: '知识点' },
	{ configType: 'wrongReason', fieldKey: 'wrong_reason', label: '错误原因' },
	{ configType: 'source', fieldKey: 'source', label: '来源' }
];

/**
 * 加载错题字段：以管理端 hosting_config 为准覆盖选项。
 * 无配置接口时再回退 fields 接口返回值。
 */
export async function loadErrorBookFieldConfigs() {
	let fields = [];
	try {
		const fieldsRes = await getErrorBookFields();
		if (isSuccess(fieldsRes) && Array.isArray(fieldsRes.data)) {
			fields = fieldsRes.data.map((item) => ({
				fieldKey: item.fieldKey,
				label: item.label,
				dictType: item.dictType,
				orderNum: item.orderNum,
				options: (item.options || []).map(normalizeDictItem)
			}));
		}
	} catch (error) {
		fields = [];
	}

	await Promise.all(HOSTING_CONFIG_FIELD_DEFS.map(async (def, index) => {
		try {
			const res = await getHostingConfigs(def.configType);
			if (!isSuccess(res) || !Array.isArray(res.data) || !res.data.length) {
				return;
			}
			const options = res.data.map(normalizeDictItem).filter((item) => item.value);
			const existing = fields.find((item) => item.fieldKey === def.fieldKey);
			if (existing) {
				existing.options = options;
				existing.label = def.label;
				existing.dictType = def.configType;
				existing.orderNum = index + 1;
				return;
			}
			fields.push({
				fieldKey: def.fieldKey,
				label: def.label,
				dictType: def.configType,
				orderNum: index + 1,
				options
			});
		} catch (error) {
			// 配置接口不可用时保留 fields 回退结果
		}
	}));

	fields.sort((a, b) => (Number(a.orderNum) || 999) - (Number(b.orderNum) || 999));
	return fields.filter((item) => item.fieldKey && Array.isArray(item.options) && item.options.length);
}

/** 仅取某一类配置名称列表（如作业科目） */
export async function loadHostingConfigNames(configType) {
	try {
		const res = await getHostingConfigs(configType);
		if (isSuccess(res) && Array.isArray(res.data) && res.data.length) {
			return res.data.map((item) => item.value || item.configName || '').filter(Boolean);
		}
	} catch (error) {
		// fallthrough
	}
	try {
		const fields = await loadErrorBookFieldConfigs();
		const def = HOSTING_CONFIG_FIELD_DEFS.find((item) => item.configType === configType);
		const target = fields.find((item) => item.fieldKey === (def ? def.fieldKey : configType));
		return ((target && target.options) || []).map((item) => item.value).filter(Boolean);
	} catch (error) {
		return [];
	}
}

export const normalizeDictItem = (item = {}) => ({
	code: item.code || item.dictCode || '',
	value: item.value || item.dictValue || item.label || '',
	orderNum: item.orderNum || item.sort || 0
});

export const sendVerifyCode = (payload) => postJson('/app/base/verifyCode/sendPhoneCode', payload, 'application/json',
	false);

export const recordFile = (payload) => postJson('/app/hosting/common/file/record', payload);

export const normalizeDashboard = (data = {}) => ({
	teacher: {
		name: firstText(data.teacherName, data.name, '老师'),
		avatar: firstText(data.avatar, '/static/logo.png')
	},
	todayStats: {
		arrived: toNumber(data.totalStudents),
		signed: toNumber(data.checkedInCount),
		leaveCount: toNumber(data.leaveCount),
		pendingPickup: toNumber(data.pendingPickupCount),
		pendingHomework: toNumber(data.pendingReviewCount),
		pendingCorrect: toNumber(data.pendingCorrectCount)
	},
	currentSchool: {
		schoolId: data.schoolId || '',
		schoolName: firstText(data.schoolName, '未设置校区')
	},
	currentClass: {
		classId: data.currentClassId || '',
		className: firstText(data.currentClassName, '')
	},
	unreadCount: toNumber(data.unreadCount),
	reminders: toArray(data.reminders).map((item) => ({
		id: item.id || '',
		title: firstText(item.title, '待办提醒'),
		desc: firstText(item.desc, ''),
		action: firstText(item.action, '查看'),
		accent: firstText(item.accent, 'orange'),
		icon: firstText(item.icon, 'bell'),
		page: firstText(item.page, '')
	})),
	shortcuts: toArray(data.shortcuts).map((item) => ({
		title: firstText(item.title, ''),
		icon: firstText(item.icon, 'grid'),
		color: firstText(item.color, 'var(--teacher-primary)'),
		page: firstText(item.page, '')
	})),
	classes: toArray(data.classes).map((item) => {
		const theme = 'orange';
		const statusText = firstText(
			item.statusText,
			Number(item.status) === 1 ? '启用' : Number(item.status) === 2 ? '停用' : '未知'
		);
		const count = toNumber(item.studentCount);
		const checkedIn = toNumber(item.checkedInCount);
		const avatars = toArray(item.studentAvatars || item.avatars).filter(Boolean).slice(0, 5);
		const showAvatars = item.showAvatars === undefined ? (avatars.length > 0) : !!item.showAvatars;
		return {
			id: item.id || item.classId || '',
			classId: item.classId || item.id || '',
			title: firstText(item.name, item.className, '未命名班级'),
			gradeName: firstText(item.gradeName, item.grade, ''),
			schoolName: firstText(item.schoolName, ''),
			current: !!item.current,
			teacher: firstText(item.teacherName, data.teacherName, '老师'),
			count,
			checkedIn,
			statusCode: toNumber(item.status),
			status: statusText,
			badgeColor: 'orange',
			theme,
			showAvatars,
			note: firstText(item.summaryNote, `${count}位学员`),
			avatars,
			classStartTime: firstText(item.classStartTime, ''),
			page: '/pages/student/list'
		};
	})
});

export const normalizeTeacherStudent = (item = {}) => {
	const remainingDays = item.contractRemainingDays != null ? Number(item.contractRemainingDays) : null;
	const contractStatusText = firstText(item.contractStatusText, '');
	const expired = contractStatusText.includes('过期') || (remainingDays != null && remainingDays < 0);
	const unpaid = contractStatusText.includes('待支付') || contractStatusText.includes('未支付');
	const expiringSoon = !expired && !unpaid && remainingDays != null && remainingDays >= 0 && remainingDays <= 7;
	let feeTip = '';
	if (unpaid) {
		feeTip = '待缴费';
	} else if (expired) {
		feeTip = '已过期';
	} else if (expiringSoon) {
		feeTip = `剩${remainingDays}天`;
	}
	return {
		id: item.id || item.studentId || '',
		name: firstText(item.name, item.studentName, '未命名学员'),
		sex: toNumber(item.sex, 0),
		className: firstText(item.className, item.grade, '-'),
		area: firstText(item.groupName, item.grade, '-'),
		group: firstText(item.initial, item.pinyinInitial, '#').slice(0, 1).toUpperCase() || '#',
		statusCode: toNumber(item.studentStatus, 0),
		status: getResolvedStatusText(item.studentStatusText, item.statusText, item.studentStatus, item.status),
		phone: firstText(item.parentPhone, item.guardianPhone, ''),
		avatar: firstText(item.avatar, '/static/logo.png'),
		packageName: firstText(item.packageName, ''),
		contractExpire: firstText(item.contractExpire, ''),
		contractRemainingDays: remainingDays,
		contractStatusText,
		feeTip,
		feeTone: unpaid || expired ? 'danger' : (expiringSoon ? 'warn' : '')
	};
};

export const groupStudents = (list = []) => list.reduce((acc, item) => {
	const key = item.group || '#';
	if (!acc[key]) {
		acc[key] = [];
	}
	acc[key].push(item);
	return acc;
}, {});

export const normalizeNotice = (item = {}) => ({
	id: item.id || item.noticeId || '',
	title: firstText(item.title, '通知'),
	desc: firstText(item.summary, item.content, item.desc, '暂无内容'),
	content: firstText(item.content, item.desc, ''),
	time: firstText(item.publishTime, item.time, item.createTime, ''),
	read: !!item.read,
	page: `/packageMessage/pages/notice/detail?id=${item.id || item.noticeId || ''}`
});

export const normalizeMessage = (item = {}) => ({
	id: item.id || item.messageId || '',
	studentId: item.studentId || '',
	studentName: firstText(item.studentName, ''),
	type: firstText(item.msgType, item.msgTypeText, item.typeText, item.type, '系统通知'),
	title: firstText(item.title, item.msgTitle, item.senderName, '消息通知'),
	desc: firstText(item.content, item.summary, item.desc, '暂无内容'),
	time: firstText(item.sendTime, item.createTime, item.time, ''),
	highlight: toNumber(item.isRead, item.readFlag ? 1 : 0) !== 1,
	readFlag: toNumber(item.isRead, item.readFlag ? 1 : 0) === 1,
	bizId: item.bizId || item.businessId || '',
	bizType: firstText(item.bizType, ''),
	page: firstText(item.jumpUrl, item.page, '')
});

export const normalizeTeacherStudentDetail = (item = {}) => ({
	classId: item.classId || '',
	studentId: item.studentId || item.id || '',
	name: firstText(item.name, item.studentName, '未命名学员'),
	avatar: firstText(item.avatar, '/static/logo.png'),
	sex: toNumber(item.sex, 0),
	sexText: getStudentSexText(item.sex),
	className: firstText(item.className, item.groupName, '-'),
	gradeText: firstText(item.grade, item.gradeName, '--'),
	studentStatus: toNumber(item.studentStatus, 0),
	tag: getResolvedStatusText(item.studentStatusText, item.statusText, item.studentStatus, item.status),
	leaveTypeText: firstText(item.currentLeaveTypeText, ''),
	leaveTimeText: formatLeaveTimeRange(item.currentLeaveStartTime, item.currentLeaveEndTime),
	leaveStartTime: item.currentLeaveStartTime || '',
	leaveEndTime: item.currentLeaveEndTime || '',
	stats: [{
		label: '出 勤',
		value: firstText(item.attendanceCount, '--')
	}, {
		label: '请 假',
		value: firstText(item.leaveCount, '--')
	}, {
		label: '作业完成',
		value: firstText(item.homeworkRate, item.homeworkFinishRate, '--')
	}],
	guardians: toArray(item.guardians).map((guardian, index) => ({
		id: guardian.guardianId || index,
		name: firstText(guardian.name, '未设置'),
		relation: firstText(guardian.relation, ''),
		phone: firstText(guardian.phone, '--'),
		avatar: firstText(guardian.avatar, '/static/logo.png')
	})),
	guardian: (() => {
		const firstGuardian = toArray(item.guardians)[0] || {};
		return {
			name: firstText(firstGuardian.name, item.guardianName, item.parentName, '未设置'),
			relation: firstText(firstGuardian.relation, item.guardianRelation, item.parentRelation, ''),
			phone: firstText(firstGuardian.phone, item.guardianPhone, item.parentPhone, '--'),
			avatar: firstText(firstGuardian.avatar, '/static/logo.png')
		};
	})(),
	schoolName: firstText(item.schoolName, '--'),
	gradeName: firstText(item.gradeName, item.grade, '--'),
	studentNo: firstText(item.studentNo, '--'),
	birthday: firstText(item.birthday, '--'),
	height: firstText(item.height, '--'),
	weight: firstText(item.weight, '--'),
	allergyHistory: firstText(item.allergyHistory, '--'),
	taboo: firstText(item.healthNote, item.specialTaboo, '--'),
	comment: firstText(item.comment, '暂无评语'),
	contractExpireTime: firstText(item.contract && item.contract.expireDate, item.contractExpire, item
		.contractExpireTime, '--'),
	contractStartTime: firstText(item.contract && item.contract.startDate, '--'),
	contractRemainingDays: item.contract && item.contract.remainingDays !== undefined && item.contract.remainingDays !== null
		? item.contract.remainingDays
		: (item.contractRemainingDays !== undefined && item.contractRemainingDays !== null ? item.contractRemainingDays : null),
	contractPayAmount: item.contract && item.contract.payAmount != null ? item.contract.payAmount : null,
	contractPackagePrice: item.contract && item.contract.packagePrice != null ? item.contract.packagePrice : null,
	contractStatusText: firstText(item.contract && item.contract.statusText, ''),
	contractDurationDays: item.contract && item.contract.durationDays != null ? item.contract.durationDays : null,
	contractPackageDurationDays: item.contract && item.contract.packageDurationDays != null
		? item.contract.packageDurationDays
		: null,
	contractPeriodLabel: firstText(item.contract && item.contract.periodLabel, ''),
	contractServicePeriod: firstText(
		item.contract && item.contract.servicePeriod,
		formatServicePeriod(
			item.contract && item.contract.startDate,
			item.contract && item.contract.expireDate
		)
	),
	contract: item.contract || null,
	packageName: firstText(item.packageName, item.contract && item.contract.packageName, '--'),
	primaryParentUserId: item.primaryParentUserId || ''
});

export const normalizeAttendanceItem = (item = {}) => ({
	id: item.id || item.studentId || item.attendanceId || '',
	studentId: item.studentId || item.id || '',
	name: firstText(item.studentName, item.name, '未命名学员'),
	avatar: firstText(item.avatar, item.avatarUrl, item.headImg, item.headimgurl, '/static/logo.png'),
	code: firstText(item.studentNo, item.studentCode, item.code, '--'),
	status: firstText(item.studentStatusText, getStudentStatusText(item.studentStatus)),
	time: firstText(item.checkInTime, item.inSchoolTime, ''),
	action: Number(item.studentStatus) === 20 ? 'sign' :
		([30, 31, 40, 10, 11].includes(Number(item.studentStatus)) ? 'info' : 'phone'),
	studentStatus: toNumber(item.studentStatus, 0),
	leaveType: toNumber(item.leaveType, 0),
	overtimeMinutes: toNumber(item.overtimeMinutes, 0),
	totalAttendanceDays: toNumber(item.totalAttendanceDays, 0)
});

export const normalizeLeave = (item = {}) => ({
	id: item.id || item.leaveId || '',
	studentId: item.studentId || '',
	name: firstText(item.studentName, item.name, '未命名学员'),
	type: firstText(item.leaveTypeText, item.type, Number(item.leaveType) === 2 ? '病假' : Number(item.leaveType) === 3 ? '其他' : '事假'),
	start: firstText(item.startTime, item.start, ''),
	end: firstText(item.endTime, item.end, ''),
	reason: firstText(item.reason, '暂无原因'),
	status: toNumber(item.status, 0),
	approveRemark: firstText(item.approveRemark, ''),
	attachmentUrls: firstText(item.attachmentUrls, '')
});

export const normalizePickup = (item = {}) => {
	const status = toNumber(item.status, 0);
	// 教师端待接送文案用「待确认」；记录页已核验用「已核验」
	const statusTextMap = {
		1: '待确认',
		2: '已核验',
		3: '已拒绝',
		4: '已过期'
	};
	let state = firstText(item.statusText, item.state, '');
	if (state === '待接送') {
		state = '待确认';
	}
	if (!state) {
		state = statusTextMap[status] || '待确认';
	}
	return {
		id: item.id || item.pickupRequestId || '',
		pickupRequestId: item.pickupRequestId || item.id || '',
		name: firstText(item.studentName, item.name, '未命名学员'),
		studentAvatar: firstText(item.studentAvatar, item.avatar, item.avatarUrl, item.headImg, ''),
		studentNo: firstText(item.studentNo, '--'),
		className: firstText(item.className, '-'),
		guardian: firstText(item.guardianName, item.pickupPersonName, item.guardian, '未设置'),
		state,
		time: firstText(item.verifyTime, item.requestTime, item.pickupTime, item.time, ''),
		verifyMethod: firstText(item.verifyMethodText, item.method, ({
			1: '二维码',
			3: '人工',
			4: '临时码'
		}[Number(item.verifyMethod)] || '')),
		status,
		overtimeMinutes: toNumber(item.overtimeMinutes, 0),
		verifyTeacherName: firstText(item.verifyTeacherName, ''),
		photoUrl: firstText(item.photoUrl, ''),
		photoUrls: toArray(item.photoUrls)
	};
};

export const normalizeHomework = (item = {}) => {
	const totalCount = toNumber(item.totalCount || item.studentCount);
	const submitCount = toNumber(item.submitCount);
	const unsubmittedCount = item.unsubmittedCount != null
		? toNumber(item.unsubmittedCount)
		: Math.max(totalCount - submitCount, 0);
	return {
		id: item.id || item.homeworkId || '',
		classId: item.classId || '',
		subject: firstText(item.subject, item.subjectName, '综合'),
		title: firstText(item.title, '未命名作业'),
		desc: firstText(item.description, item.content, item.requirement, item.desc, '暂无作业要求'),
		deadline: firstText(item.deadline, item.deadlineTime, item.endTime, '-'),
		deadlineRaw: firstText(item.deadline, item.deadlineTime, item.endTime, ''),
		attachmentUrls: firstText(item.attachmentUrls, ''),
		allowLateSubmit: toNumber(item.allowLateSubmit, 0),
		totalCount,
		submitCount,
		unsubmittedCount,
		done: `${submitCount} / ${totalCount}`,
		reviewCount: toNumber(item.pendingReviewCount || item.reviewCount),
		statusCode: toNumber(item.status, 2),
		status: firstText(item.statusText, '进行中')
	};
};

export const normalizeHomeworkDetail = (item = {}) => ({
	homeworkId: item.id || item.homeworkId || '',
	student: firstText(item.studentName, item.submitterName, '未命名学员'),
	studentId: item.studentId || '',
	studentAvatar: firstText(item.studentAvatar, '/static/logo.png'),
	submissionId: item.submissionId || item.id || '',
	submittedAt: firstText(item.submitTime, item.submittedAt, ''),
	status: firstText(item.submitStatusText, item.statusText, '待批改'),
	submitStatus: toNumber(item.submitStatus, 0),
	version: toNumber(item.version, 1),
	stars: toNumber(item.starScore, 5),
	comment: firstText(item.reviewComment, item.comment, ''),
	wrongImageUrls: firstText(item.wrongImageUrls, ''),
	voiceUrl: firstText(item.voiceUrl, '')
});

export const normalizeHomeworkSubmission = (item = {}) => ({
	submissionId: item.submissionId || item.id || '',
	homeworkId: item.homeworkId || '',
	studentId: item.studentId || '',
	studentName: firstText(item.studentName, '未命名学员'),
	studentAvatar: firstText(item.studentAvatar, '/static/logo.png'),
	submitTime: firstText(item.submitTime, ''),
	submitTimeText: formatDateTime(item.submitTime),
	submitStatus: toNumber(item.submitStatus, 0),
	statusText: firstText(item.submitStatusText, item.statusText, '待批改'),
	version: toNumber(item.version, 1),
	starScore: toNumber(item.starScore, 0),
	previewImageUrl: firstText(item.previewImageUrl, ''),
	pending: [11, 13].includes(toNumber(item.submitStatus, 0))
});

export const normalizeChatSession = (item = {}) => {
	const studentNames = Array.isArray(item.studentNames)
		? item.studentNames.filter(Boolean)
		: [];
	const studentNamesText = firstText(
		item.studentNamesText,
		studentNames.length ? studentNames.join('、') : '',
		item.studentName,
		''
	);
	return {
		sessionId: item.sessionId || item.id || '',
		targetName: firstText(item.targetName, item.parentName, item.teacherName, '会话'),
		targetAvatar: firstText(item.targetAvatar, '/static/logo.png'),
		lastMessage: firstText(item.lastMessage, '暂无消息'),
		lastMessageTime: firstText(item.lastMessageTime, ''),
		unreadCount: toNumber(item.unreadCount),
		studentId: item.studentId || '',
		studentName: firstText(item.studentName, ''),
		studentNames,
		studentNamesText,
		parentUserId: item.parentUserId || item.targetUserId || '',
		teacherUserId: item.teacherUserId || ''
	};
};

export const normalizeChatMessage = (item = {}, currentRole = 2) => {
	const msgType = Number(item.msgType || 1);
	const fileUrl = item.fileUrl || '';
	const isImage = msgType === 2 && fileUrl;
	const isFile = msgType === 3 && fileUrl;
	const isVoice = msgType === 4 && fileUrl;
	const stableId = item.id || item.messageId || [
		item.sessionId || '',
		item.senderUserId || item.senderRole || '',
		item.createTime || item.sendTime || '',
		msgType,
		item.content || '',
		fileUrl
	].join('_');
	return {
		id: stableId,
		role: Number(item.senderRole || item.roleType) === currentRole ? 'teacher' : 'parent',
		msgType,
		content: isImage || isFile || isVoice ? '' : firstText(item.content, fileUrl, '[空消息]'),
		imageUrl: isImage ? fileUrl : '',
		voiceUrl: isVoice ? fileUrl : '',
		voiceDuration: isVoice ? firstText(item.content, '') : '',
		fileUrl: isFile ? fileUrl : '',
		fileName: isFile ? firstText(item.content, item.fileName, '文件') : '',
		time: firstText(item.createTime, item.sendTime, '刚刚')
	};
};

export const normalizeWrongQuestion = (item = {}) => ({
	id: item.id || item.questionId || '',
	title: firstText(item.title, '未命名题目'),
	subject: firstText(item.subject, '其他'),
	grade: firstText(item.grade, '-'),
	questionType: firstText(item.questionType, '-'),
	knowledgePoint: firstText(item.knowledgePoint, '-'),
	wrongReason: firstText(item.wrongReason, '-'),
	correctAnswer: firstText(item.correctAnswer, '-'),
	analysis: firstText(item.analysis, '-'),
	source: firstText(item.source, '-'),
	imageUrls: firstText(item.imageUrls, ''),
	studentCount: toNumber(item.studentCount)
});
