import config from './config.js';

export const FEEDBACK_STORAGE_KEY = 'hosting-teacher:feedbackRecords';
export const CHANGE_PHONE_STORAGE_KEY = 'hosting-teacher:changePhoneRequests';

export const feedbackTypes = ['产品建议', '功能异常', '体验问题', '合作咨询'];

export const helpSections = [{
	id: 'login',
	title: '账号与登录',
	desc: '登录异常、验证码、密码找回相关问题',
	items: [{
		q: '收不到验证码怎么办？',
		a: '请先确认手机号是否为教师账号，并检查短信拦截设置；若多次失败，可联系机构管理员核对手机号是否已登记。'
	}, {
		q: '忘记密码如何处理？',
		a: '进入“修改密码”页，使用已登记手机号和验证码即可重新设置登录密码。'
	}]
}, {
	id: 'business',
	title: '业务操作',
	desc: '考勤、接送、作业、消息等核心场景说明',
	items: [{
		q: '退出登录后为什么页面还在当前页？',
		a: '当前版本为了防止误触，会停留在原页面并切换成未登录状态；重新登录后会自动刷新最新业务数据。'
	}, {
		q: '个人资料修改后何时生效？',
		a: '姓名和头像保存成功后会立即调用个人信息接口刷新页面，工作台和“我的”页下次展示将同步为最新数据。'
	}]
}, {
	id: 'service',
	title: '服务与支持',
	desc: '联系客服、意见反馈、功能协助说明',
	items: [{
		q: '如何联系客服？',
		a: '可在“联系客服”页通过电话、微信或邮箱联系运营支持，也可以先提交意见反馈，方便我们跟进处理。'
	}, {
		q: '如何更换绑定手机号？',
		a: '进入“更换关联手机”页，输入新手机号并完成短信验证后即可提交换绑。'
	}]
}];

export const contactInfo = {
	phone: '400-800-1234',
	wechat: 'hosting_teacher_support',
	email: 'support@hosting-teacher.com',
	serviceTime: '工作日 09:00-18:30',
	address: '西安市高新区软件新城创新中心 A 座 8 层'
};

export const shareConfig = {
	title: '托管教师端工作台',
	desc: '一站式处理考勤、接送、作业批改与家校沟通。',
	link: `${config.APIHOST.replace(/\/sqx_fast$/, '')}/download/hosting-teacher`,
	path: '/pages/login/login',
	highlights: ['考勤与接送联动', '作业批改一站处理', '家校消息统一沟通']
};

const readList = (key) => {
	const value = uni.getStorageSync(key);
	return Array.isArray(value) ? value : [];
};

export const getFeedbackRecords = () => readList(FEEDBACK_STORAGE_KEY);

export const saveFeedbackRecord = (payload) => {
	const list = readList(FEEDBACK_STORAGE_KEY);
	list.unshift({
		id: Date.now(),
		createTime: new Date().toLocaleString('zh-CN', { hour12: false }),
		...payload
	});
	uni.setStorageSync(FEEDBACK_STORAGE_KEY, list.slice(0, 20));
	return list[0];
};

export const saveChangePhoneRequest = (payload) => {
	const list = readList(CHANGE_PHONE_STORAGE_KEY);
	list.unshift({
		id: Date.now(),
		createTime: new Date().toLocaleString('zh-CN', { hour12: false }),
		status: '待人工处理',
		...payload
	});
	uni.setStorageSync(CHANGE_PHONE_STORAGE_KEY, list.slice(0, 20));
	return list[0];
};
