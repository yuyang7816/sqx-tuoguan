import config from './config.js';
import { getErrorMessage, isSuccess } from './teacherHostingApi.js';

const resolveUploadUrl = (data) => {
	if (!data) {
		return '';
	}
	if (typeof data === 'string') {
		return data.replace(/\\/g, '/').trim();
	}
	return (data.fileUrl || data.url || data.src || data.fullPath || data.path || '').replace(/\\/g, '/').trim();
};

export const uploadChatFile = (filePath, bizType = 'chat_image', http) => new Promise((resolve, reject) => {
	uni.uploadFile({
		url: `${config.APIHOST}/file/upload`,
		filePath,
		name: 'file',
		header: {
			token: uni.getStorageSync('token') || ''
		},
		success: async (res) => {
			let data;
			try {
				data = JSON.parse(res.data || '{}');
			} catch (error) {
				reject(new Error('上传响应解析失败'));
				return;
			}
			if (!isSuccess(data)) {
				reject(new Error(getErrorMessage(data, '文件上传失败')));
				return;
			}
			const fileUrl = resolveUploadUrl(data.data);
			if (!fileUrl) {
				reject(new Error('未获取到文件地址'));
				return;
			}
			if (http) {
				try {
					await http.postJson('/app/hosting/common/file/record', {
						bizType,
						fileName: filePath.split('/').pop() || `chat_${Date.now()}`,
						fileUrl,
						fileType: bizType.includes('image') ? 'image/jpeg' : 'application/octet-stream',
						fileSize: 0
					});
				} catch (error) {}
			}
			resolve(fileUrl);
		},
		fail: () => reject(new Error('文件上传失败'))
	});
});

export const chooseAndUploadChatImage = (sourceType = ['album'], http) => new Promise((resolve, reject) => {
	uni.chooseImage({
		count: 1,
		sizeType: ['compressed'],
		sourceType,
		success: async (res) => {
			const filePath = (res.tempFilePaths || [])[0];
			if (!filePath) {
				reject(new Error('未选择图片'));
				return;
			}
			try {
				const fileUrl = await uploadChatFile(filePath, 'chat_image', http);
				resolve(fileUrl);
			} catch (error) {
				reject(error);
			}
		},
		fail: () => reject(new Error('已取消选择'))
	});
});

export const sendImageChatMessage = async ({
	sessionInfo = {},
	roleType = 2,
	fileUrl,
	content = '',
	http
}) => {
	if (!http) {
		throw new Error('http 未初始化');
	}
	const body = {
		sessionId: sessionInfo.sessionId || undefined,
		msgType: 2,
		content: content || '[图片]',
		fileUrl,
		teacherUserId: sessionInfo.teacherUserId || undefined,
		parentUserId: sessionInfo.parentUserId || undefined,
		studentId: sessionInfo.studentId || undefined
	};
	const res = await http.postJson(`/app/hosting/chat/message/send?roleType=${roleType}`, body);
	if (!isSuccess(res)) {
		throw new Error(getErrorMessage(res, '发送失败'));
	}
	return res.data || {};
};

const resolveFileName = (filePath, fallback = '文件') => {
	const name = String(filePath || '').split('/').pop();
	return name || fallback;
};

export const chooseAndUploadChatFile = (http) => new Promise((resolve, reject) => {
	const pickFile = (res) => {
		const file = (res.tempFiles || [])[0];
		const filePath = file?.path || file?.tempFilePath || (res.tempFilePaths || [])[0];
		if (!filePath) {
			reject(new Error('未选择文件'));
			return;
		}
		uploadChatFile(filePath, 'chat_file', http).then((fileUrl) => resolve({
			fileUrl,
			fileName: file?.name || resolveFileName(filePath)
		})).catch(reject);
	};
	if (typeof uni.chooseMessageFile === 'function') {
		uni.chooseMessageFile({
			count: 1,
			type: 'file',
			success: pickFile,
			fail: () => reject(new Error('已取消选择'))
		});
		return;
	}
	if (typeof uni.chooseFile === 'function') {
		uni.chooseFile({
			count: 1,
			success: pickFile,
			fail: () => reject(new Error('已取消选择'))
		});
		return;
	}
	reject(new Error('当前环境不支持选择文件'));
});

export const sendFileChatMessage = async ({
	sessionInfo = {},
	roleType = 2,
	fileUrl,
	fileName = '',
	http
}) => {
	if (!http) {
		throw new Error('http 未初始化');
	}
	const body = {
		sessionId: sessionInfo.sessionId || undefined,
		msgType: 3,
		content: fileName || '[文件]',
		fileUrl,
		teacherUserId: sessionInfo.teacherUserId || undefined,
		parentUserId: sessionInfo.parentUserId || undefined,
		studentId: sessionInfo.studentId || undefined
	};
	const res = await http.postJson(`/app/hosting/chat/message/send?roleType=${roleType}`, body);
	if (!isSuccess(res)) {
		throw new Error(getErrorMessage(res, '发送失败'));
	}
	return res.data || {};
};

export const sendVoiceChatMessage = async ({
	sessionInfo = {},
	roleType = 2,
	fileUrl,
	durationSec = 0,
	http
}) => {
	if (!http) {
		throw new Error('http 未初始化');
	}
	const body = {
		sessionId: sessionInfo.sessionId || undefined,
		msgType: 4,
		content: durationSec > 0 ? `${durationSec}"` : '[语音]',
		fileUrl,
		teacherUserId: sessionInfo.teacherUserId || undefined,
		parentUserId: sessionInfo.parentUserId || undefined,
		studentId: sessionInfo.studentId || undefined
	};
	const res = await http.postJson(`/app/hosting/chat/message/send?roleType=${roleType}`, body);
	if (!isSuccess(res)) {
		throw new Error(getErrorMessage(res, '发送失败'));
	}
	return res.data || {};
};
