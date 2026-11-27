<template>
	<view class="teacher-page">
		<teacher-nav :title="article.title || '文章详情'" background="#ffffff" />
		<view class="teacher-content">
			<view v-if="loading" class="loading-tip">加载中...</view>
			<view v-else-if="!article.title && !article.paragraphs.length">
				<app-empty text="暂无文章内容" top="120rpx" />
			</view>
			<view v-else class="teacher-card article-card">
				<view v-if="article.lead" class="article-lead">{{ article.lead }}</view>
				<view v-for="(item, index) in article.paragraphs" :key="index" class="article-text">{{ item || '--' }}</view>
			</view>
		</view>
	</view>
</template>

<script setup>
import { getCurrentInstance, reactive, ref } from 'vue';
import { onLoad } from '@dcloudio/uni-app';
import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
import AppEmpty from '@/components/app-empty/app-empty.vue';

const { proxy } = getCurrentInstance();
const loading = ref(false);
const pageType = ref('user');
const articleId = ref('');
const article = reactive({
	title: '',
	lead: '',
	paragraphs: []
});

const TYPE_TITLE_MAP = {
	privacy: '隐私协议',
	user: '用户协议'
};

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

async function loadArticleById(id) {
	const res = await proxy.$http.postJson('/app/help/article/info', { id });
	if (!res || res.code !== 0) {
		uni.showToast({ title: (res && res.msg) || '加载失败', icon: 'none' });
		return null;
	}
	return res.data || null;
}

async function loadArticleByType(type) {
	const targetTitle = TYPE_TITLE_MAP[type] || TYPE_TITLE_MAP.user;
	const res = await proxy.$http.getT('/app/help/category/list', {});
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
		const normalized = normalizeArticle(data || {}, TYPE_TITLE_MAP[pageType.value] || '文章详情');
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
	pageType.value = options.type || 'user';
	articleId.value = options.id || '';
	loadArticle();
});
</script>

<style lang="scss">
.loading-tip {
	padding: 80rpx 0;
	text-align: center;
	font-size: 28rpx;
	color: #98a2b3;
}

.article-card {
	padding: 32rpx 28rpx;
}

.article-lead {
	font-size: 34rpx;
	font-weight: 700;
	line-height: 1.6;
	color: var(--teacher-text);
}

.article-text {
	margin-top: 22rpx;
	font-size: 28rpx;
	line-height: 1.9;
	color: var(--teacher-subtext);
}
</style>
