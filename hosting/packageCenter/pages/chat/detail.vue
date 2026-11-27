<template>
	<view class="chat-page">
		<parent-nav :title="sessionInfo.targetName || '老师'" subtitle="在线"
			:avatar="sessionInfo.targetAvatar || '/static/logo.png'" background="#ffffff" subtitleColor="#20b58f"
			:rightActions="[{ name: 'more', icon: 'more-dot-fill' }]" @action="handleNavAction" />

		<scroll-view class="chat-timeline" scroll-y scroll-with-animation
			:scroll-into-view="scrollAnchor" :style="timelineStyle">
			<template v-if="chatMessages.length">
				<template v-for="(item, index) in chatMessages" :key="item.id">
					<view v-if="shouldShowMsgTime(item, index)" class="msg-time-divider">
						<text>{{ formatMsgTime(item.time) }}</text>
					</view>
					<view :id="`msg-${item.id}`" class="bubble-row" :class="item.role">
						<image v-if="item.role === 'teacher'" class="bubble-avatar" :src="sessionInfo.targetAvatar || '/static/logo.png'" mode="aspectFill" />
						<view class="bubble-content" :class="item.role">
							<image v-if="item.imageUrl" class="bubble-image" :src="item.imageUrl" mode="widthFix" @click="previewImage(item.imageUrl)" />
							<view v-else-if="item.voiceUrl" class="bubble-voice" @click="playVoice(item.voiceUrl)">
								<up-icon name="mic" size="18" color="#6aa8ff" />
								<text>{{ item.voiceDuration || '语音消息' }}</text>
							</view>
							<view v-else-if="item.fileUrl" class="bubble-file" @click="openFile(item)">
								<up-icon name="file-text" size="20" color="#6aa8ff" />
								<text>{{ item.fileName || '查看文件' }}</text>
							</view>
							<text v-else class="bubble-text">{{ item.content || '' }}</text>
						</view>
						<image v-if="item.role === 'parent'" class="parent-avatar" :src="selfAvatar || '/static/logo.png'" mode="aspectFill" />
					</view>
				</template>
				<view id="chat-bottom-anchor" class="chat-bottom-anchor"></view>
			</template>
			<view v-else class="chat-empty-inline">
				<app-empty text="还没有聊天记录，发条消息开始沟通吧" top="120rpx" />
			</view>
		</scroll-view>

		<view class="quick-actions" :style="quickActionsStyle">
			<view class="action-chip" @click="appendQuickText('辛苦老师了')">辛苦老师了</view>
			<view class="action-chip" @click="appendQuickText('我马上跟进')">我马上跟进</view>
			<view class="action-chip" @click="appendQuickText('收到，谢谢老师')">收到，谢谢老师</view>
		</view>

		<view class="composer-shell" :style="composerShellStyle">
			<view class="composer">
				<view class="tool-btn paperclip-btn" @click="recordVoice">
					<image src="/packageCenter/static/chat/voice .png" mode=""></image>
				</view>
				<view class="composer-input">
					<input v-model="draft" class="composer-field" type="text" maxlength="200" cursor-spacing="18"
						confirm-type="send" placeholder="发消息..." @confirm="sendMessage" />
				</view>
				<view class="send-btn" :class="{ disabled: !draft.trim() }" @click="sendMessage">
					<image src="/packageCenter/static/chat/send.png" mode=""></image>
				</view>
			</view>

			<view class="composer-actions">
				<view class="action-round" @click="chooseChatImage(['album'])">
					<image src="/packageCenter/static/chat/photo.png" mode=""></image>
				</view>
				<view class="action-round" @click="chooseChatImage(['camera'])">
					<image src="/packageCenter/static/chat/camera.png" mode=""></image>
				</view>
				<view class="action-round" @click="chooseChatFile">
					<image src="/packageCenter/static/chat/work.png" mode=""></image>
				</view>
				<view class="action-round" :class="{ active: showEmojiPanel }" @click="toggleEmojiPanel">
					<image src="/packageCenter/static/chat/emojo.png" mode=""></image>
				</view>
			</view>
			<view v-if="showEmojiPanel" class="emoji-panel">
				<view v-for="item in emojiList" :key="item" class="emoji-item" @click="insertEmoji(item)">{{ item }}</view>
			</view>
		</view>
		<login-required-popup />
	</view>
</template>

<script setup>
	import {
		getCurrentInstance,
		nextTick,
		ref
	} from 'vue';
	import {
		onLoad,
		onUnload
	} from '@dcloudio/uni-app';
	import { hasLogin, requireLogin } from '@/common/auth.js';
	import { chooseAndUploadChatFile, chooseAndUploadChatImage, sendFileChatMessage, sendImageChatMessage, sendVoiceChatMessage, uploadChatFile } from '@/common/chatHelper.js';
	import { connectHostingChatWs, disconnectHostingChatWs } from '@/common/hostingChatWs.js';
	import {
		getChatSessions,
		getErrorMessage,
		getRoleProfile,
		getSelectedStudentId,
		isSuccess,
		normalizeChatMessage,
		normalizeChatSession,
		unwrapPageRecords,
		decodeRouteParam
	} from '@/common/hostingApi.js';
	import { refreshParentTabBadges } from '@/common/tabBadge.js';
	import { getSafeAreaBottom } from '@/common/safeArea.js';
	import { formatDateTime, parseTimestamp } from '@/common/dateUtil.js';

	const { proxy } = getCurrentInstance();

	const MSG_TIME_GAP_MS = 15 * 60 * 1000;

	const draft = ref('');
	const chatMessages = ref([]);
	const scrollAnchor = ref('chat-bottom-anchor');
	const recording = ref(false);
	const showEmojiPanel = ref(false);
	const selfAvatar = ref(uni.getStorageSync('avatar') || '/static/logo.png');
	/** 仅 MP/App 注入，H5 保持原 CSS calc(100vh-…) */
	const timelineStyle = ref({});
	const emptyShellStyle = ref({});
	const composerShellStyle = ref({});
	const quickActionsStyle = ref({});
	const emojiList = ['😀', '😁', '😂', '🤣', '😊', '😍', '🥰', '😘', '😜', '🤗', '🤔', '😴', '😢', '😭', '😤', '👍', '👎', '👏', '🙏', '💪', '🎉', '❤️', '⭐', '✅', '❎', '🆗', '📌', '📝', '📚', '🏫'];
	let voiceRecorder = null;
	let voicePlayer = null;
	let historyPollTimer = null;
	let historyLoading = false;
	const sessionInfo = ref({
		sessionId: '',
		targetName: '',
		studentId: getSelectedStudentId(),
		studentName: '',
		teacherUserId: ''
	});

	const formatMsgTime = (time) => {
		if (!time || time === '刚刚') {
			return '刚刚';
		}
		return formatDateTime(time) || time;
	};

	const shouldShowMsgTime = (item, index) => {
		if (!item?.time || item.time === '刚刚') {
			return index === 0;
		}
		if (index === 0) {
			return true;
		}
		const prev = chatMessages.value[index - 1];
		const currTs = parseTimestamp(item.time);
		const prevTs = parseTimestamp(prev?.time);
		if (currTs == null || prevTs == null) {
			return false;
		}
		return currTs - prevTs >= MSG_TIME_GAP_MS;
	};

	const scrollToBottom = (force = false) => {
		if (!force && !chatMessages.value.length) {
			return;
		}
		nextTick(() => {
			scrollAnchor.value = 'chat-bottom-anchor';
		});
	};

	const messageFingerprint = (list = []) => list.map((item) => String(item.id)).join(',');

	const loadHistory = async (silent = false) => {
		if (!hasLogin()) {
			return;
		}
		if (!sessionInfo.value.sessionId || historyLoading) {
			return;
		}
		historyLoading = true;
		try {
			const res = await proxy.$http.postJson('/app/hosting/chat/message/history?roleType=1', {
				sessionId: sessionInfo.value.sessionId,
				page: 1,
				limit: 50
			});
			if (!isSuccess(res)) {
				if (!silent) {
					uni.showToast({ title: getErrorMessage(res), icon: 'none' });
				}
				return;
			}
			const records = res.data && (res.data.records || res.data.list) || [];
			const next = records.map((item) => normalizeChatMessage(item)).reverse();
			const prevIds = messageFingerprint(chatMessages.value);
			const nextIds = messageFingerprint(next);
			if (prevIds === nextIds) {
				return;
			}
			const prevLastId = chatMessages.value.length
				? String(chatMessages.value[chatMessages.value.length - 1].id)
				: '';
			const nextLastId = next.length ? String(next[next.length - 1].id) : '';
			const shouldScroll = !silent || nextLastId !== prevLastId || next.length > chatMessages.value.length;
			chatMessages.value = next;
			if (shouldScroll) {
				scrollToBottom(true);
			}
			if (!silent) {
				refreshParentTabBadges();
			}
		} catch (error) {
			if (!silent) {
				uni.showToast({ title: '历史消息加载失败', icon: 'none' });
			}
		} finally {
			historyLoading = false;
		}
	};

	const loadSelfAvatar = async () => {
		try {
			const res = await getRoleProfile();
			if (isSuccess(res) && (res.data?.avatar || res.data?.avatarUrl)) {
				const avatar = res.data.avatar || res.data.avatarUrl;
				selfAvatar.value = avatar;
				uni.setStorageSync('avatar', avatar);
			}
		} catch (error) {
			// ignore
		}
	};

	const startHistoryPoll = () => {
		stopHistoryPoll();
		// WS 为主，轮询仅兜底；30s 降低请求压力
		historyPollTimer = setInterval(() => {
			loadHistory(true);
		}, 30000);
	};

	const stopHistoryPoll = () => {
		if (historyPollTimer) {
			clearInterval(historyPollTimer);
			historyPollTimer = null;
		}
	};

	const loadSession = async (options = {}) => {
		if (!requireLogin()) {
			return;
		}
		const decode = decodeRouteParam;
		if (options.sessionId) {
			sessionInfo.value = {
				...sessionInfo.value,
				sessionId: options.sessionId,
				targetName: decode(options.targetName) || sessionInfo.value.targetName || '老师',
				studentId: options.studentId || sessionInfo.value.studentId,
				studentName: decode(options.studentName) || sessionInfo.value.studentName,
				teacherUserId: options.teacherUserId || sessionInfo.value.teacherUserId
			};
			try {
				const res = await getChatSessions({ page: 1, limit: 50 });
				if (isSuccess(res)) {
					const matched = unwrapPageRecords(res.data)
						.map(normalizeChatSession)
						.find((item) => String(item.sessionId) === String(options.sessionId));
					if (matched) {
						sessionInfo.value = {
							...sessionInfo.value,
							...matched,
							targetName: matched.targetName || sessionInfo.value.targetName,
							studentName: matched.studentName || sessionInfo.value.studentName,
							teacherUserId: matched.teacherUserId || sessionInfo.value.teacherUserId
						};
					}
				}
			} catch (error) {
				// 会话补齐失败不阻断历史加载
			}
			await loadHistory();
			startHistoryPoll();
			return;
		}
		if (options.teacherUserId || options.studentId) {
			sessionInfo.value = {
				...sessionInfo.value,
				sessionId: '',
				targetName: decode(options.targetName) || '老师',
				studentId: options.studentId || getSelectedStudentId() || '',
				studentName: decode(options.studentName) || '',
				teacherUserId: options.teacherUserId || ''
			};
			try {
				const res = await getChatSessions({ page: 1, limit: 50 });
				if (isSuccess(res)) {
					const sessions = unwrapPageRecords(res.data).map(normalizeChatSession);
					// 同一老师只一条会话；不再按学员拆分匹配
					const matched = options.teacherUserId
						? sessions.find((item) => String(item.teacherUserId) === String(options.teacherUserId))
						: sessions[0];
					if (matched) {
						sessionInfo.value = {
							...sessionInfo.value,
							...matched,
							targetName: matched.targetName || sessionInfo.value.targetName,
							studentName: matched.studentName || sessionInfo.value.studentName,
							teacherUserId: matched.teacherUserId || sessionInfo.value.teacherUserId
						};
						await loadHistory();
						startHistoryPoll();
					}
				}
			} catch (error) {
				uni.showToast({ title: '会话加载失败', icon: 'none' });
			}
			return;
		}
		try {
			const res = await getChatSessions({ page: 1, limit: 50 });
			if (!isSuccess(res)) {
				uni.showToast({ title: getErrorMessage(res), icon: 'none' });
				return;
			}
			const sessions = unwrapPageRecords(res.data).map(normalizeChatSession);
			if (!sessions.length) {
				return;
			}
			const matched = options.teacherUserId
				? sessions.find((item) => String(item.teacherUserId) === String(options.teacherUserId))
				: sessions[0];
			sessionInfo.value = {
				...matched,
				studentName: matched.studentName || ''
			};
			await loadHistory();
			startHistoryPoll();
		} catch (error) {
			uni.showToast({ title: '会话加载失败', icon: 'none' });
		}
	};

	const handleNavAction = (name) => {
		if (name === 'more') {
			showTeacherCard();
		}
	};
	const showTeacherCard = () => {
		const related = sessionInfo.value.studentNamesText || sessionInfo.value.studentName || '';
		uni.showModal({
			title: sessionInfo.value.targetName || '老师信息',
			content: related ? `关联学员：${related}` : '当前暂无更多老师信息',
			showCancel: false
		});
	};
	const appendQuickText = (text) => {
		draft.value = draft.value ? `${draft.value}${draft.value.endsWith(' ') ? '' : ' '}${text}` : text;
	};

	const toggleEmojiPanel = () => {
		showEmojiPanel.value = !showEmojiPanel.value;
	};

	const insertEmoji = (emoji) => {
		draft.value = `${draft.value || ''}${emoji}`;
	};

	const appendChatMessage = (data = {}) => {
		if (data.sessionId) {
			sessionInfo.value.sessionId = data.sessionId;
		}
		const normalized = normalizeChatMessage(data, 1);
		if (normalized.id && chatMessages.value.some((item) => String(item.id) === String(normalized.id))) {
			return;
		}
		chatMessages.value = [...chatMessages.value, normalized];
		scrollToBottom();
	};

	const handleWsMessage = (payload = {}) => {
		if (!payload || !payload.id) {
			return;
		}
		if (sessionInfo.value.sessionId && payload.sessionId && String(payload.sessionId) !== String(sessionInfo.value.sessionId)) {
			return;
		}
		if (Number(payload.senderRole) === 1) {
			return;
		}
		appendChatMessage(payload);
	};

	const previewImage = (url) => {
		if (!url) return;
		uni.previewImage({ urls: [url], current: url });
	};

	const playVoice = (url) => {
		if (!url) {
			return;
		}
		if (!voicePlayer) {
			voicePlayer = uni.createInnerAudioContext();
		}
		voicePlayer.stop();
		voicePlayer.src = url;
		voicePlayer.play();
	};

	const recordVoice = async () => {
		if (!requireLogin()) {
			return;
		}
		if (!voiceRecorder) {
			voiceRecorder = uni.getRecorderManager();
			voiceRecorder.onStop(async (result) => {
				recording.value = false;
				if (!result.tempFilePath) {
					return;
				}
				try {
					uni.showLoading({ title: '发送中...' });
					const fileUrl = await uploadChatFile(result.tempFilePath, 'chat_voice', proxy.$http);
					const durationSec = Math.max(1, Math.round((result.duration || 0) / 1000));
					const data = await sendVoiceChatMessage({
						sessionInfo: sessionInfo.value,
						roleType: 1,
						fileUrl,
						durationSec,
						http: proxy.$http
					});
					appendChatMessage(data);
				} catch (error) {
					uni.showToast({ title: error?.message || '语音发送失败', icon: 'none' });
				} finally {
					uni.hideLoading();
				}
			});
			voiceRecorder.onError(() => {
				recording.value = false;
				uni.showToast({ title: '录音失败', icon: 'none' });
			});
		}
		if (recording.value) {
			voiceRecorder.stop();
			return;
		}
		recording.value = true;
		voiceRecorder.start({ format: 'mp3', duration: 60000 });
		uni.showToast({ title: '正在录音，再次点击结束', icon: 'none' });
	};

	const openFile = (item) => {
		if (!item.fileUrl) {
			return;
		}
		uni.showLoading({ title: '打开中...' });
		uni.downloadFile({
			url: item.fileUrl,
			success: (res) => {
				uni.openDocument({
					filePath: res.tempFilePath,
					showMenu: true,
					fail: () => uni.showToast({ title: '暂不支持预览该文件', icon: 'none' })
				});
			},
			complete: () => uni.hideLoading()
		});
	};

	const chooseChatFile = async () => {
		if (!requireLogin()) {
			return;
		}
		try {
			uni.showLoading({ title: '发送中...' });
			const { fileUrl, fileName } = await chooseAndUploadChatFile(proxy.$http);
			const data = await sendFileChatMessage({
				sessionInfo: sessionInfo.value,
				roleType: 1,
				fileUrl,
				fileName,
				http: proxy.$http
			});
			appendChatMessage(data);
		} catch (error) {
			if (error?.message !== '已取消选择') {
				uni.showToast({ title: error?.message || '文件发送失败', icon: 'none' });
			}
		} finally {
			uni.hideLoading();
		}
	};

	const chooseChatImage = async (sourceType) => {
		if (!requireLogin()) {
			return;
		}
		try {
			uni.showLoading({ title: '发送中...' });
			const fileUrl = await chooseAndUploadChatImage(sourceType, proxy.$http);
			const data = await sendImageChatMessage({
				sessionInfo: sessionInfo.value,
				roleType: 1,
				fileUrl,
				http: proxy.$http
			});
			appendChatMessage(data);
		} catch (error) {
			if (error?.message !== '已取消选择') {
				uni.showToast({ title: error?.message || '图片发送失败', icon: 'none' });
			}
		} finally {
			uni.hideLoading();
		}
	};

	const sendMessage = async () => {
		if (!requireLogin()) {
			return;
		}
		const content = draft.value.trim();
		if (!content) {
			uni.showToast({
				title: '请输入消息内容',
				icon: 'none'
			});
			return;
		}
		const res = await proxy.$http.postJson('/app/hosting/chat/message/send?roleType=1', {
			sessionId: sessionInfo.value.sessionId || undefined,
			msgType: 1,
			content,
			fileUrl: '',
			teacherUserId: sessionInfo.value.teacherUserId || undefined,
			studentId: sessionInfo.value.studentId || undefined
		});
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		if (res.data && res.data.sessionId) {
			sessionInfo.value.sessionId = res.data.sessionId;
		}
		appendChatMessage(res.data || {
			id: Date.now(),
			senderRole: 1,
			content,
			createTime: '刚刚'
		});
		draft.value = '';
		showEmojiPanel.value = false;
	};

	const applyNativeChatLayout = () => {
		// #ifdef MP || APP-PLUS
		try {
			const sys = uni.getSystemInfoSync() || {};
			const winH = Number(sys.windowHeight) || 0;
			const safeBottom = getSafeAreaBottom();
			const toPx = (rpx) => (typeof uni.upx2px === 'function' ? uni.upx2px(rpx) : (rpx / 750) * (sys.windowWidth || 375));
			if (winH > 0) {
				timelineStyle.value = {
					height: `${Math.max(winH - toPx(184), 200)}px`
				};
				emptyShellStyle.value = {
					height: `${Math.max(winH - toPx(420), 200)}px`
				};
			}
			composerShellStyle.value = {
				paddingBottom: `${toPx(30) + safeBottom}px`
			};
			quickActionsStyle.value = {
				bottom: `${toPx(230) + safeBottom}px`
			};
		} catch (e) {
			// 保持 CSS 兜底
		}
		// #endif
	};

	onLoad((options) => {
		applyNativeChatLayout();
		try {
			connectHostingChatWs(handleWsMessage);
		} catch (error) {
			// WS 不可用时仍可收发 HTTP 消息
		}
		loadSelfAvatar();
		loadSession(options || {});
	});

	onUnload(() => {
		stopHistoryPoll();
		if (recording.value && voiceRecorder) {
			voiceRecorder.stop();
		}
		if (voicePlayer) {
			voicePlayer.destroy();
			voicePlayer = null;
		}
		disconnectHostingChatWs(handleWsMessage);
	});
</script>

<style lang="scss">
	.chat-page {
		padding: 18rpx 0 0;
		background: #f3f6fc;
		overflow: hidden;
	}

	.chat-empty-shell {
		height: calc(100vh - 420rpx);
		margin-top: 118rpx;
	}

	.chat-empty-inline {
		min-height: 480rpx;
		padding-top: 80rpx;
	}

	.chat-user-row,
	.bubble-row,
	.composer,
	.composer-actions {
		display: flex;
		align-items: center;
	}

	.back-btn,
	.more-btn,
	.tool-btn,
	.action-round {
		width: 72rpx;
		height: 72rpx;
		border-radius: 22rpx;
		background: #ffffff;
		box-shadow: 0 12rpx 28rpx rgba(43, 53, 71, 0.06);
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
	}

	.chat-user-row {
		justify-content: flex-start;
		gap: 16rpx;
	}

	.top-avatar {
		width: 72rpx;
		height: 72rpx;
		border-radius: 24rpx;
		background: linear-gradient(135deg, #1bc3c8 0%, #12a6d8 100%);
		flex-shrink: 0;
	}

	.chat-user-main {
		flex: 1;
	}

	.chat-title {
		display: block;
		font-size: 34rpx;
		font-weight: 700;
		color: #273142;
		text-align: left;
	}

	.chat-subtitle {
		display: block;
		margin-top: 6rpx;
		font-size: 22rpx;
		color: #20b58f;
		text-align: left;
	}

	.bubble-avatar {
		width: 84rpx;
		height: 84rpx;
		border-radius: 24rpx;
		margin-left: 20rpx;
	}

	.chat-timeline {
		height: calc(100vh - 184rpx);
		margin-top: 118rpx;
		padding: 34rpx 0 294rpx;
		overflow: hidden;
	}

	.timeline-tip-wrap {
		display: flex;
		justify-content: center;
	}

	.timeline-tip {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		min-width: 212rpx;
		height: 52rpx;
		padding: 0 18rpx;
		border-radius: 999rpx;
		background: rgba(204, 214, 230, 0.48);
		margin-bottom: 26rpx;
		font-size: 22rpx;
		color: #94a0b4;
	}

	.msg-time-divider {
		display: flex;
		justify-content: center;
		margin: 8rpx 0 22rpx;
	}

	.msg-time-divider text {
		padding: 6rpx 18rpx;
		border-radius: 999rpx;
		background: rgba(204, 214, 230, 0.48);
		font-size: 22rpx;
		color: #94a0b4;
	}

	.bubble-row {
		width: 100%;
		gap: 16rpx;
		margin-bottom: 26rpx;
		// padding: 0 24rpx;
		align-items: flex-end;
	}

	.bubble-row.teacher {
		// padding-right: 120rpx;
	}

	.bubble-row.parent {
		justify-content: flex-end;
	}

	.bubble-content {
		flex-shrink: 1;
		max-width: 456rpx;
		padding: 24rpx 26rpx;
		border-radius: 30rpx;
	}

	.bubble-content.teacher {
		background: #ffffff;
		border-bottom-left-radius: 10rpx;
		box-shadow: 0 10rpx 28rpx rgba(43, 53, 71, 0.05);
	}

	.bubble-content.parent {
		background: linear-gradient(135deg, #ff9d53 0%, #ff7f3b 100%);
		border-bottom-right-radius: 10rpx;
		box-shadow: 0 12rpx 28rpx rgba(255, 141, 70, 0.16);
	}

	.bubble-text {
		display: block;
		font-size: 28rpx;
		line-height: 1.7;
		color: #273142;
		word-break: break-all;
		overflow-wrap: anywhere;
	}

	.bubble-image {
		display: block;
		max-width: 360rpx;
		border-radius: 20rpx;
	}

	.bubble-voice,
	.bubble-file {
		display: inline-flex;
		align-items: center;
		gap: 10rpx;
		padding: 16rpx 22rpx;
		border-radius: 20rpx;
		background: rgba(106, 168, 255, 0.12);
		font-size: 26rpx;
		color: #4b7fd6;
	}

	.bubble-content.parent .bubble-voice,
	.bubble-content.parent .bubble-file {
		background: rgba(255, 255, 255, 0.18);
		color: #ffffff;
	}

	.bubble-content.parent .bubble-text {
		color: #ffffff;
	}

	.parent-avatar {
		width: 84rpx;
		height: 84rpx;
		border-radius: 24rpx;
		margin-right: 20rpx;
	}

	.chat-bottom-anchor {
		height: 2rpx;
	}

	.quick-actions {
		position: fixed;
		left: 24rpx;
		right: 24rpx;
		bottom: 230rpx;
		display: flex;
		gap: 14rpx;
		overflow-x: auto;
		padding-bottom: 12rpx;
	}

	.action-chip {
		padding: 14rpx 24rpx;
		border-radius: 999rpx;
		background: rgba(255, 244, 235, 0.92);
		border: 2rpx solid rgba(255, 157, 83, 0.14);
		white-space: nowrap;
		font-size: 24rpx;
		color: #ff8d46;
	}

	.composer-shell {
		position: fixed;
		left: 0;
		right: 0;
		bottom: 0;
		padding: 26rpx 24rpx calc(30rpx + constant(safe-area-inset-bottom));
		padding: 26rpx 24rpx calc(30rpx + env(safe-area-inset-bottom));
		background: rgba(255, 255, 255, 0.98);
		box-shadow: 0 -12rpx 32rpx rgba(43, 53, 71, 0.06);
		border-top-left-radius: 32rpx;
		border-top-right-radius: 32rpx;
	}

	.composer {
		gap: 16rpx;
		padding: 0;
		margin-bottom: 26rpx;
	}

	.paperclip-btn {
		background: #f4f6fb;
		box-shadow: none;

		image {
			width: 100%;
			height: 100%;
		}
	}

	.composer-input {
		flex: 1;
		height: 76rpx;
		padding: 0 28rpx;
		border-radius: 999rpx;
		background: #f4f6fb;
		border: 2rpx solid #edf1f7;
		display: flex;
		align-items: center;
	}

	.composer-field {
		width: 100%;
		font-size: 28rpx;
		color: #273142;
		background: transparent;
	}

	.composer-actions {
		justify-content: space-between;
		padding: 0 22rpx;
	}

	.send-btn {
		width: 76rpx;
		height: 76rpx;
		border-radius: 26rpx;
		// background: linear-gradient(135deg, #ff9d53 0%, #ff7f3b 100%);
		display: flex;
		align-items: center;
		justify-content: center;

		image {
			width: 100%;
			height: 100%;
		}
	}

	.send-btn.disabled {
		opacity: 0.46;
	}

	.action-round {
		box-shadow: none;
		background: #ffffff;
		width: 76rpx;
		height: 76rpx;
		border-radius: 24rpx;

		image {
			width: 100%;
			height: 100%;
		}
	}

	.action-round.active {
		background: #fff4eb;
	}

	.emoji-panel {
		display: flex;
		flex-wrap: wrap;
		gap: 12rpx;
		margin-top: 18rpx;
		padding: 18rpx 16rpx;
		border-radius: 24rpx;
		background: #f7f9fc;
	}

	.emoji-item {
		width: 72rpx;
		height: 72rpx;
		border-radius: 18rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 40rpx;
		background: #ffffff;
	}
</style>
