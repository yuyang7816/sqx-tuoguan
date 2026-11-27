<template>
	<view class="errorbook-page">
		<parent-nav title="错题本" background="#ffffff" />
		<view class="errorbook-content">
			<view class="child-selector" @click="toggleChild">
				<image class="child-selector__avatar" :src="activeChild.avatar || '/static/logo.png'" mode="aspectFill" />
				<view class="child-selector__main">
					<text class="child-selector__label">当前查看</text>
					<text class="child-selector__name">{{ activeChild.name || '点击选择孩子' }}</text>
				</view>
				<up-icon name="arrow-down" size="14" color="#98a2b3" />
			</view>
			<view class="search-box">
				<up-search v-model="keyword" placeholder="搜索错题标题" :showAction="false" bgColor="#F5F7FA"
					@search="loadList(true)" @clear="loadList(true)" />
			</view>
			<view class="status-tabs">
				<view v-for="tab in statusTabs" :key="String(tab.value)" class="status-tab"
					:class="{ 'status-tab--active': activeStatus === tab.value }" @click="switchStatus(tab.value)">
					{{ tab.label }}
				</view>
			</view>
			<view v-if="!childList.length && childrenLoaded" class="bind-card">
				<text class="bind-card__title">还没有绑定孩子</text>
				<text class="bind-card__desc">绑定后可查看不同孩子的错题本</text>
				<view class="bind-card__btn" @click="goBind">去绑定孩子</view>
			</view>
			<view v-else-if="loading" class="loading-tip">加载中...</view>
			<view v-else-if="questionList.length" class="book-list">
				<view v-for="item in questionList" :key="item.id" class="book-card" @click="openDetail(item)">
					<image class="book-cover" :src="item.cover || defaultAvatar" mode="aspectFill" />
					<view class="book-main">
						<view class="book-title-row">
							<text class="book-title">{{ item.title || '未命名题目' }}</text>
							<view class="book-tags">
								<text v-if="item.archived" class="status-pill status-pill--archive">已归档</text>
								<text class="status-pill" :class="`status-pill--${item.statusTone}`">{{ item.statusText }}</text>
							</view>
						</view>
						<text class="book-desc">{{ item.subject || '--' }} · {{ item.grade || '--' }}</text>
					</view>
					<up-icon name="arrow-right" size="16" color="#CBD5E1" />
				</view>
			</view>
			<app-empty v-else-if="childrenLoaded && studentId" :text="emptyText" top="120rpx" />
		</view>
		<login-required-popup />
	</view>
</template>

<script setup>
	import { computed, ref } from 'vue';
	import { onLoad, onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app';
	import AppEmpty from '@/components/app-empty/app-empty.vue';
	import { requireLogin } from '@/common/auth.js';
	import {
		getErrorBookList,
		getErrorMessage,
		getSelectedStudentId,
		getStudents,
		isPageFinished,
		isSuccess,
		normalizeStudent,
		resolveCorrectStatusText,
		setSelectedStudentId,
		unwrapPageRecords
	} from '@/common/hostingApi.js';
	import { PAGE_LIMIT, runListRequest } from '@/common/pageList.js';

	const statusToneMap = { 1: 'gray', 2: 'blue', 3: 'green', 4: 'orange' };

	const defaultAvatar = '/static/logo.png';
	const keyword = ref('');
	const loading = ref(false);
	const finished = ref(false);
	const page = ref(1);
	const childrenLoaded = ref(false);
	const childList = ref([]);
	const activeIndex = ref(0);
	const questionList = ref([]);
	const activeStatus = ref('');
	const statusTabs = [
		{ label: '全部', value: '' },
		{ label: '待订正', value: 1 },
		{ label: '已提交', value: 2 },
		{ label: '已通过', value: 3 },
		{ label: '再订正', value: 4 }
	];
	const activeChild = computed(() => childList.value[activeIndex.value] || {});
	const studentId = computed(() => activeChild.value.id || '');
	const emptyText = computed(() => {
		const hit = statusTabs.find((tab) => tab.value === activeStatus.value);
		if (hit && hit.value !== '') {
			return `暂无${hit.label}的错题`;
		}
		return '暂无错题记录';
	});

	async function loadChildren(preferredId = '') {
		childrenLoaded.value = false;
		if (!requireLogin()) {
			childList.value = [];
			childrenLoaded.value = true;
			return false;
		}
		const res = await getStudents();
		childrenLoaded.value = true;
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			childList.value = [];
			return false;
		}
		childList.value = (res.data || []).map(normalizeStudent);
		if (!childList.value.length) {
			return false;
		}
		const selectedId = preferredId || getSelectedStudentId();
		const index = childList.value.findIndex((item) => String(item.id) === String(selectedId));
		activeIndex.value = index > -1 ? index : 0;
		setSelectedStudentId(activeChild.value.id);
		return true;
	}

	async function loadList(reset = false, { showLoading = reset } = {}) {
		if (!requireLogin()) {
			questionList.value = [];
			return;
		}
		if (!studentId.value) {
			questionList.value = [];
			return;
		}
		if (loading.value) {
			return;
		}
		if (!reset && finished.value) {
			return;
		}
		loading.value = true;
		try {
			await runListRequest({
				showLoading,
				runner: async () => {
					if (reset) {
						page.value = 1;
						finished.value = false;
					}
					try {
						const res = await getErrorBookList({
							studentId: studentId.value,
							page: page.value,
							limit: PAGE_LIMIT,
							keyword: keyword.value.trim(),
							...(activeStatus.value === '' ? {} : { correctStatus: activeStatus.value })
						});
						if (!isSuccess(res)) {
							uni.showToast({ title: getErrorMessage(res), icon: 'none' });
							return;
						}
						const records = unwrapPageRecords(res.data).map((item) => {
							const status = Number(item.correctStatus || 1);
							return {
								id: item.id || '',
								title: item.title || '未命名题目',
								subject: item.subject || '--',
								grade: item.grade || '--',
								cover: (item.imageUrls || '').split(',')[0] || defaultAvatar,
								archived: Number(item.status) === 2,
								statusText: item.correctStatusText || resolveCorrectStatusText(status),
								statusTone: statusToneMap[status] || 'gray'
							};
						});
						questionList.value = reset ? records : [...questionList.value, ...records];
						finished.value = isPageFinished(res.data, questionList.value.length);
						if (!finished.value) {
							page.value += 1;
						}
					} catch (error) {
						uni.showToast({ title: '网络异常，请稍后重试', icon: 'none' });
					}
				}
			});
		} finally {
			loading.value = false;
		}
	}

	function switchStatus(status) {
		if (activeStatus.value === status) {
			return;
		}
		activeStatus.value = status;
		loadList(true);
	}

	function toggleChild() {
		if (!childList.value.length) {
			goBind();
			return;
		}
		uni.showActionSheet({
			itemList: childList.value.map((item) => item.name),
			success: async ({ tapIndex }) => {
				activeIndex.value = tapIndex;
				setSelectedStudentId(activeChild.value.id);
				await loadList(true);
			}
		});
	}

	function goBind() {
		if (!requireLogin()) {
			return;
		}
		uni.navigateTo({ url: '/packageCenter/pages/student/bind' });
	}

	function openDetail(item) {
		const sid = studentId.value || getSelectedStudentId();
		if (!item || !item.id || !sid) {
			uni.showToast({ title: '请先选择孩子', icon: 'none' });
			return;
		}
		uni.navigateTo({
			url: `/packageCenter/pages/errorbook/detail?id=${item.id}&studentId=${sid}`
		});
	}

	onLoad(async (options) => {
		const ready = await loadChildren(options.studentId || '');
		if (ready) {
			await loadList(true);
		}
	});

	onShow(async () => {
		const preferredId = getSelectedStudentId();
		const ready = await loadChildren(preferredId);
		if (ready) {
			await loadList(true, { showLoading: !questionList.value.length });
		} else {
			questionList.value = [];
		}
	});

	onReachBottom(() => {
		loadList(false, { showLoading: false });
	});

	onPullDownRefresh(async () => {
		const preferredId = getSelectedStudentId();
		const ready = await loadChildren(preferredId);
		if (ready) {
			await loadList(true, { showLoading: true });
		} else {
			questionList.value = [];
		}
	});
</script>

<style lang="scss">
	.errorbook-page {
		min-height: 100vh;
		background: #f6f8fc;
		/* #ifdef MP || APP-PLUS */
		padding-bottom: constant(safe-area-inset-bottom);
		padding-bottom: env(safe-area-inset-bottom);
		box-sizing: border-box;
		/* #endif */
	}

	.errorbook-content {
		padding: 24rpx 32rpx 48rpx;
	}

	.child-selector {
		display: flex;
		align-items: center;
		gap: 18rpx;
		margin-bottom: 20rpx;
		padding: 20rpx 24rpx;
		border-radius: 28rpx;
		background: #ffffff;
		border: 2rpx solid rgba(155, 109, 255, 0.16);
		box-shadow: 0 12rpx 28rpx rgba(15, 23, 42, 0.04);
	}

	.child-selector__avatar {
		width: 72rpx;
		height: 72rpx;
		border-radius: 20rpx;
		background: #f7efe6;
		flex-shrink: 0;
	}

	.child-selector__main {
		flex: 1;
		min-width: 0;
	}

	.child-selector__label {
		display: block;
		font-size: 22rpx;
		color: #98a2b3;
	}

	.child-selector__name {
		display: block;
		margin-top: 4rpx;
		font-size: 30rpx;
		font-weight: 700;
		color: #273142;
	}

	.search-box {
		margin-bottom: 16rpx;
	}

	.status-tabs {
		display: flex;
		gap: 12rpx;
		margin-bottom: 20rpx;
		overflow-x: auto;
	}

	.status-tab {
		flex-shrink: 0;
		padding: 10rpx 22rpx;
		border-radius: 999rpx;
		background: #ffffff;
		color: #667085;
		font-size: 24rpx;
	}

	.status-tab--active {
		background: #fff3e8;
		color: #ff8c42;
		font-weight: 700;
	}

	.bind-card {
		margin-top: 40rpx;
		padding: 48rpx 32rpx;
		border-radius: 32rpx;
		background: #ffffff;
		text-align: center;
		box-shadow: 0 12rpx 28rpx rgba(15, 23, 42, 0.04);
	}

	.bind-card__title {
		display: block;
		font-size: 32rpx;
		font-weight: 700;
		color: #273142;
	}

	.bind-card__desc {
		display: block;
		margin-top: 12rpx;
		font-size: 26rpx;
		color: #98a2b3;
	}

	.bind-card__btn {
		margin-top: 28rpx;
		height: 84rpx;
		border-radius: 999rpx;
		background: #ff8d46;
		color: #ffffff;
		font-size: 28rpx;
		font-weight: 700;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.loading-tip {
		margin-top: 40rpx;
		text-align: center;
		font-size: 26rpx;
		color: #98a2b3;
	}

	.book-list {
		display: flex;
		flex-direction: column;
		gap: 16rpx;
	}

	.book-card {
		display: flex;
		align-items: center;
		gap: 20rpx;
		padding: 24rpx;
		border-radius: 28rpx;
		background: #ffffff;
		box-shadow: 0 12rpx 28rpx rgba(15, 23, 42, 0.04);
	}

	.book-cover {
		width: 96rpx;
		height: 96rpx;
		border-radius: 20rpx;
		background: #f7efe6;
		flex-shrink: 0;
	}

	.book-main {
		flex: 1;
		min-width: 0;
	}

	.book-title-row {
		display: flex;
		align-items: center;
		gap: 12rpx;
	}

	.book-tags {
		display: flex;
		flex-shrink: 0;
		flex-wrap: wrap;
		gap: 8rpx;
		justify-content: flex-end;
	}

	.book-title {
		flex: 1;
		min-width: 0;
		font-size: 30rpx;
		font-weight: 700;
		color: #273142;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.status-pill {
		flex-shrink: 0;
		padding: 4rpx 12rpx;
		border-radius: 999rpx;
		font-size: 20rpx;
		font-weight: 600;
		background: #eef2f6;
		color: #667085;
	}

	.status-pill--blue { background: #e8f3ff; color: #2f80ed; }
	.status-pill--green { background: #e8f8ef; color: #219653; }
	.status-pill--orange { background: #fff3e8; color: #ff8c42; }
	.status-pill--gray { background: #eef2f6; color: #667085; }
	.status-pill--archive { background: #f2f4f7; color: #667085; }

	.book-desc {
		display: block;
		margin-top: 8rpx;
		font-size: 24rpx;
		color: #98a2b3;
	}
</style>
