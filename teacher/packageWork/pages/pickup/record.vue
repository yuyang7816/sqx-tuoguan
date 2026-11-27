<template>
  <view class="teacher-page">
    <teacher-nav title="接送记录" background="#ffffff" />
	    <view class="teacher-content pickup-record-page">
	      <view class="teacher-grid-2 filter-grid">
	        <view class="filter-item teacher-card" @click="openDatePicker">
	          <up-icon name="calendar" size="18" color="#98A2B3" />
	          <text>{{ selectedDate }}</text>
	        </view>
        <view class="filter-item teacher-card">
          <up-icon name="account" size="18" color="#98A2B3" />
          <text>全部学员</text>
        </view>
      </view>

      <view v-if="pickupRecord.length" class="record-list">
        <view v-for="item in pickupRecord" :key="item.id" class="teacher-card record-card">
          <view class="record-card__head">
            <view class="record-card__user">
              <view class="record-avatar">
                <image class="record-avatar__img" :class="{ 'record-avatar__img--logo': !item.studentAvatar }"
                  :src="item.studentAvatar || avatar"
                  :mode="item.studentAvatar ? 'aspectFill' : 'aspectFit'" />
              </view>
              <view class="record-card__main">
                <view class="record-card__name">{{ item.name }}</view>
								<view class="record-card__id">学号：{{ item.studentNo || '--' }}</view>
              </view>
            </view>
            <view class="record-card__meta">
				<view class="record-card__time">{{ item.time }}</view>
				<view class="record-status">{{ item.state }}</view>
			</view>
          </view>

          <view class="record-card__panel">
            <view class="record-card__details">
              <view class="detail-row">
                <up-icon name="account" size="16" color="#98A2B3" />
                <text>接送人：{{ item.guardian }}</text>
              </view>
              <view class="detail-row">
                <up-icon name="checkmark-circle" size="16" color="#98A2B3" />
					<text>验证方式：{{ item.verifyMethod }}</text>
				</view>
			</view>
          </view>
        </view>
	      </view>
		  <app-empty v-else text="暂时没有接送记录" top="90rpx" />
		  <up-datetime-picker v-model="pickerValue" :show="showDatePicker" mode="date" @confirm="handleDateConfirm"
			@cancel="showDatePicker = false" @close="showDatePicker = false"></up-datetime-picker>
		  <login-required-popup />
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue';
import { onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app';
import { requireLogin } from '@/common/auth.js';
import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
import { getErrorMessage, getPickupRecords, getSelectedClassId, isPageFinished, isSuccess, normalizePickup, unwrapPageRecords } from '@/common/teacherHostingApi';
import { formatDate, resolvePickerTimestamp, toTimestamp } from '@/common/dateUtil.js';
import { PAGE_LIMIT, runListRequest } from '@/common/pageList.js';

const avatar = '/static/logo.png';
const pickupRecord = ref([]);
const page = ref(1);
const loading = ref(false);
const finished = ref(false);

const selectedDate = ref(formatDate(Date.now()));
const showDatePicker = ref(false);
const pickerValue = ref(Date.now());

const openDatePicker = () => {
	pickerValue.value = toTimestamp(selectedDate.value);
	showDatePicker.value = true;
};

const handleDateConfirm = (event) => {
	const timestamp = resolvePickerTimestamp(event);
	if (timestamp == null) {
		return;
	}
	selectedDate.value = formatDate(timestamp);
	showDatePicker.value = false;
	loadRecords(true, { showLoading: true });
};

async function loadRecords(reset = false, { showLoading = reset } = {}) {
	if (!requireLogin()) {
		return;
	}
	if (loading.value) {
		return;
	}
	if (!reset && finished.value) {
		return;
	}
	loading.value = true;
	try {
		await runListRequest({
			showLoading,
			runner: async () => {
				if (reset) {
					page.value = 1;
					finished.value = false;
				}
				const res = await getPickupRecords({
					page: page.value,
					limit: PAGE_LIMIT,
					classId: getSelectedClassId(),
					recordDate: selectedDate.value
				});
				if (!isSuccess(res)) {
					uni.showToast({ title: getErrorMessage(res), icon: 'none' });
					return;
				}
				const records = unwrapPageRecords(res.data).map(normalizePickup);
				pickupRecord.value = reset ? records : [...pickupRecord.value, ...records];
				finished.value = isPageFinished(res.data, pickupRecord.value.length);
				if (!finished.value) {
					page.value += 1;
				}
			}
		});
	} finally {
		loading.value = false;
	}
}

onShow(() => {
	loadRecords(true, { showLoading: !pickupRecord.value.length });
});

onPullDownRefresh(() => {
	loadRecords(true, { showLoading: true });
});

onReachBottom(() => {
	loadRecords(false, { showLoading: false });
});
</script>

<style lang="scss">
.pickup-record-page {
  padding-top: 10rpx;
}

.filter-grid {
  margin-top: 6rpx;
}

.filter-item {
  height: 78rpx;
  padding: 0 22rpx;
  display: flex;
  align-items: center;
  gap: 12rpx;
  font-size: 30rpx;
  font-weight: 600;
  color: #475467;
}

.record-list {
  margin-top: 24rpx;
}

.record-card {
  padding: 28rpx;
}

.record-card__head,
.record-card__user,
.record-card__panel,
.detail-row {
  display: flex;
  align-items: center;
}

.record-card__head {
  justify-content: space-between;
  gap: 20rpx;
}

.record-card__user {
  gap: 18rpx;
  flex: 1;
  min-width: 0;
}

.record-avatar {
  width: 74rpx;
  height: 74rpx;
  border-radius: 22rpx;
  overflow: hidden;
  background: linear-gradient(180deg, #f8fafc 0%, #ffffff 100%);
  display: flex;
  align-items: center;
  justify-content: center;
}

.record-avatar__img {
  width: 100%;
  height: 100%;
}

.record-avatar__img--logo {
  width: 56rpx;
  height: 56rpx;
}

.record-card__main {
  min-width: 0;
}

.record-card__name {
  font-size: 36rpx;
  font-weight: 700;
  color: #1f2937;
}

.record-card__id {
  margin-top: 8rpx;
  font-size: 26rpx;
  color: #98A2B3;
}

.record-card__meta {
  text-align: right;
  flex: 0 0 auto;
}

.record-card__time {
  font-size: 26rpx;
  color: #5B9DFF;
}

.record-status {
  margin-top: 22rpx;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 118rpx;
  height: 44rpx;
  padding: 0 18rpx;
  border-radius: 999rpx;
  background: #eafbf4;
  color: #22c58b;
  font-size: 24rpx;
  font-weight: 600;
}

.record-card__panel {
  margin-top: 22rpx;
  padding: 22rpx;
  border-radius: 28rpx;
  background: #f7f8fc;
  justify-content: space-between;
  gap: 18rpx;
}

.record-card__details {
  flex: 1;
  min-width: 0;
}

.detail-row {
  gap: 12rpx;
  font-size: 28rpx;
  font-weight: 600;
  color: #667085;
  line-height: 1.6;
}

.detail-row + .detail-row {
  margin-top: 18rpx;
}

</style>
