<template>
	<view class="payment-page">
		<parent-nav title="缴费中心" background="#ffffff" />

		<view class="summary-grid">
			<view class="summary-card accent">
				<text class="summary-label">待缴费用</text>
				<text class="summary-value">{{ formatCurrency(billSummary.pending) }}</text>
				<text class="summary-sub">最近更新: {{ billSummary.updateTime }}</text>
			</view>
			<view class="summary-card dark">
				<text class="summary-label">累计支付(本年)</text>
				<text class="summary-value">{{ formatCurrency(billSummary.paid) }}</text>
				<text class="summary-sub">{{ billSummary.successCount }}笔成功账单</text>
			</view>
		</view>

		<view class="section-head">
			<text class="section-title">未缴账单</text>
		</view>

		<view v-if="unpaidBills.length" class="unpaid-list">
			<view v-for="item in unpaidBills" :key="item.id" class="bill-card" @click="goDetail(item)">
				<view class="bill-head">
					<view class="icon-box">
						<up-icon name="coupon" size="22" color="#ff8d46" />
					</view>
					<view class="bill-info">
						<text class="bill-title">{{ item.title }}</text>
						<text v-if="item.studentName" class="bill-date">学员：{{ item.studentName }}</text>
						<text class="bill-date">账单日期：{{ item.billDate }}</text>
					</view>
				</view>
				<view class="bill-line"></view>
				<view class="bill-foot">
					<view class="bill-action">
						<text v-if="hasOffer(item) && (Number(item.amount || 0) - Number(item.actualAmount || 0)) > 0" class="bill-origin-amount">原价 {{ formatCurrency(item.amount) }}</text>
						<view class="bill-price-row">
							<text class="bill-amount">{{ formatCurrency(getPayAmount(item)) }}</text>
							<text v-if="hasDiscount(item)" class="bill-discount-tag">限时优惠价</text>
							<text v-else-if="hasOffer(item) && (Number(item.amount || 0) - Number(item.actualAmount || 0)) > 0" class="bill-discount-tag">已优惠 {{ formatCurrency(Number(item.amount || 0) - Number(item.actualAmount || 0)) }}</text>
						</view>
						<text class="bill-tip">{{ item.deadlineTip }}</text>
					</view>
					<view class="pay-link">
						<text>立即支付</text>
						<up-icon name="arrow-right" size="12" color="#ffffff" />
					</view>
				</view>
			</view>
		</view>
		<app-empty v-else text="当前没有待缴账单" top="40rpx" />

		<view class="section-head renew-head">
			<text class="section-title">{{ packageSectionTitle }}</text>
			<text class="renew-tip">{{ packageSectionTip }}</text>
		</view>

		<view v-if="children.length" class="child-tabs">
			<view
				v-for="item in children"
				:key="item.id"
				class="child-tab"
				:class="{ 'child-tab--active': selectedStudentId === item.id }"
				@click="selectStudent(item.id)"
			>
				{{ item.name }}
			</view>
		</view>

		<view v-if="renewPackages.length" class="package-list">
			<view v-for="item in renewPackages" :key="item.packageId" class="package-card">
				<view class="package-main">
					<text class="package-name">{{ item.packageName || '托管套餐' }}</text>
					<text class="package-desc">{{ formatPackageDesc(item) }}</text>
					<text v-if="item.description" class="package-note">{{ item.description }}</text>
				</view>
				<view class="package-action">
					<text class="package-price">{{ formatCurrency(item.price) }}</text>
					<view class="renew-btn" @click="handleSelfRenew(item)">{{ packageActionText }}</view>
				</view>
			</view>
		</view>
		<app-empty v-else-if="renewLoaded && selectedStudentId" :text="packageEmptyText" top="40rpx" />

		<text class="section-title history">历史记录</text>
		<view v-if="paymentHistory.length" class="history-list">
			<view v-for="item in paymentHistory" :key="item.id" class="history-card" @click="goDetail(item)">
				<view class="history-left">
					<up-icon name="checkmark-circle-fill" size="22" color="#6ed59c" />
					<view>
						<text class="history-title">{{ item.title }}</text>
						<text v-if="item.studentName" class="history-student">学员：{{ item.studentName }}</text>
						<text class="history-time">{{ item.time }}</text>
					</view>
				</view>
				<view class="history-amount-wrap">
					<view class="history-amount-col">
						<text v-if="hasOffer(item) && (Number(item.amount || 0) - Number(item.actualAmount || 0)) > 0" class="history-origin-amount">原价 {{ formatCurrency(item.amount) }}</text>
						<text class="history-amount">{{ formatCurrency(getPayAmount(item)) }}</text>
					</view>
					<up-icon name="arrow-right" size="14" color="#c0c4cc" />
				</view>
			</view>
		</view>
		<up-loadmore v-if="paymentHistory.length" :status="loadmoreStatus" />
		<app-empty v-else text="还没有支付记录" top="40rpx" />
		<login-required-popup />
	</view>
</template>

<script setup>
	import { computed, ref } from 'vue';
	import { onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app';
	import { requireLogin } from '@/common/auth.js';
	import {
		createSelfRenewBill,
		formatCurrency,
		getBills,
		getErrorMessage,
		getRenewPackages,
		getStudents,
		isSuccess,
		normalizeBill,
		normalizeStudent
	} from '@/common/hostingApi.js';
	import { formatDate, formatPackagePeriodLabel, formatServicePeriod } from '@/common/dateUtil.js';
	import { PAGE_LIMIT, runListRequest } from '@/common/pageList.js';

	const billSummary = ref({
		pending: 0,
		paid: 0,
		updateTime: '--',
		successCount: 0
	});
	const unpaidBills = ref([]);
	const paymentHistory = ref([]);
	const children = ref([]);
	const selectedStudentId = ref('');
	const renewPackages = ref([]);
	const renewLoaded = ref(false);
	const renewSubmitting = ref(false);
	const selectedNeedActivate = computed(() => {
		const child = children.value.find((item) => item.id === selectedStudentId.value);
		return !!(child && (child.needSelectPackage || child.needActivatePackage));
	});
	const packageSectionTitle = computed(() => (selectedNeedActivate.value ? '开通套餐' : '自助续费'));
	const packageSectionTip = computed(() => (selectedNeedActivate.value
		? '选择套餐并支付后即可开通托管服务'
		: '可提前续费；点选后会生成待缴单，不会自动扣款'));
	const packageActionText = computed(() => (selectedNeedActivate.value ? '选择开通' : '选择续费'));
	const packageEmptyText = computed(() => (selectedNeedActivate.value ? '暂无可选开通套餐' : '暂无可选续费套餐'));
	const formatPackageDesc = (item = {}) => formatPackagePeriodLabel(item.periodLabel, item.durationDays) || '按学期计费';

	const addDays = (dateText, days) => {
		const base = formatDate(dateText || Date.now());
		if (!base) {
			return '';
		}
		const date = new Date(String(base).replace(/-/g, '/'));
		if (!Number.isFinite(date.getTime())) {
			return '';
		}
		date.setDate(date.getDate() + Number(days || 0));
		return formatDate(date);
	};

	const resolveRenewServicePeriod = (pkg = {}) => {
		const child = children.value.find((item) => item.id === selectedStudentId.value);
		const today = formatDate(Date.now());
		const expire = formatDate(child && child.contractExpire);
		let start = today;
		if (expire && expire >= today) {
			start = addDays(expire, 1);
		}
		const durationDays = Number(pkg.durationDays || 180);
		const end = addDays(start, Math.max(durationDays, 1) - 1);
		return formatServicePeriod(start, end);
	};

	const confirmSelfRenew = (pkg) => new Promise((resolve) => {
		const child = children.value.find((item) => item.id === selectedStudentId.value);
		const studentName = (child && child.name) || '该学员';
		const packageName = (pkg && pkg.packageName) || '托管套餐';
		const amountText = formatCurrency(pkg && pkg.price);
		if (selectedNeedActivate.value) {
			uni.showModal({
				title: '确认开通',
				content: `确认为「${studentName}」开通「${packageName}」？\n待缴金额 ${amountText}\n确认后生成待缴账单，不会自动扣款。`,
				confirmText: '去支付',
				success: (res) => resolve(!!res.confirm)
			});
			return;
		}
		const period = resolveRenewServicePeriod(pkg);
		const periodLine = period ? `\n预计服务期：${period}` : '';
		uni.showModal({
			title: '确认续费',
			content: `确认为「${studentName}」续费「${packageName}」？\n待缴金额 ${amountText}${periodLine}\n确认后生成待缴账单，不会自动扣款。`,
			confirmText: '去支付',
			success: (res) => resolve(!!res.confirm)
		});
	});
	const page = ref(1);
	const loading = ref(false);
	const finished = ref(false);
	const loadmoreStatus = computed(() => {
		if (loading.value) {
			return 'loading';
		}
		if (finished.value) {
			return 'nomore';
		}
		return 'loadmore';
	});

const hasDiscount = (item) => Number(item && item.discountAmount || 0) > 0;
const hasOffer = (item) => Number(item && item.actualAmount || 0) > 0 || hasDiscount(item);
const getPayAmount = (item) => hasOffer(item) ? Number(item.actualAmount || 0) : Number(item.amount || 0);

	const formatDateTime = (value) => value ? String(value).replace('T', ' ') : '--';

	const loadBills = async (reset = false, { showLoading = reset } = {}) => {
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
				const res = await getBills({
					page: page.value,
					limit: PAGE_LIMIT
				});
				if (!isSuccess(res)) {
					uni.showToast({
						title: getErrorMessage(res),
						icon: 'none'
					});
					return;
				}
				const data = res.data || {};
				const unpaidList = (data.unpaidBills || []).map(normalizeBill);
				const historyPage = data.historyBills || {};
				const historyRecords = (historyPage.records || []).map(normalizeBill);
				billSummary.value = {
					pending: Number(data.pendingAmount || 0),
					paid: Number(data.yearPaidAmount || 0),
					updateTime: formatDateTime(data.pendingLatestUpdateTime),
					successCount: Number(data.successBillCount || 0)
				};
				unpaidBills.value = unpaidList.map((item) => ({
					...item,
					deadlineTip: item.deadlineTime ? `截止时间：${item.deadlineTime}` : '请尽快完成支付'
				}));
				paymentHistory.value = reset ? historyRecords : [...paymentHistory.value, ...historyRecords];
				if (!historyRecords.length || Number(historyPage.current || 1) >= Number(historyPage.pages || 0)) {
					finished.value = true;
					return;
				}
				page.value += 1;
			}
		});
		} finally {
			loading.value = false;
		}
	};

	const loadChildren = async () => {
		const res = await getStudents();
		if (!isSuccess(res)) {
			return;
		}
		children.value = (res.data || []).map(normalizeStudent);
		if (!selectedStudentId.value && children.value.length) {
			selectedStudentId.value = children.value[0].id;
		}
	};

	const loadRenewPackages = async () => {
		if (!selectedStudentId.value) {
			renewPackages.value = [];
			renewLoaded.value = true;
			return;
		}
		renewLoaded.value = false;
		const res = await getRenewPackages(selectedStudentId.value);
		renewLoaded.value = true;
		if (!isSuccess(res)) {
			renewPackages.value = [];
			return;
		}
		renewPackages.value = Array.isArray(res.data) ? res.data : [];
	};

	const selectStudent = async (studentId) => {
		selectedStudentId.value = studentId;
		await loadRenewPackages();
	};

	const handleSelfRenew = async (pkg) => {
		if (!requireLogin() || !selectedStudentId.value || !pkg.packageId || renewSubmitting.value) {
			return;
		}
		const confirmed = await confirmSelfRenew(pkg);
		if (!confirmed) {
			return;
		}
		renewSubmitting.value = true;
		try {
			const res = await createSelfRenewBill({
				studentId: selectedStudentId.value,
				packageId: pkg.packageId
			});
			if (!isSuccess(res)) {
				uni.showToast({ title: getErrorMessage(res), icon: 'none' });
				return;
			}
			const billId = res.data && res.data.billId;
			if (!billId) {
				uni.showToast({ title: '账单生成失败', icon: 'none' });
				return;
			}
			uni.navigateTo({ url: `/packageCenter/pages/payment/detail?billId=${billId}` });
		} finally {
			renewSubmitting.value = false;
		}
	};

	onShow(async () => {
		await loadChildren();
		loadBills(true, { showLoading: !paymentHistory.value.length && !unpaidBills.value.length });
		loadRenewPackages();
	});

	onPullDownRefresh(async () => {
		await loadChildren();
		loadBills(true, { showLoading: true });
		loadRenewPackages();
	});

	onReachBottom(() => {
		loadBills(false, { showLoading: false });
	});

	const goDetail = (item) => {
		if (!requireLogin()) {
			return;
		}
		uni.navigateTo({ url: `/packageCenter/pages/payment/detail?billId=${item && item.id || ''}` });
	};
</script>

<style lang="scss">
	.payment-page {
		padding: 28rpx 32rpx calc(40rpx + constant(safe-area-inset-bottom));
		padding: 28rpx 32rpx calc(40rpx + env(safe-area-inset-bottom));
	}

	.summary-grid {
		display: grid;
		grid-template-columns: repeat(2, 1fr);
		gap: 22rpx;
	}

	.summary-card {
		padding: 28rpx;
		border-radius: 34rpx;
		color: #ffffff;
	}

	.summary-card.accent {
		background: linear-gradient(135deg, #ff9d53 0%, #ff7f3b 100%);
	}

	.summary-card.dark {
		background: #232d3f;
	}

	.summary-label,
	.summary-sub {
		display: block;
		font-size: 22rpx;
		opacity: 0.86;
	}

	.summary-value {
		display: block;
		margin: 18rpx 0 14rpx;
		font-size: 52rpx;
		font-weight: 700;
	}

	.section-head {
		display: flex;
		justify-content: space-between;
		align-items: center;
		margin: 42rpx 0 20rpx;
	}

	.section-title {
		font-size: 42rpx;
		font-weight: 700;
		color: #273142;
	}

	.coupon-tag {
		padding: 8rpx 16rpx;
		border-radius: 999rpx;
		background: rgba(255, 141, 70, 0.12);
		font-size: 22rpx;
		color: #ff8d46;
	}

	.unpaid-list {
		display: flex;
		flex-direction: column;
		gap: 20rpx;
	}

	.bill-card {
		padding: 32rpx;
		border-radius: 38rpx;
		background: #ffffff;
		border: 2rpx solid rgba(255, 146, 76, 0.22);
		box-shadow: 0 16rpx 44rpx rgba(43, 53, 71, 0.05);
	}

	.bill-head,
	.history-left {
		display: flex;
		align-items: center;
		gap: 20rpx;
	}

	.icon-box {
		width: 72rpx;
		height: 72rpx;
		border-radius: 22rpx;
		background: rgba(255, 141, 70, 0.1);
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.bill-title,
	.history-title {
		display: block;
		font-size: 36rpx;
		font-weight: 700;
		color: #273142;
	}

	.bill-date,
	.history-time,
	.history-student {
		display: block;
		margin-top: 10rpx;
		font-size: 24rpx;
		color: #98a2b3;
	}

	.history-student {
		color: #667085;
	}

	.bill-line {
		height: 2rpx;
		margin: 28rpx 0;
		background: linear-gradient(90deg, rgba(152, 162, 179, 0.1), rgba(152, 162, 179, 0.3), rgba(152, 162, 179, 0.1));
	}

	.bill-foot,
	.history-card {
		display: flex;
		align-items: flex-end;
		justify-content: space-between;
		gap: 16rpx;
	}

	.bill-tip {
		font-size: 24rpx;
		color: #98a2b3;
	}

	.bill-action {
		display: flex;
		flex-direction: column;
		align-items: flex-start;
		gap: 10rpx;
		min-width: 0;
	}

	.bill-price-row {
		display: flex;
		align-items: center;
		gap: 12rpx;
		flex-wrap: wrap;
	}

	.bill-origin-amount,
	.history-origin-amount {
		font-size: 22rpx;
		color: #98a2b3;
		text-decoration: line-through;
	}

	.bill-discount-tag {
		font-size: 22rpx;
		color: #ff8d46;
		padding: 6rpx 14rpx;
		border-radius: 999rpx;
		background: rgba(255, 141, 70, 0.12);
	}

	.bill-amount,
	.history-amount {
		font-size: 48rpx;
		font-weight: 700;
		color: #273142;
	}

	.pay-link {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 4rpx;
		min-width: 156rpx;
		height: 64rpx;
		padding: 0 22rpx;
		border-radius: 999rpx;
		background: #ff8d46;
		box-sizing: border-box;
		font-size: 24rpx;
		font-weight: 600;
		color: #ffffff;
		margin-bottom: 8rpx;
		flex-shrink: 0;
	}

	.history {
		display: block;
		margin: 42rpx 0 20rpx;
	}

	.history-list {
		display: flex;
		flex-direction: column;
		gap: 20rpx;
	}

	.history-card {
		padding: 28rpx;
		border-radius: 30rpx;
		background: #ffffff;
		border: 2rpx solid #eef2f7;
		box-shadow: 0 12rpx 32rpx rgba(43, 53, 71, 0.06);
		box-sizing: border-box;
	}

	.history-amount-wrap {
		display: flex;
		flex-direction: row;
		align-items: center;
		gap: 8rpx;
	}

	.history-amount-col {
		display: flex;
		flex-direction: column;
		align-items: flex-end;
		gap: 4rpx;
	}

	.history-amount {
		font-size: 34rpx;
		color: #667085;
	}

	.history-origin-amount {
		font-size: 22rpx;
		color: #c0c4cc;
		text-decoration: line-through;
	}

	.renew-head {
		flex-direction: column;
		align-items: flex-start;
		gap: 8rpx;
	}

	.renew-tip {
		font-size: 24rpx;
		color: #98a2b3;
		font-weight: 400;
	}

	.child-tabs {
		display: flex;
		flex-wrap: wrap;
		gap: 16rpx;
		margin-bottom: 20rpx;
	}

	.child-tab {
		padding: 12rpx 24rpx;
		border-radius: 999rpx;
		background: #f5f7fb;
		color: #667085;
		font-size: 26rpx;
	}

	.child-tab--active {
		background: rgba(255, 141, 70, 0.14);
		color: #ff8d46;
		font-weight: 600;
	}

	.package-list {
		display: flex;
		flex-direction: column;
		gap: 20rpx;
		margin-bottom: 12rpx;
	}

	.package-card {
		padding: 28rpx;
		border-radius: 34rpx;
		background: #ffffff;
		border: 2rpx solid #eef2f7;
		box-shadow: 0 12rpx 32rpx rgba(43, 53, 71, 0.04);
	}

	.package-main {
		margin-bottom: 20rpx;
	}

	.package-name {
		display: block;
		font-size: 34rpx;
		font-weight: 700;
		color: #273142;
	}

	.package-desc,
	.package-note {
		display: block;
		margin-top: 10rpx;
		font-size: 24rpx;
		color: #98a2b3;
		line-height: 1.6;
	}

	.package-action {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 20rpx;
	}

	.package-price {
		font-size: 40rpx;
		font-weight: 700;
		color: #ff8d46;
	}

	.renew-btn {
		padding: 16rpx 28rpx;
		border-radius: 999rpx;
		background: linear-gradient(135deg, #ff9d53 0%, #ff7f3b 100%);
		color: #ffffff;
		font-size: 26rpx;
		font-weight: 600;
	}
</style>
