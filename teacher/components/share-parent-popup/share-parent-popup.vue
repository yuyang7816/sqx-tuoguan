<template>
  <up-popup :show="show" mode="bottom" round="24" @close="close">
    <view class="share-popup">
      <view class="share-popup__head">
        <text class="share-popup__title">选择家长</text>
        <text class="share-popup__close" @click="close">取消</text>
      </view>
      <view class="share-popup__actions">
        <text class="share-popup__link" @click="selectAll">全选</text>
        <text class="share-popup__link" @click="clearAll">清空</text>
        <text class="share-popup__count">已选 {{ selectedKeys.length }} 人</text>
      </view>
      <scroll-view scroll-y class="share-popup__list">
        <view v-if="loading" class="share-popup__tip">加载中...</view>
        <view v-else-if="!groups.length" class="share-popup__tip">暂无可通知的家长账号</view>
        <view v-for="group in groups" :key="group.studentId" class="share-group">
          <view class="share-group__title">{{ group.studentName || '学员' }}</view>
          <view
            v-for="item in group.parents"
            :key="item.key"
            class="share-item"
            :class="{ 'share-item--active': selectedKeys.includes(item.key) }"
            @click="toggle(item.key)"
          >
            <view class="share-item__check">{{ selectedKeys.includes(item.key) ? '✓' : '' }}</view>
            <view class="share-item__main">
              <text class="share-item__name">{{ item.parentName || '家长' }}{{ item.relation ? `（${item.relation}）` : '' }}</text>
              <text class="share-item__phone">{{ item.parentPhone || '未填写手机号' }}{{ item.primary ? ' · 主家长' : '' }}</text>
            </view>
          </view>
        </view>
      </scroll-view>
      <view class="share-popup__footer">
        <up-button
          type="primary"
          shape="circle"
          :customStyle="confirmBtn"
          :disabled="!selectedKeys.length || sending"
          @click="confirm"
        >{{ sending ? '发送中...' : '确认发送' }}</up-button>
      </view>
    </view>
  </up-popup>
</template>

<script setup>
import { computed, ref, watch } from 'vue';
import {
  getErrorMessage,
  getShareParents,
  isSuccess,
  sharePrintErrorBook
} from '@/common/teacherHostingApi';

const props = defineProps({
  show: { type: Boolean, default: false },
  wrongQuestionId: { type: [String, Number], default: '' },
  exportType: { type: String, default: 'retry' },
  limit: { type: Number, default: undefined },
  sameQuestions: { type: Array, default: () => [] },
  sending: { type: Boolean, default: false }
});

const emit = defineEmits(['update:show', 'success', 'update:sending']);

const loading = ref(false);
const parents = ref([]);
const selectedKeys = ref([]);

const confirmBtn = {
  background: 'var(--teacher-primary)',
  border: 'none',
  height: '88rpx',
  boxShadow: '0 16rpx 28rpx rgba(255,140,66,0.24)'
};

const groups = computed(() => {
  const map = new Map();
  parents.value.forEach((item) => {
    const studentId = item.studentId;
    if (!map.has(studentId)) {
      map.set(studentId, {
        studentId,
        studentName: item.studentName || '学员',
        parents: []
      });
    }
    map.get(studentId).parents.push(item);
  });
  return Array.from(map.values());
});

function close() {
  emit('update:show', false);
}

function itemKey(item) {
  return `${item.studentId}_${item.parentUserId}`;
}

function toggle(key) {
  if (selectedKeys.value.includes(key)) {
    selectedKeys.value = selectedKeys.value.filter((k) => k !== key);
  } else {
    selectedKeys.value = [...selectedKeys.value, key];
  }
}

function selectAll() {
  selectedKeys.value = parents.value.map((item) => item.key);
}

function clearAll() {
  selectedKeys.value = [];
}

async function loadParents() {
  if (!props.wrongQuestionId) {
    parents.value = [];
    selectedKeys.value = [];
    return;
  }
  loading.value = true;
  try {
    const res = await getShareParents(props.wrongQuestionId);
    if (!isSuccess(res)) {
      parents.value = [];
      selectedKeys.value = [];
      uni.showToast({ title: getErrorMessage(res, '加载家长失败'), icon: 'none' });
      return;
    }
    const list = Array.isArray(res.data) ? res.data : [];
    parents.value = list.map((item) => ({
      ...item,
      key: itemKey(item)
    }));
    selectedKeys.value = parents.value.map((item) => item.key);
  } catch (error) {
    parents.value = [];
    selectedKeys.value = [];
    uni.showToast({ title: '网络异常，请稍后重试', icon: 'none' });
  } finally {
    loading.value = false;
  }
}

async function confirm() {
  if (!selectedKeys.value.length || props.sending) {
    return;
  }
  const selected = parents.value.filter((item) => selectedKeys.value.includes(item.key));
  if (!selected.length) {
    uni.showToast({ title: '请选择家长', icon: 'none' });
    return;
  }
  const recipients = selected.map((item) => ({
    studentId: item.studentId,
    parentUserId: item.parentUserId
  }));
  const studentIds = [...new Set(selected.map((item) => item.studentId))];
  const parentUserIds = [...new Set(selected.map((item) => item.parentUserId))];
  emit('update:sending', true);
  try {
    const payload = {
      wrongQuestionId: props.wrongQuestionId,
      exportType: props.exportType || 'retry',
      studentIds,
      parentUserIds,
      recipients
    };
    if (props.exportType === 'same') {
      payload.limit = props.limit;
      payload.sameQuestions = props.sameQuestions || [];
    }
    const res = await sharePrintErrorBook(payload);
    if (!isSuccess(res)) {
      uni.showToast({ title: getErrorMessage(res, '发送失败'), icon: 'none' });
      return;
    }
    const count = Number(res.data || 0);
    uni.showToast({ title: count > 0 ? `已通知 ${count} 位家长` : '已发送', icon: 'none' });
    emit('success', count);
    close();
  } catch (error) {
    uni.showToast({ title: (error && error.message) || '发送失败，请稍后重试', icon: 'none' });
  } finally {
    emit('update:sending', false);
  }
}

watch(
  () => props.show,
  (visible) => {
    if (visible) {
      loadParents();
    }
  }
);
</script>

<style lang="scss" scoped>
.share-popup {
  padding: 28rpx 28rpx calc(24rpx + env(safe-area-inset-bottom));
  background: #fff;
}

.share-popup__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12rpx;
}

.share-popup__title {
  font-size: 34rpx;
  font-weight: 700;
  color: #1f2937;
}

.share-popup__close {
  font-size: 28rpx;
  color: #98a2b3;
}

.share-popup__actions {
  display: flex;
  align-items: center;
  gap: 24rpx;
  margin-bottom: 16rpx;
}

.share-popup__link {
  font-size: 26rpx;
  color: var(--teacher-primary, #ff8c42);
}

.share-popup__count {
  margin-left: auto;
  font-size: 24rpx;
  color: #98a2b3;
}

.share-popup__list {
  max-height: 620rpx;
}

.share-popup__tip {
  padding: 80rpx 0;
  text-align: center;
  color: #98a2b3;
  font-size: 26rpx;
}

.share-group {
  margin-bottom: 18rpx;
}

.share-group__title {
  margin: 8rpx 0 12rpx;
  font-size: 26rpx;
  font-weight: 600;
  color: #667085;
}

.share-item {
  display: flex;
  align-items: center;
  gap: 18rpx;
  padding: 22rpx;
  margin-bottom: 12rpx;
  border-radius: 20rpx;
  background: #f7f8fb;
  border: 2rpx solid transparent;
}

.share-item--active {
  background: #fff7ef;
  border-color: rgba(255, 140, 66, 0.35);
}

.share-item__check {
  width: 40rpx;
  height: 40rpx;
  border-radius: 12rpx;
  border: 2rpx solid #d0d5dd;
  background: #fff;
  color: #fff;
  font-size: 24rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.share-item--active .share-item__check {
  background: var(--teacher-primary, #ff8c42);
  border-color: var(--teacher-primary, #ff8c42);
}

.share-item__main {
  flex: 1;
  min-width: 0;
}

.share-item__name {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: #1f2937;
}

.share-item__phone {
  display: block;
  margin-top: 6rpx;
  font-size: 24rpx;
  color: #98a2b3;
}

.share-popup__footer {
  margin-top: 20rpx;
}
</style>
