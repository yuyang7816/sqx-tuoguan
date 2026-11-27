<template>
	<view class="teacher-page">
		<teacher-nav title="分享推荐" background="#ffffff" />
		<view class="teacher-content share-page">
			<view class="teacher-card share-hero">
				<view class="share-hero__badge">邀请老师体验</view>
				<view class="share-hero__title">把教师工作台分享给同事</view>
				<view class="share-hero__desc">支持复制链接、微信内小程序分享，以及生成海报后预览分享。</view>
				<view class="share-link-card">
					<text class="share-link-card__label">分享链接</text>
					<text class="share-link-card__value">{{ shareConfig.link || '--' }}</text>
					<text v-if="shareConfig.invitationCode" class="share-link-card__code">邀请码：{{ shareConfig.invitationCode }}</text>
				</view>
			</view>
			<view class="action-grid">
				<view class="teacher-card action-card" @click="copyLink">
					<view class="action-card__title">复制链接</view>
					<view class="action-card__desc">适合微信、钉钉、短信等渠道发送</view>
				</view>
				<button class="teacher-card action-card share-btn" open-type="share">
					<view class="action-card__title">小程序分享</view>
					<view class="action-card__desc">在支持平台直接调起原生分享面板</view>
				</button>
			</view>
			<view class="teacher-card poster-card">
				<view class="poster-card__head">
					<view>
						<view class="poster-card__title">分享海报</view>
						<view class="poster-card__desc">生成预览海报后可保存图片，再发给家长或老师同事。</view>
					</view>
					<view class="poster-card__action" @click="previewPoster">{{ posterLoading ? '生成中...' : '生成预览' }}</view>
				</view>
				<view v-if="shareConfig.highlights && shareConfig.highlights.length" class="highlight-list">
					<view v-for="item in shareConfig.highlights" :key="item" class="highlight-pill">{{ item }}</view>
				</view>
				<app-empty v-else text="暂无分享亮点" top="40rpx" />
			</view>
			<canvas canvas-id="sharePosterCanvas" class="poster-canvas" />
		</view>
	</view>
</template>

<script setup>
	import { getCurrentInstance, ref } from 'vue';
	import { onShow, onShareAppMessage } from '@dcloudio/uni-app';
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import config from '@/common/config.js';
	import { getErrorMessage, isSuccess } from '@/common/teacherHostingApi';

	const { proxy } = getCurrentInstance();
	const posterLoading = ref(false);
	const shareConfig = ref({
		title: '',
		desc: '',
		link: '',
		path: '/pages/login/login',
		invitationCode: '',
		qrUrl: '',
		highlights: []
	});

	async function loadShareInfo() {
		const res = await proxy.$http.getT('/app/hosting/teacher/home/shareInfo', {});
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		const data = res.data || {};
		const link = data.link ? `${config.APIHOST.replace(/\/sqx_fast$/, '')}${data.link}` : '';
		shareConfig.value = {
			title: data.title || '',
			desc: data.desc || '',
			link,
			path: data.path || '/pages/login/login',
			invitationCode: data.invitationCode || '',
			qrUrl: data.qrUrl ? `${config.APIHOST}${data.qrUrl}` : '',
			highlights: Array.isArray(data.highlights) ? data.highlights : []
		};
	}

	onShow(() => {
		loadShareInfo();
	});

	function copyLink() {
		if (!shareConfig.value.link) {
			uni.showToast({ title: '暂无分享链接', icon: 'none' });
			return;
		}
		uni.setClipboardData({
			data: shareConfig.value.link,
			success: () => {
				uni.showToast({ title: '分享链接已复制', icon: 'success' });
			}
		});
	}

	function fillRoundedRect(ctx, x, y, width, height, radius, color) {
		const r = Math.min(radius, width / 2, height / 2);
		ctx.beginPath();
		ctx.moveTo(x + r, y);
		ctx.lineTo(x + width - r, y);
		ctx.arc(x + width - r, y + r, r, -Math.PI / 2, 0);
		ctx.lineTo(x + width, y + height - r);
		ctx.arc(x + width - r, y + height - r, r, 0, Math.PI / 2);
		ctx.lineTo(x + r, y + height);
		ctx.arc(x + r, y + height - r, r, Math.PI / 2, Math.PI);
		ctx.lineTo(x, y + r);
		ctx.arc(x + r, y + r, r, Math.PI, Math.PI * 1.5);
		ctx.setFillStyle(color);
		ctx.fill();
	}

	function drawPoster() {
		return new Promise((resolve, reject) => {
			const ctx = uni.createCanvasContext('sharePosterCanvas');
			ctx.setFillStyle('#fff8f1');
			ctx.fillRect(0, 0, 600, 960);
			fillRoundedRect(ctx, 36, 40, 528, 880, 28, '#ffffff');
			fillRoundedRect(ctx, 64, 74, 180, 52, 26, '#ff8c42');
			ctx.setFillStyle('#ffffff');
			ctx.setFontSize(24);
			ctx.fillText('教师工作台', 98, 108);
			ctx.setFillStyle('#253041');
			ctx.setFontSize(38);
			ctx.fillText('托管教师端分享海报', 64, 182);
			ctx.setFillStyle('#667085');
			ctx.setFontSize(26);
			ctx.fillText('一站式处理考勤、接送、作业与家校沟通', 64, 232);
			shareConfig.value.highlights.forEach((item, index) => {
				const y = 330 + index * 92;
				fillRoundedRect(ctx, 64, y - 34, 472, 64, 18, '#fff4eb');
				ctx.setFillStyle('#ff8c42');
				ctx.beginPath();
				ctx.arc(96, y - 2, 8, 0, Math.PI * 2);
				ctx.fill();
				ctx.setFillStyle('#253041');
				ctx.setFontSize(28);
				ctx.fillText(item, 120, y + 8);
			});
			ctx.setFillStyle('#98a2b3');
			ctx.setFontSize(22);
			ctx.fillText('分享链接', 64, 680);
			ctx.setFillStyle('#253041');
			ctx.setFontSize(24);
			ctx.fillText(shareConfig.value.link.slice(0, 34), 64, 730);
			ctx.fillText(shareConfig.value.link.slice(34, 68), 64, 766);
			if (shareConfig.value.invitationCode) {
				ctx.fillText(`邀请码：${shareConfig.value.invitationCode}`, 64, 812);
			}
			fillRoundedRect(ctx, 64, 812, 472, 74, 24, '#fff4eb');
			ctx.setFillStyle('#ff8c42');
			ctx.setFontSize(26);
			ctx.fillText('保存图片后即可发送给同事预览体验', 98, 858);
			ctx.draw(false, () => {
				setTimeout(() => {
					uni.canvasToTempFilePath({
						canvasId: 'sharePosterCanvas',
						success: (res) => resolve(res.tempFilePath),
						fail: () => reject(new Error('海报生成失败'))
					});
				}, 120);
			});
		});
	}

	async function previewPoster() {
		if (posterLoading.value) {
			return;
		}
		if (!shareConfig.value.link) {
			uni.showToast({ title: '暂无分享链接，无法生成海报', icon: 'none' });
			return;
		}
		posterLoading.value = true;
		try {
			const tempFilePath = await drawPoster();
			uni.previewImage({ urls: [tempFilePath], current: tempFilePath });
		} catch (error) {
			uni.showToast({ title: error.message || '海报生成失败', icon: 'none' });
		} finally {
			posterLoading.value = false;
		}
	}

	onShareAppMessage(() => ({
		title: shareConfig.value.title,
		path: shareConfig.value.path,
		desc: shareConfig.value.desc
	}));
</script>

<style lang="scss">
	.share-page {
		display: flex;
		flex-direction: column;
		gap: 22rpx;
		padding-top: 18rpx;
	}

	.share-hero,
	.poster-card,
	.action-card {
		padding: 30rpx;
	}

	.share-hero {
		background: linear-gradient(180deg, #fff8f1 0%, #ffffff 100%);
	}

	.share-hero__badge,
	.highlight-pill,
	.poster-card__action {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		border-radius: 999rpx;
		font-weight: 700;
	}

	.share-hero__badge {
		padding: 10rpx 18rpx;
		background: var(--teacher-primary-weak);
		font-size: 22rpx;
		color: var(--teacher-primary);
	}

	.share-hero__title,
	.poster-card__title,
	.action-card__title,
	.share-link-card__value {
		color: var(--teacher-text);
	}

	.share-hero__title {
		margin-top: 22rpx;
		font-size: 42rpx;
		font-weight: 700;
	}

	.share-hero__desc,
	.poster-card__desc,
	.action-card__desc,
	.share-link-card__label,
	.share-link-card__code {
		line-height: 1.8;
		color: var(--teacher-subtext);
	}

	.share-hero__desc {
		margin-top: 14rpx;
		font-size: 26rpx;
	}

	.share-link-card {
		margin-top: 24rpx;
		padding: 22rpx;
		border-radius: 24rpx;
		background: #fff4eb;
	}

	.share-link-card__label {
		font-size: 22rpx;
	}

	.share-link-card__value,
	.share-link-card__code {
		display: block;
		margin-top: 10rpx;
		font-size: 26rpx;
		font-weight: 700;
		line-height: 1.6;
	}

	.action-grid {
		display: grid;
		grid-template-columns: repeat(2, 1fr);
		gap: 22rpx;
	}

	.action-card__title,
	.poster-card__title {
		font-size: 30rpx;
		font-weight: 700;
	}

	.action-card__desc,
	.poster-card__desc {
		margin-top: 12rpx;
		font-size: 24rpx;
	}

	.share-btn {
		border: 0;
		background-color: #ffffff;
	}

	.share-btn::after {
		border: 0;
	}

	.poster-card__head {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 20rpx;
	}

	.poster-card__action {
		padding: 18rpx 26rpx;
		background: #fff4eb;
		font-size: 24rpx;
		color: var(--teacher-primary);
	}

	.highlight-list {
		display: flex;
		flex-wrap: wrap;
		gap: 16rpx;
		margin-top: 24rpx;
	}

	.highlight-pill {
		padding: 14rpx 20rpx;
		background: #f7f9fc;
		font-size: 24rpx;
		color: var(--teacher-subtext);
	}

	.poster-canvas {
		position: fixed;
		left: -9999rpx;
		top: -9999rpx;
		width: 600px;
		height: 960px;
	}
</style>
