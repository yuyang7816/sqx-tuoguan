<template>
	<view class="message-page">
		<parent-nav title="消息中心" background="#ffffff" :rightActions="[{ name: 'read-all', text: '全部已读' }]"
			@action="handleNavAction" />

		<view class="message-tip">点击可打开业务详情；与老师聊天请到底部「聊天」</view>

		<view v-if="displayMessages.length" class="message-list">
			<view v-for="item in displayMessages" :key="item.id" class="message-card" :class="item.highlight ? 'highlight' : ''" @click="openMessage(item)">
				<view class="icon-box" :class="item.highlight ? 'highlight' : ''">
					<up-icon :name="iconName(item.type || '')" size="22" :color="iconColor(item.type || '')" />
					<view v-if="item.unread" class="message-card__badge">{{ formatUnread(item.unread) }}</view>
				</view>
				<view class="message-main">
					<view class="message-head">
						<view class="message-title-wrap">
							<text v-if="displayStudentName(item)" class="message-student-tag">{{ displayStudentName(item) }}</text>
							<text class="message-title">{{ displayTitle(item) }}</text>
						</view>
						<text class="message-time">{{ item.time || '--' }}</text>
					</view>
					<text class="message-desc">{{ item.desc || '暂无内容' }}</text>
				</view>
			</view>
		</view>
		<app-empty v-else text="暂时没有系统消息" top="80rpx" />
		<login-required-popup />
	</view>
</template>

<script setup>
	import { computed, getCurrentInstance, ref } from 'vue';
	import { onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app';
	import { requireLogin } from '@/common/auth.js';
	import {
		getErrorMessage,
		isPageFinished,
		isSuccess,
		normalizeMessage,
		normalizeNotice,
		unwrapPageRecords
	} from '@/common/hostingApi.js';
	import { PAGE_LIMIT, runListRequest } from '@/common/pageList.js';

	const firstText = (...values) => values.find((item) => item !== undefined && item !== null && item !== '') || '';

	const { proxy } = getCurrentInstance();
	const hasMarked = ref(false);
	const messages = ref([]);
	const page = ref(1);
	const loading = ref(false);
	const finished = ref(false);

	const formatUnread = (count) => (Number(count) > 99 ? '99+' : String(count));

	const stripStudentPrefix = (title = '', studentName = '') => {
		if (!studentName || !title) {
			return title || '消息通知';
		}
		const prefix = `【${studentName}】`;
		const plainTitle = title.startsWith(prefix) ? title.slice(prefix.length) : title;
		return plainTitle || '消息通知';
	};

	const displayStudentName = (item = {}) => firstText(item.studentName, '');
	const displayTitle = (item = {}) => stripStudentPrefix(item.title || '消息通知', displayStudentName(item));

	const displayMessages = computed(() => {
		return hasMarked.value
			? messages.value.map((item) => ({ ...item, highlight: false, unread: 0 }))
			: messages.value;
	});

	const mapMessageItem = (item) => {
		const normalized = normalizeMessage(item);
		return {
			...normalized,
			unread: normalized.highlight ? 1 : 0
		};
	};

	const mapNoticeItem = (item) => {
		const normalized = normalizeNotice(item);
		return {
			...normalized,
			type: '通知',
			bizType: 'notice',
			highlight: !normalized.read,
			readFlag: normalized.read,
			unread: normalized.read ? 0 : 1,
			page: ''
		};
	};

	const loadMessages = async (reset = false, { showLoading = reset } = {}) => {
		if (!requireLogin()) {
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
						hasMarked.value = false;
					}
					const results = await Promise.all([
						proxy.$http.postJson('/app/hosting/parent/message/list', { page: page.value, limit: PAGE_LIMIT }),
						proxy.$http.postJson('/app/hosting/notice/list', { page: page.value, limit: PAGE_LIMIT, roleType: 1 })
					]);
					const [msgRes, noticeRes] = results;
					const messageItems = isSuccess(msgRes)
						? unwrapPageRecords(msgRes.data).map(mapMessageItem).filter((item) => item.bizType !== 'chat')
						: [];
					const noticeItems = isSuccess(noticeRes)
						? unwrapPageRecords(noticeRes.data).map(mapNoticeItem)
						: [];
					if (results.length && results.every((res) => !isSuccess(res))) {
						uni.showToast({ title: getErrorMessage(results[0]), icon: 'none' });
						return;
					}
					const pageItems = reset
						? [...noticeItems, ...messageItems]
						: [...messageItems];
					messages.value = reset ? pageItems : [...messages.value, ...pageItems];
					const msgFinished = !isSuccess(msgRes) || isPageFinished(msgRes.data, Number(msgRes.data?.current || page.value) * PAGE_LIMIT);
					const noticeFinished = !isSuccess(noticeRes) || isPageFinished(noticeRes.data, Number(noticeRes.data?.current || page.value) * PAGE_LIMIT);
					finished.value = msgFinished && noticeFinished;
					if (!finished.value) {
						page.value += 1;
					}
				}
			});
		} finally {
			loading.value = false;
		}
	};

	onShow(() => {
		loadMessages(true, { showLoading: !messages.value.length });
	});

	onPullDownRefresh(() => {
		loadMessages(true, { showLoading: true });
	});

	onReachBottom(() => {
		loadMessages(false, { showLoading: false });
	});
	const markAllRead = async () => {
		const res = await proxy.$http.postJson('/app/hosting/parent/message/readAll', {});
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res, '标记失败'), icon: 'none' });
			return;
		}
		hasMarked.value = true;
		uni.showToast({ title: '全部标记为已读', icon: 'none' });
	};

	const openMessage = async (item) => {
		// 通知类仅标记已读；业务消息有 jumpUrl 时可跳转
		if (item.type === '通知' || item.bizType === 'notice') {
			if (!item.readFlag) {
				await proxy.$http.postJson('/app/hosting/notice/read', { noticeId: item.id, roleType: 1 });
				messages.value = messages.value.map((message) => message.id === item.id ? {
					...message,
					highlight: false,
					readFlag: true,
					unread: 0
				} : message);
			}
			return;
		}
		if (!item.readFlag && item.id && !String(item.id).startsWith('chat-')) {
			const readRes = await proxy.$http.postJson(`/app/hosting/parent/message/read?messageId=${item.id}`, {});
			if (!isSuccess(readRes)) {
				uni.showToast({ title: getErrorMessage(readRes), icon: 'none' });
				return;
			}
			messages.value = messages.value.map((message) => message.id === item.id ? {
				...message,
				highlight: false,
				readFlag: true,
				unread: 0
			} : message);
		}
		if (item.page) {
			uni.navigateTo({ url: item.page });
		}
	};

	const iconName = (type) => ({ 缴费通知: 'coupon', BILL: 'coupon', 考勤播报: 'bell', ATTENDANCE: 'bell', 系统更新: 'info-circle', 通知: 'file-text' }[type] || 'file-text');
	const iconColor = (type) => ({ 缴费通知: '#ff8d46', BILL: '#ff8d46', 考勤播报: '#6aa8ff', ATTENDANCE: '#6aa8ff', 系统更新: '#98a2b3', 通知: '#6aa8ff' }[type] || '#98a2b3');
	const handleNavAction = (name) => {
		if (name === 'read-all') {
			markAllRead();
		}
	};
</script>

<style lang="scss">
	.message-page {
		padding: 28rpx 32rpx calc(40rpx + constant(safe-area-inset-bottom));
		padding: 28rpx 32rpx calc(40rpx + env(safe-area-inset-bottom));
	}

	.message-tip {
		margin-bottom: 20rpx;
		padding: 16rpx 22rpx;
		border-radius: 18rpx;
		background: #fff7ef;
		color: #c0773d;
		font-size: 24rpx;
		line-height: 1.5;
	}

	.message-list {
		display: flex;
		flex-direction: column;
		gap: 24rpx;
	}

	.message-card {
		display: flex;
		gap: 22rpx;
		padding: 28rpx;
		border-radius: 34rpx;
		background: #ffffff;
		border: 2rpx solid transparent;
		box-shadow: 0 14rpx 34rpx rgba(43, 53, 71, 0.04);
	}

	.message-card.highlight {
		border-color: rgba(255, 146, 76, 0.26);
		box-shadow: 0 16rpx 42rpx rgba(255, 141, 70, 0.08);
	}

	.icon-box {
		position: relative;
		width: 72rpx;
		height: 72rpx;
		border-radius: 22rpx;
		background: #f3f6fa;
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
	}

	.icon-box.highlight {
		background: rgba(255, 146, 76, 0.12);
	}

	.message-card__badge {
		position: absolute;
		top: -8rpx;
		right: -8rpx;
		min-width: 32rpx;
		height: 32rpx;
		padding: 0 8rpx;
		border-radius: 16rpx;
		background: #ff5d5d;
		color: #ffffff;
		font-size: 20rpx;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.message-main {
		flex: 1;
	}

	.message-head {
		display: flex;
		justify-content: space-between;
		gap: 12rpx;
		align-items: flex-start;
	}

	.message-title-wrap {
		display: flex;
		align-items: center;
		flex-wrap: wrap;
		gap: 10rpx;
		flex: 1;
		min-width: 0;
	}

	.message-student-tag {
		padding: 4rpx 14rpx;
		border-radius: 999rpx;
		background: rgba(255, 141, 70, 0.12);
		color: #ff8d46;
		font-size: 22rpx;
		line-height: 1.4;
		flex-shrink: 0;
	}

	.message-title {
		font-size: 34rpx;
		font-weight: 700;
		color: #273142;
		flex: 1;
		min-width: 0;
	}

	.message-time {
		font-size: 24rpx;
		color: #98a2b3;
	}

	.message-desc {
		display: block;
		margin-top: 10rpx;
		font-size: 26rpx;
		line-height: 1.6;
		color: #7f8898;
		max-height: 84rpx;
	}
</style>
