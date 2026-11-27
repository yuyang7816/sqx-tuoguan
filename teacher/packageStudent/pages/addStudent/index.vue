<template>
	<view class="teacher-page add-student-page">
		<teacher-nav title="添加学员" background="#fdf7ef" iconColor="#475569" buttonBackground="rgba(255,255,255,0.88)" />

		<view class="teacher-content add-student-content">
			<view class="teacher-card upload-card" @click="choosePhoto">
				<image v-if="formData.avatar" class="upload-card__preview" :src="formData.avatar" mode="aspectFill" />
				<view v-else class="upload-card__placeholder">
					<view class="upload-card__avatar-placeholder">
						<up-icon name="photo" size="34" color="#64748b" />
					</view>
					<view class="upload-card__tip">
						<up-icon name="camera" size="14" color="#b0b8c5" />
						<text>点击拍照或从相册选择</text>
					</view>
				</view>
			</view>

			<view class="teacher-card form-card">
				<view class="card-title card-title--orange">
					<up-icon name="account" size="16" color="#ff8c42" />
					<text>基本信息</text>
				</view>

				<view class="field-block">
					<view class="field-label">学员姓名</view>
					<view class="input-shell">
						<input v-model="formData.name" class="form-input" placeholder="请输入学员姓名"
							placeholder-class="form-placeholder" />
					</view>
				</view>

				<view class="field-block field-block--compact">
					<view class="field-label">性别</view>
					<view class="gender-row">
						<view class="gender-chip" :class="formData.sex === 1 ? 'gender-chip--active' : ''"
							@click="formData.sex = 1">男</view>
						<view class="gender-chip" :class="formData.sex === 2 ? 'gender-chip--active' : ''"
							@click="formData.sex = 2">女</view>
					</view>
				</view>

				<view class="field-block field-block--compact">
					<view class="field-label">年级</view>
					<view class="input-shell input-shell--select" :class="{ 'input-shell--disabled': classLocked }"
						@click="openClassSelector">
						<text class="form-input form-input--select"
							:class="{ 'form-input--placeholder': !formData.grade }">{{ formData.grade || '请选择年级' }}</text>
						<up-icon name="arrow-right" size="16" color="#CBD5E1" />
					</view>
				</view>

				<view class="field-block field-block--compact">
					<view class="field-label">班级</view>
					<view class="input-shell input-shell--select" :class="{ 'input-shell--disabled': classLocked }"
						@click="openClassSelector">
						<text class="form-input form-input--select"
							:class="{ 'form-input--placeholder': !formData.className }">{{ formData.className || '请选择班级' }}</text>
						<up-icon name="arrow-right" size="16" color="#CBD5E1" />
					</view>
				</view>

				<view class="field-block field-block--compact">
					<view class="field-label">生日</view>
					<view class="input-shell input-shell--select" @click="openBirthdayPicker">
						<text class="form-input form-input--select"
							:class="{ 'form-input--placeholder': !formData.birthday }">{{ formData.birthday || '请选择生日' }}</text>
						<up-icon name="arrow-right" size="16" color="#CBD5E1" />
					</view>
				</view>

				<view class="field-block field-block--compact field-grid-2">
					<view>
						<view class="field-label">身高(cm)</view>
						<view class="input-shell">
							<input v-model="formData.height" class="form-input" type="digit" placeholder="请输入身高"
								placeholder-class="form-placeholder" />
						</view>
					</view>
					<view>
						<view class="field-label">体重(kg)</view>
						<view class="input-shell">
							<input v-model="formData.weight" class="form-input" type="digit" placeholder="请输入体重"
								placeholder-class="form-placeholder" />
						</view>
					</view>
				</view>
			</view>

			<view class="teacher-card form-card">
				<view class="card-title card-title--orange">
					<up-icon name="phone" size="16" color="#ff8c42" />
					<text>家长信息</text>
				</view>
				<view class="field-block field-block--compact">
					<view class="field-label">家长头像</view>
					<view class="parent-avatar-row" @click="chooseParentAvatar">
						<image v-if="formData.parentAvatar" class="parent-avatar-row__img" :src="formData.parentAvatar"
							mode="aspectFill" />
						<view v-else class="parent-avatar-row__placeholder">
							<up-icon name="photo" size="34" color="#64748b" />
						</view>
						<view class="parent-avatar-row__text">{{ formData.parentAvatar ? '更换头像' : '上传头像' }}</view>
					</view>
				</view>

				<view class="field-block">
					<view class="field-label">家长姓名</view>
					<view class="input-shell">
						<input v-model="formData.parentName" class="form-input" placeholder="请输入家长姓名"
							placeholder-class="form-placeholder" />
					</view>
				</view>

				<view class="field-block field-block--compact">
					<view class="field-label">家长手机号</view>
					<view class="input-shell">
						<input v-model="formData.phone" class="form-input" type="number" placeholder="请输入家长手机号"
							placeholder-class="form-placeholder" />
					</view>
				</view>

				<view class="field-block field-block--compact">
					<view class="field-label">家庭住址</view>
					<view class="input-shell">
						<input v-model="formData.address" class="form-input" placeholder="如：阳光花园12栋3单元502"
							placeholder-class="form-placeholder" />
					</view>
				</view>
			</view>

			<view class="teacher-card form-card form-card--remark">
				<view class="card-title card-title--orange">
					<up-icon name="edit-pen" size="16" color="#ff8c42" />
					<text>健康与备注</text>
				</view>
				<view class="field-block field-block--compact">
					<view class="field-label">过敏史</view>
					<view class="input-shell input-shell--textarea input-shell--textarea-sm">
						<textarea v-model="formData.allergyHistory" class="form-textarea form-textarea--sm"
							maxlength="200" placeholder="如：花生、海鲜、粉尘等" placeholder-class="form-placeholder"></textarea>
					</view>
				</view>
				<view class="field-block field-block--compact">
					<view class="field-label">特殊禁忌/健康备注</view>
					<view class="input-shell input-shell--textarea input-shell--textarea-sm">
						<textarea v-model="formData.healthNote" class="form-textarea form-textarea--sm" maxlength="200"
							placeholder="如：不能剧烈运动、需饭后服药等" placeholder-class="form-placeholder"></textarea>
					</view>
				</view>
				<view class="field-block field-block--compact">
					<view class="field-label">备注</view>
					<view class="input-shell input-shell--textarea">
						<textarea v-model="formData.remark" class="form-textarea" maxlength="300"
							placeholder="如有特殊情况、过敏信息或注意事项等，请在此备注..." placeholder-class="form-placeholder"></textarea>
					</view>
				</view>
			</view>

			<view class="teacher-card form-card">
				<view class="card-title card-title--orange">
					<up-icon name="coupon" size="16" color="#ff8c42" />
					<text>托管合约</text>
				</view>
				<view class="field-block field-block--compact">
					<view class="field-label">套餐选择</view>
					<view class="input-shell input-shell--select" @click="openPackagePopup">
						<text class="form-input form-input--select"
							:class="{ 'form-input--placeholder': !formData.packageName }">{{ formData.packageName || '请选择套餐' }}</text>
						<up-icon name="arrow-right" size="16" color="#CBD5E1" />
					</view>
					<view v-if="selectedPackageDetail" class="package-preview">
						<view class="package-preview__title">{{ selectedPackageDetail.packageName }}</view>
						<view class="package-preview__desc">{{ selectedPackageDetail.description || '暂无套餐描述' }}</view>
						<view class="package-preview__meta">{{ selectedPackageDetail.periodLabel || '--' }} ·
							{{ selectedPackageDetail.durationDays || 0 }} 天 · ¥{{ selectedPackageDetail.price || 0 }}
						</view>
					</view>
				</view>
			</view>

<login-required-popup />
		<class-selector
			:show="showClassPopup"
			:selected-class-id="formData.classId"
			@close="closeClassSelector"
			@select="chooseClass"
		/>
			<up-popup :show="showConfirmPopup" mode="center" :round="28" @close="closeConfirmPopup">
				<view class="confirm-popup teacher-card">
					<view class="confirm-popup__badge">
						<up-icon name="question-circle" size="26" color="#ff8c42" />
					</view>
					<text class="confirm-popup__title">确认保存学员信息</text>
					<text class="confirm-popup__desc">确认后将为当前班级新增学员，并自动关联家长账号，请核对姓名、班级和手机号是否填写正确。</text>
					<view class="confirm-popup__actions">
						<view class="confirm-popup__btn confirm-popup__btn--ghost" @click="closeConfirmPopup">再检查一下
						</view>
						<view class="confirm-popup__btn confirm-popup__btn--primary" @click="submitForm">确认保存</view>
					</view>
				</view>
			</up-popup>
			<up-popup :show="showPackagePopup" mode="bottom" :round="32" @close="closePackagePopup">
				<view class="class-popup">
					<view class="class-popup__head">
						<view>
							<view class="class-popup__title">选择合约套餐</view>
							<view class="class-popup__desc">根据当前学校加载可选套餐，点击后直接选择。</view>
						</view>
						<view class="class-popup__close" @click="closePackagePopup">
							<up-icon name="close" size="16" color="#98A2B3" />
						</view>
					</view>
					<scroll-view scroll-y enable-flex class="class-popup__body">
						<view v-if="packageOptions.length" class="package-list">
							<view v-for="item in packageOptions" :key="item.packageId" class="package-option"
								:class="{ 'package-option--active': `${item.packageId}` === `${formData.packageId}` }"
								@click="selectPackage(item)">
								<view>
									<view class="package-preview__title">{{ item.packageName }}</view>
									<view class="package-preview__desc">{{ item.description || '暂无套餐描述' }}</view>
									<view class="package-preview__meta">{{ item.periodLabel || '--' }} ·
										{{ item.durationDays || 0 }} 天 · ¥{{ item.price || 0 }}
									</view>
								</view>
								<up-icon
									:name="`${item.packageId}` === `${formData.packageId}` ? 'checkmark-circle-fill' : 'arrow-right'"
									size="18"
									:color="`${item.packageId}` === `${formData.packageId}` ? '#FF8C42' : '#CBD5E1'" />
							</view>
						</view>
						<app-empty v-else text="当前学校暂无可选套餐" top="40rpx" />
					</scroll-view>
				</view>
			</up-popup>
			<up-datetime-picker v-model="birthdayPickerValue" :show="showBirthdayPicker" mode="date"
				:minDate="birthdayMinDate" :maxDate="birthdayMaxDate" @confirm="handleBirthdayConfirm"
				@cancel="showBirthdayPicker = false" @close="showBirthdayPicker = false" />
		</view>

		<view class="teacher-bottom-bar add-student-bottom-bar">
			<view class="save-btn" :class="submitting ? 'save-btn--disabled' : ''" @click="openConfirmPopup">
				<up-icon name="file-text" size="18" color="#ffffff" />
				<text>{{ submitting ? '保存中...' : '保存学员信息' }}</text>
			</view>
		</view>
	</view>
</template>

<script setup>
	import {
		computed,
		ref
	} from 'vue';
	import {
		onLoad,
		onShow
	} from '@dcloudio/uni-app';
	import config from '@/common/config.js';
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import ClassSelector from '@/components/class-selector/class-selector.vue';
	import {
		requireLogin
	} from '@/common/auth.js';
	import {
		addStudent,
		assignStudentPackage,
		getErrorMessage,
		getSelectedClassId,
		getSelectedSchoolId,
		getStudentPackageList,
		getTeacherClassList,
		isSuccess,
		recordFile
	} from '@/common/teacherHostingApi';
	import {
		formatDate,
		resolvePickerTimestamp,
		toTimestamp
	} from '@/common/dateUtil.js';

	const uploadingAvatar = ref(false);
	const submitting = ref(false);
	const classLocked = ref(false);
	const showClassPopup = ref(false);
	const showConfirmPopup = ref(false);
	const showPackagePopup = ref(false);
	const showBirthdayPicker = ref(false);
	const classGroupOptions = ref([]);
	const classOptions = ref([]);
	const packageOptions = ref([]);
	const selectedPackageDetail = ref(null);
	const birthdayPickerValue = ref(Date.now());
	const birthdayMinDate = new Date('2000-01-01').getTime();
	const birthdayMaxDate = Date.now();
	const formData = ref({
		name: '',
		avatar: '',
		sex: 1,
		birthday: '',
		height: '',
		weight: '',
		phone: '',
		grade: '',
		schoolId: '',
		classId: '',
		className: '',
		parentAvatar: '',
		parentName: '',
		address: '',
		allergyHistory: '',
		healthNote: '',
		packageId: '',
		packageName: '',
		remark: ''
	});
	const defaultClassId = ref('');
	const hasClassPreset = computed(() => !!formData.value.classId);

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

	function setSelectedClassInfo(target) {
		if (!target) {
			return;
		}
		formData.value.classId = target.classId;
		formData.value.className = target.className;
		formData.value.grade = target.gradeName;
		formData.value.schoolId = target.schoolId || getSelectedSchoolId() || '';
	}

	async function loadTeacherClasses() {
		const res = await getTeacherClassList();
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res, '获取班级列表失败'),
				icon: 'none'
			});
			return;
		}
		classGroupOptions.value = normalizeClassGroups(res.data || []);
		classOptions.value = classGroupOptions.value.flatMap((group) => group.classes);
		const preferredClassId = formData.value.classId || defaultClassId.value || getSelectedClassId();
		const target = classOptions.value.find((item) => `${item.classId}` === `${preferredClassId}`) || classOptions
			.value.find((item) => item.current) || classOptions.value[0];
		if (target) {
			setSelectedClassInfo(target);
		}
	}

	onLoad((options) => {
		const classId = options.classId || '';
		const className = options.className ? decodeURIComponent(options.className) : '';
		const grade = options.grade ? decodeURIComponent(options.grade) : '';
		if (!classId && !className) {
			defaultClassId.value = getSelectedClassId();
			return;
		}
		classLocked.value = true;
		defaultClassId.value = classId;
		formData.value.classId = classId;
		formData.value.className = className;
		formData.value.grade = grade;
	});

	function openClassSelector() {
		if (classLocked.value) {
			return;
		}
		showClassPopup.value = true;
	}

	function closeClassSelector() {
		showClassPopup.value = false;
	}

	function openBirthdayPicker() {
		birthdayPickerValue.value = formData.value.birthday ? toTimestamp(formData.value.birthday) : Date.now();
		showBirthdayPicker.value = true;
	}

	function handleBirthdayConfirm(event) {
		const timestamp = resolvePickerTimestamp(event);
		if (timestamp == null) {
			return;
		}
		formData.value.birthday = formatDate(timestamp);
		showBirthdayPicker.value = false;
	}

	function chooseClass(item) {
		setSelectedClassInfo(item);
		closeClassSelector();
	}

	async function chooseParentAvatar() {
		if (submitting.value) {
			return;
		}
		uni.chooseImage({
			count: 1,
			sizeType: ['compressed'],
			sourceType: ['camera', 'album'],
			success: async (res) => {
				const filePath = res.tempFilePaths && res.tempFilePaths[0];
				if (!filePath) {
					return;
				}
				try {
					const avatarUrl = await uploadAvatarFile(filePath);
					formData.value.parentAvatar = avatarUrl;
					const file = res.tempFiles && res.tempFiles[0];
					try {
						await recordFile({
							bizType: 'avatar',
							fileName: file?.name || `parent_avatar_${Date.now()}.jpg`,
							fileUrl: avatarUrl,
							fileType: file?.type || 'image/jpeg',
							fileSize: file?.size || 0
						});
					} catch (error) {}
					uni.showToast({
						title: '家长头像上传成功',
						icon: 'success'
					});
				} catch (error) {
					uni.showToast({
						title: error.message || '家长头像上传失败',
						icon: 'none'
					});
				}
			}
		});
	}

	function openPackagePopup() {
		showPackagePopup.value = true;
		loadPackageOptions();
	}

	function closePackagePopup() {
		showPackagePopup.value = false;
	}

	async function loadPackageOptions() {
		const schoolId = formData.value.schoolId || getSelectedSchoolId();
		if (!schoolId) {
			uni.showToast({
				title: '未获取到学校信息，无法加载套餐',
				icon: 'none'
			});
			return;
		}
		const res = await getStudentPackageList({
			schoolId
		});
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res, '获取套餐列表失败'),
				icon: 'none'
			});
			return;
		}
		packageOptions.value = Array.isArray(res.data) ? res.data : [];
	}

	function selectPackage(item) {
		if (!item) {
			return;
		}
		selectedPackageDetail.value = item;
		formData.value.packageId = item.packageId;
		formData.value.packageName = item.packageName;
		closePackagePopup();
	}

	function validateForm() {
		const studentName = formData.value.name.trim();
		const parentName = formData.value.parentName.trim();
		const parentPhone = formData.value.phone.trim();
		const address = formData.value.address.trim();
		if (!formData.value.avatar) {
			uni.showToast({
				title: '请上传学员头像',
				icon: 'none'
			});
			return false;
		}
		if (!studentName) {
			uni.showToast({
				title: '请输入学员姓名',
				icon: 'none'
			});
			return false;
		}

		if (!formData.value.classId) {
			uni.showToast({
				title: '请选择班级',
				icon: 'none'
			});
			return false;
		}

		if (![1, 2].includes(Number(formData.value.sex))) {
			uni.showToast({
				title: '请选择性别',
				icon: 'none'
			});
			return false;
		}

		if (!formData.value.birthday) {
			uni.showToast({
				title: '请选择生日',
				icon: 'none'
			});
			return false;
		}

		if (!formData.value.height || Number(formData.value.height) <= 0) {
			uni.showToast({
				title: '请输入正确的身高',
				icon: 'none'
			});
			return false;
		}

		if (!formData.value.weight || Number(formData.value.weight) <= 0) {
			uni.showToast({
				title: '请输入正确的体重',
				icon: 'none'
			});
			return false;
		}

		if (!formData.value.grade || !formData.value.className) {
			uni.showToast({
				title: '请先选择完整的年级和班级',
				icon: 'none'
			});
			return false;
		}
		if (!formData.value.parentAvatar) {
			uni.showToast({
				title: '请上传家长头像',
				icon: 'none'
			});
			return false;
		}
		if (!parentName) {
			uni.showToast({
				title: '请输入家长姓名',
				icon: 'none'
			});
			return false;
		}

		if (!parentPhone) {
			uni.showToast({
				title: '请输入家长手机号',
				icon: 'none'
			});
			return false;
		}

		if (!/^1\d{10}$/.test(parentPhone)) {
			uni.showToast({
				title: '请输入正确的家长手机号',
				icon: 'none'
			});
			return false;
		}

		if (!address) {
			uni.showToast({
				title: '请输入家庭住址',
				icon: 'none'
			});
			return false;
		}

		// if (!formData.value.allergyHistory.trim()) {
		// 	uni.showToast({
		// 		title: '请输入过敏史',
		// 		icon: 'none'
		// 	});
		// 	return false;
		// }

		// if (!formData.value.healthNote.trim()) {
		// 	uni.showToast({
		// 		title: '请输入特殊禁忌/健康备注',
		// 		icon: 'none'
		// 	});
		// 	return false;
		// }

		if (!formData.value.packageId) {
			uni.showToast({
				title: '请选择套餐',
				icon: 'none'
			});
			return false;
		}

		formData.value.name = studentName;
		formData.value.parentName = parentName;
		formData.value.phone = parentPhone;
		formData.value.height = formData.value.height.trim();
		formData.value.weight = formData.value.weight.trim();
		formData.value.parentAvatar = formData.value.parentAvatar.trim();
		formData.value.allergyHistory = formData.value.allergyHistory.trim();
		formData.value.healthNote = formData.value.healthNote.trim();
		formData.value.address = address;
		formData.value.remark = formData.value.remark.trim();
		return true;
	}

	function openConfirmPopup() {
		if (submitting.value) {
			return;
		}
		if (!requireLogin()) {
			return;
		}
		if (!validateForm()) {
			return;
		}
		showConfirmPopup.value = true;
	}

	function closeConfirmPopup() {
		showConfirmPopup.value = false;
	}

	function choosePhoto() {
		if (uploadingAvatar.value || submitting.value) {
			return;
		}
		uni.chooseImage({
			count: 1,
			sizeType: ['compressed'],
			sourceType: ['camera', 'album'],
			success: async (res) => {
				const filePath = res.tempFilePaths && res.tempFilePaths[0];
				if (!filePath) {
					return;
				}
				uploadingAvatar.value = true;
				try {
					const avatarUrl = await uploadAvatarFile(filePath);
					formData.value.avatar = avatarUrl;
					const file = res.tempFiles && res.tempFiles[0];
					try {
						await recordFile({
							bizType: 'avatar',
							fileName: file?.name || `student_avatar_${Date.now()}.jpg`,
							fileUrl: avatarUrl,
							fileType: file?.type || 'image/jpeg',
							fileSize: file?.size || 0
						});
					} catch (error) {
						// 文件登记为可选能力，不阻断头像上传成功
					}
					uni.showToast({
						title: '头像上传成功',
						icon: 'success'
					});
				} catch (error) {
					uni.showToast({
						title: error.message || '头像上传失败',
						icon: 'none'
					});
				} finally {
					uploadingAvatar.value = false;
				}
			}
		});
	}

	function resolveUploadUrl(data) {
		if (!data) {
			return '';
		}
		const normalizeUrl = (value) => typeof value === 'string' ? value.replace(/\\/g, '/').trim() : '';
		if (typeof data === 'string') {
			return normalizeUrl(data);
		}
		return normalizeUrl(data.fileUrl || data.url || data.src || data.fullPath || data.path || Object.values(data).find(
			(item) => typeof item === 'string' && /^https?:\/\//.test(item)) || '');
	}

	function uploadAvatarFile(filePath) {
		return new Promise((resolve, reject) => {
			uni.uploadFile({
				url: `${config.APIHOST}/file/upload`,
				filePath,
				name: 'file',
				header: {
					token: uni.getStorageSync('token') || ''
				},
				success: (res) => {
					let data;
					try {
						data = JSON.parse(res.data || '{}');
					} catch (error) {
						reject(new Error('上传响应解析失败'));
						return;
					}
					if (!isSuccess(data)) {
						reject(new Error(getErrorMessage(data, '头像上传失败')));
						return;
					}
					const url = resolveUploadUrl(data.data);
					if (!url) {
						reject(new Error('未获取到头像地址'));
						return;
					}
					resolve(url);
				},
				fail: () => reject(new Error('头像上传失败'))
			});
		});
	}

	async function submitForm() {
		if (submitting.value) {
			return;
		}
		closeConfirmPopup();
		if (!requireLogin()) {
			return;
		}
		if (!validateForm()) {
			return;
		}

		submitting.value = true;
		let res;
		try {
			res = await addStudent({
				name: formData.value.name,
				avatar: formData.value.avatar,
				gender: Number(formData.value.sex) === 1 ? '男' : '女',
				phone: formData.value.phone,
				parentPhone: formData.value.phone,
				guardianPhone: formData.value.phone,
				parentName: formData.value.parentName,
				guardianName: formData.value.parentName,
				birthday: formData.value.birthday,
				height: formData.value.height,
				weight: formData.value.weight,
				grade: formData.value.grade,
				classId: formData.value.classId,
				className: formData.value.className,
				address: formData.value.address,
				allergyHistory: formData.value.allergyHistory,
				healthNote: formData.value.healthNote,
				remark: formData.value.remark
			});
		} catch (error) {
			uni.showToast({
				title: error?.message || '提交失败，请稍后重试',
				icon: 'none'
			});
			return;
		} finally {
			submitting.value = false;
		}

		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res),
				icon: 'none'
			});
			return;
		}

		const studentId = typeof res.data === 'number' ? res.data : Number(res.data || 0);
		if (studentId && formData.value.packageId) {
			const contractRes = await assignStudentPackage({
				studentId,
				packageId: Number(formData.value.packageId)
			});
			if (!isSuccess(contractRes)) {
				uni.showToast({
					title: getErrorMessage(contractRes, '套餐指派失败'),
					icon: 'none'
				});
				return;
			}
		}

		uni.showToast({
			title: '添加成功',
			icon: 'success'
		});
		setTimeout(() => {
			uni.navigateBack();
		}, 1200);
	}

	onShow(() => {
		if (!requireLogin()) {
			return;
		}
		loadTeacherClasses();
	});
</script>

<style lang="scss">
	.add-student-page {
		background: linear-gradient(180deg, #fdf7ef 0%, #f6f8fc 220rpx);
	}

	.add-student-content {
		display: flex;
		flex-direction: column;
		gap: 22rpx;
		padding-top: 18rpx;
		padding-bottom: 0;
	}

	.upload-card {
		height: 280rpx;
		padding: 28rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		overflow: hidden;
	}

	.upload-card__preview {
		width: 172rpx;
		height: 172rpx;
		border-radius: 50%;
		border: 8rpx solid #ffffff;
		box-shadow: 0 16rpx 34rpx rgba(31, 41, 55, 0.08);
	}

	.upload-card__placeholder {
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		gap: 20rpx;
	}

	.upload-card__avatar-placeholder {
		width: 152rpx;
		height: 152rpx;
		border-radius: 50%;
		background: #eff2f6;
		border: 6rpx solid #ffffff;
		box-shadow: 0 12rpx 24rpx rgba(31, 41, 55, 0.08);
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.upload-card__tip {
		display: inline-flex;
		align-items: center;
		gap: 8rpx;
		font-size: 24rpx;
		color: #b0b8c5;
	}

	.form-card {
		padding: 30rpx 26rpx;
	}

	.form-card--remark {
		margin-bottom: 12rpx;
	}

	.field-grid-2 {
		display: grid;
		grid-template-columns: repeat(2, 1fr);
		gap: 18rpx;
	}

	.card-title {
		display: flex;
		align-items: center;
		gap: 10rpx;
		font-size: 30rpx;
		font-weight: 700;
		margin-bottom: 28rpx;
	}

	.card-title--orange {
		color: var(--teacher-primary);
	}

	.field-block {
		margin-bottom: 28rpx;
	}

	.field-block:last-child {
		margin-bottom: 0;
	}

	.field-block--compact {
		margin-top: 6rpx;
	}

	.field-label {
		margin-bottom: 16rpx;
		font-size: 26rpx;
		color: var(--teacher-subtext);
	}

	.input-shell {
		background: #ffffff;
		border: 1rpx solid var(--teacher-border);
		border-radius: 22rpx;
		padding: 0 20rpx;
		box-shadow: inset 0 1rpx 0 rgba(255, 255, 255, 0.7);
	}

	.input-shell--select {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 16rpx;
	}

	.input-shell--disabled {
		background: #f8fafc;
	}

	.input-shell--textarea {
		padding: 20rpx;
	}

	.input-shell--textarea-sm {
		padding: 18rpx 20rpx;
	}

	.form-input {
		width: 100%;
		height: 88rpx;
		font-size: 28rpx;
		color: var(--teacher-text);
	}

	.form-input--select {
		display: flex;
		align-items: center;
	}

	.form-input--placeholder {
		color: #c6ced8;
	}

	.form-input--disabled {
		color: var(--teacher-subtext);
	}

	.form-textarea {
		width: 100%;
		min-height: 168rpx;
		font-size: 28rpx;
		line-height: 1.7;
		color: var(--teacher-text);
	}

	.form-textarea--sm {
		min-height: 120rpx;
	}

	.form-placeholder {
		color: #c6ced8;
	}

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

	.package-popup__body {
		margin-top: 24rpx;
		height: 44vh;
	}

	.package-list {
		display: flex;
		flex-direction: column;
		gap: 16rpx;
	}

	.package-option {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 22rpx 20rpx;
		border-radius: 22rpx;
		background: #f7f9fc;
		border: 2rpx solid transparent;
	}

	.package-option--active {
		background: #fff4eb;
		border-color: rgba(255, 140, 66, 0.22);
	}

	.package-preview {
		margin-top: 18rpx;
		padding: 20rpx;
		border-radius: 22rpx;
		background: #fff8f1;
	}

	.package-preview__title {
		font-size: 28rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.package-preview__desc {
		margin-top: 10rpx;
		font-size: 24rpx;
		line-height: 1.7;
		color: var(--teacher-subtext);
	}

	.package-preview__meta {
		margin-top: 12rpx;
		font-size: 24rpx;
		font-weight: 600;
		color: var(--teacher-primary);
	}

	.parent-avatar-row {
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		gap: 14rpx;
		padding: 10rpx 0;
	}

	.parent-avatar-row__img {
		width: 152rpx;
		height: 152rpx;
		border-radius: 50%;
		object-fit: cover;
		background: #eff2f6;
		border: 6rpx solid #ffffff;
		box-shadow: 0 12rpx 24rpx rgba(31, 41, 55, 0.08);
	}

	.parent-avatar-row__placeholder {
		width: 152rpx;
		height: 152rpx;
		border-radius: 50%;
		background: #eff2f6;
		border: 6rpx solid #ffffff;
		box-shadow: 0 12rpx 24rpx rgba(31, 41, 55, 0.08);
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.parent-avatar-row__text {
		font-size: 24rpx;
		font-weight: 600;
		color: var(--teacher-primary);
	}

	.confirm-popup {
		width: 560rpx;
		padding: 40rpx 34rpx 34rpx;
		background: linear-gradient(180deg, #fff8f1 0%, #ffffff 100%);
		border-radius: 34rpx;
		text-align: center;
	}

	.confirm-popup__badge {
		width: 96rpx;
		height: 96rpx;
		margin: 0 auto;
		border-radius: 28rpx;
		background: var(--teacher-primary-weak);
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.confirm-popup__title {
		display: block;
		margin-top: 24rpx;
		font-size: 38rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.confirm-popup__desc {
		display: block;
		margin-top: 16rpx;
		font-size: 26rpx;
		line-height: 1.7;
		color: var(--teacher-subtext);
	}

	.confirm-popup__actions {
		display: grid;
		grid-template-columns: repeat(2, 1fr);
		gap: 18rpx;
		margin-top: 34rpx;
	}

	.confirm-popup__btn {
		height: 88rpx;
		border-radius: 999rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 30rpx;
		font-weight: 700;
	}

	.confirm-popup__btn--ghost {
		background: #f4f6fa;
		color: var(--teacher-subtext);
	}

	.confirm-popup__btn--primary {
		background: linear-gradient(135deg, #ff9b57 0%, #ff8440 100%);
		color: #ffffff;
		box-shadow: 0 16rpx 34rpx rgba(255, 140, 66, 0.2);
	}

	.gender-row {
		display: flex;
		gap: 14rpx;
	}

	.gender-chip {
		min-width: 72rpx;
		height: 62rpx;
		padding: 0 28rpx;
		border-radius: 999rpx;
		background: #ffffff;
		border: 1rpx solid var(--teacher-border);
		color: #667085;
		display: inline-flex;
		align-items: center;
		justify-content: center;
		font-size: 28rpx;
	}

	.gender-chip--active {
		background: linear-gradient(135deg, #ff9b57 0%, #ff8440 100%);
		border-color: transparent;
		color: #ffffff;
		box-shadow: 0 12rpx 24rpx rgba(255, 140, 66, 0.22);
	}

	.add-student-bottom-bar {
		margin-top: -6rpx;
	}

	.save-btn {
		height: 88rpx;
		border-radius: 999rpx;
		background: linear-gradient(135deg, #ff9b57 0%, #ff8440 100%);
		box-shadow: 0 16rpx 28rpx rgba(255, 140, 66, 0.24);
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 12rpx;
		font-size: 30rpx;
		font-weight: 700;
		color: #ffffff;
	}

	.save-btn--disabled {
		opacity: 0.72;
	}
</style>
