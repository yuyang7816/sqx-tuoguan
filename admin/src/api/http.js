import axios from 'axios'
import { ElMessage } from 'element-plus'
import { clearAuthCache, getApiBaseUrl } from '@/utils/tool'
import { markErrorNotified, toastRequestError } from '@/utils/request-error'

const service = axios.create({
  baseURL: getApiBaseUrl(),
  // 管理端列表/详情偶发较慢，12s 易误报超时
  timeout: 30000,
})

let redirectingToLogin = false

function isBusinessSuccess(data) {
  return data?.code === 0 || data?.code === 200 || data?.status === 0 || data?.status === 200
}

function handleUnauthorized(message) {
  clearAuthCache()
  if (!redirectingToLogin) {
    redirectingToLogin = true
    ElMessage.error(message || '登录已失效，请重新登录')
    const currentPath = window.location.pathname + window.location.search
    const redirect = currentPath.startsWith('/login') ? '/dashboard' : currentPath
    window.location.replace(`/login?redirect=${encodeURIComponent(redirect)}`)
    window.setTimeout(() => {
      redirectingToLogin = false
    }, 300)
  }
}

service.interceptors.request.use((config) => {
  const auth = JSON.parse(window.sessionStorage.getItem('admin-auth') || '{}')
  if (auth.token) {
    config.headers.Authorization = `Bearer ${auth.token}`
    config.headers.token = auth.token
  }
  const isFormData = typeof FormData !== 'undefined' && config.data instanceof FormData
  if (isFormData) {
    delete config.headers['Content-Type']
  } else if (!config.headers['Content-Type']) {
    config.headers['Content-Type'] = 'application/json'
  }
  return config
})

service.interceptors.response.use(
  (response) => {
    const { data } = response
    if (typeof data?.code === 'number' || typeof data?.status === 'number') {
      if (isBusinessSuccess(data)) {
        return data
      }
      if (data.code === 401 || data.status === 401) {
        handleUnauthorized(data.msg || data.message || 'invalid token')
        markErrorNotified(data)
        return Promise.reject(data)
      }
      if (!response.config?.silentError) {
        toastRequestError(data, '业务请求失败')
      }
      return Promise.reject(data)
    }
    return data
  },
  (error) => {
    if (error.response?.status === 401 || error.response?.data?.code === 401) {
      handleUnauthorized(error.response?.data?.msg || error.response?.data?.message || 'invalid token')
      markErrorNotified(error)
      return Promise.reject(error)
    }
    if (!error.config?.silentError) {
      toastRequestError(error, '网络请求失败')
    }
    return Promise.reject(error)
  },
)

export function get(url, params, config = {}) {
  return service.get(url, { params, ...config })
}

export function post(url, data, config = {}) {
  return service.post(url, data, { ...config })
}

export function resolveBusinessResponse(result) {
  if (!isBusinessSuccess(result)) {
    return Promise.reject(result)
  }
  return Promise.resolve(result.data || result)
}

export { normalizeRequestErrorMessage } from '@/utils/request-error'

export default service
