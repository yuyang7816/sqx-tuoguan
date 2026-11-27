<template>
	<view class="teacher-page">
		<teacher-nav title="帮助中心" background="#ffffff" />
		<view class="teacher-content support-page">
			<view class="teacher-card hero-card">
				<text class="hero-kicker">工作台指引</text>
				<text class="hero-title">帮助中心</text>
				<text class="hero-desc">内容来自管理端帮助中心配置，可按分类查看常见问题与操作说明。</text>
			</view>
			<view v-if="loading" class="loading-tip">加载中...</view>
			<view v-else-if="!sections.length">
				<app-empty text="暂无帮助内容" top="120rpx" />
			</view>
			<view v-else class="support-sections">
				<view v-for="section in sections" :key="section.id" class="teacher-card support-card">
					<view class="support-card__head">
						<view>
							<view class="support-card__title">{{ section.title }}</view>
							<view class="support-card__desc">{{ section.desc }}</view>
						</view>
					</view>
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
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import AppEmpty from '@/components/app-empty/app-empty.vue';

	const { proxy } = getCurrentInstance();
	const loading = ref(false);
	const sections = ref([]);

	const stripHtml = (text = '') => String(text).replace(/<[^>]+>/g, '').trim();

	async function loadHelpCenter() {
		loading.value = true;
		try {
			const res = await proxy.$http.getT('/app/help/category/list', {});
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
		uni.navigateTo({ url: `/packageMy/pages/article/index?id=${item.id}` });
	}

	onShow(() => {
		loadHelpCenter();
	});
</script>

<style lang="scss">
	.support-page {
		display: flex;
		flex-direction: column;
		gap: 22rpx;
		padding-top: 18rpx;
	}

	.hero-card,
	.support-card {
		padding: 30rpx;
	}

	.support-sections {
		display: flex;
		flex-direction: column;
		gap: 22rpx;
	}

	.hero-kicker {
		font-size: 24rpx;
		color: var(--teacher-primary);
		font-weight: 700;
	}

	.hero-title {
		display: block;
		margin-top: 10rpx;
		font-size: 36rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.hero-desc {
		display: block;
		margin-top: 12rpx;
		font-size: 26rpx;
		line-height: 1.8;
		color: var(--teacher-subtext);
	}

	.support-card__title {
		font-size: 30rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.support-card__desc {
		margin-top: 8rpx;
		font-size: 24rpx;
		color: var(--teacher-muted);
	}

	.qa-item {
		padding: 22rpx 0;
		border-top: 2rpx solid #f1f5f9;
	}

	.qa-item + .qa-item {
		margin-top: 22rpx;
	}

	.qa-item__q {
		font-size: 28rpx;
		font-weight: 600;
		color: var(--teacher-text);
	}

	.qa-item__a {
		margin-top: 10rpx;
		font-size: 24rpx;
		line-height: 1.7;
		color: var(--teacher-subtext);
	}

	.loading-tip {
		text-align: center;
		padding: 40rpx 0;
		color: var(--teacher-muted);
	}
</style>
