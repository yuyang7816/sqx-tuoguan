<template>
	<view class="teacher-page">
		<teacher-nav title="联系客服" background="#ffffff" />
		<view class="teacher-content support-page">
			<view class="teacher-card contact-card contact-card--hero">
				<view class="contact-card__badge">人工支持</view>
				<view class="contact-card__title">工作日在线服务</view>
				<view class="contact-card__desc">{{ contactInfo.serviceTime || '工作日 09:00-18:30' }}，支持电话、微信和邮件联系。</view>
			</view>
			<app-empty v-if="loaded && !hasContactInfo" text="暂无客服联系方式" top="120rpx" />
			<view v-else-if="loaded" class="teacher-card contact-card">
				<view class="contact-row" @click="makePhoneCall">
					<view>
						<view class="contact-row__label">客服电话</view>
						<view class="contact-row__value">{{ contactInfo.phone || '--' }}</view>
					</view>
					<view class="contact-row__action">立即拨打</view>
				</view>
				<view class="contact-row" @click="copyText(contactInfo.wechat, '客服微信已复制')">
					<view>
						<view class="contact-row__label">客服微信</view>
						<view class="contact-row__value">{{ contactInfo.wechat || '--' }}</view>
					</view>
					<view class="contact-row__action">复制账号</view>
				</view>
				<view class="contact-row" @click="copyText(contactInfo.email, '客服邮箱已复制')">
					<view>
						<view class="contact-row__label">支持邮箱</view>
						<view class="contact-row__value">{{ contactInfo.email || '--' }}</view>
					</view>
					<view class="contact-row__action">复制邮箱</view>
				</view>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { computed, getCurrentInstance, ref } from 'vue';
	import { onShow } from '@dcloudio/uni-app';
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import { getErrorMessage, isSuccess } from '@/common/teacherHostingApi';

	const { proxy } = getCurrentInstance();
	const contactInfo = ref({});
	const loaded = ref(false);
	const hasContactInfo = computed(() => !!(contactInfo.value.phone || contactInfo.value.wechat || contactInfo.value.email));

	async function loadContact() {
		loaded.value = false;
		try {
			const res = await proxy.$http.getT('/app/hosting/common/support/contact', {});
			if (isSuccess(res)) {
				contactInfo.value = res.data || {};
				return;
			}
			uni.showToast({ title: getErrorMessage(res, '加载联系方式失败'), icon: 'none' });
		} catch (error) {
			uni.showToast({ title: '加载联系方式失败', icon: 'none' });
		} finally {
			loaded.value = true;
		}
	}

	onShow(() => {
		loadContact();
	});

	function makePhoneCall() {
		if (!contactInfo.value.phone) {
			uni.showToast({ title: '暂无客服电话', icon: 'none' });
			return;
		}
		uni.makePhoneCall({ phoneNumber: String(contactInfo.value.phone) });
	}

	function copyText(value, title) {
		if (!value) {
			uni.showToast({ title: '暂无可复制内容', icon: 'none' });
			return;
		}
		uni.setClipboardData({
			data: String(value),
			success: () => {
				uni.showToast({ title, icon: 'none' });
			}
		});
	}
</script>

<style lang="scss">
	.support-page {
		display: flex;
		flex-direction: column;
		gap: 22rpx;
		padding-top: 18rpx;
	}

	.contact-card {
		padding: 30rpx;
	}

	.contact-card--hero {
		background: linear-gradient(180deg, #fff8f1 0%, #ffffff 100%);
	}

	.contact-card__badge {
		display: inline-flex;
		padding: 10rpx 18rpx;
		border-radius: 999rpx;
		background: var(--teacher-primary-weak);
		font-size: 22rpx;
		font-weight: 700;
		color: var(--teacher-primary);
	}

	.contact-card__title,
	.contact-row__value {
		color: var(--teacher-text);
	}

	.contact-card__title {
		margin-top: 22rpx;
		font-size: 40rpx;
		font-weight: 700;
	}

	.contact-card__desc,
	.contact-row__label {
		line-height: 1.8;
		color: var(--teacher-subtext);
	}

	.contact-card__desc {
		margin-top: 14rpx;
		font-size: 26rpx;
	}

	.contact-row {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 14rpx 0;
	}

	.contact-row + .contact-row {
		margin-top: 18rpx;
		padding-top: 32rpx;
		border-top: 1rpx solid var(--teacher-border);
	}

	.contact-row__label {
		font-size: 24rpx;
	}

	.contact-row__value {
		margin-top: 10rpx;
		font-size: 30rpx;
		font-weight: 700;
	}

	.contact-row__action {
		padding: 16rpx 24rpx;
		border-radius: 999rpx;
		background: #fff4eb;
		font-size: 24rpx;
		font-weight: 700;
		color: var(--teacher-primary);
	}
</style>
