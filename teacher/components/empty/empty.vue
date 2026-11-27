<template>
	<view class="empty-wrap" :style="wrapStyle">
		<image class="empty-image" :src="image" mode="aspectFit" />
		<text class="empty-text">{{ text }}</text>
	</view>
</template>

<script setup>
	import { computed } from 'vue';

	const props = defineProps({
		text: {
			type: String,
			default: '暂无数据'
		},
		image: {
			type: String,
			default: '/static/image/emptyIcon.png'
		},
		top: {
			type: String,
			default: '120rpx'
		}
	});

	const wrapStyle = computed(() => ({
		paddingTop: props.top
	}));
</script>

<style lang="scss">
	.empty-wrap {
		width: 100%;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		padding-bottom: 40rpx;
		box-sizing: border-box;
	}

	.empty-image {
		width: 108rpx;
		height: 108rpx;
		opacity: 0.92;
	}

	.empty-text {
		margin-top: 18rpx;
		font-size: 26rpx;
		line-height: 1.6;
		color: var(--teacher-muted);
	}
</style>
