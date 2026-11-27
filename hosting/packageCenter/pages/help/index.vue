<template>
	<view class="help-page">
		<parent-nav title="帮助中心" background="#ffffff" />
		<view class="help-content">
			<view class="hero-card">
				<text class="hero-kicker">家长端指引</text>
				<text class="hero-title">帮助中心</text>
				<text class="hero-desc">内容来自管理端帮助中心配置，可按分类查看常见问题与操作说明。</text>
			</view>
			<view v-if="loading" class="loading-tip">加载中...</view>
			<view v-else-if="!sections.length">
				<app-empty text="暂无帮助内容" top="120rpx" />
			</view>
			<view v-else class="support-list">
				<view v-for="section in sections" :key="section.id" class="support-card">
					<view class="support-card__title">{{ section.title }}</view>
					<view v-if="section.desc" class="support-card__desc">{{ section.desc }}</view>
					<view v-for="item in section.items" :key="item.id" class="qa-item" @click="openArticle(item)">
						<view class="qa-item__q">{{ item.title }}</view>
						<view class="qa-item__a">{{ item.summary || '点击查看详情' }}</view>
					</view>
				</view>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { getCurrentInstance, ref } from 'vue';
	import { onShow } from '@dcloudio/uni-app';
	import { getHelpCategoryList } from '@/common/hostingApi.js';

	const { proxy } = getCurrentInstance();
	const loading = ref(false);
	const sections = ref([]);

	const stripHtml = (text = '') => String(text).replace(/<[^>]+>/g, '').trim();

	async function loadHelpCenter() {
		loading.value = true;
		try {
			const res = await getHelpCategoryList();
			if (!res || res.code !== 0) {
				sections.value = [];
				return;
			}
			sections.value = (res.data || []).map((category) => ({
				id: category.id,
				title: category.name || category.title || '帮助分类',
				desc: category.remark || category.description || '',
				items: (category.articleList || []).map((article) => ({
					id: article.id,
					title: article.title || '未命名文章',
					summary: stripHtml(article.content || article.summary || '').slice(0, 80)
				}))
			})).filter((section) => section.items.length);
		} finally {
			loading.value = false;
		}
	}

	function openArticle(item) {
		if (!item.id) {
			return;
		}
		uni.navigateTo({ url: `/packageCenter/pages/article/article?id=${item.id}` });
	}

	onShow(() => {
		loadHelpCenter();
	});
</script>

<style lang="scss">
	.help-page {
		min-height: 100vh;
		background: #f7f8fb;
		/* #ifdef MP || APP-PLUS */
		padding-bottom: constant(safe-area-inset-bottom);
		padding-bottom: env(safe-area-inset-bottom);
		box-sizing: border-box;
		/* #endif */
	}

	.help-content {
		padding: 24rpx 32rpx calc(120rpx + constant(safe-area-inset-bottom));
		padding: 24rpx 32rpx calc(120rpx + env(safe-area-inset-bottom));
		display: flex;
		flex-direction: column;
		gap: 24rpx;
	}

	.support-list {
		display: flex;
		flex-direction: column;
		gap: 24rpx;
	}

	.hero-card,
	.support-card {
		padding: 30rpx;
		border-radius: 32rpx;
		background: #ffffff;
		box-shadow: 0 16rpx 44rpx rgba(43, 53, 71, 0.05);
	}

	.hero-kicker {
		font-size: 24rpx;
		color: #ff8d46;
		font-weight: 700;
	}

	.hero-title {
		display: block;
		margin-top: 10rpx;
		font-size: 36rpx;
		font-weight: 700;
		color: #273142;
	}

	.hero-desc {
		display: block;
		margin-top: 12rpx;
		font-size: 26rpx;
		line-height: 1.8;
		color: #98a2b3;
	}

	.support-card__title {
		font-size: 30rpx;
		font-weight: 700;
		color: #273142;
	}

	.support-card__desc {
		margin-top: 8rpx;
		font-size: 24rpx;
		color: #98a2b3;
	}

	.qa-item {
		padding: 22rpx 0;
		border-top: 2rpx solid #f2f4f7;
	}

	.qa-item + .qa-item {
		margin-top: 24rpx;
		border-top: 0;
		box-shadow: 0 -24rpx 0 #f7f8fb;
	}

	.qa-item__q {
		font-size: 28rpx;
		font-weight: 600;
		color: #273142;
	}

	.qa-item__a {
		margin-top: 10rpx;
		font-size: 24rpx;
		line-height: 1.7;
		color: #98a2b3;
	}

	.loading-tip {
		text-align: center;
		padding: 40rpx 0;
		color: #98a2b3;
	}
</style>
