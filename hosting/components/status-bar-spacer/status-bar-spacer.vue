<template>
	<view class="status-bar-spacer" :style="spacerStyle" />
</template>

<script setup>
	import { computed, onMounted, ref } from 'vue'
	import { getCustomNavHeight, getStatusBarHeight } from '@/common/safeArea.js'

	const props = defineProps({
		background: { type: String, default: 'transparent' },
		/**
		 * true：按页面顶距（小程序对齐胶囊顶；H5 统一呼吸顶距）
		 * false：仅状态栏高度（已有 navbar 的页）
		 */
		capsuleAware: { type: Boolean, default: true }
	})

	const height = ref(props.capsuleAware ? getCustomNavHeight() : getStatusBarHeight())

	onMounted(() => {
		height.value = props.capsuleAware ? getCustomNavHeight() : getStatusBarHeight()
	})

	const spacerStyle = computed(() => {
		const style = { background: props.background }
		if (height.value > 0) {
			style.height = `${height.value}px`
		}
		return style
	})
</script>

<style scoped>
	.status-bar-spacer {
		width: 100%;
		flex-shrink: 0;
		/* H5 / 未读到系统高度时的兜底；与 safeArea H5_TOP_INSET 对齐 */
		min-height: constant(safe-area-inset-top);
		min-height: env(safe-area-inset-top);
		/* #ifdef H5 */
		min-height: 20px;
		/* #endif */
	}
</style>
