/**
 * 小程序 / App / H5 安全区工具。
 * - 顶部：状态栏 + 微信胶囊垂直节奏（自定义顶栏必用）
 * - 右侧：微信等小程序胶囊按钮水平避让
 * - 底部：home indicator / 安全区
 *
 * 设计原则：
 * - 小程序：顶栏内容与胶囊顶对齐，避免「整块空白顶栏」；右侧操作贴齐胶囊左侧并略放大
 * - H5：无状态栏时给统一顶距，避免内容贴屏幕顶边
 */

/** H5 无系统状态栏时的统一顶距（px） */
const H5_TOP_INSET_PX = 20

function readWindowInfo() {
	try {
		if (typeof uni.getWindowInfo === 'function') {
			return uni.getWindowInfo() || {}
		}
	} catch (e) {
		// ignore
	}
	try {
		return uni.getSystemInfoSync() || {}
	} catch (e) {
		return {}
	}
}

function readMenuButtonRect() {
	try {
		if (typeof uni.getMenuButtonBoundingClientRect !== 'function') {
			return null
		}
		const rect = uni.getMenuButtonBoundingClientRect()
		if (!rect || !(rect.width > 0) || !(rect.height > 0)) {
			return null
		}
		return rect
	} catch (e) {
		return null
	}
}

export function getStatusBarHeight() {
	const info = readWindowInfo()
	const h = Number(info.statusBarHeight)
	if (Number.isFinite(h) && h > 0) {
		return h
	}
	const insetTop = Number(info.safeAreaInsets?.top)
	if (Number.isFinite(insetTop) && insetTop > 0) {
		return insetTop
	}
	return 0
}

/**
 * 页面顶部内容起始高度（px）。
 * - 微信小程序：对齐胶囊 top，左右操作与胶囊同一视觉带，减少多余留白
 * - H5：保证统一呼吸顶距，避免贴顶
 */
export function getCustomNavHeight(extraGapPx = 0) {
	const statusBar = getStatusBarHeight()
	const rect = readMenuButtonRect()
	if (rect && rect.top > 0) {
		const gap = Number.isFinite(Number(extraGapPx)) ? Number(extraGapPx) : 0
		// 与胶囊顶对齐；允许少量额外间隙，默认 0 避免顶部空洞
		return Math.max(statusBar, Math.ceil(Number(rect.top) + gap))
	}
	if (statusBar > 0) {
		const gap = Number.isFinite(Number(extraGapPx)) ? Number(extraGapPx) : 8
		return Math.ceil(statusBar + gap)
	}
	return H5_TOP_INSET_PX
}

/**
 * 完整自定义导航占位高度（状态栏 + 胶囊带），供固定顶栏 placeholder 使用。
 * 普通页面内容顶距请用 getCustomNavHeight。
 */
export function getFullCustomNavHeight(extraGapPx = 4) {
	const statusBar = getStatusBarHeight()
	const rect = readMenuButtonRect()
	if (rect && rect.bottom > 0) {
		const gap = Number.isFinite(Number(extraGapPx)) ? Number(extraGapPx) : 4
		return Math.ceil(Number(rect.bottom) + gap)
	}
	if (statusBar > 0) {
		return Math.ceil(statusBar + 44)
	}
	return H5_TOP_INSET_PX + 44
}

/** 底部安全区高度（px），无则 0 */
export function getSafeAreaBottom() {
	const info = readWindowInfo()
	const inset = info.safeAreaInsets?.bottom
	if (Number.isFinite(Number(inset)) && Number(inset) > 0) {
		return Number(inset)
	}
	const safeArea = info.safeArea
	const screenHeight = Number(info.screenHeight || info.windowHeight || 0)
	if (safeArea && Number.isFinite(Number(safeArea.bottom)) && screenHeight > 0) {
		const bottom = screenHeight - Number(safeArea.bottom)
		return bottom > 0 ? bottom : 0
	}
	return 0
}

/**
 * 小程序胶囊右侧避让宽度（px）。
 * contentPaddingPx：页面内容区已有的右内边距（如 32rpx≈16px），避免重复叠加。
 * 额外间距保持克制，让右侧操作更靠右、与胶囊节奏更紧凑。
 */
export function getCapsuleSafeRight(contentPaddingPx = 0) {
	try {
		const rect = readMenuButtonRect()
		const info = readWindowInfo()
		const windowWidth = Number(info.windowWidth || info.screenWidth || 0)
		if (!rect || !(rect.left > 0) || !(windowWidth > 0)) {
			return 0
		}
		// 额外 6px，既不贴死胶囊，又让右侧控件更靠右
		const need = windowWidth - Number(rect.left) + 6 - Number(contentPaddingPx || 0)
		return need > 0 ? Math.ceil(need) : 0
	} catch (e) {
		return 0
	}
}

/** 顶栏右侧操作区样式（避开胶囊） */
export function getHeaderSafeStyle(contentPaddingPx = 16) {
	const right = getCapsuleSafeRight(contentPaddingPx)
	return right > 0 ? { paddingRight: `${right}px` } : {}
}

/** 可用于页面根节点的顶/底内联样式 */
export function getNativeInsetStyle(options = {}) {
	const top = options.top !== false
	const bottom = options.bottom === true
	const style = {}
	if (top) {
		const h = options.useCustomNav === false ? getStatusBarHeight() : getCustomNavHeight()
		if (h > 0) style.paddingTop = `${h}px`
	}
	if (bottom) {
		const b = getSafeAreaBottom()
		if (b > 0) style.paddingBottom = `${b}px`
	}
	return style
}

/**
 * 内容区从「胶囊顶」起算时，右侧操作下移到胶囊下方所需高度（px）。
 * 无胶囊（H5 等）返回 0，避免多余空白。
 */
export function getCapsuleBandHeight(extraGapPx = 6) {
	const rect = readMenuButtonRect()
	if (!rect) {
		return 0
	}
	const navTop = getCustomNavHeight()
	const gap = Number.isFinite(Number(extraGapPx)) ? Number(extraGapPx) : 6
	if (rect.bottom > navTop) {
		return Math.ceil(Number(rect.bottom) - navTop + gap)
	}
	if (rect.height > 0) {
		return Math.ceil(Number(rect.height) + gap)
	}
	return 0
}

/**
 * 将右侧控件右缘对齐胶囊右缘所需的额外右内边距（px）。
 * 页面已有 contentPaddingPx 时传入，避免重复留白。
 */
export function getCapsuleAlignRight(contentPaddingPx = 0) {
	try {
		const rect = readMenuButtonRect()
		const info = readWindowInfo()
		const windowWidth = Number(info.windowWidth || info.screenWidth || 0)
		if (!rect || !(rect.right > 0) || !(windowWidth > 0)) {
			return 0
		}
		const fromEdge = windowWidth - Number(rect.right)
		const need = fromEdge - Number(contentPaddingPx || 0)
		return need > 0 ? Math.ceil(need) : 0
	} catch (e) {
		return 0
	}
}

/**
 * 右侧控件相对页面右内边距再向右贴齐胶囊右缘的位移（px）。
 * 用于「铃铛在胶囊下方、更靠右」这类布局。
 */
export function getCapsuleNudgeRight(contentPaddingPx = 0) {
	try {
		const rect = readMenuButtonRect()
		const info = readWindowInfo()
		const windowWidth = Number(info.windowWidth || info.screenWidth || 0)
		if (!rect || !(rect.right > 0) || !(windowWidth > 0)) {
			return 0
		}
		const fromEdge = windowWidth - Number(rect.right)
		const nudge = Number(contentPaddingPx || 0) - fromEdge
		return nudge > 0 ? Math.ceil(nudge) : 0
	} catch (e) {
		return 0
	}
}

/** CSS 变量，挂到页面根节点 :style */
export function getSafeAreaCssVars(options = {}) {
	const pagePaddingPx = options.pagePaddingPx ?? 16
	return {
		'--safe-status-bar': `${getStatusBarHeight()}px`,
		'--safe-custom-nav': `${getCustomNavHeight()}px`,
		'--safe-bottom': `${getSafeAreaBottom()}px`,
		'--capsule-safe-right': `${getCapsuleSafeRight(pagePaddingPx)}px`,
		'--capsule-band-height': `${getCapsuleBandHeight()}px`,
		'--capsule-align-right': `${getCapsuleAlignRight(pagePaddingPx)}px`,
		'--capsule-nudge-right': `${getCapsuleNudgeRight(pagePaddingPx)}px`,
		'--h5-page-top': `${H5_TOP_INSET_PX}px`
	}
}
