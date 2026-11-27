<template>
	<view class="article-page">
		<parent-nav :title="article.title || '文章详情'" background="#ffffff" />

		<view v-if="loading" class="article-loading">加载中...</view>
		<view v-else-if="!article.title && !article.paragraphs.length" class="article-empty">
			<app-empty text="暂无文章内容" top="120rpx" />
		</view>
		<view v-else class="article-card">
			<text v-if="article.lead" class="article-lead">{{ article.lead }}</text>
			<text v-for="(item, index) in article.paragraphs" :key="index" class="article-text">{{ item || '--' }}</text>
		</view>
	</view>
</template>

<script setup>
	import { getCurrentInstance, reactive, ref } from 'vue';
	import { onLoad } from '@dcloudio/uni-app';
	import AppEmpty from '@/components/app-empty/app-empty.vue';

	const { proxy } = getCurrentInstance();
	const loading = ref(false);
	const pageType = ref('about');
	const articleId = ref('');
	const article = reactive({
		title: '',
		lead: '',
		paragraphs: []
	});

	const TYPE_TITLE_MAP = {
		about: '关于我们',
		privacy: '隐私协议',
		user: '用户协议'
	};

	/** 将接口文章内容转为页面展示结构 */
	function normalizeArticle(data = {}, fallbackTitle = '') {
		const content = (data.content || '').trim();
		const paragraphs = content
			? content.split(/\n+/).map((item) => item.trim()).filter(Boolean)
			: [];
		return {
			title: data.title || fallbackTitle || '文章详情',
			lead: paragraphs[0] || data.title || fallbackTitle || '',
			paragraphs: paragraphs.length > 1 ? paragraphs.slice(1) : paragraphs
		};
	}

	/** 按文章 ID 拉取详情 */
	async function loadArticleById(id) {
		const res = await proxy.$http.postJson('/app/help/article/info', { id }, 'application/json', false);
		if (!res || res.code !== 0) {
			uni.showToast({ title: (res && res.msg) || '加载失败', icon: 'none' });
			return null;
		}
		return res.data || null;
	}

	/** 按类型标题匹配帮助中心文章 */
	async function loadArticleByType(type) {
		const targetTitle = TYPE_TITLE_MAP[type] || TYPE_TITLE_MAP.about;
		const res = await proxy.$http.getT('/app/help/category/list', {}, 'application/x-www-form-urlencoded', false);
		if (!res || res.code !== 0) {
			uni.showToast({ title: (res && res.msg) || '加载失败', icon: 'none' });
			return null;
		}
		const categories = res.data || [];
		for (const category of categories) {
			const list = category.articleList || [];
			const matched = list.find((item) => (item.title || '').includes(targetTitle));
			if (matched && matched.id) {
				return loadArticleById(matched.id);
			}
		}
		return null;
	}

	async function loadArticle() {
		loading.value = true;
		try {
			let data = null;
			if (articleId.value) {
				data = await loadArticleById(articleId.value);
			} else {
				data = await loadArticleByType(pageType.value);
			}
			const fallbackTitle = TYPE_TITLE_MAP[pageType.value] || '文章详情';
			const normalized = normalizeArticle(data || {}, fallbackTitle);
			article.title = normalized.title;
			article.lead = normalized.lead;
			article.paragraphs = normalized.paragraphs;
		} catch (error) {
			article.title = '';
			article.lead = '';
			article.paragraphs = [];
			uni.showToast({ title: '网络异常，请稍后重试', icon: 'none' });
		} finally {
			loading.value = false;
		}
	}

	onLoad((options) => {
		pageType.value = options.type || 'about';
		articleId.value = options.id || '';
		loadArticle();
	});
</script>

<style lang="scss">
	.article-page {
		padding: 28rpx 32rpx calc(40rpx + constant(safe-area-inset-bottom));
		padding: 28rpx 32rpx calc(40rpx + env(safe-area-inset-bottom));
	}

	.article-loading {
		padding: 80rpx 0;
		text-align: center;
		font-size: 28rpx;
		color: #98a2b3;
	}

	.article-card {
		padding: 34rpx 30rpx;
		border-radius: 36rpx;
		background: #ffffff;
		box-shadow: 0 16rpx 44rpx rgba(43, 53, 71, 0.05);
	}

	.article-lead {
		display: block;
		font-size: 34rpx;
		font-weight: 700;
		line-height: 1.6;
		color: #273142;
	}

	.article-text {
		display: block;
		margin-top: 22rpx;
		font-size: 28rpx;
		line-height: 1.9;
		color: #667085;
	}
</style>
