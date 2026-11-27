<template>
	<view class="teacher-page" :style="safeAreaVars">
		<status-bar-spacer />
		<view class="teacher-content teacher-content--tab chat-list-page">
			<view class="page-head safe-header-row">
				<view class="page-title">家校沟通</view>
				<text class="page-head__sub">同一家长只显示一条会话</text>
			</view>

			<view v-if="sessionList.length" class="session-list teacher-card">
				<view v-for="item in sessionList" :key="item.id" class="session-row" @click="openSession(item)">
					<view class="session-row__avatar">
						<up-avatar :src="item.avatar || avatar" size="52" />
						<view v-if="item.unread" class="session-row__badge">{{ formatUnread(item.unread) }}</view>
					</view>
					<view class="session-row__body">
						<view class="session-row__top">
							<text class="session-row__name">{{ item.name || '--' }}</text>
							<text class="session-row__time">{{ item.time || '' }}</text>
						</view>
						<view v-if="item.kids" class="session-row__kids">学员：{{ item.kids }}</view>
						<view class="teacher-desc">{{ item.preview || '暂无消息' }}</view>
					</view>
				</view>
			</view>
			<app-empty v-else text="还没有家长会话，发起沟通后会出现在这里" top="120rpx" />
			<login-required-popup />
		</view>
	</view>
</template>

<script setup>
import { getCurrentInstance, ref } from 'vue';
import { onLoad, onPullDownRefresh, onReachBottom, onShow, onUnload } from '@dcloudio/uni-app';
import { TEACHER_LOGOUT_EVENT, hasLogin, requireLogin } from '@/common/auth.js';
import {
	buildPageUrl,
	getChatSessions,
	getErrorMessage,
	isPageFinished,
	isSuccess,
	normalizeChatSession,
	unwrapPageRecords
} from '@/common/teacherHostingApi';
import { PAGE_LIMIT, runListRequest } from '@/common/pageList.js';
import { refreshTeacherTabBadges } from '@/common/tabBadge.js';
import { getSafeAreaCssVars } from '@/common/safeArea.js';

const { proxy } = getCurrentInstance();
const safeAreaVars = getSafeAreaCssVars({ pagePaddingPx: 16 });
const avatar = '/static/logo.png';
const sessionList = ref([]);
const page = ref(1);
const loading = ref(false);
const finished = ref(false);

const formatUnread = (count) => (Number(count) > 99 ? '99+' : String(count));

function resetState() {
	sessionList.value = [];
	page.value = 1;
	finished.value = false;
}

function mapSession(item) {
	const session = normalizeChatSession(item);
	const kids = session.studentNamesText || session.studentName || '';
	return {
		id: `chat-${session.sessionId}`,
		sessionId: session.sessionId,
		// 同一家长只一条会话；标题用家长名，孩子作副标题
		name: session.targetName || '家长',
		kids,
		preview: session.lastMessage,
		time: session.lastMessageTime,
		unread: session.unreadCount,
		avatar: session.targetAvatar,
		page: buildPageUrl('/packageMessage/pages/chat/index', {
			sessionId: session.sessionId,
			studentId: session.studentId || '',
			parentUserId: session.parentUserId || '',
			targetName: session.targetName || '',
			studentName: kids
		})
	};
}

async function loadSessions(reset = false, { showLoading = reset } = {}) {
	if (!hasLogin()) {
		resetState();
		refreshTeacherTabBadges();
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
					// 不先清空，避免 tab 切回闪白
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
				refreshTeacherTabBadges();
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
	loadSessions(true, { showLoading: !sessionList.value.length });
});

onPullDownRefresh(() => {
	loadSessions(true, { showLoading: true });
});

onReachBottom(() => {
	loadSessions(false, { showLoading: false });
});

onLoad(() => {
	uni.$on(TEACHER_LOGOUT_EVENT, resetState);
});

onUnload(() => {
	uni.$off(TEACHER_LOGOUT_EVENT, resetState);
});
</script>

<style lang="scss">
.chat-list-page {
	padding-top: 8rpx;
}

.page-head {
	margin-bottom: 24rpx;
}

.page-head__sub {
	display: block;
	margin-top: 8rpx;
	font-size: 24rpx;
	color: #98a2b3;
}

.session-list {
	padding: 8rpx 0;
}

.session-row {
	display: flex;
	gap: 20rpx;
	padding: 24rpx 28rpx;
	border-bottom: 1rpx solid #eef1f6;
}

.session-row:last-child {
	border-bottom: none;
}

.session-row__avatar {
	position: relative;
	flex-shrink: 0;
}

.session-row__badge {
	position: absolute;
	top: -6rpx;
	right: -6rpx;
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

.session-row__body {
	flex: 1;
	min-width: 0;
}

.session-row__top {
	display: flex;
	justify-content: space-between;
	gap: 12rpx;
}

.session-row__name {
	font-size: 30rpx;
	font-weight: 700;
	color: #1f2937;
}

.session-row__kids {
	margin-top: 6rpx;
	font-size: 22rpx;
	color: #667085;
	overflow: hidden;
	text-overflow: ellipsis;
	white-space: nowrap;
}

.session-row__time {
	flex-shrink: 0;
	font-size: 22rpx;
	color: #98a2b3;
}
</style>
