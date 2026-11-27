import { ElMessage } from 'element-plus'

/**
 * 统一网络/业务错误文案（避免 axios 英文 timeout 直接暴露给用户）
 */
export function normalizeRequestErrorMessage(errorOrMessage, fallback = '网络请求失败') {
  if (typeof errorOrMessage === 'string' && errorOrMessage.trim()) {
    const text = errorOrMessage.trim()
    if (/timeout of \d+ms exceeded/i.test(text) || /^timeout$/i.test(text)) {
      return '请求超时，请稍后重试'
    }
    if (/network error/i.test(text)) {
      return '网络异常，请检查网络后重试'
    }
    return text
  }
  const error = errorOrMessage
  if (!error || typeof error !== 'object') {
    return fallback
  }
  if (error.code === 'ECONNABORTED' || /timeout/i.test(String(error.message || ''))) {
    return '请求超时，请稍后重试'
  }
  if (!error.response && /network error/i.test(String(error.message || ''))) {
    return '网络异常，请检查网络后重试'
  }
  return error.response?.data?.msg
    || error.response?.data?.message
    || error.msg
    || error.message
    || fallback
}

export function markErrorNotified(error) {
  if (error && typeof error === 'object') {
    error.__notified = true
  }
}

const recentToastAt = new Map()

function shouldSkipDuplicateToast(text) {
  const now = Date.now()
  const last = recentToastAt.get(text) || 0
  if (now - last < 1600) {
    return true
  }
  recentToastAt.set(text, now)
  return false
}

/** 全局错误弹窗（带去重，避免拦截器 + catch 各弹一次） */
export function toastRequestError(errorOrMessage, fallback = '网络请求失败') {
  const error = errorOrMessage && typeof errorOrMessage === 'object' ? errorOrMessage : null
  if (error?.__notified) {
    return
  }
  const text = normalizeRequestErrorMessage(errorOrMessage, fallback)
  if (!text) {
    return
  }
  if (!shouldSkipDuplicateToast(text)) {
    ElMessage.error(text)
  }
  markErrorNotified(error)
}
