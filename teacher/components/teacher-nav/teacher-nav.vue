<template>
  <up-navbar :title="title" :bgColor="resolvedBgColor" :statusBarBgColor="resolvedStatusBarBgColor" :titleColor="titleColor"
    :leftIcon="showBack ? 'arrow-left' : ''" :leftIconColor="iconColor" :autoBack="false" :fixed="fixed"
    :placeholder="placeholder" :border="border" @leftClick="handleBack" @rightClick="handleRightClick">
    <template #center>
      <view v-if="avatar || subtitle" class="teacher-nav__center-rich">
        <image v-if="avatar" class="teacher-nav__avatar" :src="avatar" mode="aspectFill" />
        <view class="teacher-nav__text-wrap">
          <text class="teacher-nav__title" :style="{ color: titleColor }">{{ title }}</text>
          <text v-if="subtitle" class="teacher-nav__subtitle" :style="{ color: subtitleColor }">{{ subtitle }}</text>
        </view>
      </view>
      <text v-else class="teacher-nav__title teacher-nav__title--single" :style="{ color: titleColor }">{{ title }}</text>
    </template>
    <template v-if="showBack" #left>
      <view class="teacher-nav__icon-shell" :style="iconShellStyle" @click.stop="handleBack">
        <up-icon name="arrow-left" size="18" :color="iconColor" />
      </view>
    </template>
    <template v-if="displayActions.length" #right>
      <view class="teacher-nav__slot-row teacher-nav__slot-row--right">
        <view
          v-for="action in displayActions"
          :key="action.name"
          class="teacher-nav__action"
          :class="action.useText ? 'teacher-nav__action--text' : 'teacher-nav__icon-shell'"
          :style="action.useText ? null : iconShellStyle"
          @click.stop="emitAction(action.name)"
        >
          <text v-if="action.useText" class="teacher-nav__action-text">{{ action.text }}</text>
          <up-icon v-else :name="action.icon || 'more-dot-fill'" size="18" :color="action.color || iconColor" />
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
  titleColor: { type: String, default: '#1F2937' },
  subtitleColor: { type: String, default: '#6B7280' },
  iconColor: { type: String, default: '#64748B' },
  buttonBackground: { type: String, default: 'rgba(255, 255, 255, 0.9)' },
  rightActions: { type: Array, default: () => [] },
  fallbackUrl: { type: String, default: '/pages/index/index' }
});

const emit = defineEmits(['action', 'back']);

const resolvedBgColor = computed(() => props.background.includes('gradient') ? 'transparent' : props.background);
const resolvedStatusBarBgColor = computed(() => props.statusBarBgColor || resolvedBgColor.value);
const iconShellStyle = computed(() => ({
  background: props.buttonBackground
}));

const actionLabel = (item = {}) => {
  const map = {
    edit: '编辑',
    archive: '归档',
    delete: '删除',
    printer: '导出打印',
    more: '更多',
    clock: '历史记录',
    share: '分享',
    'read-all': '全部已读'
  };
  return item.text || map[item.name] || item.name || '操作';
};

/**
 * 导航栏规则：
 * - 单个带文案操作：允许右侧文字按钮（如「全部已读」）
 * - 多个操作：只展示一个「更多」图标，避免挤压标题/遮挡内容
 */
const displayActions = computed(() => {
  const list = props.rightActions || [];
  if (!list.length) {
    return [];
  }
  if (list.length === 1) {
    const only = list[0];
    return [{
      ...only,
      useText: !!only.text
    }];
  }
  return [{
    name: '__nav_more__',
    icon: 'more-dot-fill',
    useText: false
  }];
});

const openMoreSheet = () => {
  uni.showActionSheet({
    itemList: props.rightActions.map((item) => actionLabel(item)),
    success: ({ tapIndex }) => {
      const target = props.rightActions[tapIndex];
      if (target) {
        emit('action', target.name);
      }
    }
  });
};

const emitAction = (name) => {
  if (name === '__nav_more__') {
    openMoreSheet();
    return;
  }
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
  const first = displayActions.value[0];
  if (first) {
    emitAction(first.name);
  }
};
</script>

<style lang="scss">
.teacher-nav__center-rich {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 14rpx;
  max-width: 420rpx;
  margin: 0 auto;
}

.teacher-nav__avatar {
  width: 56rpx;
  height: 56rpx;
  border-radius: 18rpx;
  flex-shrink: 0;
}

.teacher-nav__text-wrap {
  min-width: 0;
}

.teacher-nav__title {
  display: block;
  font-size: 32rpx;
  font-weight: 700;
  line-height: 1.2;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.teacher-nav__title--single {
  max-width: 420rpx;
  text-align: center;
}

.teacher-nav__subtitle {
  display: block;
  margin-top: 6rpx;
  font-size: 22rpx;
  line-height: 1.2;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.teacher-nav__slot-row {
  display: flex;
  align-items: center;
  gap: 12rpx;
  height: 100%;
}

.teacher-nav__slot-row--right {
  max-width: 220rpx;
  justify-content: flex-end;
  /* #ifdef MP-WEIXIN */
  /* 右侧贴近胶囊，控件略放大以匹配胶囊视觉权重 */
  padding-right: 4rpx;
  margin-right: 0;
  max-width: 220rpx;
  /* #endif */
}

.teacher-nav__icon-shell,
.teacher-nav__action {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 64rpx;
  height: 64rpx;
  padding: 0;
  border-radius: 18rpx;
  background: rgba(255, 255, 255, 0.92);
  box-sizing: border-box;
  flex-shrink: 0;
}

.teacher-nav__action--text {
  width: auto;
  min-width: 120rpx;
  padding: 0 22rpx;
  background: linear-gradient(135deg, #ff9b57 0%, #ff8440 100%);
  box-shadow: 0 8rpx 18rpx rgba(255, 140, 66, 0.22);
}

.teacher-nav__action-text {
  font-size: 24rpx;
  font-weight: 600;
  color: #ffffff;
  white-space: nowrap;
}
</style>
