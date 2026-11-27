<template>
	<up-navbar :title="title" :bgColor="resolvedBgColor" :statusBarBgColor="resolvedStatusBarBgColor" :titleColor="titleColor"
		:leftIcon="showBack ? 'arrow-left' : ''" :leftIconColor="iconColor" :autoBack="false" :fixed="fixed"
		:placeholder="placeholder" :border="border" @leftClick="handleBack" @rightClick="handleRightClick">
		<template #center>
			<view v-if="avatar || subtitle" class="parent-nav__center-rich">
				<image v-if="avatar" class="parent-nav__avatar" :src="avatar" mode="aspectFill" />
				<view class="parent-nav__text-wrap">
					<text class="parent-nav__title" :style="{ color: titleColor }">{{ title }}</text>
					<text v-if="subtitle" class="parent-nav__subtitle" :style="{ color: subtitleColor }">{{ subtitle }}</text>
				</view>
			</view>
			<text v-else class="parent-nav__title parent-nav__title--single" :style="{ color: titleColor }">{{ title }}</text>
		</template>
		<template v-if="leftExtraActions.length" #left>
			<view class="parent-nav__slot-row parent-nav__slot-row--left">
			<view v-if="showBack" class="parent-nav__icon-shell" :style="iconShellStyle" @click.stop="handleBack">
				<up-icon name="arrow-left" size="18" :color="iconColor" />
			</view>
			<view v-for="action in leftExtraActions" :key="action.name" class="parent-nav__action"
				:class="action.text ? 'parent-nav__action--text' : 'parent-nav__icon-shell'" :style="action.text ? null : iconShellStyle" @click.stop="emitAction(action.name)">
					<text v-if="action.text" class="parent-nav__action-text">{{ action.text }}</text>
					<up-icon v-else :name="action.icon" size="18" :color="action.color || iconColor" />
				</view>
			</view>
		</template>
		<template v-else-if="showBack" #left>
			<view class="parent-nav__icon-shell" :style="iconShellStyle" @click.stop="handleBack">
				<up-icon name="arrow-left" size="18" :color="iconColor" />
			</view>
		</template>
		<template v-if="rightVisibleActions.length" #right>
			<view class="parent-nav__slot-row parent-nav__slot-row--right">
				<view v-for="action in rightVisibleActions" :key="action.name" class="parent-nav__action"
					:class="action.text ? 'parent-nav__action--text' : 'parent-nav__icon-shell'" :style="action.text ? null : iconShellStyle" @click.stop="emitAction(action.name)">
					<text v-if="action.text" class="parent-nav__action-text">{{ action.text }}</text>
					<up-icon v-else :name="action.icon" size="18" :color="action.color || iconColor" />
				</view>
			</view>
		</template>
	</up-navbar>
</template>

<script setup>
	import { computed } from 'vue';

	const props = defineProps({
		title: { type: String, default: '' },
		subtitle: { type: String, default: '' },
		avatar: { type: String, default: '' },
		showBack: { type: Boolean, default: true },
		fixed: { type: Boolean, default: true },
		placeholder: { type: Boolean, default: true },
		border: { type: Boolean, default: false },
		background: { type: String, default: '#ffffff' },
		statusBarBgColor: { type: String, default: '' },
		titleColor: { type: String, default: '#273142' },
		subtitleColor: { type: String, default: '#98a2b3' },
		iconColor: { type: String, default: '#64748B' },
		buttonBackground: { type: String, default: 'rgba(255, 255, 255, 0.9)' },
		rightActions: { type: Array, default: () => [] },
		fallbackUrl: { type: String, default: '/pages/index/index' }
	});

	const emit = defineEmits(['action', 'back']);
	let isMiniProgram = false;

	// #ifdef MP
	isMiniProgram = true;
	// #endif

	const resolvedBgColor = computed(() => props.background || '#ffffff');
	const resolvedStatusBarBgColor = computed(() => props.statusBarBgColor || resolvedBgColor.value);
	const leftExtraActions = computed(() => isMiniProgram ? props.rightActions : []);
	const rightVisibleActions = computed(() => isMiniProgram ? [] : props.rightActions);
	const iconShellStyle = computed(() => ({
		background: props.buttonBackground
	}));

	const emitAction = (name) => {
		emit('action', name);
	};

	const handleBack = () => {
		emit('back');
		const pages = getCurrentPages();
		if (pages.length > 1) {
			uni.navigateBack();
			return;
		}
		uni.switchTab({
			url: props.fallbackUrl
		});
	};

	const handleRightClick = () => {
		const first = rightVisibleActions.value[0];
		if (first) {
			emitAction(first.name);
		}
	};
</script>

<style lang="scss">
	.parent-nav__center-rich {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 14rpx;
		max-width: 420rpx;
		margin: 0 auto;
	}

	.parent-nav__avatar {
		width: 56rpx;
		height: 56rpx;
		border-radius: 18rpx;
		flex-shrink: 0;
	}

	.parent-nav__text-wrap {
		min-width: 0;
	}

	.parent-nav__title {
		display: block;
		font-size: 32rpx;
		font-weight: 700;
		line-height: 1.2;
		white-space: nowrap;
		overflow: hidden;
		text-overflow: ellipsis;
	}

	.parent-nav__title--single {
		max-width: 420rpx;
		text-align: center;
	}

	.parent-nav__subtitle {
		display: block;
		margin-top: 6rpx;
		font-size: 22rpx;
		line-height: 1.2;
		white-space: nowrap;
		overflow: hidden;
		text-overflow: ellipsis;
	}

	.parent-nav__slot-row {
		display: flex;
		align-items: center;
		gap: 12rpx;
	}

	.parent-nav__slot-row--left,
	.parent-nav__slot-row--right {
		height: 100%;
	}

	.parent-nav__icon-shell,
	.parent-nav__action {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		min-width: 64rpx;
		height: 64rpx;
		padding: 0 16rpx;
		border-radius: 20rpx;
		background: rgba(255, 255, 255, 0.9);
		box-sizing: border-box;
	}

	.parent-nav__action--text {
		min-width: 120rpx;
		padding: 0 22rpx;
		background: linear-gradient(135deg, #ff9d53 0%, #ff7f3b 100%);
	}

	.parent-nav__action-text {
		font-size: 24rpx;
		font-weight: 600;
		color: #ffffff;
		white-space: nowrap;
	}
</style>
