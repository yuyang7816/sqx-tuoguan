<template>
  <view class="teacher-page" :style="safeAreaVars">
    <status-bar-spacer />
    <view class="teacher-content teacher-content--tab message-page">
      <view class="message-head safe-header-row">
        <view class="page-title">消息中心</view>
        <view class="header-action" @click="readAllMessages">
          <text class="header-action__text">全部已读</text>
        </view>
      </view>
      <view class="page-tip">系统通知与业务提醒，点击仅标记已读；家校聊天请到「聊天」页</view>

      <view class="teacher-grid-3 shortcut-grid">
        <view v-for="item in messageShortcuts" :key="item.title" class="shortcut teacher-card" @click="openShortcut(item)">
          <view class="shortcut__icon" :style="{ background: item.color + '18' }">
            <up-icon :name="item.icon" size="24" :color="item.color" />
          </view>
          <view class="shortcut__label">{{ item.title }}</view>
        </view>
      </view>

	      <view v-if="messageList.length" class="message-list teacher-card">
	        <view v-for="item in messageList" :key="item.id" class="message-row" @click="openMessage(item)">
          <view class="message-row__avatar">
            <up-avatar :src="avatar" size="52" />
            <view v-if="item.unread" class="message-row__badge">{{ item.unread }}</view>
          </view>
          <view class="message-row__body">
            <view class="message-row__top">
              <text class="message-row__name">{{ item.name || '--' }}</text>
              <text class="message-row__time">{{ item.time || '' }}</text>
            </view>
            <view class="teacher-desc">{{ item.preview || '暂无消息内容' }}</view>
          </view>
	        </view>
	      </view>
		  <app-empty v-else text="暂时没有系统消息" top="90rpx" />
		  <login-required-popup />
    </view>
  </view>
</template>

<script setup>
import { getCurrentInstance, ref } from 'vue';
import { onLoad, onPullDownRefresh, onReachBottom, onShow, onUnload } from '@dcloudio/uni-app';
import { TEACHER_LOGOUT_EVENT, hasLogin, requireLogin } from '@/common/auth.js';
import { getErrorMessage, isPageFinished, isSuccess, normalizeMessage, unwrapPageRecords } from '@/common/teacherHostingApi';
import { PAGE_LIMIT, runListRequest } from '@/common/pageList.js';
import { refreshTeacherTabBadges } from '@/common/tabBadge.js';
import { getSafeAreaCssVars } from '@/common/safeArea.js';

const { proxy } = getCurrentInstance();
const safeAreaVars = getSafeAreaCssVars({ pagePaddingPx: 16 });

const avatar = '/static/logo.png';

const formatMessageName = (title = '消息通知', studentName = '') => {
	if (!studentName) {
		return title;
	}
	const prefix = `【${studentName}】`;
	const plainTitle = title.startsWith(prefix) ? title.slice(prefix.length) : title;
	return `${studentName} · ${plainTitle || '消息通知'}`;
};

const messageShortcuts = [{
	title: '通知公告',
	icon: 'bell',
	color: '#FF8C42',
	page: '/packageMessage/pages/notice/list',
	query: 'noticeType=1'
}, {
	title: '家长回执',
	icon: 'file-text',
	color: '#FF8C42',
	page: '/packageMessage/pages/notice/list',
	query: 'noticeType=2'
}, {
	title: '请假申请',
	icon: 'account',
	color: '#FF8C42',
	page: '/packageWork/pages/leave/list'
}];
const messageList = ref([]);
const page = ref(1);
const loading = ref(false);
const finished = ref(false);

function resetMessageState() {
	messageList.value = [];
	page.value = 1;
	finished.value = false;
}

async function loadSessions(reset = false, { showLoading = reset } = {}) {
	if (!hasLogin()) {
		resetMessageState();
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
				}
				const messageRes = await proxy.$http.postJson('/app/hosting/teacher/message/list', {
					page: page.value,
					limit: PAGE_LIMIT,
					msgType: ''
				});
				const systemItems = isSuccess(messageRes)
					? unwrapPageRecords(messageRes.data).map((item) => {
						const normalized = normalizeMessage(item);
						return {
							id: `msg-${normalized.id}`,
							messageId: normalized.id,
							isSystem: true,
							name: formatMessageName(normalized.title, normalized.studentName),
							preview: normalized.desc,
							time: normalized.time,
							unread: normalized.highlight ? 1 : 0,
							page: '',
							bizType: normalized.bizType || ''
						};
					}).filter((item) => item.bizType !== 'chat')
					: [];
				if (!isSuccess(messageRes)) {
					uni.showToast({ title: getErrorMessage(messageRes), icon: 'none' });
					return;
				}
				messageList.value = reset ? systemItems : [...messageList.value, ...systemItems];
				finished.value = isPageFinished(messageRes.data, messageList.value.length);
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

onShow(() => {
	loadSessions(true, { showLoading: !messageList.value.length });
});

onPullDownRefresh(() => {
	loadSessions(true, { showLoading: true });
});

onReachBottom(() => {
	loadSessions(false, { showLoading: false });
});

onLoad(() => {
	uni.$on(TEACHER_LOGOUT_EVENT, resetMessageState);
});

onUnload(() => {
	uni.$off(TEACHER_LOGOUT_EVENT, resetMessageState);
});

function openShortcut(item) {
  if (!requireLogin()) {
    return;
  }
  if (item.page) {
    const url = item.query ? `${item.page}?${item.query}` : item.page;
    uni.navigateTo({ url });
    return;
  }
  toast(`${item.title} 功能演示中`);
}

async function readAllMessages() {
  if (!requireLogin()) {
    return;
  }
  const res = await proxy.$http.postJson('/app/hosting/teacher/message/readAll', {});
  if (!isSuccess(res)) {
    uni.showToast({ title: getErrorMessage(res), icon: 'none' });
    return;
  }
  messageList.value = messageList.value.map((item) => ({
    ...item,
    unread: 0
  }));
  uni.showToast({ title: '已全部标记已读', icon: 'none' });
}

async function openMessage(item) {
  if (!requireLogin()) {
    return;
  }
  // 消息中心只做提醒与已读，不跳转业务页
  if (item.isSystem && item.messageId && item.unread) {
    const res = await proxy.$http.postJson(`/app/hosting/teacher/message/read?messageId=${item.messageId}`, {});
    if (isSuccess(res)) {
      item.unread = 0;
      refreshTeacherTabBadges();
    }
  }
}

function toast(title) {
  uni.showToast({ title, icon: 'none' });
}
</script>

<style lang="scss">
.message-page {
  padding-top: 8rpx;
}

.message-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20rpx;
}

.message-head .page-title {
  flex: 1;
  min-width: 0;
}

.page-tip {
  margin: 16rpx 0 20rpx;
  padding: 18rpx 22rpx;
  border-radius: 20rpx;
  background: #fff7ef;
  color: #c0773d;
  font-size: 24rpx;
  line-height: 1.55;
}

.shortcut-grid {
  margin-top: 28rpx;
}

.shortcut {
  padding: 24rpx 12rpx 20rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16rpx;
}

.shortcut__icon {
  width: 84rpx;
  height: 84rpx;
  border-radius: 28rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.shortcut__label {
  font-size: 24rpx;
}

.message-list {
  margin-top: 30rpx;
  padding: 0 24rpx;
}

.message-row {
  display: flex;
  gap: 18rpx;
  padding: 24rpx 0;
  border-bottom: 1rpx solid var(--teacher-border);
}

.message-row__avatar {
  position: relative;
}

.message-row__badge {
  position: absolute;
  top: -8rpx;
  right: -8rpx;
  min-width: 32rpx;
  height: 32rpx;
  padding: 0 8rpx;
  border-radius: 16rpx;
  background: var(--teacher-primary);
  color: #fff;
  font-size: 20rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.message-row__body {
  flex: 1;
  min-width: 0;
}

.message-row__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8rpx;
}

.message-row__name {
  font-size: 32rpx;
  font-weight: 700;
  flex: 1;
  padding-right: 20rpx;
}

.message-row__time {
  font-size: 22rpx;
  color: var(--teacher-muted);
}
</style>
