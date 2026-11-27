import { getT, postJson } from './httpRequest.js';
import { formatDate, formatDateTimeFull, formatLeaveTimeRange, formatServicePeriod } from './dateUtil.js';
import config from './config.js';

const STUDENT_KEY = 'hosting:selectedStudentId';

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
const pad = (value) => String(value).padStart(2, '0');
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
}[Number(status)] || '');
const getAttendanceStatusText = (status) => ({
	1: '待签到',
	2: '已签到',
	3: '已离校',
	4: '请假中',
	5: '病假',
	6: '缺勤',
	7: '异常'
}[Number(status)] || '');
const splitTextList = (value) => {
	if (Array.isArray(value)) {
		return value.filter(Boolean);
	}
	if (typeof value !== 'string') {
		return [];
	}
	return value.split(',').map((item) => item.trim()).filter(Boolean);
};

export const isSuccess = (res) => res && res.code === 0;

export const getErrorMessage = (res, fallback = '请求失败') => {
	if (res && res.msg) {
		return res.msg;
	}
	return fallback;
};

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

export const getSelectedStudentId = () => uni.getStorageSync(STUDENT_KEY) || '';

export const setSelectedStudentId = (studentId) => {
	if (studentId) {
		uni.setStorageSync(STUDENT_KEY, studentId);
	}
};

export const canViewAttendance = (student = {}) => ![10, 11].includes(toNumber(student.studentStatus, 0));

export const formatCurrency = (value) => `¥${toNumber(value).toLocaleString('zh-CN', {
	minimumFractionDigits: 2,
	maximumFractionDigits: 2
})}`;

export const getRoleProfile = () => getT('/app/hosting/auth/me', {
	roleType: 1
});

export const updateRoleProfile = (payload) => postJson('/app/hosting/auth/profile/update', payload);

export const getHome = () => getT('/app/hosting/parent/home/index', {});

export const getStudents = () => getT('/app/hosting/parent/student/list', {});

export const getStudentDetail = (studentId) => postJson('/app/hosting/parent/student/detail', {
	studentId
});

export const getAttendanceMonth = (studentId, year, month) => postJson('/app/hosting/parent/attendance/list', {
	studentId,
	month: `${year}-${pad(month)}`
});

export const getAttendanceDetail = (studentId, attendanceDate) => postJson('/app/hosting/parent/attendance/detail', {
	studentId,
	attendanceDate
});

export const applyLeave = (payload) => postJson('/app/hosting/parent/leave/apply', payload);

export const getLeaveList = (payload) => postJson('/app/hosting/parent/leave/list', payload);

export const getLeaveDetail = (leaveId) => postJson('/app/hosting/parent/leave/detail', { leaveId });

export const cancelLeave = (leaveId) => postJson('/app/hosting/parent/leave/cancel', { leaveId });

export const requestPickup = (payload) => postJson('/app/hosting/parent/pickup/request', payload);

export const confirmPickup = (payload) => postJson('/app/hosting/parent/pickup/confirm', payload);

export const getAttendanceSummary = (payload) => postJson('/app/hosting/parent/attendance/summary', payload);

export const bindStudent = (payload) => postJson('/app/hosting/parent/student/bind', payload);

export const updateStudent = (payload) => postJson('/app/hosting/parent/student/update', payload);

export const getStudentPackageDetail = (payload) => postJson('/app/hosting/parent/student/package/detail', payload);

export const getErrorBookList = (payload) => postJson('/app/hosting/parent/errorbook/list', payload);

export const getErrorBookDetail = (id, studentId) => getT('/app/hosting/parent/errorbook/detail', {
	id,
	...(studentId ? { studentId } : {})
});

export const exportErrorBook = (payload) => postJson('/app/hosting/parent/errorbook/export', payload);

export const submitErrorBookCorrect = (payload) => postJson('/app/hosting/parent/errorbook/submitCorrect', payload);

export const resolveCorrectStatusText = (status) => {
	const map = { 1: '待订正', 2: '已提交', 3: '已通过', 4: '再订正' };
	return map[Number(status)] || '待订正';
};

export const getNoticeList = (payload) => postJson('/app/hosting/notice/list', payload);

export const getNoticeDetail = (id, roleType = 1) => getT('/app/hosting/notice/detail', { id, roleType });

export const readNotice = (payload) => postJson('/app/hosting/notice/read', payload);

export const logoutApi = () => postJson('/app/hosting/auth/logout', {});

export const refreshTokenApi = (roleType = 1) => postJson(`/app/hosting/auth/refresh?roleType=${roleType}`, {});

export const changePhoneApi = (payload) => postJson('/app/hosting/auth/changePhone', payload);

export const getSupportContact = () => getT('/app/hosting/common/support/contact', {});

export const submitFeedbackApi = (payload) => postJson('/app/hosting/common/feedback/submit', payload);

export const getHomeworkList = (payload) => postJson('/app/hosting/parent/homework/list', payload);

export const getHomeworkDetail = (payload) => postJson('/app/hosting/parent/homework/detail', payload);

export const submitHomework = (payload) => postJson('/app/hosting/parent/homework/submit', payload);

export const getBills = (payload) => postJson('/app/hosting/parent/payment/bills', payload);

export const getRenewPackages = (studentId) => postJson('/app/hosting/parent/payment/renew/packages', {
	studentId
});

export const createSelfRenewBill = (payload) => postJson('/app/hosting/parent/payment/renew/create', payload);

export const getBillDetail = (billId) => postJson('/app/hosting/parent/payment/detail', {
	billId
});

export const createPayment = (payload) => postJson('/app/hosting/payment/create', payload, 'application/json', true, {
	clientType: 1
});

export const queryPaymentResult = (payload) => postJson('/app/hosting/payment/result', payload);

export const getWalletPayEnabled = () => getT('/app/hosting/payment/walletEnabled', {});

export const getMessages = (payload) => postJson('/app/hosting/parent/message/list', payload);

export const markMessageRead = (id) => postJson(`/app/hosting/parent/message/read?messageId=${id}`, {});

export const markAllMessagesRead = () => postJson('/app/hosting/parent/message/readAll', {});

export const getUnreadMessageCount = () => getT('/app/hosting/parent/message/unreadCount', {});

export const getChatSessionPage = (payload = {}) => postJson('/app/hosting/chat/session/page', {
	roleType: payload.roleType || 1,
	keyword: payload.keyword || undefined,
	page: payload.page || 1,
	limit: payload.limit || 20
});

export const getChatSessions = (payload = {}) => getChatSessionPage({
	roleType: 1,
	...payload
});

export const getChatHistory = (payload, roleType = 1) => postJson(`/app/hosting/chat/message/history?roleType=${roleType}`, payload);

export const sendChatMessage = (payload) => {
	const roleType = payload.roleType || 1;
	const body = { ...payload };
	delete body.roleType;
	return postJson(`/app/hosting/chat/message/send?roleType=${roleType}`, body);
};

export const getDict = (type) => postJson('/app/hosting/common/dict', {
	type
}, 'application/json', false);

export const sendVerifyCode = (payload) => postJson('/app/base/verifyCode/sendPhoneCode', payload, 'application/json', false);

export const getOrgSchoolList = (payload = {}) => postJson('/app/hosting/common/org/school/list', payload);

export const getOrgGradeList = (payload) => postJson('/app/hosting/common/org/grade/list', payload);

export const getOrgClassList = (payload) => postJson('/app/hosting/common/org/class/list', payload);

export const recordFile = (payload) => postJson('/app/hosting/common/file/record', payload);

export const getUnreadChatCount = (roleType = 1) => getT('/app/hosting/chat/unread/count', { roleType });

export const getHelpArticleInfo = (payload) => postJson('/app/help/article/info', payload, 'application/json', false);

export const getHelpCategoryList = () => getT('/app/help/category/list', {}, 'application/x-www-form-urlencoded', false);

export const getConfigInfo = (key) => postJson('/app/config/info', {
	key
}, 'application/json', false);

export const getBannerList = (payload = {}) => postJson('/app/base/banner/page', {
	page: payload.page || 1,
	limit: payload.limit || 10,
	classify: payload.classify,
	state: payload.state ?? 1,
	name: payload.name || ''
}, 'application/json', payload.needAuth !== false);

const normalizeAttendanceStatusText = (item = {}) => {
	if (item.attendanceText) {
		return item.attendanceText;
	}
	if (item.studentStatusText) {
		return item.studentStatusText;
	}
	const studentText = getStudentStatusText(item.studentStatus);
	if (studentText) {
		return studentText;
	}
	return '暂无记录';
};

export const normalizeHomeStudent = (item = {}) => ({
	...normalizeStudent(item),
	id: item.studentId || item.id || '',
	attendanceText: normalizeAttendanceStatusText(item),
	statusText: firstText(item.teacherName ? `班主任：${item.teacherName}` : '', '查看出勤明细')
});

export const normalizeStudent = (item = {}) => ({
	id: item.studentId || item.id || item.hostingStudentId || '',
	name: firstText(item.name, item.studentName, '未命名孩子'),
	grade: firstText(item.grade, [item.gradeName, item.className].filter(Boolean).join(' · '), item.gradeName, item.className, '-'),
	group: firstText(item.groupName, item.hostingGroupName, item.schoolName, item.campusName, '-'),
	status: firstText(item.studentStatusText, normalizeAttendanceStatusText(item), item.statusName, '未知'),
	attendance: firstText(item.studentStatusText, normalizeAttendanceStatusText(item), item.attendanceText, item.todayAttendanceText, '暂无记录'),
	tasks: toNumber(item.pendingHomeworkCount ?? item.taskCount),
	points: toNumber(item.points),
	avatar: firstText(item.avatar, item.studentAvatar, '/static/logo.png'),
	sex: toNumber(item.sex),
	studentStatus: toNumber(item.studentStatus, 0),
	classId: item.classId || '',
	className: firstText(item.className, ''),
	gradeId: item.gradeId || '',
	gradeName: firstText(item.gradeName, ''),
	schoolId: item.schoolId || '',
	schoolName: firstText(item.schoolName, ''),
	teacherUserId: item.teacherUserId || '',
	teacherName: firstText(item.teacherName, ''),
	teacherPhone: firstText(item.teacherPhone, ''),
	teachers: Array.isArray(item.teachers)
		? item.teachers.map((teacher) => ({
			userId: teacher.teacherUserId || teacher.userId || '',
			name: firstText(teacher.teacherName, teacher.name, ''),
			phone: firstText(teacher.teacherPhone, teacher.phone, ''),
			isHead: toNumber(teacher.isHead, 0)
		})).filter((teacher) => teacher.userId && teacher.name)
		: [],
	contractExpire: firstText(item.contractExpire, ''),
	needSelectPackage: !!(item.needSelectPackage === true || item.needSelectPackage === 1)
});

export const normalizeStudentDetail = (item = {}) => ({
	id: item.studentId || item.id || '',
	studentId: item.studentId || item.id || '',
	name: firstText(item.name, item.studentName, '未命名孩子'),
	grade: firstText(item.grade, [item.gradeName, item.className].filter(Boolean).join(' · '), item.gradeName, item.className, '-'),
	group: firstText(item.groupName, item.schoolName, item.hostingGroupName, '-'),
	status: firstText(item.studentStatusText, normalizeAttendanceStatusText(item), '未知'),
	studentStatus: toNumber(item.studentStatus, 0),
	leaveTypeText: firstText(item.currentLeaveTypeText, ''),
	leaveTimeText: formatLeaveTimeRange(item.currentLeaveStartTime, item.currentLeaveEndTime),
	leaveStartTime: item.currentLeaveStartTime || '',
	leaveEndTime: item.currentLeaveEndTime || '',
	attendance: firstText(item.studentStatusText, normalizeAttendanceStatusText(item), item.attendanceText, item.todayAttendanceText, '暂无记录'),
	tasks: toNumber(item.pendingHomeworkCount ?? item.taskCount),
	points: toNumber(item.points),
	height: firstText(item.height, item.heightCm, '--'),
	weight: firstText(item.weight, item.weightKg, '--'),
	studentNo: firstText(item.studentNo, item.studentCode, item.schoolRollNo, '--'),
	comment: firstText(item.comment, item.teacherComment, item.remark, '暂无评语'),
	avatar: firstText(item.avatar, item.studentAvatar, '/static/logo.png'),
	sex: toNumber(item.sex),
	birthday: firstText(item.birthday, '--'),
	allergyHistory: firstText(item.allergyHistory, '--'),
	healthNote: firstText(item.healthNote, '--'),
	packageName: firstText(item.packageName, item.contract && item.contract.packageName, '--'),
	contractExpire: firstText(item.contract && item.contract.expireDate, item.contractExpire, '--'),
	contractStart: firstText(item.contract && item.contract.startDate, '--'),
	contractRemainingDays: item.contract && item.contract.remainingDays != null
		? item.contract.remainingDays
		: (item.contractRemainingDays != null ? item.contractRemainingDays : null),
	contractPayAmount: item.contract && item.contract.payAmount != null ? item.contract.payAmount : null,
	contractPackagePrice: item.contract && item.contract.packagePrice != null ? item.contract.packagePrice : null,
	contractStatusText: firstText(item.contract && item.contract.statusText, ''),
	contractDurationDays: item.contract && item.contract.durationDays != null
		? item.contract.durationDays
		: null,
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
	classId: item.classId || '',
	className: firstText(item.className, ''),
	gradeId: item.gradeId || '',
	gradeName: firstText(item.gradeName, ''),
	schoolId: item.schoolId || '',
	schoolName: firstText(item.schoolName, '--'),
	schoolAddress: firstText(item.schoolAddress, item.orgInfo && item.orgInfo.schoolAddress, '--'),
	schoolLongitude: item.schoolLongitude != null ? item.schoolLongitude : (item.orgInfo && item.orgInfo.schoolLongitude),
	schoolLatitude: item.schoolLatitude != null ? item.schoolLatitude : (item.orgInfo && item.orgInfo.schoolLatitude),
	schoolPhone: firstText(item.schoolPhone, item.orgInfo && item.orgInfo.schoolPhone, '--'),
	teacherName: firstText(item.teacherName, ''),
	teacherPhone: firstText(item.teacherPhone, ''),
	guardians: toArray(item.guardians),
	orgInfo: item.orgInfo || null
});

export const normalizeNotice = (item = {}) => ({
	id: item.id || item.noticeId || '',
	title: firstText(item.title, '通知'),
	desc: firstText(item.summary, item.content, item.desc, '暂无内容'),
	content: firstText(item.content, item.desc, ''),
	time: firstText(item.publishTime, item.time, item.createTime, ''),
	read: !!item.read,
	page: `/packageCenter/pages/notice/detail?id=${item.id || item.noticeId || ''}`
});

const HOMEWORK_NOT_SUBMITTED = 10;
const HOMEWORK_SUBMITTED = 11;
const HOMEWORK_REVIEWED = 12;
const HOMEWORK_LATE_SUBMITTED = 13;

export const resolveHomeworkSubmissionStatus = (submissionStatus) => {
	const code = toNumber(submissionStatus, HOMEWORK_NOT_SUBMITTED);
	if (code === HOMEWORK_REVIEWED) {
		return { code, text: '已批改', type: 'info', submitted: true };
	}
	if (code === HOMEWORK_LATE_SUBMITTED) {
		return { code, text: '已补交', type: 'info', submitted: true };
	}
	if (code === HOMEWORK_SUBMITTED) {
		return { code, text: '已提交', type: 'info', submitted: true };
	}
	if (code >= HOMEWORK_SUBMITTED) {
		return { code, text: '已提交', type: 'info', submitted: true };
	}
	return { code, text: '待提交', type: 'warn', submitted: false };
};

export const normalizeHomework = (item = {}, studentId = '', studentName = '') => {
	const submission = resolveHomeworkSubmissionStatus(item.submissionStatus ?? item.submitStatus);
	return {
		id: item.id || item.homeworkId || '',
		studentId: studentId || item.studentId || '',
		studentName: firstText(studentName, item.studentName, ''),
		subject: firstText(item.subject, item.subjectName, '综合'),
		title: firstText(item.title, '未命名作业'),
		deadline: firstText(item.deadline, item.deadlineTime, item.endTime, '-'),
		status: firstText(item.submitStatusText, submission.text, '待提交'),
		statusType: submission.type,
		submissionStatus: submission.code,
		submitted: submission.submitted,
		desc: firstText(item.description, item.content, item.requirement, item.desc, '暂无作业说明'),
		page: `/pages/homework/detail?homeworkId=${item.id || item.homeworkId || ''}&studentId=${studentId || item.studentId || ''}`
	};
};

export const normalizeBill = (item = {}) => ({
	id: item.id || item.billId || '',
	title: firstText(item.title, item.billTitle, item.billName, '托管账单'),
	time: formatDateTimeFull(item.payTime) || firstText(item.payTime, item.billTime, item.createTime, ''),
	amount: toNumber(item.amount, 0),
	actualAmount: toNumber(item.actualAmount, 0),
	discountAmount: toNumber(item.discountAmount, 0),
	status: toNumber(item.status),
	statusText: firstText(item.statusText, item.payStatusText, ''),
	/** 服务周期：yyyy-MM-dd ~ yyyy-MM-dd，不用创建时间冒充 */
	billPeriod: formatServicePeriod(item.billPeriod) || '',
	/** 账单日期（创建时间） */
	billDate: formatDate(item.billDate || item.createTime) || firstText(item.billDate, item.createTime, ''),
	deadlineTime: firstText(item.deadline, item.deadlineTime, item.expireTime, ''),
	studentName: firstText(item.studentName, ''),
	schoolName: firstText(item.schoolName, ''),
	institutionName: firstText(item.institutionName, item.orgName, ''),
	feeType: firstText(item.feeType, ''),
	billNo: firstText(item.billNo, ''),
	payChannel: (() => {
		const channel = firstText(item.payChannel, '');
		if (channel === 'wallet' || channel === 'balance') {
			return '零钱';
		}
		if (channel === 'wx' || channel === 'wechat') {
			return '微信支付';
		}
		if (channel === 'ali' || channel === 'alipay') {
			return '支付宝';
		}
		return channel;
	})(),
	items: toArray(item.items).map((detail, index) => ({
		id: detail.id || index,
		label: firstText(detail.itemName, detail.name, detail.label, `费用${index + 1}`),
		amount: toNumber(detail.amount),
		actualAmount: toNumber(detail.actualAmount, 0),
		discountAmount: toNumber(detail.discountAmount, 0)
	}))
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

export const buildHomeLatestNotices = (data = {}) => {
	const latest = data.latestMessage;
	if (latest && (latest.title || latest.content)) {
		const item = normalizeMessage(latest);
		return [{
			...item,
			source: 'message',
			page: '/packageCenter/pages/message/list'
		}];
	}
	return (data.notices || []).map((notice) => ({
		...normalizeNotice(notice),
		source: 'notice'
	}));
};

const leaveTypeTextMap = {
	1: '事假',
	2: '病假',
	3: '其他'
};

const leaveStatusTextMap = {
	1: '待审批',
	2: '已通过',
	3: '已拒绝',
	4: '已撤销'
};

export const normalizeLeaveDetail = (item = {}) => ({
	id: item.id || item.leaveId || '',
	studentId: item.studentId || '',
	studentName: firstText(item.studentName, '--'),
	studentNo: firstText(item.studentNo, '--'),
	avatar: firstText(item.avatar, '/static/logo.png'),
	className: firstText(item.className, '--'),
	leaveType: firstText(leaveTypeTextMap[toNumber(item.leaveType)], item.leaveType, '--'),
	startTime: firstText(item.startTime, '--'),
	endTime: firstText(item.endTime, '--'),
	reason: firstText(item.reason, '--'),
	attachmentUrls: splitTextList(item.attachmentUrls),
	status: toNumber(item.status),
	statusText: firstText(leaveStatusTextMap[toNumber(item.status)], item.statusText, item.status, '--'),
	approveRemark: firstText(item.approveRemark, '--'),
	approveTime: firstText(item.approveTime, '--')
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
		targetName: firstText(item.targetName, item.teacherName, item.parentName, '会话'),
		targetAvatar: firstText(item.targetAvatar, '/static/logo.png'),
		lastMessage: firstText(item.lastMessage, '暂无消息'),
		lastMessageTime: firstText(item.lastMessageTime, ''),
		unreadCount: toNumber(item.unreadCount),
		studentId: item.studentId || '',
		studentName: firstText(item.studentName, ''),
		studentNames,
		studentNamesText,
		teacherUserId: item.teacherUserId || item.targetUserId || '',
		parentUserId: item.parentUserId || ''
	};
};

export const normalizeChatMessage = (item = {}, currentRole = 1) => {
	const msgType = Number(item.msgType || 1);
	const fileUrl = item.fileUrl || '';
	const isImage = msgType === 2 && fileUrl;
	const isFile = msgType === 3 && fileUrl;
	const isVoice = msgType === 4 && fileUrl;
	// 稳定 id：避免 Date.now() 导致轮询时整表 key 变化闪烁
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
		role: Number(item.senderRole || item.roleType) === currentRole ? 'parent' : 'teacher',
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

export const normalizeAttendanceMonth = (data) => {
	const days = toArray(data && (data.days || data.records || data.dateList || data)).map((item) => {
		if (typeof item === 'number') {
			return item;
		}
		const studentStatus = toNumber(item.studentStatus, 0);
		const isAttendanceDay = [21, 22, 50].includes(studentStatus);
		if (!isAttendanceDay) {
			return 0;
		}
		const dateText = firstText(item.date, item.attendanceDate, '');
		if (dateText) {
			return toNumber(dateText.split('-').pop());
		}
		return toNumber(item.day);
	}).filter(Boolean);
	return Array.from(new Set(days));
};

export const normalizeAttendanceDetail = (item = {}) => {
	const timeline = [];
	const inTime = firstText(item.inSchoolTime, item.checkInTime, item.arriveTime);
	const outTime = firstText(item.outSchoolTime, item.checkOutTime, item.leaveTime);
	const studentStatus = toNumber(item.studentStatus, 0);
	const studentStatusText = firstText(item.studentStatusText, getStudentStatusText(studentStatus));
	const displayStatusText = firstText(studentStatusText, '暂无记录');
	const teacherText = firstText(item.confirmTeacherName, item.teacherName, '');
	const remarkText = firstText(item.remark, item.healthNote, '');
	if (inTime) {
		timeline.push({
			id: 1,
			type: 'in',
			title: displayStatusText,
			time: inTime,
			status: displayStatusText,
			desc: remarkText,
			teacher: teacherText
		});
	}
	if (outTime) {
		timeline.push({
			id: 2,
			type: 'out',
			title: '已离校',
			time: outTime,
			status: '已离校',
			desc: remarkText,
			teacher: teacherText
		});
	}
	if (!timeline.length) {
		timeline.push({
			id: 1,
			type: studentStatus === 40 ? 'out' : 'in',
			title: displayStatusText,
			time: firstText(item.attendanceDate, '--'),
			status: displayStatusText,
			desc: remarkText,
			teacher: teacherText
		});
	}
	if (inTime && !outTime && [21, 50].includes(studentStatus)) {
		timeline.push({
			id: 2,
			type: 'out',
			title: studentStatus === 50 ? '超时待接' : '待签退',
			time: '待签退',
			status: studentStatus === 50 ? '超时待接' : '等待老师确认放学...',
			desc: remarkText,
			teacher: teacherText
		});
	}
	return timeline;
};

export const normalizeDictItem = (item = {}) => ({
	code: item.code || item.dictCode || '',
	value: item.value || item.dictValue || item.label || '',
	orderNum: item.orderNum || item.sort || 0
});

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
			// fall through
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
