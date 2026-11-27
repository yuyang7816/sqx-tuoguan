<template>
	<view class="bill-detail-page">
		<parent-nav title="账单详情" background="#ffffff" />
		<view class="amount-panel">
			<text class="amount-label">{{ isPaid ? '实付金额' : '待缴金额' }}</text>
			<text v-if="hasOffer && discountAmount > 0" class="amount-origin">原价
				{{ formatCurrency(bill.amount) }}</text>
			<text class="amount-value">{{ formatCurrency(payAmount) }}</text>
			<text v-if="isPaid" class="amount-discount-tag">已支付</text>
			<text v-else-if="hasDiscount" class="amount-discount-tag">限时优惠价</text>
			<text v-else-if="hasOffer && discountAmount > 0" class="amount-discount-tag">已优惠
				{{ formatCurrency(discountAmount) }}</text>
		</view>

		<view class="info-card">
			<view class="info-row"><text class="label">账单项目</text><text class="value">{{ bill.title }}</text></view>
			<view class="info-row"><text class="label">服务对象</text><text
					class="value">{{ bill.studentName || '--' }}</text></view>
			<view class="info-row"><text class="label">服务机构</text><text
					class="value">{{ bill.schoolName || bill.institutionName || '--' }}</text></view>
			<view v-if="bill.billNo" class="info-row"><text class="label">账单编号</text><text
					class="value">{{ bill.billNo }}</text></view>
			<view v-if="bill.feeType" class="info-row"><text class="label">费用类型</text><text
					class="value">{{ bill.feeType }}</text></view>
			<view v-if="bill.billPeriod" class="info-row"><text class="label">服务周期</text><text
					class="value">{{ bill.billPeriod }}</text></view>
			<view v-if="isPaid && bill.time" class="info-row"><text class="label">支付时间</text><text
					class="value">{{ bill.time }}</text></view>
			<view v-if="isPaid && bill.payChannel" class="info-row"><text class="label">支付渠道</text><text
					class="value">{{ bill.payChannel }}</text></view>
			<view v-if="hasOffer && discountAmount > 0" class="info-row"><text class="label">优惠金额</text><text
					class="value accent">{{ formatCurrency(discountAmount) }}</text></view>
			<view class="divider"></view>
			<view v-for="item in bill.items" :key="item.id" class="info-row"><text
					class="label">{{ item.label }}</text><text class="plain">{{ formatCurrency(item.amount) }}</text>
			</view>
		</view>

		<view v-if="!isPaid" class="pay-bar">
			<view class="pay-section">
				<text class="pay-section__title">支付方式</text>
				<radio-group class="pay-methods" @change="handleMethodChange">
					<label v-for="item in paymentMethods" :key="item.value" class="pay-method-row">
						<view class="pay-method-row__left">
							<up-icon :name="item.icon" size="26" :color="item.color" />
							<text class="pay-method-row__label">{{ item.label }}</text>
						</view>
						<radio :value="item.value" :checked="selectedPaymentMethod === item.value" color="#ff8d46" />
					</label>
				</radio-group>
			</view>

			<view class="pay-section pay-section--agreement">
				<view class="agreement-row" @click="toggleAgreement">
					<up-icon :name="agreedProtocol ? 'checkmark-circle-fill' : 'checkmark-circle'" size="20"
						:color="agreedProtocol ? '#ff8d46' : '#c7cfdd'" />
					<text class="agreement-row__text">我已阅读并同意</text>
					<text class="agreement-row__link" @click.stop="openAgreement">《支付协议》</text>
				</view>
			</view>

			<view class="pay-summary">
				<text class="label">合计支付</text>
				<text class="total">{{ formatCurrency(payAmount) }}</text>
			</view>
			<view class="pay-btn" @click="confirmPay">
				<text>确认并支付</text>
			</view>
		</view>
		<login-required-popup />
	</view>
</template>

<script setup>
	import {
		computed,
		ref,
		watch
	} from 'vue';
	import {
		onLoad,
		onShow
	} from '@dcloudio/uni-app';
	import {
		requireLogin
	} from '@/common/auth.js';
	import {
		createPayment,
		formatCurrency,
		getBillDetail,
		getErrorMessage,
		getWalletPayEnabled,
		isSuccess,
		normalizeBill,
		queryPaymentResult
	} from '@/common/hostingApi.js';

	const PENDING_PAY_BILL_KEY = 'hosting:pendingPayBillId';

	const bill = ref({
		id: '',
		title: '--',
		studentName: '--',
		schoolName: '--',
		institutionName: '--',
		amount: 0,
		actualAmount: 0,
		discountAmount: 0,
		items: []
	});
	const paying = ref(false);
	const pollingResult = ref(false);
	const walletPaymentMethod = {
		value: 'wallet',
		label: '零钱支付',
		icon: 'rmb-circle-fill',
		color: '#f59e0b'
	};
	const wechatPaymentMethod = {
		value: 'wx',
		label: '微信支付',
		icon: 'weixin-circle-fill',
		color: '#22c55e'
	};
	const alipayPaymentMethod = {
		value: 'ali',
		label: '支付宝支付',
		icon: 'zhifubao-circle-fill',
		color: '#1677ff'
	};
	const platformPaymentMethods = (() => {
		// #ifdef APP-PLUS
		return [wechatPaymentMethod, alipayPaymentMethod];
		// #endif

		// #ifdef MP-WEIXIN
		return [wechatPaymentMethod];
		// #endif

		// #ifdef H5
		// 方案1：微信内置浏览器只保留微信；外部浏览器用支付宝（零钱由开关追加）
		const ua = typeof navigator !== 'undefined' ? navigator.userAgent : '';
		const isWechat = /MicroMessenger/i.test(ua);
		return [isWechat ? wechatPaymentMethod : alipayPaymentMethod];
		// #endif

		return [wechatPaymentMethod];
	})();
	const walletPayEnabled = ref(false);
	const paymentMethods = computed(() => {
		if (walletPayEnabled.value) {
			return [...platformPaymentMethods, walletPaymentMethod];
		}
		return [...platformPaymentMethods];
	});
	const selectedPaymentMethod = ref(platformPaymentMethods[0]?.value || 'wx');
	const agreedProtocol = ref(false);
	const hasDiscount = computed(() => Number(bill.value.discountAmount || 0) > 0);
	const hasOffer = computed(() => Number(bill.value.actualAmount || 0) > 0 || hasDiscount.value);
	const isPaid = computed(() => Number(bill.value.status) === 3
		|| String(bill.value.statusText || '').includes('已支付'));
	const isPayingStatus = computed(() => Number(bill.value.status) === 2
		|| String(bill.value.statusText || '').includes('支付中'));
	const payAmount = computed(() => hasOffer.value ? Number(bill.value.actualAmount || 0) : Number(bill.value.amount ||
		0));
	const discountAmount = computed(() => Math.max(0, Number(bill.value.amount || 0) - Number(bill.value.actualAmount ||
		0)));

	const markPendingPay = (billId) => {
		if (!billId) {
			return;
		}
		try {
			uni.setStorageSync(PENDING_PAY_BILL_KEY, String(billId));
		} catch (e) {
			// ignore
		}
	};

	const clearPendingPay = (billId) => {
		try {
			const pending = uni.getStorageSync(PENDING_PAY_BILL_KEY);
			if (!billId || String(pending) === String(billId)) {
				uni.removeStorageSync(PENDING_PAY_BILL_KEY);
			}
		} catch (e) {
			// ignore
		}
	};

	const hasPendingPay = (billId) => {
		try {
			const pending = uni.getStorageSync(PENDING_PAY_BILL_KEY);
			return !!billId && String(pending) === String(billId);
		} catch (e) {
			return false;
		}
	};

	const resolveH5RedirectUri = () => {
		if (typeof location === 'undefined' || !location.href) {
			return '';
		}
		// hash 路由必须保留 # 后路径，否则支付宝回跳会丢账单页
		return location.href;
	};

	const loadWalletPayEnabled = async () => {
		try {
			const res = await getWalletPayEnabled();
			walletPayEnabled.value = isSuccess(res) && !!res.data;
		} catch (e) {
			walletPayEnabled.value = false;
		}
	};

	const loadDetail = async (billId) => {
		const res = await getBillDetail(billId);
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res),
				icon: 'none'
			});
			return false;
		}
		bill.value = normalizeBill(res.data || {});
		if (!bill.value.items.length) {
			bill.value.items = [{
				id: 1,
				label: '应缴金额',
				amount: payAmount.value
			}];
		}
		return true;
	};

	const pollPaymentResult = async (maxRetry = 8) => {
		for (let index = 0; index < maxRetry; index += 1) {
			const res = await queryPaymentResult({ billId: bill.value.id });
			if (isSuccess(res) && res.data && res.data.paid) {
				return true;
			}
			await new Promise((resolve) => setTimeout(resolve, 1500));
		}
		return false;
	};

	const refreshBillAfterPay = async () => {
		if (!bill.value.id) {
			return;
		}
		const res = await getBillDetail(bill.value.id);
		if (isSuccess(res)) {
			bill.value = normalizeBill(res.data || {});
		}
	};

	const resumePaymentResultCheck = async ({ showToast = false } = {}) => {
		if (!bill.value.id || isPaid.value || pollingResult.value) {
			return false;
		}
		pollingResult.value = true;
		if (showToast) {
			uni.showLoading({ title: '确认支付结果...' });
		}
		try {
			const paid = await pollPaymentResult(showToast ? 8 : 4);
			if (paid) {
				clearPendingPay(bill.value.id);
				await refreshBillAfterPay();
				uni.showToast({ title: '支付成功', icon: 'success' });
				return true;
			}
			if (showToast) {
				uni.showToast({ title: '支付处理中，请稍后查看账单', icon: 'none' });
			} else {
				await refreshBillAfterPay();
				if (isPaid.value) {
					clearPendingPay(bill.value.id);
				}
			}
			return false;
		} finally {
			pollingResult.value = false;
			if (showToast) {
				uni.hideLoading();
			}
		}
	};

	watch(paymentMethods, (methods) => {
		if (!methods.some((item) => item.value === selectedPaymentMethod.value)) {
			selectedPaymentMethod.value = methods[0]?.value || 'wx';
		}
	});

	onLoad(async (options) => {
		if (!requireLogin()) {
			return;
		}
		loadWalletPayEnabled();
		if (options.billId) {
			const ok = await loadDetail(options.billId);
			if (ok && !isPaid.value && (isPayingStatus.value || hasPendingPay(options.billId))) {
				await resumePaymentResultCheck({ showToast: true });
			}
		}
	});

	onShow(async () => {
		if (!bill.value.id || isPaid.value || paying.value || pollingResult.value) {
			return;
		}
		if (isPayingStatus.value || hasPendingPay(bill.value.id)) {
			await resumePaymentResultCheck({ showToast: false });
		}
	});

	const handleMethodChange = (event) => {
		selectedPaymentMethod.value = event.detail.value || platformPaymentMethods[0]?.value || 'wallet';
	};

	const toggleAgreement = () => {
		agreedProtocol.value = !agreedProtocol.value;
	};

	const openAgreement = () => {
		uni.navigateTo({
			url: '/packageCenter/pages/payment/agreement'
		});
	};

	const buildPaymentPayload = () => {
		if (selectedPaymentMethod.value === 'wallet') {
			return {
				billId: bill.value.id,
				channel: 'wallet',
				tradeType: 'APP'
			};
		}

		// #ifdef APP-PLUS
		if (selectedPaymentMethod.value === 'ali') {
			return {
				billId: bill.value.id,
				channel: 'ali',
				tradeType: 'APP'
			};
		}
		return {
			billId: bill.value.id,
			channel: 'wx',
			tradeType: 'APP'
		};
		// #endif

		// #ifdef MP-WEIXIN
		return {
			billId: bill.value.id,
			channel: 'wx',
			tradeType: 'JSAPI',
			wxScene: 'miniapp',
			openId: uni.getStorageSync('openId') || ''
		};
		// #endif

		// #ifdef H5
		if (selectedPaymentMethod.value === 'wx') {
			return {
				billId: bill.value.id,
				channel: 'wx',
				tradeType: 'JSAPI',
				wxScene: 'mp',
				openId: uni.getStorageSync('openId') || ''
			};
		}
		return {
			billId: bill.value.id,
			channel: 'ali',
			tradeType: 'H5',
			redirectUri: resolveH5RedirectUri()
		};
		// #endif

		return {
			billId: bill.value.id,
			channel: 'wx',
			tradeType: 'APP'
		};
	};

	const submitH5AlipayForm = (html) => {
		if (typeof document === 'undefined' || !html) {
			uni.showToast({
				title: '暂不支持当前支付环境',
				icon: 'none'
			});
			return;
		}
		const container = document.createElement('div');
		container.style.display = 'none';
		container.innerHTML = html;
		document.body.appendChild(container);
		const form = container.querySelector('form');
		if (!form) {
			document.body.removeChild(container);
			uni.showToast({
				title: '支付表单解析失败',
				icon: 'none'
			});
			return;
		}
		form.submit();
	};

	const handlePaySuccess = async () => {
		uni.showLoading({ title: '确认支付结果...' });
		pollingResult.value = true;
		try {
			const paid = await pollPaymentResult();
			if (paid) {
				clearPendingPay(bill.value.id);
				await refreshBillAfterPay();
				uni.showToast({ title: '支付成功', icon: 'success' });
				return true;
			}
			// 轮询未确认成功时仍保留 pending，便于回跳/再次进入时继续查单
			uni.showToast({ title: '支付处理中，请稍后查看账单', icon: 'none' });
			return false;
		} finally {
			pollingResult.value = false;
			uni.hideLoading();
		}
	};

	const normalizePayPayload = (raw) => {
		if (raw == null) {
			return raw;
		}
		if (typeof raw === 'object') {
			return raw;
		}
		if (typeof raw !== 'string') {
			return raw;
		}
		const text = raw.trim();
		if (!text) {
			return raw;
		}
		// 支付宝 H5 返回的是表单 HTML，原样交给 submit
		if (text.startsWith('<') || text.includes('<form')) {
			return text;
		}
		try {
			return JSON.parse(text);
		} catch (e) {
			return text;
		}
	};

	const requestAppPayment = (payload, paymentData) => {
		return new Promise((resolve, reject) => {
			uni.requestPayment({
				provider: payload.channel === 'ali' ? 'alipay' : 'wxpay',
				orderInfo: typeof paymentData === 'string' ? paymentData : JSON.stringify(paymentData),
				success: resolve,
				fail: reject
			});
		});
	};

	const requestMiniWechatPayment = (paymentData) => {
		const data = normalizePayPayload(paymentData) || {};
		if (typeof data !== 'object' || !data) {
			return Promise.reject(new Error('微信支付参数无效'));
		}
		return new Promise((resolve, reject) => {
			uni.requestPayment({
				timeStamp: String(data.timeStamp || data.timestamp || ''),
				nonceStr: data.nonceStr || data.noncestr || '',
				package: data.package || data.packageValue || '',
				signType: data.signType || data.sign_type || 'MD5',
				paySign: data.paySign || data.sign || '',
				success: resolve,
				fail: reject
			});
		});
	};

	const requestH5WechatPayment = (paymentData) => {
		const data = normalizePayPayload(paymentData) || {};
		return new Promise((resolve, reject) => {
			if (typeof window === 'undefined') {
				reject(new Error('当前环境不支持微信支付'));
				return;
			}
			if (typeof data !== 'object' || !data) {
				reject(new Error('微信支付参数无效'));
				return;
			}
			const invoke = () => {
				const bridge = window.WeixinJSBridge;
				if (!bridge) {
					reject(new Error('未检测到微信支付环境'));
					return;
				}
				bridge.invoke('getBrandWCPayRequest', {
					appId: data.appId || data.appid || '',
					timeStamp: String(data.timeStamp || data.timestamp || ''),
					nonceStr: data.nonceStr || data.noncestr || '',
					package: data.package || data.packageValue || '',
					signType: data.signType || data.sign_type || 'MD5',
					paySign: data.paySign || data.sign || ''
				}, (res) => {
					if (res && res.err_msg === 'get_brand_wcpay_request:ok') {
						resolve(res);
						return;
					}
					reject(new Error('微信支付未完成'));
				});
			};
			if (window.WeixinJSBridge) {
				invoke();
				return;
			}
			document.addEventListener('WeixinJSBridgeReady', invoke, {
				once: true
			});
		});
	};

	const isWalletPaidPayload = (paymentData) => {
		const normalized = normalizePayPayload(paymentData);
		if (normalized && typeof normalized === 'object' && normalized.paid) {
			return true;
		}
		if (typeof paymentData === 'string' && paymentData.includes('"paid":true')) {
			return true;
		}
		return false;
	};

	const startPayment = async (payload, paymentData) => {
		if (payload.channel === 'wallet' || isWalletPaidPayload(paymentData)) {
			await handlePaySuccess();
			return;
		}

		const normalized = normalizePayPayload(paymentData);
		// #ifdef APP-PLUS
		await requestAppPayment(payload, typeof paymentData === 'string' ? paymentData : normalized);
		await handlePaySuccess();
		return;
		// #endif

		// #ifdef MP-WEIXIN
		await requestMiniWechatPayment(normalized);
		await handlePaySuccess();
		return;
		// #endif

		// #ifdef H5
		if (payload.channel === 'ali' && payload.tradeType === 'H5' && typeof normalized === 'string') {
			markPendingPay(payload.billId);
			submitH5AlipayForm(normalized);
			return;
		}
		if (payload.channel === 'wx' && payload.tradeType === 'JSAPI') {
			await requestH5WechatPayment(normalized || {});
			await handlePaySuccess();
			return;
		}
		// #endif

		uni.showToast({
			title: '暂不支持当前支付环境',
			icon: 'none'
		});
	};

	const confirmPay = async () => {
		if (!requireLogin()) {
			return;
		}
		if (paying.value || pollingResult.value) {
			return;
		}
		if (!bill.value.id) {
			return;
		}
		if (!agreedProtocol.value) {
			uni.showToast({
				title: '请先同意支付协议',
				icon: 'none'
			});
			return;
		}
		const payload = buildPaymentPayload();
		if (payload.channel === 'wx' && payload.tradeType === 'JSAPI' && !payload.openId) {
			uni.showToast({
				title: '请先完成微信授权后再支付',
				icon: 'none'
			});
			return;
		}
		paying.value = true;
		let res;
		try {
			res = await createPayment(payload);
		} catch (error) {
			paying.value = false;
			uni.showToast({
				title: error?.message || '支付发起失败',
				icon: 'none'
			});
			return;
		}
		paying.value = false;
		if (!isSuccess(res)) {
			uni.showToast({
				title: getErrorMessage(res),
				icon: 'none'
			});
			return;
		}
		if (payload.channel !== 'wallet') {
			markPendingPay(payload.billId);
		}
		try {
			await startPayment(payload, res.data);
		} catch (error) {
			// 用户取消或调起失败：清掉 pending，避免下次进页误触发查单
			clearPendingPay(payload.billId);
			uni.showToast({
				title: error?.message || '支付未完成',
				icon: 'none'
			});
		}
	};
</script>

<style lang="scss">
	.bill-detail-page {
		padding: 28rpx 0 0;
	}

	.amount-panel {
		padding: 72rpx 32rpx 64rpx;
		text-align: center;
	}

	.amount-label {
		display: block;
		font-size: 26rpx;
		color: #98a2b3;
	}

	.amount-origin {
		display: block;
		margin-top: 18rpx;
		font-size: 24rpx;
		color: #98a2b3;
		text-decoration: line-through;
	}

	.amount-value {
		display: block;
		margin-top: 20rpx;
		font-size: 76rpx;
		font-weight: 700;
		color: #273142;
	}

	.amount-discount-tag {
		display: inline-flex;
		margin-top: 18rpx;
		padding: 8rpx 18rpx;
		border-radius: 999rpx;
		background: rgba(255, 141, 70, 0.12);
		font-size: 22rpx;
		font-weight: 600;
		color: #ff8d46;
	}

	.info-card {
		margin: 0 18rpx;
		padding: 34rpx 32rpx;
		border-radius: 40rpx;
		background: #ffffff;
		box-shadow: 0 20rpx 48rpx rgba(43, 53, 71, 0.05);
	}

	.info-row {
		display: flex;
		justify-content: space-between;
		gap: 24rpx;
		padding: 22rpx 0;
	}

	.label {
		font-size: 28rpx;
		color: #98a2b3;
	}

	.value,
	.plain {
		font-size: 30rpx;
		font-weight: 600;
		color: #273142;
		text-align: right;
	}

	.divider {
		height: 2rpx;
		background: #eef2f7;
		margin: 4rpx 0 12rpx;
	}

	.accent {
		color: #ff8d46;
	}

	.pay-bar {
		margin-top: 34rpx;
		padding: 28rpx 18rpx calc(38rpx + constant(safe-area-inset-bottom));
		padding: 28rpx 18rpx calc(38rpx + env(safe-area-inset-bottom));
		background: #ffffff;
	}

	.pay-section {
		padding: 0 18rpx;
	}

	.pay-section--agreement {
		margin-top: 24rpx;
	}

	.pay-section__title {
		display: block;
		font-size: 28rpx;
		font-weight: 600;
		color: #273142;
	}

	.pay-methods {
		margin-top: 18rpx;
		border-radius: 28rpx;
		background: #f8fafc;
		padding: 0 24rpx;
	}

	.pay-method-row {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 20rpx;
		min-height: 92rpx;
	}

	.pay-method-row+.pay-method-row {
		border-top: 2rpx solid #eef2f7;
	}

	.pay-method-row__left,
	.agreement-row {
		display: flex;
		align-items: center;
		gap: 8rpx;
	}

	.pay-method-row__label,
	.agreement-row__text {
		font-size: 28rpx;
		color: #273142;
	}

	.agreement-row__text {
		color: #667085;
	}

	.agreement-row__link {
		font-size: 28rpx;
		color: #ff8d46;
	}

	.pay-summary {
		display: flex;
		justify-content: space-between;
		align-items: center;
		margin: 28rpx 0;
		padding: 0 18rpx;
	}

	.total {
		font-size: 52rpx;
		font-weight: 700;
		color: #ff8d46;
	}

	.pay-btn {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 12rpx;
		height: 96rpx;
		border-radius: 999rpx;
		background: #232d3f;
		color: #ffffff;
		font-size: 34rpx;
		font-weight: 700;
	}
</style>