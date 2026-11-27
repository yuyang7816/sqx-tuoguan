<template>
  <view class="teacher-page errorbook-page">
    <teacher-nav title="学生错题本" background="#ffffff" />
    <view class="teacher-content errorbook-page__body">
      <view class="filter-top">
        <view class="filter-select" @click="openGradePicker">
          <text class="filter-select__text">{{ selectedGradeLabel }}</text>
          <up-icon name="arrow-down" size="12" color="#98A2B3" />
        </view>
        <view class="filter-select" @click="openClassPicker">
          <text class="filter-select__text">{{ selectedClassLabel }}</text>
          <up-icon name="arrow-down" size="12" color="#98A2B3" />
        </view>
        <view class="search-box teacher-search-shell">
          <up-search v-model="keyword" placeholder="搜索学生姓名" :showAction="false" bgColor="#FFFFFF"
            @search="loadStudents" @clear="loadStudents" />
        </view>
      </view>

      <view v-if="loading" class="loading-tip">加载中...</view>
      <view v-else-if="studentList.length" class="student-list">
        <view v-for="item in studentList" :key="item.id" class="teacher-card student-row">
          <view class="student-row__left">
            <up-avatar :src="item.avatar || defaultAvatar" size="48" />
            <view class="student-row__info">
              <view class="student-row__name">{{ item.name || '--' }}</view>
              <view class="teacher-desc">{{ item.gradeClassText || '--' }}</view>
            </view>
          </view>
          <view class="student-row__actions">
            <view class="teacher-pill pill-orange" @click.stop="openErrorBook(item)">错题本</view>
            <view class="teacher-pill pill-gray" @click.stop="openEdit(item)">编辑</view>
            <view class="teacher-pill pill-pink" @click.stop="handleDelete(item)">删除</view>
          </view>
        </view>
      </view>
      <app-empty v-else text="暂无学员数据" top="120rpx" />
    </view>

    <view class="teacher-bottom-bar errorbook-page__bottom action-row">
      <up-button shape="circle" :customStyle="ghostBtn" @click="openPending">待核销</up-button>
      <up-button type="primary" shape="circle" :customStyle="primaryBtn" @click="openAddStudent">添加学生</up-button>
      <up-button shape="circle" :customStyle="ghostBtn" @click="openAddError">添加错题</up-button>
    </view>

    <up-picker :show="pickerVisible" :columns="pickerColumns" keyName="label" @confirm="handlePickerConfirm"
      @cancel="pickerVisible = false" @close="pickerVisible = false" />
    <login-required-popup />
  </view>
</template>

<script setup>
import { computed, ref } from 'vue';
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app';
import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
import AppEmpty from '@/components/app-empty/app-empty.vue';
import { requireLogin } from '@/common/auth.js';
import {
  getErrorMessage,
  getStudents,
  getTeacherClassList,
  isSuccess,
  normalizeTeacherStudent,
  removeStudentFromClass
} from '@/common/teacherHostingApi';
import { runListRequest } from '@/common/pageList.js';

const defaultAvatar = '/static/logo.png';
const keyword = ref('');
const loading = ref(false);
const studentList = ref([]);
const classGroupOptions = ref([]);
const selectedGradeId = ref('');
const selectedClassId = ref('');
const pickerVisible = ref(false);
const activePicker = ref('');
const primaryBtn = {
  background: 'var(--teacher-primary)',
  border: 'none',
  flex: 1,
  height: '88rpx',
  boxShadow: '0 16rpx 28rpx rgba(255, 140, 66, 0.22)'
};
const ghostBtn = {
  background: '#FFFFFF',
  color: 'var(--teacher-primary)',
  border: '2rpx solid #FFC9A8',
  flex: 1,
  height: '88rpx'
};

const classOptions = computed(() => {
  const allClasses = classGroupOptions.value.flatMap((group) => (group.classes || []).map((item) => ({
    classId: item.classId || '',
    className: item.className || '未命名班级',
    gradeId: item.gradeId || group.gradeId || '',
    gradeName: item.gradeName || group.gradeName || ''
  })));
  if (!selectedGradeId.value) {
    return allClasses;
  }
  return allClasses.filter((item) => `${item.gradeId}` === `${selectedGradeId.value}`);
});

const gradeOptions = computed(() => classGroupOptions.value.map((group) => ({
  gradeId: group.gradeId || '',
  gradeName: group.gradeName || '未分年级'
})));

const selectedGradeLabel = computed(() => {
  if (!selectedGradeId.value) {
    return '全部年级';
  }
  const target = gradeOptions.value.find((item) => `${item.gradeId}` === `${selectedGradeId.value}`);
  return (target && target.gradeName) || '全部年级';
});

const selectedClassLabel = computed(() => {
  if (!selectedClassId.value) {
    return '全部班级';
  }
  const target = classOptions.value.find((item) => `${item.classId}` === `${selectedClassId.value}`);
  return (target && target.className) || '全部班级';
});

const pickerColumns = computed(() => {
  if (activePicker.value === 'grade') {
    return [[
      { label: '全部年级', value: '' },
      ...gradeOptions.value.map((item) => ({
        label: item.gradeName,
        value: `${item.gradeId}`
      }))
    ]];
  }
  return [[
    { label: '全部班级', value: '' },
    ...classOptions.value.map((item) => ({
      label: item.className,
      value: `${item.classId}`
    }))
  ]];
});

function normalizeClassGroups(rawList = []) {
  if (!rawList.length) {
    return [];
  }
  if (rawList[0] && Array.isArray(rawList[0].classes)) {
    return rawList.map((group) => ({
      gradeId: group.gradeId || '',
      gradeName: group.gradeName || '未分年级',
      classes: (group.classes || []).map((item) => ({
        classId: item.classId || item.id || '',
        className: item.className || item.name || '未命名班级',
        gradeId: item.gradeId || group.gradeId || '',
        gradeName: item.gradeName || group.gradeName || ''
      }))
    })).filter((group) => group.classes.length);
  }
  const groups = rawList.reduce((acc, item) => {
    const key = `${item.gradeId || ''}-${item.gradeName || '未分年级'}`;
    if (!acc[key]) {
      acc[key] = {
        gradeId: item.gradeId || '',
        gradeName: item.gradeName || '未分年级',
        classes: []
      };
    }
    acc[key].classes.push({
      classId: item.classId || item.id || '',
      className: item.className || item.name || item.title || '未命名班级',
      gradeId: item.gradeId || '',
      gradeName: item.gradeName || ''
    });
    return acc;
  }, {});
  return Object.values(groups);
}

function normalizeStudentItem(raw = {}, classMeta = {}) {
  const base = normalizeTeacherStudent(raw);
  const gradeName = raw.gradeName || classMeta.gradeName || '';
  const className = raw.className || classMeta.className || base.className || '';
  const gradeClassText = [gradeName, className].filter((item) => item && item !== '-').join(' ') || raw.grade || '--';
  return {
    ...base,
    id: base.id || raw.studentId || '',
    gradeName,
    className,
    gradeClassText,
    classId: raw.classId || classMeta.classId || ''
  };
}

function resolveTargetClasses() {
  return classOptions.value.filter((item) => {
    if (selectedClassId.value) {
      return `${item.classId}` === `${selectedClassId.value}`;
    }
    return true;
  });
}

async function loadClassOptions() {
  const res = await getTeacherClassList();
  if (!isSuccess(res)) {
    classGroupOptions.value = [];
    return;
  }
  classGroupOptions.value = normalizeClassGroups(res.data || []);
  if (selectedClassId.value && !classOptions.value.some((item) => `${item.classId}` === `${selectedClassId.value}`)) {
    selectedClassId.value = '';
  }
  if (selectedGradeId.value && !gradeOptions.value.some((item) => `${item.gradeId}` === `${selectedGradeId.value}`)) {
    selectedGradeId.value = '';
  }
}

async function loadStudents() {
  if (!requireLogin()) {
    studentList.value = [];
    return;
  }
  const targets = resolveTargetClasses();
  if (!targets.length) {
    studentList.value = [];
    return;
  }
  loading.value = true;
  await runListRequest({
    showLoading: true,
    runner: async () => {
      try {
        const responses = await Promise.all(targets.map((item) => getStudents({
          classId: item.classId,
          keyword: keyword.value.trim()
        })));
        const merged = [];
        const seen = new Set();
        responses.forEach((res, index) => {
          if (!isSuccess(res)) {
            return;
          }
          const classMeta = targets[index] || {};
          const groups = (res.data && res.data.groups) || [];
          groups.forEach((group) => {
            (group.students || []).forEach((student) => {
              const studentId = student.studentId || student.id;
              if (!studentId || seen.has(studentId)) {
                return;
              }
              seen.add(studentId);
              merged.push(normalizeStudentItem(student, classMeta));
            });
          });
        });
        merged.sort((left, right) => (left.name || '').localeCompare(right.name || '', 'zh-CN'));
        studentList.value = merged;
        const failed = responses.find((res) => res && !isSuccess(res));
        if (failed) {
          uni.showToast({ title: getErrorMessage(failed, '部分班级加载失败'), icon: 'none' });
        }
      } catch (error) {
        studentList.value = [];
        uni.showToast({ title: '网络异常，请稍后重试', icon: 'none' });
      }
    }
  });
  loading.value = false;
}

function openGradePicker() {
  activePicker.value = 'grade';
  pickerVisible.value = true;
}

function openClassPicker() {
  activePicker.value = 'class';
  pickerVisible.value = true;
}

function handlePickerConfirm(event) {
  const selected = event.value && event.value[0];
  if (!selected) {
    pickerVisible.value = false;
    return;
  }
  if (activePicker.value === 'grade') {
    selectedGradeId.value = selected.value || '';
    selectedClassId.value = '';
  } else {
    selectedClassId.value = selected.value || '';
  }
  pickerVisible.value = false;
  loadStudents();
}

function openErrorBook(item) {
  if (!requireLogin() || !item || !item.id) {
    return;
  }
  uni.navigateTo({ url: `/packageStudent/pages/errorbook/student?studentId=${item.id}` });
}

function openEdit(item) {
  if (!requireLogin() || !item || !item.id) {
    return;
  }
  uni.navigateTo({ url: `/packageStudent/pages/profile/index?studentId=${item.id}` });
}

function handleDelete(item) {
  if (!item || !item.id) {
    return;
  }
  uni.showModal({
    title: '删除学员',
    content: `确认将学员「${item.name || ''}」从班级中移出吗？移出后该学员将不再出现在当前班级列表。`,
    confirmColor: '#FF6B81',
    success: async (res) => {
      if (!res.confirm) {
        return;
      }
      const payload = { studentId: item.id };
      if (item.classId) {
        payload.classId = item.classId;
      } else if (selectedClassId.value) {
        payload.classId = selectedClassId.value;
      }
      const result = await removeStudentFromClass(payload);
      if (!isSuccess(result)) {
        uni.showToast({ title: getErrorMessage(result, '移出失败'), icon: 'none' });
        return;
      }
      uni.showToast({ title: '已移出班级', icon: 'success' });
      loadStudents();
    }
  });
}

function openAddStudent() {
  if (!requireLogin()) {
    return;
  }
  uni.navigateTo({ url: '/packageStudent/pages/addStudent/index' });
}

function openAddError() {
  if (!requireLogin()) {
    return;
  }
  uni.navigateTo({ url: '/packageWork/pages/error/add' });
}

function openPending() {
  if (!requireLogin()) {
    return;
  }
  uni.navigateTo({ url: '/packageWork/pages/error/pending' });
}

onShow(async () => {
  if (!requireLogin()) {
    studentList.value = [];
    classGroupOptions.value = [];
    return;
  }
  await loadClassOptions();
  await loadStudents();
});

onPullDownRefresh(async () => {
  if (!requireLogin()) {
    return;
  }
  await loadClassOptions();
  await loadStudents();
});
</script>

<style lang="scss">
.errorbook-page {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

.errorbook-page__body {
  flex: 1;
  padding-bottom: calc(140rpx + constant(safe-area-inset-bottom));
  padding-bottom: calc(140rpx + env(safe-area-inset-bottom));
}

.errorbook-page__bottom {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 20;
}

.filter-top {
  display: flex;
  align-items: center;
  gap: 12rpx;
  flex-wrap: wrap;
}

.filter-select {
  min-width: 148rpx;
  height: 72rpx;
  padding: 0 18rpx;
  border-radius: 999rpx;
  background: #fff;
  border: 2rpx solid #eef2f7;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8rpx;
}

.filter-select__text {
  font-size: 24rpx;
  color: #475467;
  max-width: 120rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.search-box {
  flex: 1;
  min-width: 220rpx;
}

.loading-tip {
  margin-top: 40rpx;
  text-align: center;
  font-size: 26rpx;
  color: #98a2b3;
}

.student-list {
  margin-top: 18rpx;
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.student-row {
  padding: 24rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
  border: 2rpx solid rgba(255, 255, 255, 0.72);
}

.student-row__left,
.student-row__actions,
.action-row {
  display: flex;
  align-items: center;
}

.student-row__left {
  gap: 14rpx;
  flex: 1;
  min-width: 0;
}

.student-row__info {
  min-width: 0;
}

.student-row__name {
  font-size: 32rpx;
  font-weight: 700;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.student-row__actions {
  gap: 10rpx;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.pill-gray {
  background: #f2f4f7;
  color: #667085;
}

.pill-pink {
  background: #fff0f2;
  color: #ff6b81;
}

.action-row {
  gap: 16rpx;
}
</style>
