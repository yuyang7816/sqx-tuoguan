<template>
	<view class="chat-tab-page">
		<parent-nav title="家校沟通" :showBack="false" background="#ffffff" />

		<view v-if="sessionList.length" class="session-list">
			<view v-for="item in sessionList" :key="item.id" class="session-card" @click="openSession(item)">
				<view class="session-card__avatar-wrap">
					<image class="session-card__avatar" :src="item.avatar || '/static/logo.png'" mode="aspectFill" />
					<view v-if="item.unread" class="session-card__badge">{{ formatUnread(item.unread) }}</view>
				</view>
				<view class="session-card__main">
					<view class="session-card__head">
						<view class="session-card__title-wrap">
							<text class="session-card__name">{{ item.name || '老师' }}</text>
						</view>
						<text class="session-card__time">{{ item.time || '' }}</text>
					</view>
					<text class="session-card__preview">{{ item.preview || '暂无消息' }}</text>
				</view>
			</view>
		</view>
		<app-empty v-else text="还没有与老师的会话" top="120rpx" />
		<login-required-popup />
	</view>
</template>

<script setup>
import { ref } from 'vue';
import { onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app';
import { hasLogin, requireLogin } from '@/common/auth.js';
import {
	buildPageUrl,
	getChatSessions,
	getErrorMessage,
	isPageFinished,
	isSuccess,
	normalizeChatSession,
	unwrapPageRecords
} from '@/common/hostingApi.js';
import { PAGE_LIMIT, runListRequest } from '@/common/pageList.js';
import { refreshParentTabBadges } from '@/common/tabBadge.js';

const sessionList = ref([]);
const page = ref(1);
const loading = ref(false);
const finished = ref(false);

const formatUnread = (count) => (Number(count) > 99 ? '99+' : String(count));

function mapSession(item) {
	const session = normalizeChatSession(item);
	return {
		id: `chat-${session.sessionId}`,
		sessionId: session.sessionId,
		name: session.targetName || '老师',
		preview: session.lastMessage,
		time: session.lastMessageTime,
		unread: session.unreadCount,
		avatar: session.targetAvatar,
		page: buildPageUrl('/packageCenter/pages/chat/detail', {
			sessionId: session.sessionId,
			studentId: session.studentId || '',
			teacherUserId: session.teacherUserId || '',
			targetName: session.targetName || ''
		})
	};
}

async function loadSessions(reset = false, { showLoading = reset } = {}) {
	if (!hasLogin()) {
		sessionList.value = [];
		finished.value = true;
		refreshParentTabBadges();
		return;
	}
	if (loading.value) return;
	if (!reset && finished.value) return;
	loading.value = true;
	try {
		await runListRequest({
			showLoading,
			runner: async () => {
				if (reset) {
					page.value = 1;
					finished.value = false;
					// 不先清空列表，避免 onShow 闪白
				}
				const res = await getChatSessions({ page: page.value, limit: PAGE_LIMIT });
				if (!isSuccess(res)) {
					uni.showToast({ title: getErrorMessage(res), icon: 'none' });
					return;
				}
				const records = unwrapPageRecords(res.data).map(mapSession);
				sessionList.value = reset ? records : [...sessionList.value, ...records];
				finished.value = isPageFinished(res.data, sessionList.value.length);
				if (!finished.value) {
					page.value += 1;
				}
				refreshParentTabBadges();
			}
		});
	} finally {
		loading.value = false;
	}
}

function openSession(item) {
	if (!requireLogin() || !item.page) {
		return;
	}
	uni.navigateTo({ url: item.page });
}

onShow(() => {
	// 静默刷新：不弹遮罩、不清空旧数据
	loadSessions(true, { showLoading: !sessionList.value.length });
});

onPullDownRefresh(() => {
	loadSessions(true, { showLoading: true });
});

onReachBottom(() => {
	loadSessions(false, { showLoading: false });
});
</script>

<style lang="scss">
.chat-tab-page {
	min-height: 100vh;
	padding: 12rpx 32rpx 40rpx;
	background: #f6f7fb;
	padding-bottom: calc(120rpx + constant(safe-area-inset-bottom));
	padding-bottom: calc(120rpx + env(safe-area-inset-bottom));
	box-sizing: border-box;
}

.session-list {
	display: flex;
	flex-direction: column;
	gap: 20rpx;
}

.session-card {
	display: flex;
	gap: 22rpx;
	padding: 28rpx;
	border-radius: 28rpx;
	background: #ffffff;
	box-shadow: 0 12rpx 28rpx rgba(43, 53, 71, 0.04);
}

.session-card__avatar-wrap {
	position: relative;
	flex-shrink: 0;
}

.session-card__avatar {
	width: 88rpx;
	height: 88rpx;
	border-radius: 24rpx;
	background: #f3f4f6;
}

.session-card__badge {
	position: absolute;
	top: -8rpx;
	right: -8rpx;
	min-width: 32rpx;
	height: 32rpx;
	padding: 0 8rpx;
	border-radius: 999rpx;
	background: #ef4444;
	color: #ffffff;
	font-size: 20rpx;
	line-height: 32rpx;
	text-align: center;
}

.session-card__main {
	flex: 1;
	min-width: 0;
}

.session-card__head {
	display: flex;
	align-items: flex-start;
	justify-content: space-between;
	gap: 16rpx;
}

.session-card__title-wrap {
	display: flex;
	flex-direction: column;
	align-items: flex-start;
	gap: 4rpx;
	min-width: 0;
}

.session-card__student {
	font-size: 22rpx;
	color: #667085;
	overflow: hidden;
	text-overflow: ellipsis;
	white-space: nowrap;
	max-width: 100%;
}

.session-card__name {
	font-size: 30rpx;
	font-weight: 700;
	color: #1f2937;
}

.session-card__time {
	flex-shrink: 0;
	font-size: 22rpx;
	color: #98a2b3;
}

.session-card__preview {
	display: block;
	margin-top: 10rpx;
	overflow: hidden;
	text-overflow: ellipsis;
	white-space: nowrap;
	font-size: 26rpx;
	color: #667085;
}
</style>
