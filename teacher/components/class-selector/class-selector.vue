<template>
	<up-popup :show="show" mode="bottom" :round="32" @close="close">
		<view class="class-popup">
			<view class="class-popup__head">
				<view>
					<view class="class-popup__title">{{ title }}</view>
					<view class="class-popup__desc">{{ description }}</view>
				</view>
				<view class="class-popup__close" @click="close">
					<up-icon name="close" size="16" color="#98A2B3" />
				</view>
			</view>
			<scroll-view scroll-y enable-flex class="class-popup__body">
				<view v-for="group in classGroups" :key="group.gradeId || group.gradeName" class="class-group">
					<view class="class-group__title">{{ group.gradeName || '未分年级' }}</view>
					<view class="class-group__list">
						<view v-for="item in group.classes" :key="item.classId" class="class-option"
							:class="{ 'class-option--active': isSelected(item) }" @click="selectClass(item)">
							<view>
								<view class="class-option__name">{{ item.className }}</view>
								<view class="class-option__meta">{{ item.gradeName }} · {{ item.studentCount || 0 }} 位学员</view>
							</view>
							<up-icon
								:name="isSelected(item) ? 'checkmark-circle-fill' : 'arrow-right'"
								size="18"
								:color="isSelected(item) ? '#FF8C42' : '#CBD5E1'" />
						</view>
					</view>
				</view>
			</scroll-view>
			<view v-if="showConfirm" class="class-popup__footer">
				<view class="class-popup__btn" @click="confirm">确认选择</view>
			</view>
		</view>
	</up-popup>
</template>

<script setup>
	import { ref, watch } from 'vue';
	import { getTeacherClassList, isSuccess, getErrorMessage } from '@/common/teacherHostingApi';

	const props = defineProps({
		show: {
			type: Boolean,
			default: false
		},
		selectedClassId: {
			type: [Number, String],
			default: ''
		},
		title: {
			type: String,
			default: '选择年级与班级'
		},
		description: {
			type: String,
			default: '请选择学员所属班级，年级将自动带出'
		},
		showConfirm: {
			type: Boolean,
			default: false
		}
	});

	const emit = defineEmits(['close', 'confirm', 'select']);

	const classGroups = ref([]);
	const selectedItem = ref(null);

	function isSelected(item) {
		return `${item.classId}` === `${props.selectedClassId}` ||
			(selectedItem.value && `${item.classId}` === `${selectedItem.value.classId}`);
	}

	function selectClass(item) {
		selectedItem.value = item;
		if (!props.showConfirm) {
			emit('select', item);
			close();
		}
	}

	function close() {
		emit('close');
	}

	function confirm() {
		if (selectedItem.value) {
			emit('confirm', selectedItem.value);
		}
		close();
	}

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
					schoolId: item.schoolId || '',
					gradeId: item.gradeId || group.gradeId || '',
					gradeName: item.gradeName || group.gradeName || '',
					studentCount: item.studentCount || 0,
					current: !!item.current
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
				className: item.className || item.name || '未命名班级',
				schoolId: item.schoolId || '',
				gradeId: item.gradeId || '',
				gradeName: item.gradeName || '',
				studentCount: item.studentCount || 0,
				current: !!item.current
			});
			return acc;
		}, {});
		return Object.values(groups);
	}

	async function loadClassGroups() {
		const res = await getTeacherClassList();
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res, '获取班级列表失败'),
				icon: 'none'
			});
			return;
		}
		classGroups.value = normalizeClassGroups(res.data || []);
	}

	watch(() => props.show, (val) => {
		if (val) {
			loadClassGroups();
			selectedItem.value = null;
		}
	});
</script>

<style lang="scss" scoped>
	.class-popup {
		padding: 28rpx 28rpx calc(28rpx + env(safe-area-inset-bottom));
		background: #ffffff;
		border-top-left-radius: 32rpx;
		border-top-right-radius: 32rpx;
		box-sizing: border-box;
	}

	.class-popup__head {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 20rpx;
	}

	.class-popup__title {
		font-size: 34rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.class-popup__desc {
		margin-top: 8rpx;
		font-size: 24rpx;
		color: var(--teacher-muted);
	}

	.class-popup__close {
		width: 56rpx;
		height: 56rpx;
		border-radius: 18rpx;
		background: #f7f9fc;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.class-popup__body {
		height: 48vh;
		margin-top: 24rpx;
		box-sizing: border-box;
	}

	.class-popup__footer {
		margin-top: 24rpx;
	}

	.class-popup__btn {
		height: 88rpx;
		border-radius: 999rpx;
		background: linear-gradient(135deg, #ff9b57 0%, #ff8440 100%);
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 30rpx;
		font-weight: 700;
		color: #ffffff;
	}

	.class-group+.class-group {
		margin-top: 28rpx;
	}

	.class-group__title {
		font-size: 26rpx;
		font-weight: 700;
		color: var(--teacher-primary);
	}

	.class-group__list {
		display: flex;
		flex-direction: column;
		gap: 16rpx;
		margin-top: 16rpx;
	}

	.class-option {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 24rpx 22rpx;
		border-radius: 24rpx;
		background: #f7f9fc;
		border: 2rpx solid transparent;
	}

	.class-option--active {
		background: #fff4eb;
		border-color: rgba(255, 140, 66, 0.22);
	}

	.class-option__name {
		font-size: 30rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.class-option__meta {
		margin-top: 8rpx;
		font-size: 24rpx;
		color: var(--teacher-muted);
	}
</style>
