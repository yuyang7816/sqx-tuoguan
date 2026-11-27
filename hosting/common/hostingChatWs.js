import config from './config.js';

const WS_BIZ_TYPE = 'hosting_chat';
let socketTask = null;
let pingTimer = null;
let reconnectTimer = null;
const listeners = new Set();
let manualClosed = false;
let connecting = false;

const buildWsUrl = () => {
	const token = uni.getStorageSync('token') || '';
	if (!token) {
		return '';
	}
	const base = (config.WSHOST1 || '').replace(/\/$/, '').trim();
	if (!base || !/^wss?:\/\//i.test(base)) {
		return '';
	}
	return `${base}/ws?token=${encodeURIComponent(token)}`;
};

const clearPing = () => {
	if (pingTimer) {
		clearInterval(pingTimer);
		pingTimer = null;
	}
};

const clearReconnect = () => {
	if (reconnectTimer) {
		clearTimeout(reconnectTimer);
		reconnectTimer = null;
	}
};

const scheduleReconnect = () => {
	if (manualClosed || reconnectTimer || listeners.size === 0) {
		return;
	}
	reconnectTimer = setTimeout(() => {
		reconnectTimer = null;
		if (listeners.size > 0) {
			connectHostingChatWs();
		}
	}, 3000);
};

const unwrapPayload = (data) => {
	if (!data || typeof data !== 'object') {
		return null;
	}
	if (data.bizType === WS_BIZ_TYPE && data.data && typeof data.data === 'object') {
		return { ...data.data, bizType: data.bizType };
	}
	if (data.bizType === WS_BIZ_TYPE || data.sessionId || data.id) {
		return data;
	}
	return null;
};

const handleSocketMessage = (payload = '') => {
	if (!payload) {
		return;
	}
	let data;
	try {
		data = typeof payload === 'string' ? JSON.parse(payload) : payload;
	} catch (error) {
		return;
	}
	if (data && (data.messageType === 'ping' || data.messageType === 'pong')) {
		return;
	}
	const message = unwrapPayload(data);
	if (!message) {
		return;
	}
	listeners.forEach((listener) => {
		try {
			listener(message);
		} catch (error) {
			// ignore listener errors
		}
	});
};

const bindSocketHandlers = (task) => {
	if (!task || typeof task.onOpen !== 'function') {
		return false;
	}
	task.onOpen(() => {
		connecting = false;
		clearPing();
		pingTimer = setInterval(() => {
			if (!socketTask) {
				return;
			}
			try {
				socketTask.send({
					data: JSON.stringify({ messageType: 'ping' })
				});
			} catch (error) {
				// ignore
			}
		}, 25000);
	});
	task.onMessage((event) => {
		handleSocketMessage(event && event.data);
	});
	task.onClose(() => {
		socketTask = null;
		connecting = false;
		clearPing();
		scheduleReconnect();
	});
	task.onError(() => {
		socketTask = null;
		connecting = false;
		clearPing();
		scheduleReconnect();
	});
	return true;
};

export const connectHostingChatWs = (onMessage) => {
	if (typeof onMessage === 'function') {
		listeners.add(onMessage);
	}
	if (socketTask || connecting) {
		return;
	}
	const url = buildWsUrl();
	if (!url) {
		return;
	}
	manualClosed = false;
	connecting = true;
	try {
		const task = uni.connectSocket({
			url,
			complete: () => {}
		});
		if (!bindSocketHandlers(task)) {
			connecting = false;
			socketTask = null;
			scheduleReconnect();
			return;
		}
		socketTask = task;
	} catch (error) {
		connecting = false;
		socketTask = null;
		scheduleReconnect();
	}
};

export const disconnectHostingChatWs = (onMessage) => {
	if (typeof onMessage === 'function') {
		listeners.delete(onMessage);
	}
	if (listeners.size > 0) {
		return;
	}
	manualClosed = true;
	connecting = false;
	clearPing();
	clearReconnect();
	if (socketTask) {
		try {
			socketTask.close({});
		} catch (error) {
			// ignore
		}
		socketTask = null;
	}
};

export const HOSTING_CHAT_WS_BIZ_TYPE = WS_BIZ_TYPE;
