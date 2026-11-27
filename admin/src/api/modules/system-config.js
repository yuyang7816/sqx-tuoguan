import { get, post, resolveBusinessResponse } from '@/api/http'

export const systemConfigApi = {
  list: '/sys/config/list',
  update: '/sys/config/update',
  uploadImage: 'file/upload',
}

function resolveConfigGroupList(result) {
  const data = Array.isArray(result) ? result : result?.code === 0 || result?.code === 200 ? result.data || result : result
  if (Array.isArray(data)) {
    return data
  }
  return data?.list || data?.records || data?.rows || []
}

function normalizeConfigItem(item = {}, group = {}) {
  return {
    id: item.id ?? '',
    paramKey: item.paramKey ?? '',
    paramValue: item.paramValue ?? '',
    status: String(item.status ?? ''),
    remark: item.remark ?? '',
    paramType: item.paramType ?? group.paramType ?? '',
    paramTypeDesc: item.paramTypeDesc ?? group.paramTypeDesc ?? '',
  }
}

function normalizeConfigGroup(group = {}) {
  const list = Array.isArray(group.sysConfigEntityList) ? group.sysConfigEntityList : []
  return {
    paramType: group.paramType ?? '',
    paramTypeDesc: group.paramTypeDesc ?? group.paramType ?? '',
    sysConfigEntityList: list.map((item) => normalizeConfigItem(item, group)),
  }
}

export function getSystemConfigListApi() {
  return get(systemConfigApi.list)
    .then(resolveConfigGroupList)
    .then((data) => data.map(normalizeConfigGroup))
}

export function updateSystemConfigApi(data) {
  return post(systemConfigApi.update, {
    id: data.id,
    paramKey: data.paramKey,
    paramValue: data.paramValue,
    status: data.status,
    remark: data.remark,
    paramType: data.paramType,
    paramTypeDesc: data.paramTypeDesc,
  }).then(resolveBusinessResponse)
}

export function uploadSystemConfigImageApi(file) {
  const formData = new FormData()
  formData.append('file', file)
  return post(systemConfigApi.uploadImage, formData).then(resolveBusinessResponse)
}
