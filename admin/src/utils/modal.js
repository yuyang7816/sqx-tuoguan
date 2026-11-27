import { ElMessage, ElMessageBox } from 'element-plus'
import { toastRequestError } from '@/utils/request-error'

export function showSuccess(message) {
  ElMessage.success(message)
}

/**
 * 展示错误提示。
 * - showError('文本')
 * - showError(error)
 * - showError('兜底文案', error)  // 若拦截器已提示过则不再重复弹窗
 */
export function showError(message, sourceError) {
  if (sourceError) {
    toastRequestError(sourceError, typeof message === 'string' ? message : '操作失败')
    return
  }
  toastRequestError(message, '操作失败')
}

export function confirmAction(message, title = '提示') {
  return ElMessageBox.confirm(message, title, { type: 'warning' })
}
