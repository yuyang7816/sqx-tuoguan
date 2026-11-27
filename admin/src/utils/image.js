/**
 * 管理端图片展示 / 上传辅助（仅 UI）
 */

const IMAGE_KEY_RE = /(avatar|image|img|logo|cover|photo|pic|banner|thumb|icon)/i
const IMAGE_EXT_RE = /\.(png|jpe?g|gif|webp|bmp|svg)(\?.*)?$/i
const AUDIO_EXT_RE = /\.(mp3|m4a|wav|aac|ogg)(\?.*)?$/i
const VIDEO_EXT_RE = /\.(mp4|mov|avi|m4v|webm)(\?.*)?$/i

export function extractUploadUrl(data) {
  if (typeof data === 'string') return data
  return String(data?.url || data?.data || data?.src || data?.path || data || '')
}

export function isImageUrl(value) {
  const raw = String(value || '').trim()
  if (!raw) return false
  if (/^data:image\//i.test(raw)) return true
  if (IMAGE_EXT_RE.test(raw)) return true
  if (/^https?:\/\//i.test(raw) && /(image|img|avatar|upload|oss|cos|qiniu|cdn)/i.test(raw)
    && !isAudioUrl(raw) && !isVideoUrl(raw)) return true
  return false
}

export function isAudioUrl(value) {
  const raw = String(value || '').trim()
  if (!raw) return false
  return AUDIO_EXT_RE.test(raw) || /(audio|voice|sound)/i.test(raw)
}

export function isVideoUrl(value) {
  const raw = String(value || '').trim()
  if (!raw) return false
  return VIDEO_EXT_RE.test(raw) || /(video|mp4)/i.test(raw)
}

export function isImageFieldKey(key = '') {
  return IMAGE_KEY_RE.test(String(key))
}

export function isImageColumn(column = {}) {
  if (column.type === 'image') return true
  return isImageFieldKey(column.prop)
}

export function isAudioColumn(column = {}) {
  return column?.type === 'audio' || /audio|voice/i.test(String(column?.prop || ''))
}

export function isVideoColumn(column = {}) {
  return column?.type === 'video' || /video/i.test(String(column?.prop || ''))
}

export function splitImageList(value) {
  if (Array.isArray(value)) {
    return value.map((item) => String(item || '').trim()).filter(Boolean)
  }
  const raw = String(value || '').trim()
  if (!raw) return []
  return raw
    .split(/[,，;\n|]+/)
    .map((item) => item.trim())
    .filter(Boolean)
}

export function joinImageList(list = []) {
  return (Array.isArray(list) ? list : [])
    .map((item) => String(item || '').trim())
    .filter(Boolean)
    .join(',')
}

export function mediaKind(url) {
  if (isVideoUrl(url)) return 'video'
  if (isAudioUrl(url)) return 'audio'
  if (isImageUrl(url)) return 'image'
  return 'file'
}
