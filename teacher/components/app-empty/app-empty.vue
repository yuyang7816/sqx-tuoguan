<template>
	<view class="app-empty" :style="wrapStyle">
		<image class="app-empty__image" :src="image" mode="aspectFit" />
		<text class="app-empty__text">{{ text }}</text>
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
	.app-empty {
		width: 100%;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		padding-bottom: 40rpx;
		box-sizing: border-box;
	}

	.app-empty__image {
		width: 120rpx;
		height: 120rpx;
		opacity: 0.88;
	}

	.app-empty__text {
		margin-top: 20rpx;
		font-size: 26rpx;
		line-height: 1.6;
		color: var(--teacher-muted, #bcc4d2);
	}
</style>
