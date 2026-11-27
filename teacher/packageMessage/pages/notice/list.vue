<template>
	<view class="teacher-page">
		<teacher-nav :title="pageTitle" background="#ffffff" />
		<view class="teacher-content notice-page">
			<view v-if="records.length" class="notice-list">
				<view v-for="item in records" :key="item.id" class="teacher-card notice-item" @click="openDetail(item)">
					<view class="notice-item__head">
						<text class="notice-item__title">{{ item.title }}</text>
						<text v-if="!item.read" class="notice-item__badge">未读</text>
					</view>
					<text class="notice-item__desc">{{ item.desc }}</text>
					<text class="notice-item__time">{{ item.time }}</text>
				</view>
			</view>
			<app-empty v-else :text="emptyText" top="90rpx" />
		</view>
		<login-required-popup />
	</view>
</template>

<script setup>
	import { computed, ref } from 'vue';
	import { onLoad, onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app';
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import { requireLogin } from '@/common/auth.js';
	import {
		getErrorMessage,
		getNoticeList,
		isPageFinished,
		isSuccess,
		normalizeNotice,
		unwrapPageRecords
	} from '@/common/teacherHostingApi';
	import { PAGE_LIMIT, runListRequest } from '@/common/pageList.js';

	const records = ref([]);
	const noticeType = ref('');
	const page = ref(1);
	const loading = ref(false);
	const finished = ref(false);

	const pageTitle = computed(() => (Number(noticeType.value) === 2 ? '家长回执' : '通知公告'));
	const emptyText = computed(() => (Number(noticeType.value) === 2 ? '暂无需回执通知' : '暂无通知公告'));

	async function loadNotices(reset = false, { showLoading = reset } = {}) {
		if (!requireLogin()) return;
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
					const payload = { page: page.value, limit: PAGE_LIMIT, roleType: 2 };
					if (noticeType.value) {
						payload.noticeType = Number(noticeType.value);
					}
					const res = await getNoticeList(payload);
					if (!isSuccess(res)) {
						uni.showToast({ title: getErrorMessage(res), icon: 'none' });
						return;
					}
					const list = unwrapPageRecords(res.data).map(normalizeNotice);
					records.value = reset ? list : [...records.value, ...list];
					finished.value = isPageFinished(res.data, records.value.length);
					if (!finished.value) {
						page.value += 1;
					}
				}
			});
		} finally {
			loading.value = false;
		}
	}

	function openDetail(item) {
		uni.navigateTo({ url: `/packageMessage/pages/notice/detail?id=${item.id}` });
	}

	onLoad((options) => {
		noticeType.value = options.noticeType || '';
	});

	onShow(() => {
		loadNotices(true, { showLoading: !records.value.length });
	});

	onPullDownRefresh(() => {
		loadNotices(true, { showLoading: true });
	});

	onReachBottom(() => {
		loadNotices(false, { showLoading: false });
	});
</script>

<style lang="scss">
	.notice-page {
		padding-top: 18rpx;
	}

	.notice-list {
		display: flex;
		flex-direction: column;
		gap: 20rpx;
	}

	.notice-item {
		padding: 28rpx;
	}

	.notice-item__head {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 16rpx;
	}

	.notice-item__title {
		font-size: 32rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.notice-item__badge {
		font-size: 22rpx;
		color: var(--teacher-primary);
	}

	.notice-item__desc,
	.notice-item__time {
		display: block;
		margin-top: 12rpx;
		font-size: 26rpx;
		line-height: 1.7;
		color: var(--teacher-subtext);
	}
</style>
