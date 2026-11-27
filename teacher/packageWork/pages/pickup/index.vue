<template>
	<view class="teacher-page pickup-page">
		<teacher-nav title="离托接送" background="#ffffff" :rightActions="actions" @action="handleAction" />
		<view class="teacher-content pickup-body">
			<view class="scan-card" @click="scanPickupQr">
				<view class="scan-card__glow" />
				<view class="scan-card__icon">
					<up-icon name="scan" size="36" color="#FF8C42" />
				</view>
				<view class="scan-card__title">{{ scanCardTitle }}</view>
				<view class="scan-card__desc">{{ scanCardDesc }}</view>
				<view class="scan-card__btn">{{ scanCardBtn }}</view>
			</view>

			<view class="list-head">
				<view class="list-head__left">
					<text class="list-head__title">等待离校</text>
					<text class="list-head__sub">家长已发起，待老师核验放行</text>
				</view>
				<view class="list-head__count">{{ pickupQueue.length }}</view>
			</view>

			<view v-if="pickupQueue.length" class="card-list">
				<view
					v-for="item in pickupQueue"
					:key="item.id"
					class="pickup-card"
					:class="{ done: item.state !== '待确认' }"
					@click="item.state === '待确认' ? openVerify(item) : null"
				>
					<view class="pickup-card__avatar">{{ (item.name || '学').slice(0, 1) }}</view>
					<view class="pickup-card__main">
						<view class="pickup-card__name-row">
							<text class="pickup-card__name">{{ item.name }}</text>
							<text class="pickup-card__class">{{ item.className || '' }}</text>
						</view>
						<view class="pickup-card__info">接送人 {{ item.guardian || '--' }}</view>
						<view v-if="item.time" class="pickup-card__sub">
							{{ item.time }}{{ item.overtimeMinutes ? ` · 超时 ${item.overtimeMinutes} 分钟` : '' }}
						</view>
					</view>
					<view class="pickup-card__right">
						<view v-if="item.state === '待确认'" class="pickup-card__confirm" @click.stop="openVerify(item)">确认</view>
						<up-icon v-else name="checkmark-circle" size="22" color="#43C593" />
					</view>
				</view>
			</view>
			<view v-else class="empty-panel">
				<view class="empty-panel__icon"><up-icon name="account" size="28" color="#C7D0DC" /></view>
				<text class="empty-panel__title">当前没有待接送学员</text>
				<text class="empty-panel__desc">家长发起接送后会出现在这里，也可点顶部扫码快捷核验</text>
			</view>
		</view>

		<view class="teacher-bottom-bar action-bar">
			<view class="bar-btn ghost" @click="openTempPickup">临时接送</view>
			<view class="bar-btn primary" @click="batchConfirm">批量确认</view>
		</view>
		<login-required-popup />
	</view>
</template>

<script setup>
	import { ref } from 'vue';
	import { onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app';
	import { requireLogin } from '@/common/auth.js';
	import TeacherNav from '@/components/teacher-nav/teacher-nav.vue';
	import {
		batchVerifyPickup,
		createTempPickup,
		getErrorMessage,
		getPendingPickup,
		getSelectedClassId,
		getStudents,
		isPageFinished,
		isSuccess,
		normalizePickup,
		unwrapPageRecords
	} from '@/common/teacherHostingApi';
	import { PAGE_LIMIT, runListRequest } from '@/common/pageList.js';

	const pickupQueue = ref([]);
	const page = ref(1);
	const loading = ref(false);
	const finished = ref(false);
	const actions = [{
		name: 'clock',
		icon: 'clock'
	}];

	// H5 浏览器无法可靠调用系统摄像头扫码，需手动粘贴或相册识别
	const isH5 = typeof window !== 'undefined' && typeof document !== 'undefined';
	const scanCardTitle = isH5 ? '录入家长接送码' : '扫描家长接送码';
	const scanCardDesc = isH5
		? '当前为浏览器调试，请粘贴二维码内容或从相册识别'
		: '打开扫码核验家长出示的接送二维码';
	const scanCardBtn = isH5 ? '粘贴 / 相册识别' : '开始扫码';

	function parsePickupQr(raw = '') {
		const text = String(raw || '').trim();
		const parts = text.split('|');
		if (parts[0] !== 'SQX_PICKUP' || parts.length < 5) {
			return null;
		}
		return {
			pickupRequestId: parts[2] && parts[2] !== '0' ? parts[2] : '',
			studentId: parts[3] && parts[3] !== '0' ? parts[3] : '',
			guardianId: parts[4] && parts[4] !== '0' ? parts[4] : '',
			token: parts[5] || '',
			raw: text
		};
	}

	async function loadPickupQueue(reset = false, { showLoading = reset } = {}) {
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
					const res = await getPendingPickup({
						classId: getSelectedClassId(),
						page: page.value,
						limit: PAGE_LIMIT
					});
					if (!isSuccess(res)) {
						uni.showToast({ title: getErrorMessage(res), icon: 'none' });
						return;
					}
					const records = unwrapPageRecords(res.data).map(normalizePickup);
					pickupQueue.value = reset ? records : [...pickupQueue.value, ...records];
					finished.value = isPageFinished(res.data, pickupQueue.value.length);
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
		loadPickupQueue(true, { showLoading: !pickupQueue.value.length });
	});

	onPullDownRefresh(() => {
		loadPickupQueue(true, { showLoading: true });
	});

	onReachBottom(() => {
		loadPickupQueue(false, { showLoading: false });
	});

	function openVerify(item, extra = {}) {
		if (!requireLogin()) {
			return;
		}
		const params = [
			item.id ? `pickupRequestId=${item.id}` : '',
			item.name ? `studentName=${encodeURIComponent(item.name)}` : '',
			item.className ? `className=${encodeURIComponent(item.className)}` : '',
			item.guardian ? `guardian=${encodeURIComponent(item.guardian)}` : '',
			extra.qrCode ? `qrCode=${encodeURIComponent(extra.qrCode)}` : '',
			extra.autoQr ? 'autoQr=1' : ''
		].filter(Boolean).join('&');
		uni.navigateTo({
			url: `/packageWork/pages/pickup/verify?${params}`
		});
	}

	function promptPasteQr() {
		uni.showModal({
			title: '粘贴接送码',
			editable: true,
			placeholderText: '粘贴 SQX_PICKUP|... 完整内容',
			success: ({ confirm, content }) => {
				if (confirm) {
					handleScannedCode(content || '');
				}
			}
		});
	}

	async function decodeQrFromFile(file) {
		if (!file || typeof window === 'undefined' || !('BarcodeDetector' in window)) {
			return '';
		}
		try {
			const detector = new window.BarcodeDetector({ formats: ['qr_code'] });
			const bitmap = await createImageBitmap(file);
			const codes = await detector.detect(bitmap);
			bitmap.close && bitmap.close();
			return (codes && codes[0] && codes[0].rawValue) || '';
		} catch (error) {
			return '';
		}
	}

	function chooseQrFromAlbum() {
		uni.chooseImage({
			count: 1,
			sizeType: ['compressed'],
			sourceType: ['album', 'camera'],
			success: async (res) => {
				const file = (res.tempFiles && res.tempFiles[0]) || null;
				const path = (res.tempFilePaths && res.tempFilePaths[0]) || '';
				let raw = '';
				if (file) {
					raw = await decodeQrFromFile(file);
				}
				if (!raw && path && typeof fetch === 'function') {
					try {
						const blob = await fetch(path).then((r) => r.blob());
						raw = await decodeQrFromFile(blob);
					} catch (error) {
						raw = '';
					}
				}
				if (raw) {
					handleScannedCode(raw);
					return;
				}
				toast('未能识别图片中的二维码，请改用粘贴');
				promptPasteQr();
			},
			fail: () => toast('已取消选择')
		});
	}

	function scanPickupQr() {
		if (!requireLogin()) {
			return;
		}
		// #ifdef H5
		uni.showActionSheet({
			itemList: ['粘贴接送码内容', '从相册/拍照识别二维码'],
			success: ({ tapIndex }) => {
				if (tapIndex === 0) {
					promptPasteQr();
					return;
				}
				if (tapIndex === 1) {
					chooseQrFromAlbum();
				}
			}
		});
		return;
		// #endif
		uni.scanCode({
			onlyFromCamera: false,
			scanType: ['qrCode'],
			success: (res) => handleScannedCode(res.result || ''),
			fail: (err) => {
				const msg = String(err?.errMsg || '');
				if (/cancel|取消/i.test(msg)) {
					toast('扫码已取消');
					return;
				}
				toast('扫码失败，请重试');
			}
		});
	}

	function handleScannedCode(raw) {
		const parsed = parsePickupQr(raw);
		if (!parsed || !parsed.pickupRequestId) {
			toast('无法识别接送二维码');
			return;
		}
		const matched = pickupQueue.value.find((item) => String(item.id) === String(parsed.pickupRequestId));
		openVerify(matched || {
			id: parsed.pickupRequestId,
			name: '',
			className: '',
			guardian: ''
		}, {
			qrCode: parsed.raw,
			autoQr: true
		});
	}

	function handleAction() {
		if (!requireLogin()) {
			return;
		}
		uni.navigateTo({
			url: '/packageWork/pages/pickup/record'
		});
	}

	function toast(title) {
		uni.showToast({
			title,
			icon: 'none'
		});
	}

	function flattenStudents(data = {}) {
		const groups = data.groups || [];
		const list = [];
		groups.forEach((group) => {
			(group.students || []).forEach((student) => list.push(student));
		});
		return list;
	}

	async function openTempPickup() {
		if (!requireLogin()) {
			return;
		}
		const res = await getStudents({ classId: getSelectedClassId() });
		if (!isSuccess(res)) {
			toast(getErrorMessage(res, '获取学员列表失败'));
			return;
		}
		const candidates = flattenStudents(res.data || {}).filter((item) => Number(item.studentStatus) === 21);
		if (!candidates.length) {
			toast('当前没有在校学员可登记临时接送');
			return;
		}
		uni.showActionSheet({
			itemList: candidates.map((item) => `${item.name || '学员'} · ${item.className || ''}`.trim()),
			success: ({ tapIndex }) => {
				const student = candidates[tapIndex];
				if (!student || !student.studentId) {
					return;
				}
				uni.showModal({
					title: '临时接送登记',
					editable: true,
					placeholderText: '请输入接送人姓名',
					success: async (modalRes) => {
						if (!modalRes.confirm) {
							return;
						}
						const guardianName = (modalRes.content || '').trim() || '临时接送人';
						const submitRes = await createTempPickup({
							studentId: student.studentId,
							guardianName,
							guardianRelation: '临时接送',
							remark: '教师登记临时接送'
						});
						if (!isSuccess(submitRes)) {
							toast(getErrorMessage(submitRes, '登记失败'));
							return;
						}
						toast('已登记临时接送');
						loadPickupQueue(true);
					}
				});
			}
		});
	}

	async function batchConfirm() {
		if (!requireLogin()) {
			return;
		}
		const pendingIds = pickupQueue.value
			.filter((item) => item.state === '待确认')
			.map((item) => item.id);
		if (!pendingIds.length) {
			toast('当前没有待确认学员');
			return;
		}
		uni.showModal({
			title: '批量确认接走',
			content: `确认批量接走 ${pendingIds.length} 位学员吗？`,
			success: async ({ confirm }) => {
				if (!confirm) return;
				const res = await batchVerifyPickup({ pickupRequestIds: pendingIds });
				if (!isSuccess(res)) {
					uni.showToast({ title: getErrorMessage(res), icon: 'none' });
					return;
				}
				uni.showToast({ title: '批量确认成功', icon: 'success' });
				loadPickupQueue(true);
			}
		});
	}
</script>

<style lang="scss">
	.pickup-page {
		min-height: 100vh;
		background: #f4f6fa;
	}

	.pickup-body {
		padding-top: 8rpx;
		padding-bottom: 24rpx;
	}

	.scan-card {
		position: relative;
		overflow: hidden;
		padding: 36rpx 32rpx 32rpx;
		border-radius: 32rpx;
		background: linear-gradient(145deg, #fff8f1 0%, #ffffff 48%, #fff5ec 100%);
		border: 1rpx solid rgba(255, 140, 66, 0.12);
		box-shadow: 0 16rpx 40rpx rgba(255, 140, 66, 0.08);
	}

	.scan-card__glow {
		position: absolute;
		right: -40rpx;
		top: -50rpx;
		width: 220rpx;
		height: 220rpx;
		border-radius: 50%;
		background: rgba(255, 140, 66, 0.1);
		pointer-events: none;
	}

	.scan-card__icon {
		width: 88rpx;
		height: 88rpx;
		border-radius: 26rpx;
		background: rgba(255, 140, 66, 0.12);
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.scan-card__title {
		margin-top: 22rpx;
		font-size: 36rpx;
		font-weight: 700;
		color: #1f2937;
	}

	.scan-card__desc {
		margin-top: 10rpx;
		font-size: 24rpx;
		color: #8b95a5;
		line-height: 1.5;
	}

	.scan-card__btn {
		margin-top: 24rpx;
		height: 72rpx;
		border-radius: 999rpx;
		display: inline-flex;
		align-items: center;
		justify-content: center;
		padding: 0 36rpx;
		font-size: 26rpx;
		font-weight: 700;
		color: #ffffff;
		background: linear-gradient(135deg, #ff9b57 0%, #ff8440 100%);
		box-shadow: 0 12rpx 28rpx rgba(255, 140, 66, 0.24);
	}

	.list-head {
		display: flex;
		align-items: flex-end;
		justify-content: space-between;
		margin: 34rpx 4rpx 18rpx;
	}

	.list-head__title {
		display: block;
		font-size: 32rpx;
		font-weight: 700;
		color: #1f2937;
	}

	.list-head__sub {
		display: block;
		margin-top: 6rpx;
		font-size: 22rpx;
		color: #94a3b8;
	}

	.list-head__count {
		min-width: 56rpx;
		height: 56rpx;
		padding: 0 16rpx;
		border-radius: 999rpx;
		background: #fff1e6;
		color: #ff8c42;
		font-size: 28rpx;
		font-weight: 700;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.card-list {
		display: flex;
		flex-direction: column;
		gap: 16rpx;
	}

	.pickup-card {
		display: flex;
		align-items: center;
		gap: 18rpx;
		padding: 26rpx 24rpx;
		border-radius: 28rpx;
		background: #ffffff;
		box-shadow: 0 10rpx 28rpx rgba(31, 41, 55, 0.05);
	}

	.pickup-card.done {
		opacity: 0.7;
	}

	.pickup-card__avatar {
		width: 84rpx;
		height: 84rpx;
		border-radius: 24rpx;
		background: linear-gradient(145deg, #ffb07a, #ff8c42);
		color: #ffffff;
		font-size: 34rpx;
		font-weight: 700;
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
	}

	.pickup-card__main {
		flex: 1;
		min-width: 0;
	}

	.pickup-card__name-row {
		display: flex;
		align-items: center;
		gap: 12rpx;
		min-width: 0;
	}

	.pickup-card__name {
		font-size: 32rpx;
		font-weight: 700;
		color: #1f2937;
	}

	.pickup-card__class {
		font-size: 22rpx;
		color: #94a3b8;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.pickup-card__info {
		margin-top: 8rpx;
		font-size: 24rpx;
		color: #64748b;
	}

	.pickup-card__sub {
		margin-top: 6rpx;
		font-size: 22rpx;
		color: #94a3b8;
	}

	.pickup-card__right {
		flex-shrink: 0;
	}

	.pickup-card__confirm {
		height: 64rpx;
		padding: 0 28rpx;
		border-radius: 999rpx;
		background: #5b9dff;
		color: #ffffff;
		font-size: 26rpx;
		font-weight: 700;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.empty-panel {
		margin-top: 12rpx;
		padding: 72rpx 40rpx;
		border-radius: 28rpx;
		background: #ffffff;
		text-align: center;
		box-shadow: 0 10rpx 28rpx rgba(31, 41, 55, 0.04);
	}

	.empty-panel__icon {
		width: 88rpx;
		height: 88rpx;
		margin: 0 auto;
		border-radius: 28rpx;
		background: #f4f6fa;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.empty-panel__title {
		display: block;
		margin-top: 22rpx;
		font-size: 30rpx;
		font-weight: 700;
		color: #334155;
	}

	.empty-panel__desc {
		display: block;
		margin-top: 12rpx;
		font-size: 24rpx;
		line-height: 1.6;
		color: #94a3b8;
	}

	.action-bar {
		display: flex;
		gap: 16rpx;
	}

	.bar-btn {
		flex: 1;
		height: 88rpx;
		border-radius: 999rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 30rpx;
		font-weight: 700;
	}

	.bar-btn.ghost {
		color: #ff8c42;
		background: #ffffff;
		border: 2rpx solid #ffd7bd;
	}

	.bar-btn.primary {
		color: #ffffff;
		background: linear-gradient(135deg, #ff9b57 0%, #ff8440 100%);
		box-shadow: 0 16rpx 28rpx rgba(255, 140, 66, 0.24);
	}
</style>
