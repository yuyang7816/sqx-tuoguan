<template>
	<view>
		<web-view v-if="url" :src="url"></web-view>
	</view>
</template>

<script setup>
	import { ref } from 'vue';
	import { onLoad } from '@dcloudio/uni-app';

	const url = ref('');

	onLoad((option) => {
		const raw = option?.url || '';
		if (!raw) {
			return;
		}
		try {
			url.value = decodeURIComponent(raw);
		} catch (e) {
			url.value = raw;
		}
	});
</script>

<style>
</style>
