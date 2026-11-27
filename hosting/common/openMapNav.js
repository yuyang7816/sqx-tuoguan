/**
 * 打开本机地图导航（类似 makePhoneCall 拉起系统能力）。
 * - 小程序：uni.openLocation（微信内置地图，可再跳第三方）
 * - App / H5：弹出已安装地图应用选择（高德 / 百度 / 腾讯）
 */

function toNum(v) {
	const n = Number(v)
	return Number.isFinite(n) ? n : null
}

function isIos() {
	try {
		const ua = typeof navigator !== 'undefined' ? navigator.userAgent : ''
		// #ifdef APP-PLUS
		return uni.getSystemInfoSync().platform === 'ios'
		// #endif
		return /iPhone|iPad|iPod/i.test(ua)
	} catch (e) {
		return false
	}
}

function buildMapLinks({ lat, lng, name, address }) {
	const title = encodeURIComponent(name || '目的地')
	const addr = encodeURIComponent(address || name || '')
	const ios = isIos()
	return [
		{
			label: '高德地图',
			scheme: ios
				? `iosamap://viewMap?sourceApplication=hosting&poiname=${title}&lat=${lat}&lon=${lng}&dev=0`
				: `androidamap://viewMap?sourceApplication=hosting&poiname=${title}&lat=${lat}&lon=${lng}&dev=0`,
			web: `https://uri.amap.com/marker?position=${lng},${lat}&name=${title}`
		},
		{
			label: '百度地图',
			scheme: `baidumap://map/marker?location=${lat},${lng}&title=${title}&content=${addr}&coord_type=gcj02&src=hosting`,
			web: `https://api.map.baidu.com/marker?location=${lat},${lng}&title=${title}&content=${addr}&output=html&coord_type=gcj02`
		},
		{
			label: '腾讯地图',
			scheme: `qqmap://map/marker?marker=coord:${lat},${lng};title:${title};addr:${addr}&referer=hosting`,
			web: `https://apis.map.qq.com/uri/v1/marker?marker=coord:${lat},${lng};title:${title};addr:${addr}&referer=hosting`
		}
	]
}

function openWithActionSheet(lat, lng, name, address) {
	const links = buildMapLinks({ lat, lng, name, address })
	uni.showActionSheet({
		itemList: links.map((item) => item.label),
		success: (res) => {
			const item = links[res.tapIndex]
			if (!item) return
			// #ifdef APP-PLUS
			plus.runtime.openURL(item.scheme, () => {
				uni.showToast({ title: `请先安装${item.label}`, icon: 'none' })
			})
			return
			// #endif

			// #ifdef H5
			// 优先拉起本机 App；未安装时部分浏览器无反应，再回退官方网页标记页（可引导打开 App）
			try {
				const iframe = document.createElement('iframe')
				iframe.style.display = 'none'
				iframe.src = item.scheme
				document.body.appendChild(iframe)
				setTimeout(() => {
					document.body.removeChild(iframe)
				}, 1500)
			} catch (e) {
				// ignore
			}
			window.location.href = item.scheme
			setTimeout(() => {
				// 若仍在当前页，说明未唤起 App，打开地图网页作为兜底
				if (!document.hidden) {
					window.location.href = item.web
				}
			}, 1800)
			return
			// #endif
		}
	})
}

/**
 * @param {{ latitude: number|string, longitude: number|string, name?: string, address?: string }} options
 */
export function openMapNavigation(options = {}) {
	const lat = toNum(options.latitude)
	const lng = toNum(options.longitude)
	const name = options.name || '目的地'
	const address = options.address || ''

	if (lat == null || lng == null) {
		uni.showToast({ title: '暂未维护学校定位，无法打开导航', icon: 'none' })
		return
	}

	// #ifdef MP-WEIXIN
	uni.openLocation({
		latitude: lat,
		longitude: lng,
		name,
		address,
		scale: 16,
		fail: () => uni.showToast({ title: '打开导航失败', icon: 'none' })
	})
	return
	// #endif

	// #ifdef APP-PLUS || H5
	openWithActionSheet(lat, lng, name, address)
	return
	// #endif

	uni.openLocation({
		latitude: lat,
		longitude: lng,
		name,
		address,
		scale: 16,
		fail: () => uni.showToast({ title: '打开导航失败', icon: 'none' })
	})
}
