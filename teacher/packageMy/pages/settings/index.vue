<template>
	<view class="teacher-page">
		<teacher-nav title="系统设置" background="#ffffff" />
		<view class="teacher-content settings-page">
			<view class="section-label">通用设置</view>
			<view class="teacher-card setting-list">
				<view class="setting-row">
					<text>新消息推送提醒</text>
					<up-switch v-model="push" activeColor="var(--teacher-primary)" @change="saveSettings" />
				</view>
				<view class="setting-row">
					<text>免打扰模式</text>
					<up-switch v-model="silent" activeColor="var(--teacher-primary)" @change="saveSettings" />
				</view>
				<view class="setting-row">
					<view>
						<view>深色模式</view>
						<view class="setting-desc">{{ darkModeText }}</view>
					</view>
					<up-switch v-model="darkMode" activeColor="var(--teacher-primary)" @change="saveDarkMode" />
				</view>
			</view>

			<view class="section-label">账号与安全</view>
			<view class="teacher-card setting-list">
				<view class="setting-row" @click="goPage('/packageMy/pages/change-password/index')">
					<text>修改密码</text>
					<up-icon name="arrow-right" size="16" color="#CBD5E1" />
				</view>
				<view class="setting-row" @click="goPage('/packageMy/pages/change-phone/index')">
					<view>
						<view>更换关联手机</view>
						<view class="setting-desc">当前手机号：{{ phoneText }}</view>
					</view>
					<up-icon name="arrow-right" size="16" color="#CBD5E1" />
				</view>
			</view>

			<view class="section-label">协议与说明</view>
			<view class="teacher-card setting-list">
				<view class="setting-row" @click="goPage('/packageMy/pages/article/index?type=user')">
					<text>用户协议</text>
					<up-icon name="arrow-right" size="16" color="#CBD5E1" />
				</view>
				<view class="setting-row" @click="goPage('/packageMy/pages/article/index?type=privacy')">
					<text>隐私协议</text>
					<up-icon name="arrow-right" size="16" color="#CBD5E1" />
				</view>
			</view>

			<view class="section-label">关于</view>
			<view class="teacher-card setting-list">
				<view class="setting-row"><text>版本信息</text><text class="setting-value">{{ appVersion || '--' }}</text></view>
				<view class="setting-row" @click="clearCache">
					<text>清除缓存</text>
					<text class="setting-value">{{ cacheSizeText }}</text>
				</view>
			</view>
			<login-required-popup />
		</view>
	</view>
</template>

<script setup>
	import { computed, getCurrentInstance, ref } from 'vue';
	import { onShow } from '@dcloudio/uni-app';
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import { requireLogin } from '@/common/auth.js';
	import { getErrorMessage, isSuccess } from '@/common/teacherHostingApi';
	import { saveTeacherDarkMode } from '@/common/teacherTheme.js';

	const { proxy } = getCurrentInstance();

	const push = ref(true);
	const silent = ref(false);
	const darkMode = ref(false);
	const saving = ref(false);
	const appVersion = ref('1.0.0');
	const cacheSizeText = ref('--');
	const phone = ref('');
	const phoneText = computed(() => phone.value || '未获取');
	const darkModeText = computed(() => (darkMode.value ? '已开启深色模式' : '跟随系统'));

	async function loadProfile() {
		if (!requireLogin()) {
			return;
		}
		const [meRes, settingsRes] = await Promise.all([
			proxy.$http.getT('/app/hosting/auth/me', { roleType: 2 }),
			proxy.$http.getT('/app/hosting/teacher/home/settings', {})
		]);
		if (!isSuccess(meRes)) {
			uni.showToast({ title: getErrorMessage(meRes), icon: 'none' });
			return;
		}
		phone.value = meRes.data && meRes.data.phone || '';
		if (isSuccess(settingsRes)) {
			push.value = Number(settingsRes.data?.pushEnabled ?? 1) === 1;
			silent.value = Number(settingsRes.data?.silentMode ?? 0) === 1;
		}
		darkMode.value = uni.getStorageSync('teacher_dark_mode') === '1';
		refreshCacheSize();
	}

	function refreshCacheSize() {
		try {
			const info = uni.getStorageInfoSync();
			const kb = Number(info?.currentSize || 0);
			if (kb >= 1024) {
				cacheSizeText.value = `${(kb / 1024).toFixed(1)} MB`;
				return;
			}
			cacheSizeText.value = `${kb} KB`;
		} catch (error) {
			cacheSizeText.value = '--';
		}
	}

	function saveDarkMode() {
		saveTeacherDarkMode(darkMode.value);
		uni.showToast({ title: darkMode.value ? '已开启深色模式' : '已跟随系统', icon: 'none' });
	}

	function clearCache() {
		uni.showModal({
			title: '清除缓存',
			content: '将清理本地缓存数据，登录状态会保留。',
			success: (res) => {
				if (!res.confirm) {
					return;
				}
				const keepKeys = ['token', 'userInfo', 'teacher_dark_mode', 'teacher_selected_class_id', 'teacher_selected_school_id'];
				try {
					const info = uni.getStorageInfoSync();
					(info.keys || []).forEach((key) => {
						if (!keepKeys.includes(key)) {
							uni.removeStorageSync(key);
						}
					});
					refreshCacheSize();
					uni.showToast({ title: '缓存已清理', icon: 'none' });
				} catch (error) {
					uni.showToast({ title: '清理失败', icon: 'none' });
				}
			}
		});
	}

	async function saveSettings() {
		if (!requireLogin() || saving.value) {
			return;
		}
		saving.value = true;
		const res = await proxy.$http.postJson('/app/hosting/teacher/home/settings/update', {
			pushEnabled: push.value ? 1 : 0,
			silentMode: silent.value ? 1 : 0
		});
		saving.value = false;
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res, '保存失败'), icon: 'none' });
		}
	}

	onShow(() => {
		loadProfile();
	});

	function goPage(url) {
		if (!requireLogin()) {
			return;
		}
		uni.navigateTo({ url });
	}
</script>

<style lang="scss">
	.settings-page {
		padding-top: 18rpx;
	}

	.section-label {
		margin: 22rpx 0 14rpx;
		padding-left: 6rpx;
		font-size: 24rpx;
		color: var(--teacher-muted);
	}

	.setting-list {
		overflow: hidden;
		border: 2rpx solid rgba(255, 255, 255, 0.72);
	}

	.setting-row {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 32rpx 26rpx;
		border-bottom: 1rpx solid var(--teacher-border);
		font-size: 30rpx;
	}

	.setting-row:last-child {
		border-bottom: 0;
	}

	.setting-desc,
	.setting-value {
		margin-top: 10rpx;
		font-size: 24rpx;
		color: var(--teacher-muted);
		text-align: right;
	}
</style>
