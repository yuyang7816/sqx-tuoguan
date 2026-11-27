<template>
	<view class="teacher-page">
		<teacher-nav title="" background="#FF8C42" titleColor="#FFFFFF" iconColor="#FFFFFF"
			buttonBackground="rgba(255,255,255,0.2)" />
		<view class="archive-hero">
			<view class="archive-hero__user">
				<view class="archive-avatar">
					<image class="archive-avatar__img" :src="studentArchive.avatar || avatar" mode="aspectFill" />
				</view>
				<view class="archive-hero__main">
					<view class="archive-hero__name-row">
						<view class="archive-hero__name">{{ studentArchive.name }}</view>
						<view v-if="studentArchive.sex === 1 || studentArchive.sex === 2" class="archive-sex"
							:class="studentArchive.sex === 1 ? 'archive-sex--male' : 'archive-sex--female'">
							{{ studentArchive.sexText }}
						</view>
					</view>
					<view class="archive-tag-row">
						<view class="archive-chip">{{ studentArchive.className }}</view>
						<view class="teacher-pill teacher-pills"
							:class="resolveStatusClass(studentArchive.studentStatus)">{{ studentArchive.tag }}</view>
					</view>
					<view v-if="studentArchive.leaveTimeText" class="archive-leave-row">
						<text class="archive-leave-row__type">{{ studentArchive.leaveTypeText || '请假' }}</text>
						<text class="archive-leave-row__time">{{ studentArchive.leaveTimeText }}</text>
					</view>
				</view>
			</view>

			<view class="archive-stats">
				<view v-for="item in studentArchive.stats" :key="item.label" class="archive-stat-card">
					<view class="archive-stat-card__value">{{ item.value }}</view>
					<view class="archive-stat-card__label">{{ item.label }}</view>
				</view>
			</view>
		</view>

		<view class="teacher-content archive-content">
			<view class="teacher-card info-section">
				<view class="section-card__head">
					<view class="info-section__title"><up-icon name="file-text" size="18" color="#FF8C42" /> 基础资料</view>
					<up-icon name="edit-pen" size="16" color="#C8CFDA" @click="openBasicPopup" />
				</view>
				<view class="info-grid">
					<view>
						<view class="teacher-desc">学号</view>
						<view class="info-value">{{ studentArchive.studentNo }}</view>
					</view>
					<view>
						<view class="teacher-desc">生日</view>
						<view class="info-value">{{ studentArchive.birthday || '--' }}</view>
					</view>
					<view>
						<view class="teacher-desc">当前年级</view>
						<view class="info-value">{{ studentArchive.gradeText || '--' }}</view>
					</view>
					<view>
						<view class="teacher-desc">所在班级</view>
						<view class="info-value">{{ studentArchive.className || '--' }}</view>
					</view>
					<view>
						<view class="teacher-desc">就读学校</view>
						<view class="info-value">{{ studentArchive.schoolName || '--' }}</view>
					</view>
					<view>
						<view class="teacher-desc">身高</view>
						<view class="info-value">
							{{ studentArchive.height && studentArchive.height !== '--' ? `${studentArchive.height} cm` : '--' }}
						</view>
					</view>
					<view>
						<view class="teacher-desc">体重</view>
						<view class="info-value">
							{{ studentArchive.weight && studentArchive.weight !== '--' ? `${studentArchive.weight} kg` : '--' }}
						</view>
					</view>
				</view>
				<view class="info-line" @click="callGuardian">
					<view>
						<view class="teacher-desc">监护人电话</view>
						<view class="info-value">{{ studentArchive.guardian.phone || '--' }}
							{{ studentArchive.guardian.relation ? `(${studentArchive.guardian.relation})` : '' }}
						</view>
						<view class="teacher-desc info-line__desc">{{ studentArchive.comment }}</view>
					</view>
					<view class="info-phone"><up-icon name="phone" size="22" color="#43C593" /></view>
				</view>
			</view>

			<view class="teacher-card section-card section-card--pink">
				<view class="section-card__head">
					<view class="section-card__title">
						<image class="section-card__icon-img" src="/packageStudent/static/images/profile/profile1.png"
							mode="aspectFit" /> 健康档案
					</view>
					<up-icon name="edit-pen" size="16" color="#C8CFDA" @click="openHealthPopup" />
				</view>
				<view class="section-card__grid">
					<view>
						<view class="teacher-desc">过敏史</view>
						<view class="warn-text">{{ studentArchive.allergyHistory || '--' }}</view>
					</view>
					<view>
						<view class="teacher-desc">特殊禁忌</view>
						<view class="info-value info-value--small">{{ studentArchive.taboo || '--' }}</view>
					</view>
				</view>
			</view>

			<view class="teacher-card section-card">
				<view class="section-card__head">
					<view class="section-card__title">
						<image class="section-card__icon-img" src="/packageStudent/static/images/profile/profile2.png"
							mode="aspectFit" /> 接送人管理
					</view>
					<view class="archive-add" @click="openGuardianPopup()">+ 新增</view>
				</view>
				<view v-for="guardian in studentArchive.guardians" :key="guardian.id" class="pickup-manager">
					<view class="pickup-manager__left">
						<image class="pickup-manager__avatar-img" :src="guardian.avatar || avatar" mode="aspectFill" />
						<view>
							<view class="info-value info-value--small">{{ guardian.name }} <text
									class="teacher-desc">{{ guardian.relation }}</text></view>
							<view class="pickup-link">{{ guardian.phone }}</view>
						</view>
					</view>
					<view class="pickup-manager__actions">
						<up-icon name="edit-pen" size="18" color="#B9C1CE" @click="openGuardianPopup(guardian)" />
						<up-icon name="trash" size="18" color="#FF9CA3" @click="confirmDeleteGuardian(guardian)" />
					</view>
				</view>
			</view>

			<view class="teacher-card section-card section-card--orange">
				<view class="section-card__head">
					<view class="section-card__title">
						<image class="section-card__icon-img" src="/packageStudent/static/images/profile/profile3.png"
							mode="aspectFit" /> 托管合约
					</view>
					<view class="archive-add" @click="openPackagePopup">切换套餐</view>
				</view>
				<template v-if="studentArchive.contract || (studentArchive.packageName && studentArchive.packageName !== '--')">
					<view v-if="studentArchive.contractStatusText" class="contract-status-pill">{{ studentArchive.contractStatusText }}</view>
					<view class="contract-grid">
						<view>
							<view class="teacher-desc">到期日期</view>
							<view class="contract-value">{{ formatDate(studentArchive.contractExpireTime) || studentArchive.contractExpireTime || '--' }}</view>
						</view>
						<view class="contract-right">
							<view class="teacher-desc">剩余天数</view>
							<view class="contract-value contract-value--orange">{{ remainDays }} <text>天</text></view>
						</view>
					</view>
					<view class="contract-grid contract-grid--price">
						<view>
							<view class="teacher-desc">应付价格</view>
							<view class="contract-value">{{ payAmountText }}</view>
						</view>
						<view class="contract-right">
							<view class="teacher-desc">套餐原价</view>
							<view class="contract-value contract-value--muted">{{ packagePriceText }}</view>
						</view>
					</view>
					<view class="contract-meal">
						<view class="teacher-desc">当前套餐</view>
						<view class="meal-badge">{{ studentArchive.packageName || '--' }}</view>
					</view>
					<view v-if="contractServicePeriodLabel"
						class="teacher-desc contract-start">
						服务周期 {{ contractServicePeriodLabel }}
					</view>
				</template>
				<view v-else class="teacher-desc contract-empty">暂未分配托管合约</view>
			</view>

			<view class="teacher-card section-card section-card--errorbook" @click="openStudentErrorBook">
				<view class="section-card__head">
					<view class="section-card__title">
						<up-icon name="file-text" size="18" color="#FF8C42" /> 学生错题本
					</view>
					<up-icon name="arrow-right" size="16" color="#C8CFDA" />
				</view>
				<view class="teacher-desc">按学生查看错题统计、筛选与重练记录</view>
			</view>

			<view class="contact-btn teacher-card" @click="contactParent"><up-icon name="chat" size="18"
					color="#FF8C42" /> 联系家长</view>
		</view>
		<up-popup zIndex="99" :show="showHealthPopup" mode="bottom" :round="32" @close="closeHealthPopup">
			<view class="dialog-sheet dialog-sheet--form">
				<view class="dialog-sheet__head">
					<view class="dialog-sheet__title">编辑健康档案</view>
					<view class="dialog-sheet__close" @click="closeHealthPopup">
						<up-icon name="close" size="16" color="#98A2B3" />
					</view>
				</view>
				<scroll-view scroll-y class="dialog-form-scroll dialog-form-scroll--health">
					<view class="dialog-field">
						<view class="teacher-desc">过敏史</view>
						<textarea v-model="healthForm.allergyHistory" class="dialog-textarea dialog-textarea--health" maxlength="200"
							placeholder="请输入过敏史" placeholder-class="dialog-placeholder" />
					</view>
					<view class="dialog-field">
						<view class="teacher-desc">特殊禁忌/健康备注</view>
						<textarea v-model="healthForm.healthNote" class="dialog-textarea dialog-textarea--health" maxlength="200"
							placeholder="请输入特殊禁忌或健康备注" placeholder-class="dialog-placeholder" />
					</view>
				</scroll-view>
				<view class="dialog-actions">
					<view class="dialog-btn dialog-btn--ghost" @click="closeHealthPopup">取消</view>
					<view class="dialog-btn dialog-btn--primary" @click="saveHealth">保存</view>
				</view>
			</view>
		</up-popup>
		<up-popup zIndex="99" :show="showBasicPopup" mode="bottom" :round="32" @close="closeBasicPopup">
			<view class="dialog-sheet dialog-sheet--form">
				<view class="dialog-sheet__head">
					<view class="dialog-sheet__title">编辑基础资料</view>
					<view class="dialog-sheet__close" @click="closeBasicPopup">
						<up-icon name="close" size="16" color="#98A2B3" />
					</view>
				</view>
				<scroll-view scroll-y class="dialog-form-scroll dialog-form-scroll--form">
					<view class="guardian-avatar" @click="chooseBasicAvatar">
						<image class="guardian-avatar__img" :src="basicForm.avatar || avatar" mode="aspectFill" />
						<view class="guardian-avatar__mask">更换头像</view>
					</view>
					<view class="dialog-field">
						<view class="teacher-desc">姓名</view>
						<input v-model="basicForm.name" class="dialog-input" placeholder="请输入学员姓名"
							placeholder-class="dialog-placeholder" />
					</view>
					<view class="dialog-field">
						<view class="teacher-desc">学号</view>
						<input :value="studentArchive.studentNo" class="dialog-input dialog-input--disabled" disabled />
					</view>
					<view class="dialog-field">
						<view class="teacher-desc">性别</view>
						<view class="gender-row">
							<view class="gender-chip" :class="basicForm.sex === 1 ? 'gender-chip--active' : ''"
								@click="basicForm.sex = 1">男</view>
							<view class="gender-chip" :class="basicForm.sex === 2 ? 'gender-chip--active' : ''"
								@click="basicForm.sex = 2">女</view>
						</view>
					</view>
					<view class="dialog-field">
						<view class="teacher-desc">生日</view>
						<view class="dialog-select" @click="openBasicBirthdayPicker">
							<text class="dialog-select__text"
								:class="{ 'dialog-select__text--placeholder': !basicForm.birthday }">{{ basicForm.birthday || '请选择生日' }}</text>
							<up-icon name="arrow-right" size="16" color="#CBD5E1" />
						</view>
					</view>
					<view class="dialog-field">
						<view class="teacher-desc">年级 / 班级</view>
						<view class="dialog-select" @click="openBasicClassPopup">
							<text class="dialog-select__text"
								:class="{ 'dialog-select__text--placeholder': !basicForm.className }">{{ basicForm.grade || '请选择年级' }}{{ basicForm.className ? ` · ${basicForm.className}` : '' }}</text>
							<up-icon name="arrow-right" size="16" color="#CBD5E1" />
						</view>
					</view>
					<view class="dialog-field dialog-field--grid">
						<view>
							<view class="teacher-desc">身高(cm)</view>
							<input v-model="basicForm.height" class="dialog-input" type="digit" placeholder="请输入身高"
								placeholder-class="dialog-placeholder" />
						</view>
						<view>
							<view class="teacher-desc">体重(kg)</view>
							<input v-model="basicForm.weight" class="dialog-input" type="digit" placeholder="请输入体重"
								placeholder-class="dialog-placeholder" />
						</view>
					</view>
				</scroll-view>
				<view class="dialog-actions">
					<view class="dialog-btn dialog-btn--ghost" @click="closeBasicPopup">取消</view>
					<view class="dialog-btn dialog-btn--primary" @click="saveBasicInfo">保存</view>
				</view>
			</view>
		</up-popup>
		<up-popup zIndex="99" :show="showGuardianPopup" mode="bottom" :round="32" @close="closeGuardianPopup">
			<view class="dialog-sheet dialog-sheet--form">
				<view class="dialog-sheet__head">
					<view class="dialog-sheet__title">{{ guardianForm.guardianId ? '编辑接送人' : '新增接送人' }}</view>
					<view class="dialog-sheet__close" @click="closeGuardianPopup">
						<up-icon name="close" size="16" color="#98A2B3" />
					</view>
				</view>
				<scroll-view scroll-y class="dialog-form-scroll dialog-form-scroll--guardian">
					<view class="guardian-avatar" @click="chooseGuardianAvatar">
						<image class="guardian-avatar__img" :src="guardianForm.avatar || avatar" mode="aspectFill" />
						<view class="guardian-avatar__mask">更换头像</view>
					</view>
					<view class="dialog-field">
						<view class="teacher-desc">姓名</view>
						<input v-model="guardianForm.name" class="dialog-input" placeholder="请输入接送人姓名"
							placeholder-class="dialog-placeholder" />
					</view>
					<view class="dialog-field">
						<view class="teacher-desc">关系</view>
						<input v-model="guardianForm.relation" class="dialog-input" placeholder="请输入关系，如父亲、母亲"
							placeholder-class="dialog-placeholder" />
					</view>
					<view class="dialog-field">
						<view class="teacher-desc">手机号</view>
						<input v-model="guardianForm.phone" class="dialog-input" type="number" maxlength="11"
							placeholder="请输入接送人手机号" placeholder-class="dialog-placeholder" />
					</view>
				</scroll-view>
				<view class="dialog-actions">
					<view class="dialog-btn dialog-btn--ghost" @click="closeGuardianPopup">取消</view>
					<view class="dialog-btn dialog-btn--primary" @click="saveGuardian">保存</view>
				</view>
			</view>
		</up-popup>
		<up-modal :show="showDeleteGuardianModal" title="删除接送人" content="确认删除该接送人吗？删除后将不可恢复"
			showCancelButton @close="showDeleteGuardianModal = false" @cancel="showDeleteGuardianModal = false"
			@confirm="deleteGuardian" />
		<up-popup zIndex="99" :show="showPackagePopup" mode="bottom" :round="32" @close="closePackagePopup">
			<view class="dialog-sheet">
				<view class="class-popup__head">
					<view>
						<view class="class-popup__title">切换托管套餐</view>
						<view class="class-popup__desc">根据当前学校加载套餐，选择后将为该学员重新指派合约</view>
					</view>
					<view class="class-popup__close" @click="closePackagePopup">
						<up-icon name="close" size="16" color="#98A2B3" />
					</view>
				</view>
				<scroll-view scroll-y enable-flex class="class-popup__body">
					<view v-if="packageOptions.length" class="package-list">
						<view v-for="item in packageOptions" :key="item.packageId" class="package-option"
							:class="{ 'package-option--active': `${item.packageId}` === `${packageForm.packageId}` }"
							@click="packageForm.packageId = item.packageId">
							<view>
								<view class="package-preview__title">{{ item.packageName }}</view>
								<view class="package-preview__desc">{{ item.description || '暂无套餐描述' }}</view>
								<view class="package-preview__meta">{{ item.periodLabel || '--' }} ·
									{{ item.durationDays || 0 }} 天 · ¥{{ item.price || 0 }}
								</view>
							</view>
							<up-icon
								:name="`${item.packageId}` === `${packageForm.packageId}` ? 'checkmark-circle-fill' : 'arrow-right'"
								size="18"
								:color="`${item.packageId}` === `${packageForm.packageId}` ? '#FF8C42' : '#CBD5E1'" />
						</view>
					</view>
					<app-empty v-else text="当前学校暂无可选套餐" top="40rpx" />
				</scroll-view>
				<view class="dialog-actions dialog-actions--sheet">
					<view class="dialog-btn dialog-btn--ghost" @click="closePackagePopup">取消</view>
					<view class="dialog-btn dialog-btn--primary" @click="savePackage">确认切换</view>
				</view>
			</view>
		</up-popup>
		<class-selector :show="showBasicClassPopup" :selected-class-id="basicForm.classId" title="选择年级与班级"
			description="基础资料修改时请重新选择班级，年级将自动带出" @close="closeBasicClassPopup" @select="chooseBasicClass" />
		<up-datetime-picker v-model="basicBirthdayPickerValue" :show="showBasicBirthdayPicker" mode="date"
			:minDate="basicBirthdayMinDate" :maxDate="basicBirthdayMaxDate" @confirm="handleBasicBirthdayConfirm"
			@cancel="showBasicBirthdayPicker = false" @close="showBasicBirthdayPicker = false" />
		<login-required-popup />
	</view>
</template>

<script setup>
	import {
		computed,
		reactive,
		ref
	} from 'vue';
	import {
		onLoad
	} from '@dcloudio/uni-app';
	import config from '@/common/config.js';
	import {
		requireLogin
	} from '@/common/auth.js';
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import ClassSelector from '@/components/class-selector/class-selector.vue';
	import {
		assignStudentPackage,
		getSelectedSchoolId,
		deleteStudentGuardian,
		getErrorMessage,
		getTeacherClassList,
		getStudentPackageList,
		getStudentDetail,
		isSuccess,
		normalizeTeacherStudentDetail,
		recordFile,
		saveStudentGuardian,
		updateStudent,
		updateStudentHealth
	} from '@/common/teacherHostingApi';
	import {
		formatDate,
		resolvePickerTimestamp,
		toTimestamp
	} from '@/common/dateUtil.js';

	const avatar = '/static/logo.png';
	const studentArchive = ref(normalizeTeacherStudentDetail());
	const showHealthPopup = ref(false);
	const showGuardianPopup = ref(false);
	const showDeleteGuardianModal = ref(false);
	const showPackagePopup = ref(false);
	const showBasicPopup = ref(false);
	const showBasicClassPopup = ref(false);
	const showBasicBirthdayPicker = ref(false);
	const pendingDeleteGuardian = ref(null);
	const healthForm = reactive({
		allergyHistory: '',
		healthNote: ''
	});
	const guardianForm = reactive({
		guardianId: '',
		studentId: '',
		name: '',
		relation: '',
		phone: '',
		avatar: ''
	});
	const packageOptions = ref([]);
	const packageForm = reactive({
		packageId: ''
	});
	const basicForm = reactive({
		studentId: '',
		name: '',
		avatar: '',
		sex: 1,
		birthday: '',
		grade: '',
		classId: '',
		className: '',
		height: '',
		weight: ''
	});
	const basicBirthdayPickerValue = ref(Date.now());
	const basicBirthdayMinDate = new Date('2000-01-01').getTime();
	const basicBirthdayMaxDate = Date.now();
	const remainDays = computed(() => {
		if (studentArchive.value.contractRemainingDays !== undefined && studentArchive.value
			.contractRemainingDays !== null && studentArchive.value.contractRemainingDays !== '--') {
			return studentArchive.value.contractRemainingDays;
		}
		if (!studentArchive.value.contractExpireTime || studentArchive.value.contractExpireTime === '--') {
			return '--';
		}
		const diff = new Date(studentArchive.value.contractExpireTime).getTime() - Date.now();
		return diff > 0 ? Math.ceil(diff / (24 * 60 * 60 * 1000)) : 0;
	});

	const contractServicePeriodLabel = computed(() => {
		if (studentArchive.value.contractServicePeriod) {
			return studentArchive.value.contractServicePeriod;
		}
		const start = studentArchive.value.contractStartTime;
		const expire = studentArchive.value.contractExpireTime;
		if (start && start !== '--' && expire && expire !== '--') {
			const startText = formatDate(start) || start;
			const expireText = formatDate(expire) || expire;
			return `${startText} ~ ${expireText}`;
		}
		if (start && start !== '--') {
			return `生效 ${formatDate(start) || start}`;
		}
		return '';
	});

	const formatMoney = (value) => {
		if (value === null || value === undefined || value === '') {
			return '--';
		}
		const num = Number(value);
		if (Number.isNaN(num)) {
			return `¥${value}`;
		}
		return `¥${num.toFixed(2)}`;
	};

	const payAmountText = computed(() => formatMoney(studentArchive.value.contractPayAmount));
	const packagePriceText = computed(() => formatMoney(studentArchive.value.contractPackagePrice));

	async function loadStudentArchive(studentId) {
		const res = await getStudentDetail(studentId);
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res),
				icon: 'none'
			});
			return false;
		}
		studentArchive.value = normalizeTeacherStudentDetail(res.data || {});
		healthForm.allergyHistory = studentArchive.value.allergyHistory === '--' ? '' : studentArchive.value
			.allergyHistory;
		healthForm.healthNote = studentArchive.value.taboo === '--' ? '' : studentArchive.value.taboo;
		basicForm.studentId = studentArchive.value.studentId;
		basicForm.name = studentArchive.value.name === '--' ? '' : studentArchive.value.name;
		basicForm.avatar = studentArchive.value.avatar === avatar ? '' : studentArchive.value.avatar;
		basicForm.sex = studentArchive.value.sex || 1;
		basicForm.birthday = studentArchive.value.birthday === '--' ? '' : studentArchive.value.birthday;
		basicForm.grade = studentArchive.value.gradeText === '--' ? '' : studentArchive.value.gradeText;
		basicForm.classId = studentArchive.value.classId || '';
		basicForm.className = studentArchive.value.className === '--' ? '' : studentArchive.value.className;
		basicForm.height = studentArchive.value.height === '--' ? '' : `${studentArchive.value.height}`;
		basicForm.weight = studentArchive.value.weight === '--' ? '' : `${studentArchive.value.weight}`;
		return true;
	}

	onLoad(async (options) => {
		if (!requireLogin()) {
			return;
		}
		if (!options.studentId) {
			return;
		}
		await loadStudentArchive(options.studentId);
	});

	function toast(title) {
		uni.showToast({
			title,
			icon: 'none'
		});
	}

	function callGuardian() {
		const phone = studentArchive.value.guardian && studentArchive.value.guardian.phone;
		if (!phone || phone === '--') {
			uni.showToast({
				title: '暂无监护人电话',
				icon: 'none'
			});
			return;
		}
		uni.makePhoneCall({
			phoneNumber: phone
		});
	}

	function contactParent() {
		const phone = studentArchive.value.guardian && studentArchive.value.guardian.phone;
		const parentUserId = studentArchive.value.primaryParentUserId;
		const actions = [];
		if (phone && phone !== '--') {
			actions.push('拨打电话');
		}
		if (parentUserId) {
			actions.push('发消息');
		}
		if (!actions.length) {
			toast('暂无家长联系方式');
			return;
		}
		uni.showActionSheet({
			itemList: actions,
			success: ({ tapIndex }) => {
				const action = actions[tapIndex];
				if (action === '拨打电话') {
					callGuardian();
					return;
				}
				const params = [
					parentUserId ? `parentUserId=${parentUserId}` : '',
					studentArchive.value.studentId ? `studentId=${studentArchive.value.studentId}` : '',
					studentArchive.value.name ? `studentName=${encodeURIComponent(studentArchive.value.name)}` : '',
					studentArchive.value.guardian && studentArchive.value.guardian.name
						? `targetName=${encodeURIComponent(studentArchive.value.guardian.name)}` : ''
				].filter(Boolean).join('&');
				uni.navigateTo({
					url: `/packageMessage/pages/chat/index${params ? `?${params}` : ''}`
				});
			}
		});
	}

	function openStudentErrorBook() {
		if (!studentArchive.value.studentId) {
			uni.showToast({ title: '缺少学生信息', icon: 'none' });
			return;
		}
		uni.navigateTo({
			url: `/packageStudent/pages/errorbook/student?studentId=${studentArchive.value.studentId}`
		});
	}

	function openBasicPopup() {
		showBasicPopup.value = true;
	}

	function closeBasicPopup() {
		showBasicPopup.value = false;
	}

	function openBasicBirthdayPicker() {
		basicBirthdayPickerValue.value = basicForm.birthday ? toTimestamp(basicForm.birthday) : Date.now();
		showBasicBirthdayPicker.value = true;
	}

	function handleBasicBirthdayConfirm(event) {
		const timestamp = resolvePickerTimestamp(event);
		if (timestamp == null) {
			uni.showToast({
				title: '请选择有效的日期',
				icon: 'none'
			});
			return;
		}
		basicForm.birthday = formatDate(timestamp);
		showBasicBirthdayPicker.value = false;
	}

	async function openBasicClassPopup() {
		showBasicClassPopup.value = true;
	}

	function closeBasicClassPopup() {
		showBasicClassPopup.value = false;
	}

	function chooseBasicClass(item) {
		basicForm.classId = item.classId;
		basicForm.className = item.className;
		basicForm.grade = item.gradeName;
		closeBasicClassPopup();
	}

	async function chooseBasicAvatar() {
		uni.chooseImage({
			count: 1,
			sizeType: ['compressed'],
			sourceType: ['album', 'camera'],
			success: async (res) => {
				const filePath = res.tempFilePaths && res.tempFilePaths[0];
				if (!filePath) {
					return;
				}
				try {
					const avatarUrl = await uploadAvatarFile(filePath);
					basicForm.avatar = avatarUrl;
					const file = res.tempFiles && res.tempFiles[0];
					try {
						await recordFile({
							bizType: 'avatar',
							fileName: file?.name || `student_avatar_${Date.now()}.jpg`,
							fileUrl: avatarUrl,
							fileType: file?.type || 'image/jpeg',
							fileSize: file?.size || 0
						});
					} catch (error) {}
					uni.showToast({
						title: '头像上传成功',
						icon: 'success'
					});
				} catch (error) {
					uni.showToast({
						title: error.message || '头像上传失败',
						icon: 'none'
					});
				}
			}
		});
	}

	async function saveBasicInfo() {
		if (!basicForm.avatar) {
			uni.showToast({
				title: '请上传学员头像',
				icon: 'none'
			});
			return;
		}
		if (!basicForm.name.trim()) {
			uni.showToast({
				title: '请输入学员姓名',
				icon: 'none'
			});
			return;
		}
		if (!basicForm.birthday) {
			uni.showToast({
				title: '请选择生日',
				icon: 'none'
			});
			return;
		}

		if (!basicForm.classId) {
			uni.showToast({
				title: '请选择班级',
				icon: 'none'
			});
			return;
		}
		if (!basicForm.height || Number(basicForm.height) <= 0) {
			uni.showToast({
				title: '请输入正确的身高',
				icon: 'none'
			});
			return;
		}
		if (!basicForm.weight || Number(basicForm.weight) <= 0) {
			uni.showToast({
				title: '请输入正确的体重',
				icon: 'none'
			});
			return;
		}
		const confirm = await new Promise((resolve) => {
			uni.showModal({
				title: '确认保存',
				content: '确认更新基础资料吗？',
				success: (res) => resolve(!!res.confirm)
			});
		});
		if (!confirm) {
			return;
		}
		const updateData = {
			studentId: studentArchive.value.studentId,
			name: basicForm.name.trim(),
			avatar: basicForm.avatar,
			gender: basicForm.sex === 1 ? '男' : '女',
			birthday: basicForm.birthday,
			grade: basicForm.grade,
			className: basicForm.className,
			height: basicForm.height.trim(),
			weight: basicForm.weight.trim()
		};
		updateData.classId = basicForm.classId;
		const res = await updateStudent(updateData);
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res, '保存基础资料失败'),
				icon: 'none'
			});
			return;
		}
		closeBasicPopup();
		uni.showToast({
			title: '基础资料已更新',
			icon: 'success'
		});
		await loadStudentArchive(studentArchive.value.studentId);
	}

	function openHealthPopup() {
		healthForm.allergyHistory = studentArchive.value.allergyHistory === '--' ? '' : studentArchive.value
			.allergyHistory;
		healthForm.healthNote = studentArchive.value.taboo === '--' ? '' : studentArchive.value.taboo;
		showHealthPopup.value = true;
	}

	function closeHealthPopup() {
		showHealthPopup.value = false;
	}

	async function saveHealth() {
		if (!healthForm.allergyHistory.trim()) {
			uni.showToast({
				title: '请输入过敏史',
				icon: 'none'
			});
			return;
		}
		if (!healthForm.healthNote.trim()) {
			uni.showToast({
				title: '请输入特殊禁忌/健康备注',
				icon: 'none'
			});
			return;
		}
		const confirm = await new Promise((resolve) => {
			uni.showModal({
				title: '确认保存',
				content: '更新健康档案吗？',
				success: (res) => resolve(!!res.confirm)
			});
		});
		if (!confirm) {
			return;
		}
		const res = await updateStudentHealth({
			studentId: studentArchive.value.studentId,
			allergyHistory: healthForm.allergyHistory.trim(),
			healthNote: healthForm.healthNote.trim()
		});
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res, '保存健康档案失败'),
				icon: 'none'
			});
			return;
		}
		closeHealthPopup();
		uni.showToast({
			title: '健康档案已更新',
			icon: 'success'
		});
		await loadStudentArchive(studentArchive.value.studentId);
	}

	function resetGuardianForm() {
		guardianForm.guardianId = '';
		guardianForm.studentId = studentArchive.value.studentId;
		guardianForm.name = '';
		guardianForm.relation = '';
		guardianForm.phone = '';
		guardianForm.avatar = '';
	}

	function openGuardianPopup(guardian = null) {
		resetGuardianForm();
		if (guardian) {
			guardianForm.guardianId = guardian.id;
			guardianForm.name = guardian.name;
			guardianForm.relation = guardian.relation;
			guardianForm.phone = guardian.phone;
			guardianForm.avatar = guardian.avatar === avatar ? '' : guardian.avatar;
		}
		showGuardianPopup.value = true;
	}

	function closeGuardianPopup() {
		showGuardianPopup.value = false;
	}

	function resolveStatusClass(statusCode) {
		if ([21, 22].includes(Number(statusCode))) {
			return 'pill-blue';
		}
		if ([30, 31, 40, 50].includes(Number(statusCode))) {
			return 'pill-pink';
		}
		return 'pill-green';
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

	async function chooseGuardianAvatar() {
		uni.chooseImage({
			count: 1,
			sizeType: ['compressed'],
			sourceType: ['album', 'camera'],
			success: async (res) => {
				const filePath = res.tempFilePaths && res.tempFilePaths[0];
				if (!filePath) {
					return;
				}
				try {
					const avatarUrl = await uploadAvatarFile(filePath);
					guardianForm.avatar = avatarUrl;
					const file = res.tempFiles && res.tempFiles[0];
					try {
						await recordFile({
							bizType: 'avatar',
							fileName: file?.name || `guardian_avatar_${Date.now()}.jpg`,
							fileUrl: avatarUrl,
							fileType: file?.type || 'image/jpeg',
							fileSize: file?.size || 0
						});
					} catch (error) {}
					uni.showToast({
						title: '头像上传成功',
						icon: 'success'
					});
				} catch (error) {
					uni.showToast({
						title: error.message || '头像上传失败',
						icon: 'none'
					});
				}
			}
		});
	}

	async function saveGuardian() {
		if (!guardianForm.name.trim()) {
			uni.showToast({
				title: '请输入接送人姓名',
				icon: 'none'
			});
			return;
		}
		if (!guardianForm.relation.trim()) {
			uni.showToast({
				title: '请输入接送人关系',
				icon: 'none'
			});
			return;
		}
		if (!/^1\d{10}$/.test((guardianForm.phone || '').trim())) {
			uni.showToast({
				title: '请输入正确的接送人手机号',
				icon: 'none'
			});
			return;
		}
		if (!guardianForm.avatar) {
			uni.showToast({
				title: '请上传学员头像',
				icon: 'none'
			});
			return;
		}
		const confirm = await new Promise((resolve) => {
			uni.showModal({
				title: '确认保存',
				content: guardianForm.guardianId ? '确认修改接送人信息吗？' : '确认新增接送人吗？',
				success: (res) => resolve(!!res.confirm)
			});
		});
		if (!confirm) {
			return;
		}
		const res = await saveStudentGuardian({
			guardianId: guardianForm.guardianId || undefined,
			studentId: studentArchive.value.studentId,
			name: guardianForm.name.trim(),
			relation: guardianForm.relation.trim(),
			phone: guardianForm.phone.trim(),
			avatar: guardianForm.avatar || ''
		});
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res, '保存接送人失败'),
				icon: 'none'
			});
			return;
		}
		closeGuardianPopup();
		uni.showToast({
			title: guardianForm.guardianId ? '接送人已更新' : '接送人已新增',
			icon: 'success'
		});
		await loadStudentArchive(studentArchive.value.studentId);
	}

	function confirmDeleteGuardian(guardian) {
		pendingDeleteGuardian.value = guardian;
		showDeleteGuardianModal.value = true;
	}

	async function openPackagePopup() {
		packageForm.packageId = studentArchive.value.contract && studentArchive.value.contract.packageId || '';
		showPackagePopup.value = true;
		const schoolId = studentArchive.value.schoolId || getSelectedSchoolId();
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

	function closePackagePopup() {
		showPackagePopup.value = false;
	}

	async function savePackage() {
		if (!packageForm.packageId) {
			uni.showToast({
				title: '请选择套餐',
				icon: 'none'
			});
			return;
		}
		const confirm = await new Promise((resolve) => {
			uni.showModal({
				title: '确认切换',
				content: '确认切换该学员的托管套餐吗？',
				success: (res) => resolve(!!res.confirm)
			});
		});
		if (!confirm) {
			return;
		}
		const res = await assignStudentPackage({
			studentId: studentArchive.value.studentId,
			packageId: Number(packageForm.packageId)
		});
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res, '套餐切换失败'),
				icon: 'none'
			});
			return;
		}
		closePackagePopup();
		uni.showToast({
			title: '套餐已更新',
			icon: 'success'
		});
		await loadStudentArchive(studentArchive.value.studentId);
	}

	async function deleteGuardian() {
		if (!pendingDeleteGuardian.value) {
			showDeleteGuardianModal.value = false;
			return;
		}
		const res = await deleteStudentGuardian({
			guardianId: pendingDeleteGuardian.value.id,
			studentId: studentArchive.value.studentId
		});
		showDeleteGuardianModal.value = false;
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res, '删除接送人失败'),
				icon: 'none'
			});
			return;
		}
		pendingDeleteGuardian.value = null;
		uni.showToast({
			title: '接送人已删除',
			icon: 'success'
		});
		await loadStudentArchive(studentArchive.value.studentId);
	}
</script>

<style lang="scss">
	.teacher-pills {
		padding: 5rpx 22rpx;
	}

	.archive-hero {
		padding: 14rpx 28rpx 0;
		background-color: #FF8C42;
		padding-bottom: calc(40rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(40rpx + env(safe-area-inset-bottom));
	}

	.class-popup__body {
		max-height: 500rpx;
		min-height: 300rpx;
	}

	.archive-hero__user {
		display: flex;
		align-items: center;
		gap: 18rpx;
		color: #fff;
	}

	.archive-avatar {
		display: flex;
		align-items: center;
		justify-content: center;
		overflow: hidden;
	}

	.archive-avatar__img {
		width: 152rpx;
		height: 152rpx;
		border-radius: 50%;
	}

	.archive-hero__name {
		font-size: 46rpx;
		font-weight: 700;
	}

	.archive-hero__name-row {
		display: flex;
		align-items: center;
		gap: 12rpx;
	}

	.archive-sex {
		min-width: 44rpx;
		height: 44rpx;
		padding: 0 14rpx;
		border-radius: 22rpx;
		display: inline-flex;
		align-items: center;
		justify-content: center;
		font-size: 22rpx;
		font-weight: 700;
	}

	.archive-sex--male {
		background: rgba(219, 234, 254, 0.28);
		color: #dbeafe;
	}

	.archive-sex--female {
		background: rgba(251, 207, 232, 0.28);
		color: #fbcfe8;
	}

	.archive-tag-row {
		display: flex;
		gap: 12rpx;
		margin-top: 14rpx;
	}

	.archive-leave-row {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		gap: 10rpx;
		margin-top: 12rpx;
		padding: 10rpx 16rpx;
		border-radius: 16rpx;
		background: rgba(255, 255, 255, 0.18);
	}

	.archive-leave-row__type {
		font-size: 22rpx;
		font-weight: 600;
		color: #fff7ed;
	}

	.archive-leave-row__time {
		font-size: 22rpx;
		color: rgba(255, 255, 255, 0.92);
	}

	.archive-chip {
		// height: 40rpx;
		padding: 5rpx 16rpx;
		border-radius: 999rpx;
		background: rgba(255, 255, 255, 0.2);
		color: #fff;
		display: inline-flex;
		align-items: center;
		font-size: 22rpx;
	}

	.archive-chip--green {
		background: #35cf92;
	}

	.pill-green {
		background: var(--teacher-success-weak);
		color: var(--teacher-success);
	}

	.pill-blue {
		background: #DBEAFE;
		color: #3B82F6;
	}

	.pill-pink {
		background: #FEE2E2;
		color: #EF4444;
	}

	.archive-stats {
		display: grid;
		grid-template-columns: repeat(3, minmax(0, 1fr));
		gap: 18rpx;
		margin-top: 40rpx;
	}

	.archive-stat-card {
		background: #fff;
		border-radius: 28rpx;
		text-align: center;
		padding: 26rpx 10rpx;
		box-shadow: 0 16rpx 30rpx rgba(31, 41, 55, 0.08);
	}

	.archive-stat-card__value {
		font-size: 48rpx;
		font-weight: 700;
		color: #1f2937;
	}

	.archive-stat-card__label {
		margin-top: 10rpx;
		font-size: 24rpx;
		color: var(--teacher-muted);
	}

	.archive-content {
		padding-top: 26rpx;
	}

	.info-section,
	.section-card {
		padding: 26rpx;
		margin-bottom: 18rpx;
	}

	.info-section__title,
	.section-card__title {
		display: flex;
		align-items: center;
		gap: 10rpx;
		font-size: 34rpx;
		font-weight: 700;
	}

	.section-card__icon-img {
		width: 44rpx;
		height: 44rpx;
		flex-shrink: 0;
	}

	.info-grid {
		display: grid;
		grid-template-columns: 1fr 1fr;
		gap: 24rpx 18rpx;
		margin-top: 22rpx;
		align-items: end;
	}

	.info-value {
		margin-top: 10rpx;
		font-size: 34rpx;
		font-weight: 600;
		color: #1f2937;
	}

	.info-value--small {
		font-size: 30rpx;
	}

	.info-line {
		display: flex;
		align-items: flex-end;
		justify-content: space-between;
		gap: 20rpx;
		margin-top: 24rpx;
	}

	.info-line__desc {
		margin-top: 12rpx;
		line-height: 1.7;
	}

	.info-phone {
		display: flex;
		align-items: center;
		justify-content: flex-end;
		flex: 0 0 auto;
	}

	.section-card--pink {
		border: 2rpx solid rgba(255, 125, 125, 0.18);
	}

	.section-card--orange {
		border: 2rpx solid rgba(255, 140, 66, 0.22);
	}

	.section-card__head {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.section-card__grid {
		display: grid;
		grid-template-columns: 1fr 1fr;
		gap: 24rpx;
		margin-top: 20rpx;
	}

	.warn-text {
		margin-top: 10rpx;
		color: #ff6b6b;
		font-size: 28rpx;
	}

	.pickup-manager+.pickup-manager {
		margin-top: 18rpx;
		padding-top: 18rpx;
		border-top: 1rpx solid var(--teacher-border);
	}

	.archive-add {
		padding: 10rpx 18rpx;
		border-radius: 20rpx;
		background: rgba(255, 140, 66, 0.12);
		color: #FF8C42;
		font-size: 22rpx;
	}

	.pickup-manager {
		margin-top: 18rpx;
		padding: 20rpx;
		border-radius: 24rpx;
		background: #fbfcff;
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.pickup-manager__left,
	.pickup-manager__actions {
		display: flex;
		align-items: center;
		gap: 14rpx;
	}

	.pickup-manager__avatar-img {
		width: 80rpx;
		height: 80rpx;
		border-radius: 50%;
	}

	.dialog-sheet--form {
		padding: 28rpx 28rpx calc(28rpx + env(safe-area-inset-bottom));
		background: linear-gradient(180deg, #fff8f1 0%, #ffffff 100%);
	}

	.dialog-sheet__head {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 20rpx;
	}

	.dialog-sheet__title {
		font-size: 34rpx;
		font-weight: 700;
		color: var(--teacher-text);
	}

	.dialog-sheet__close {
		width: 56rpx;
		height: 56rpx;
		border-radius: 18rpx;
		background: rgba(247, 249, 252, 0.96);
		display: flex;
		align-items: center;
		justify-content: center;
		flex: 0 0 auto;
	}

	.dialog-form-scroll {
		margin-top: 20rpx;
		padding-right: 4rpx;
	}

	.dialog-form-scroll--health {
		max-height: 28vh;
	}

	.dialog-form-scroll--form {
		max-height: 52vh;
	}

	.dialog-form-scroll--guardian {
		max-height: 42vh;
	}

	.dialog-field {
		margin-top: 20rpx;
		text-align: left;
	}

	.dialog-textarea,
	.dialog-input {
		width: calc(100% - 36rpx);
		margin-top: 10rpx;
		padding: 18rpx;
		border-radius: 20rpx;
		background: #f7f9fc;
		font-size: 26rpx;
		color: var(--teacher-text);
	}

	.dialog-textarea {
		min-height: 150rpx;
		line-height: 1.6;
	}

	.dialog-textarea--health {
		height: 120rpx;
		min-height: 120rpx;
	}

	.dialog-input {
		height: 80rpx;
		padding: 0 16rpx;
	}

	.dialog-input--disabled {
		color: var(--teacher-subtext);
		background: #eef2f7;
	}

	.dialog-select {
		width: calc(100% - 36rpx);
		margin-top: 10rpx;
		padding: 0 16rpx;
		height: 80rpx;
		border-radius: 20rpx;
		background: #f7f9fc;
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 12rpx;
	}

	.dialog-select__text {
		font-size: 26rpx;
		color: var(--teacher-text);
		flex: 1;
		min-width: 0;
		text-align: left;
	}

	.dialog-select__text--placeholder {
		color: #b5beca;
	}

	.dialog-field--grid {
		display: grid;
		grid-template-columns: repeat(2, 1fr);
		gap: 18rpx;
	}

	.dialog-placeholder {
		color: #b5beca;
	}

	.dialog-actions {
		display: grid;
		grid-template-columns: repeat(2, 1fr);
		gap: 14rpx;
		margin-top: 28rpx;
	}

	.dialog-actions--sheet {
		margin-top: 24rpx;
	}

	.dialog-btn {
		height: 80rpx;
		border-radius: 999rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 26rpx;
		font-weight: 700;
	}

	.dialog-btn--ghost {
		background: #f4f6fa;
		color: var(--teacher-subtext);
	}

	.dialog-btn--primary {
		background: linear-gradient(135deg, #ff9b57 0%, #ff8440 100%);
		color: #ffffff;
	}

	.gender-row {
		display: flex;
		gap: 12rpx;
	}

	.gender-chip {
		min-width: 68rpx;
		height: 60rpx;
		padding: 0 22rpx;
		border-radius: 999rpx;
		background: #ffffff;
		border: 1rpx solid var(--teacher-border);
		color: #667085;
		display: inline-flex;
		align-items: center;
		justify-content: center;
		font-size: 26rpx;
	}

	.gender-chip--active {
		background: linear-gradient(135deg, #ff9b57 0%, #ff8440 100%);
		border-color: transparent;
		color: #ffffff;
		box-shadow: 0 12rpx 24rpx rgba(255, 140, 66, 0.22);
	}

	.guardian-avatar {
		width: 124rpx;
		margin: 4rpx auto 0;
	}

	.guardian-avatar__img {
		width: 124rpx;
		height: 124rpx;
		border-radius: 50%;
		object-fit: cover;
	}

	.guardian-avatar__mask {
		margin-top: 10rpx;
		font-size: 22rpx;
		color: var(--teacher-primary);
		text-align: center;
	}

	.dialog-sheet {
		position: relative;
		padding: 28rpx 28rpx calc(28rpx + env(safe-area-inset-bottom));
		background: #ffffff;
		border-top-left-radius: 32rpx;
		border-top-right-radius: 32rpx;
		box-sizing: border-box;
	}

	.dialog-sheet .class-popup__head {
		position: relative;
		align-items: flex-start;
		padding-right: 88rpx;
	}

	.dialog-sheet .class-popup__title {
		font-size: 36rpx;
		font-weight: 700;
		line-height: 1.35;
		color: var(--teacher-text);
	}

	.dialog-sheet .class-popup__desc {
		margin-top: 10rpx;
		padding-right: 12rpx;
		line-height: 1.7;
		color: var(--teacher-subtext);
	}

	.dialog-sheet .class-popup__close {
		position: absolute;
		top: 0;
		right: 0;
		width: 56rpx;
		height: 56rpx;
		border-radius: 18rpx;
		background: #f7f9fc;
		display: flex;
		align-items: center;
		justify-content: center;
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

	.pickup-link {
		margin-top: 8rpx;
		color: #FF8C42;
		font-size: 24rpx;
	}

	.contract-grid {
		display: grid;
		grid-template-columns: 1fr 1fr;
		gap: 20rpx;
		margin-top: 22rpx;
	}

	.contract-grid--price {
		margin-top: 16rpx;
	}

	.contract-status-pill {
		display: inline-flex;
		margin-top: 12rpx;
		padding: 6rpx 16rpx;
		border-radius: 999rpx;
		font-size: 22rpx;
		font-weight: 600;
		color: #FF8C42;
		background: rgba(255, 140, 66, 0.12);
	}

	.contract-right {
		text-align: right;
	}

	.contract-value {
		margin-top: 10rpx;
		font-size: 42rpx;
		font-weight: 600;
		color: #1f2937;
	}

	.contract-value--orange {
		color: var(--teacher-primary);
	}

	.contract-value--orange text {
		font-size: 24rpx;
	}

	.contract-value--muted {
		font-size: 32rpx;
		color: #667085;
	}

	.contract-meal {
		margin-top: 22rpx;
		padding: 18rpx 20rpx;
		border-radius: 22rpx;
		background: #f6f8fc;
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.contract-empty {
		margin-top: 22rpx;
		padding: 20rpx 22rpx;
		border-radius: 22rpx;
		background: #f7f9fc;
	}

	.contract-start {
		margin-top: 14rpx;
	}

	.meal-badge {
		color: #FF8C42;
		font-size: 26rpx;
	}

	.contact-btn {
		height: 92rpx;
		border-radius: 28rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 10rpx;
		font-size: 32rpx;
	}
</style>
