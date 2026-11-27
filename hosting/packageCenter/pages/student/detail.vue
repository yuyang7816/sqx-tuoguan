<template>
	<view class="archive">
		<parent-nav
			title="孩子档案"
			background="#FF8A3D"
			statusBarBgColor="#FF8A3D"
			titleColor="#FFFFFF"
			iconColor="#FFFFFF"
			buttonBackground="rgba(255,255,255,0.22)"
		/>

		<view class="archive__body">
			<!-- 主视觉身份板：与首页考勤主卡同色语言，整块自成一块，不与下方叠压 -->
			<view class="identity">
				<view class="identity__glow identity__glow--a" />
				<view class="identity__glow identity__glow--b" />
				<view class="identity__row">
					<view class="identity__avatar-wrap" @click="changeAvatar">
						<image class="identity__avatar" :src="child.avatar || defaultAvatar" mode="aspectFill" />
						<view class="identity__avatar-mask">{{ uploadingAvatar ? '上传中' : '换头像' }}</view>
					</view>
					<view class="identity__info">
						<view class="identity__name-row">
							<text class="identity__name">{{ child.name || '--' }}</text>
							<text class="identity__chip" :class="{ 'identity__chip--warn': child.leaveTimeText }">
								{{ child.status || '--' }}
							</text>
						</view>
						<text v-if="child.leaveTimeText" class="identity__leave">
							{{ child.leaveTypeText ? `${child.leaveTypeText} · ` : '' }}{{ child.leaveTimeText }}
						</text>
						<text class="identity__school">{{ child.grade || '--' }} · {{ child.group || '--' }}</text>
					</view>
				</view>
				<view class="identity__stats">
					<view class="identity__stat">
						<text class="identity__stat-label">今日出勤</text>
						<text class="identity__stat-value">{{ child.attendance || '--' }}</text>
					</view>
					<view class="identity__stat-line" />
					<view class="identity__stat">
						<text class="identity__stat-label">待办作业</text>
						<text class="identity__stat-value">{{ child.tasks != null ? child.tasks : '--' }} 份</text>
					</view>
				</view>
			</view>

			<!-- 就读学校：点击地址直接打开系统地图导航 -->
			<view class="board">
				<view class="board__head">
					<text class="board__title">就读学校</text>
				</view>
				<view class="school-card">
					<view class="school-card__main">
						<view class="school-card__top">
							<text class="school-card__name">{{ child.schoolName || '暂未绑定学校' }}</text>
							<text
								v-if="child.schoolPhone && child.schoolPhone !== '--'"
								class="school-card__phone"
								@click="callSchool"
							>电话 {{ child.schoolPhone }}</text>
						</view>
						<view
							class="school-card__addr"
							:class="{ 'school-card__addr--nav': canNavigateSchool }"
							@click="openSchoolMap"
						>
							<up-icon v-if="canNavigateSchool" name="map-fill" size="16" color="#FF8A3D" />
							<text>{{ schoolAddressText }}</text>
							<text v-if="canNavigateSchool" class="school-card__nav-hint">导航</text>
						</view>
					</view>
				</view>
			</view>

			<!-- 体征快览 -->
			<view class="board">
				<view class="board__head">
					<text class="board__title">成长档案</text>
				</view>
				<view class="measure">
					<view class="measure__cell">
						<text class="measure__k">身高</text>
						<view class="measure__v">
							<text class="measure__n">{{ child.height || '--' }}</text>
							<text class="measure__u">cm</text>
						</view>
					</view>
					<view class="measure__cell">
						<text class="measure__k">体重</text>
						<view class="measure__v">
							<text class="measure__n">{{ child.weight || '--' }}</text>
							<text class="measure__u">kg</text>
						</view>
					</view>
					<view class="measure__cell" @longpress="copyStudentNo">
						<text class="measure__k">学籍号</text>
						<text class="measure__n measure__n--code">{{ child.studentNo || '--' }}</text>
					</view>
				</view>
			</view>

			<!-- 评语 -->
			<view class="board">
				<view class="board__head">
					<text class="board__title">老师评语</text>
				</view>
				<view class="quote" :class="{ 'quote--empty': isCommentEmpty }">
					<text class="quote__mark">“</text>
					<text class="quote__text">{{ isCommentEmpty ? '老师还没有留下评语，最近表现稍后会更新在这里' : child.comment }}</text>
				</view>
			</view>

			<!-- 合约 -->
			<view class="board">
				<view class="board__head">
					<text class="board__title">托管合约</text>
					<text v-if="contractStatusLabel" class="board__badge">{{ contractStatusLabel }}</text>
				</view>

				<template v-if="hasContract">
					<view class="pkg" @click="openPackageDetail">
						<view class="pkg__left">
							<text class="pkg__label">当前套餐</text>
							<text class="pkg__name">{{ child.packageName || '托管套餐' }}</text>
						</view>
						<view v-if="canOpenPackage" class="pkg__more">
							<text>详情</text>
							<up-icon name="arrow-right" size="12" color="#FF7A2F" />
						</view>
					</view>

					<view class="focus">
						<view class="focus__main">
							<text class="focus__label">剩余天数</text>
							<view class="focus__value">
								<text class="focus__num">{{ remainDaysDisplay }}</text>
								<text v-if="hasRemainDays" class="focus__unit">天</text>
							</view>
						</view>
						<view class="focus__side">
							<text class="focus__label">到期日期</text>
							<text class="focus__side-v">{{ contractExpireLabel }}</text>
						</view>
					</view>

					<view class="price">
						<view class="price__item">
							<text class="price__k">应付价格</text>
							<text class="price__v">{{ payAmountLabel }}</text>
						</view>
						<view class="price__item">
							<text class="price__k">套餐原价</text>
							<text class="price__v price__v--mute">{{ packagePriceLabel }}</text>
						</view>
					</view>

					<text v-if="contractServicePeriodLabel" class="board__foot">
						服务周期 {{ contractServicePeriodLabel }}
					</text>
				</template>
				<view v-else class="quote quote--empty">
					<text class="quote__text">暂无托管合约，缴费入托后会展示套餐与剩余天数</text>
				</view>
			</view>
		</view>

		<view class="dock">
			<view class="dock__btn dock__btn--ghost" @click="openErrorBook">错题本</view>
			<view class="dock__btn dock__btn--ghost" @click="openPickupRecords">接送记录</view>
			<view
				v-if="showRequestPickup"
				class="dock__btn dock__btn--solid"
				@click="requestPickup"
			>发起接送</view>
			<view
				v-else-if="showConfirmPickup"
				class="dock__btn dock__btn--solid"
				@click="confirmPickupDone"
			>确认接走</view>
		</view>
		<login-required-popup />
	</view>
</template>

<script setup>
	import { computed, getCurrentInstance, ref } from 'vue';
	import { onLoad } from '@dcloudio/uni-app';
	import { requireLogin } from '@/common/auth.js';
	import config from '@/common/config.js';
	import { openMapNavigation } from '@/common/openMapNav.js';
	import {
		getErrorMessage,
		getSelectedStudentId,
		isSuccess,
		normalizeStudentDetail,
		recordFile,
		setSelectedStudentId,
		updateStudent
	} from '@/common/hostingApi.js';
	import { formatDate } from '@/common/dateUtil.js';
	import { runListRequest } from '@/common/pageList.js';

	const defaultAvatar = '/static/logo.png';

	const { proxy } = getCurrentInstance();
	const child = ref(normalizeStudentDetail());
	const hasPendingPickup = ref(false);
	const uploadingAvatar = ref(false);

	/** 在校 / 超时待接 且尚未发起接送 → 只显示「发起接送」 */
	const showRequestPickup = computed(() => {
		const status = Number(child.value.studentStatus);
		return [21, 50].includes(status) && !hasPendingPickup.value;
	});

	/** 在校 / 超时待接 且已有待确认接送 → 只显示「确认接走」 */
	const showConfirmPickup = computed(() => {
		const status = Number(child.value.studentStatus);
		return [21, 50].includes(status) && hasPendingPickup.value;
	});

	const hasContract = computed(() => {
		const c = child.value.contract;
		return !!(c || (child.value.packageName && child.value.packageName !== '--'));
	});

	const schoolAddressText = computed(() => {
		const addr = child.value.schoolAddress;
		if (addr && addr !== '--') {
			return addr;
		}
		return '暂未维护学校地址，请联系机构完善';
	});

	const canNavigateSchool = computed(() => {
		const lng = Number(child.value.schoolLongitude);
		const lat = Number(child.value.schoolLatitude);
		return Number.isFinite(lng) && Number.isFinite(lat) && !(lng === 0 && lat === 0);
	});

	const canOpenPackage = computed(() => !!(child.value.contract && child.value.contract.packageId));

	const isCommentEmpty = computed(() => {
		const c = child.value.comment;
		return !c || c === '暂无评语';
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

	const hasRemainDays = computed(() => {
		const days = child.value.contractRemainingDays;
		return days !== null && days !== undefined && days !== '';
	});

	const remainDaysDisplay = computed(() => {
		if (!hasRemainDays.value) {
			return '—';
		}
		return child.value.contractRemainingDays;
	});

	const contractExpireLabel = computed(() => {
		const expire = child.value.contractExpire;
		if (!expire || expire === '--') {
			return '暂未登记';
		}
		return formatDate(expire) || expire;
	});

	const contractStartLabel = computed(() => {
		const start = child.value.contractStart;
		if (!start || start === '--') {
			return '';
		}
		return formatDate(start) || start;
	});

	const contractServicePeriodLabel = computed(() => {
		if (child.value.contractServicePeriod) {
			return child.value.contractServicePeriod;
		}
		const start = contractStartLabel.value;
		const expire = contractExpireLabel.value;
		if (start && expire && expire !== '暂未登记') {
			return `${start} ~ ${expire}`;
		}
		return start ? `生效 ${start}` : '';
	});

	const payAmountLabel = computed(() => formatMoney(child.value.contractPayAmount));
	const packagePriceLabel = computed(() => formatMoney(child.value.contractPackagePrice));
	const contractStatusLabel = computed(() => child.value.contractStatusText || '');

	const loadDetail = async (id) => {
		await runListRequest({
			showLoading: true,
			runner: async () => {
				const res = await proxy.$http.postJson('/app/hosting/parent/student/detail', { studentId: id });
				if (!isSuccess(res)) {
					uni.showToast({
						title: getErrorMessage(res),
						icon: 'none'
					});
					return;
				}
				// pendingHomeworkCount 已由详情接口返回
				child.value = normalizeStudentDetail(res.data || {});
				await refreshPendingPickup(id);
			}
		});
	};

	const refreshPendingPickup = async (studentId) => {
		if (!studentId) {
			hasPendingPickup.value = false;
			return;
		}
		const status = Number(child.value.studentStatus);
		if (![21, 50].includes(status)) {
			hasPendingPickup.value = false;
			return;
		}
		const res = await proxy.$http.postJson('/app/hosting/parent/pickup/qrcode', { studentId });
		hasPendingPickup.value = isSuccess(res);
	};

	const resolveUploadUrl = (data) => {
		if (!data) {
			return '';
		}
		if (typeof data === 'string') {
			return data;
		}
		return data.fileUrl || data.url || data.src || data.fullPath || data.path
			|| Object.values(data).find((item) => typeof item === 'string' && /^https?:\/\//.test(item))
			|| '';
	};

	const uploadAvatarFile = (filePath) => new Promise((resolve, reject) => {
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

	const changeAvatar = () => {
		if (uploadingAvatar.value) {
			return;
		}
		if (!requireLogin()) {
			return;
		}
		const studentId = child.value.id || child.value.studentId;
		if (!studentId) {
			uni.showToast({ title: '学员信息未加载', icon: 'none' });
			return;
		}
		uni.chooseImage({
			count: 1,
			sizeType: ['compressed'],
			sourceType: ['album', 'camera'],
			success: async (res) => {
				const filePath = res.tempFilePaths && res.tempFilePaths[0];
				if (!filePath) {
					return;
				}
				uploadingAvatar.value = true;
				try {
					const avatarUrl = await uploadAvatarFile(filePath);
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
						// 文件登记为可选能力
					}
					const updateRes = await updateStudent({
						studentId,
						avatar: avatarUrl
					});
					if (!isSuccess(updateRes)) {
						uni.showToast({ title: getErrorMessage(updateRes, '保存头像失败'), icon: 'none' });
						return;
					}
					child.value = {
						...child.value,
						...normalizeStudentDetail(updateRes.data || { avatar: avatarUrl }),
						tasks: child.value.tasks
					};
					uni.showToast({ title: '头像已更新', icon: 'success' });
				} catch (error) {
					uni.showToast({ title: error.message || '头像上传失败', icon: 'none' });
				} finally {
					uploadingAvatar.value = false;
				}
			}
		});
	};

	const pickGuardian = (guardians = []) => new Promise((resolve, reject) => {
		if (!guardians.length) {
			resolve(null);
			return;
		}
		if (guardians.length === 1) {
			resolve(guardians[0]);
			return;
		}
		uni.showActionSheet({
			itemList: guardians.map((item) => {
				const name = item.name || '监护人';
				return item.relation ? `${name}（${item.relation}）` : name;
			}),
			success: ({ tapIndex }) => resolve(guardians[tapIndex]),
			fail: () => reject(new Error('cancel'))
		});
	});

	const buildPickupPayload = async (studentId) => {
		const guardians = child.value.guardians || [];
		const payload = { studentId, remark: '' };
		if (guardians.length) {
			try {
				const guardian = await pickGuardian(guardians);
				if (!guardian) {
					return null;
				}
				payload.guardianId = guardian.guardianId || guardian.id;
			} catch (error) {
				return null;
			}
		}
		return payload;
	};

	const requestPickup = async () => {
		const id = child.value.id || getSelectedStudentId();
		if (!id) return;
		const payload = await buildPickupPayload(id);
		if (!payload) return;
		const res = await proxy.$http.postJson('/app/hosting/parent/pickup/request', payload);
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		const data = res.data || {};
		uni.showToast({ title: '接送请求已提交', icon: 'success' });
		hasPendingPickup.value = true;
		setTimeout(() => {
			const params = [
				`studentId=${id}`,
				data.pickupRequestId ? `pickupRequestId=${data.pickupRequestId}` : '',
				data.qrContent ? `qrContent=${encodeURIComponent(data.qrContent)}` : '',
				data.studentName ? `studentName=${encodeURIComponent(data.studentName)}` : '',
				data.className ? `className=${encodeURIComponent(data.className)}` : '',
				data.guardianName ? `guardianName=${encodeURIComponent(data.guardianName)}` : '',
				data.guardianRelation ? `guardianRelation=${encodeURIComponent(data.guardianRelation)}` : '',
				data.tip ? `tip=${encodeURIComponent(data.tip)}` : ''
			].filter(Boolean).join('&');
			uni.navigateTo({
				url: `/packageCenter/pages/pickup/qrcode?${params}`
			});
		}, 400);
	};

	const confirmPickupDone = async () => {
		const id = child.value.id || getSelectedStudentId();
		if (!id) return;
		const payload = await buildPickupPayload(id);
		if (!payload) return;
		const res = await proxy.$http.postJson('/app/hosting/parent/pickup/confirm', payload);
		if (!isSuccess(res)) {
			uni.showToast({ title: getErrorMessage(res), icon: 'none' });
			return;
		}
		uni.showToast({ title: '已确认接走', icon: 'success' });
		hasPendingPickup.value = false;
		loadDetail(id);
	};

	const openErrorBook = () => {
		const id = child.value.id || getSelectedStudentId();
		if (!id) {
			uni.showToast({ title: '暂无可查看的孩子', icon: 'none' });
			return;
		}
		uni.navigateTo({
			url: `/packageCenter/pages/errorbook/list?studentId=${id}`
		});
	};

	const openPickupRecords = () => {
		const id = child.value.id || getSelectedStudentId();
		if (!id) {
			uni.showToast({ title: '暂无可查看的孩子', icon: 'none' });
			return;
		}
		uni.navigateTo({
			url: `/packageCenter/pages/pickup/records?studentId=${id}`
		});
	};

	const openSchoolMap = () => {
		if (!canNavigateSchool.value) {
			uni.showToast({ title: '暂未维护学校定位，无法打开导航', icon: 'none' });
			return;
		}
		openMapNavigation({
			longitude: child.value.schoolLongitude,
			latitude: child.value.schoolLatitude,
			name: child.value.schoolName || '托管学校',
			address: child.value.schoolAddress || ''
		});
	};

	const callSchool = () => {
		const phone = child.value.schoolPhone;
		if (!phone || phone === '--') {
			return;
		}
		uni.makePhoneCall({ phoneNumber: String(phone) });
	};

	const openPackageDetail = () => {
		const packageId = child.value.contract && child.value.contract.packageId;
		if (!packageId) {
			return;
		}
		uni.navigateTo({
			url: `/packageCenter/pages/package/detail?packageId=${packageId}`
		});
	};

	const copyStudentNo = () => {
		const no = child.value.studentNo;
		if (!no) return;
		uni.setClipboardData({
			data: String(no),
			success: () => uni.showToast({ title: '学籍号已复制', icon: 'none' })
		});
	};

	onLoad((options) => {
		if (!requireLogin()) {
			return;
		}
		const id = Number(options.id || getSelectedStudentId());
		if (id) {
			setSelectedStudentId(id);
			loadDetail(id);
		}
	});
</script>

<style lang="scss">
	.archive {
		--orange: #ff8a3d;
		--orange-mid: #ff7a2f;
		--orange-deep: #f06520;
		--ink: #2a2f3a;
		--mute: #8b93a3;
		--soft: #fff4ec;
		--page: #fff8f3;
		min-height: 100vh;
		padding-bottom: calc(156rpx + constant(safe-area-inset-bottom));
		padding-bottom: calc(156rpx + env(safe-area-inset-bottom));
		background: var(--page);
		color: var(--ink);
	}

	.archive__body {
		padding: 20rpx 28rpx 0;
		display: flex;
		flex-direction: column;
		gap: 24rpx;
	}

	/* —— 橙色主视觉板 —— */
	.identity {
		position: relative;
		overflow: hidden;
		padding: 36rpx 32rpx 28rpx;
		border-radius: 36rpx;
		background: linear-gradient(135deg, #ff9f4a 0%, #ff7a2f 58%, #f06520 100%);
		box-shadow: 0 22rpx 48rpx rgba(255, 122, 47, 0.28);
	}

	.identity__glow {
		position: absolute;
		border-radius: 50%;
		pointer-events: none;
	}

	.identity__glow--a {
		top: -72rpx;
		right: -40rpx;
		width: 240rpx;
		height: 240rpx;
		background: rgba(255, 255, 255, 0.18);
	}

	.identity__glow--b {
		left: -60rpx;
		bottom: -80rpx;
		width: 200rpx;
		height: 200rpx;
		background: rgba(255, 255, 255, 0.1);
	}

	.identity__row {
		position: relative;
		z-index: 1;
		display: flex;
		align-items: center;
		gap: 24rpx;
	}

	.identity__avatar-wrap {
		position: relative;
		padding: 6rpx;
		border-radius: 34rpx;
		background: rgba(255, 255, 255, 0.35);
		flex-shrink: 0;
		overflow: hidden;
	}

	.identity__avatar {
		width: 124rpx;
		height: 124rpx;
		border-radius: 28rpx;
		display: block;
		background: #ffe4cc;
	}

	.identity__avatar-mask {
		position: absolute;
		left: 6rpx;
		right: 6rpx;
		bottom: 6rpx;
		height: 36rpx;
		border-radius: 0 0 28rpx 28rpx;
		background: rgba(0, 0, 0, 0.45);
		color: #ffffff;
		font-size: 20rpx;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.identity__info {
		flex: 1;
		min-width: 0;
	}

	.identity__name-row {
		display: flex;
		align-items: center;
		gap: 14rpx;
		flex-wrap: wrap;
	}

	.identity__name {
		font-size: 44rpx;
		font-weight: 700;
		color: #ffffff;
		letter-spacing: 0.5rpx;
		line-height: 1.2;
	}

	.identity__chip {
		padding: 6rpx 16rpx;
		border-radius: 999rpx;
		font-size: 22rpx;
		font-weight: 700;
		color: #1a9b66;
		background: rgba(255, 255, 255, 0.95);
	}

	.identity__chip--warn {
		color: var(--orange-deep);
	}

	.identity__leave {
		display: block;
		margin-top: 10rpx;
		font-size: 22rpx;
		color: rgba(255, 255, 255, 0.9);
	}

	.identity__school {
		display: block;
		margin-top: 10rpx;
		font-size: 26rpx;
		color: rgba(255, 255, 255, 0.82);
	}

	.identity__stats {
		position: relative;
		z-index: 1;
		margin-top: 28rpx;
		padding: 22rpx 8rpx;
		display: flex;
		align-items: stretch;
		border-radius: 24rpx;
		background: rgba(255, 255, 255, 0.16);
	}

	.identity__stat {
		flex: 1;
		text-align: center;
	}

	.identity__stat-line {
		width: 1rpx;
		align-self: stretch;
		background: rgba(255, 255, 255, 0.28);
	}

	.identity__stat-label {
		display: block;
		font-size: 22rpx;
		color: rgba(255, 255, 255, 0.78);
	}

	.identity__stat-value {
		display: block;
		margin-top: 8rpx;
		font-size: 32rpx;
		font-weight: 700;
		color: #ffffff;
	}

	/* —— 白内容板 —— */
	.board {
		padding: 32rpx;
		border-radius: 32rpx;
		background: #ffffff;
		box-shadow: 0 12rpx 36rpx rgba(42, 47, 58, 0.05);
	}

	.board__eyebrow {
		margin-bottom: 20rpx;
		font-size: 32rpx;
		font-weight: 700;
		color: var(--ink);
	}

	.board__head {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 16rpx;
		margin-bottom: 22rpx;
	}

	.board__title {
		font-size: 32rpx;
		font-weight: 700;
		color: var(--ink);
	}

	.board__badge {
		padding: 8rpx 16rpx;
		border-radius: 999rpx;
		font-size: 22rpx;
		font-weight: 700;
		color: var(--orange-mid);
		background: var(--soft);
	}

	.school-card {
		display: flex;
		align-items: center;
		gap: 16rpx;
		padding: 8rpx 0 4rpx;
	}

	.school-card__main {
		flex: 1;
		min-width: 0;
	}

	.school-card__top {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 16rpx;
	}

	.school-card__name {
		flex: 1;
		min-width: 0;
		font-size: 30rpx;
		font-weight: 700;
		color: var(--ink);
	}

	.school-card__addr {
		display: flex;
		align-items: flex-start;
		gap: 8rpx;
		margin-top: 20rpx;
		font-size: 26rpx;
		line-height: 1.6;
		color: var(--mute);
	}

	.school-card__addr--nav {
		color: #ff7a2f;
		font-weight: 600;
	}

	.school-card__nav-hint {
		flex-shrink: 0;
		padding: 2rpx 12rpx;
		border-radius: 999rpx;
		font-size: 20rpx;
		font-weight: 700;
		color: #ffffff;
		background: linear-gradient(135deg, #ff9f4a 0%, #ff7a2f 100%);
		line-height: 1.6;
	}

	.school-card__phone {
		flex-shrink: 0;
		font-size: 24rpx;
		line-height: 1.4;
		color: var(--orange-mid);
		font-weight: 600;
	}

	.board__foot {
		display: block;
		margin-top: 22rpx;
		text-align: center;
		font-size: 22rpx;
		color: var(--mute);
	}

	.measure {
		display: flex;
	}

	.measure__cell {
		flex: 1;
		min-width: 0;
		padding: 8rpx 12rpx;
		text-align: center;
	}

	.measure__cell + .measure__cell {
		border-left: 1rpx solid #f0ebe6;
	}

	.measure__k {
		display: block;
		font-size: 22rpx;
		color: var(--mute);
	}

	.measure__v {
		margin-top: 12rpx;
		display: flex;
		align-items: flex-end;
		justify-content: center;
		gap: 4rpx;
	}

	.measure__n {
		font-size: 40rpx;
		font-weight: 700;
		line-height: 1;
		color: var(--ink);
	}

	.measure__n--code {
		display: block;
		margin-top: 12rpx;
		font-size: 30rpx;
	}

	.measure__u {
		margin-bottom: 2rpx;
		font-size: 20rpx;
		color: var(--mute);
	}

	.quote {
		position: relative;
		padding: 28rpx 28rpx 28rpx 36rpx;
		border-radius: 24rpx;
		background: var(--soft);
	}

	.quote--empty {
		background: #f7f5f2;
	}

	.quote__mark {
		position: absolute;
		top: 8rpx;
		left: 16rpx;
		font-size: 56rpx;
		line-height: 1;
		color: rgba(255, 122, 47, 0.28);
		font-weight: 700;
	}

	.quote__text {
		position: relative;
		z-index: 1;
		font-size: 28rpx;
		line-height: 1.75;
		color: #4d5566;
	}

	.quote--empty .quote__text {
		color: var(--mute);
	}

	.pkg {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 20rpx;
		margin-bottom: 20rpx;
		padding-bottom: 22rpx;
		border-bottom: 1rpx solid #f0ebe6;
	}

	.pkg__left {
		flex: 1;
		min-width: 0;
	}

	.pkg__label {
		display: block;
		font-size: 32rpx;
		font-weight: 700;
		color: var(--ink);
	}

	.pkg__name {
		display: block;
		margin-top: 10rpx;
		font-size: 32rpx;
		font-weight: 700;
		color: var(--ink);
		line-height: 1.35;
	}

	.pkg__more {
		flex-shrink: 0;
		display: flex;
		align-items: center;
		gap: 4rpx;
		font-size: 24rpx;
		font-weight: 700;
		color: var(--orange-mid);
	}

	/* 剩余天数焦点区：铺满板内宽，不是卡中卡 */
	.focus {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 20rpx;
		padding: 28rpx 26rpx;
		border-radius: 24rpx;
		background: linear-gradient(135deg, #fff7f0 0%, #ffe9d6 100%);
	}

	.focus__label {
		display: block;
		font-size: 22rpx;
		color: var(--mute);
	}

	.focus__value {
		margin-top: 8rpx;
		display: flex;
		align-items: flex-end;
		gap: 6rpx;
	}

	.focus__num {
		font-size: 64rpx;
		font-weight: 800;
		line-height: 1;
		color: var(--orange-mid);
	}

	.focus__unit {
		margin-bottom: 8rpx;
		font-size: 24rpx;
		font-weight: 700;
		color: var(--orange-mid);
	}

	.focus__side {
		text-align: right;
	}

	.focus__side-v {
		display: block;
		margin-top: 10rpx;
		font-size: 28rpx;
		font-weight: 700;
		color: var(--ink);
	}

	.price {
		margin-top: 8rpx;
		display: flex;
	}

	.price__item {
		flex: 1;
		padding: 22rpx 8rpx 4rpx;
		text-align: center;
	}

	.price__item + .price__item {
		border-left: 1rpx solid #f0ebe6;
	}

	.price__k {
		display: block;
		font-size: 22rpx;
		color: var(--mute);
	}

	.price__v {
		display: block;
		margin-top: 10rpx;
		font-size: 32rpx;
		font-weight: 700;
		color: var(--ink);
	}

	.price__v--mute {
		color: var(--mute);
		font-weight: 600;
		font-size: 28rpx;
	}

	.dock {
		position: fixed;
		left: 0;
		right: 0;
		bottom: 0;
		z-index: 20;
		display: flex;
		gap: 16rpx;
		padding: 18rpx 28rpx calc(18rpx + env(safe-area-inset-bottom));
		background: rgba(255, 255, 255, 0.96);
		border-top: 1rpx solid rgba(42, 47, 58, 0.06);
		box-shadow: 0 -10rpx 30rpx rgba(42, 47, 58, 0.04);
	}

	.dock__btn {
		flex: 1;
		height: 88rpx;
		border-radius: 999rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 28rpx;
		font-weight: 700;
	}

	.dock__btn--ghost {
		color: var(--orange-mid);
		background: #ffffff;
		border: 2rpx solid rgba(255, 122, 47, 0.4);
	}

	.dock__btn--solid {
		flex: 1.2;
		color: #ffffff;
		background: linear-gradient(135deg, #ff9f4a 0%, #ff7a2f 60%, #f06520 100%);
		box-shadow: 0 14rpx 30rpx rgba(255, 122, 47, 0.3);
	}
</style>
