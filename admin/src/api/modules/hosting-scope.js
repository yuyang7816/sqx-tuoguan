import { get, post, resolveBusinessResponse } from '@/api/http'

export const hostingScopeApi = {
  campusList: 'admin/hosting/scope/campus/list',
  campusCreate: 'admin/hosting/scope/campus/create',
  campusUpdate: 'admin/hosting/scope/campus/update',
  campusDelete: 'admin/hosting/scope/campus/delete',
  campusGet: 'admin/hosting/scope/campus/get',
  campusScopeSave: 'admin/hosting/scope/campus/save',
  resetPassword: 'admin/hosting/account/resetPassword',
}

export function getCampusListApi(institutionId) {
  const params = institutionId ? { institutionId } : undefined
  return get(hostingScopeApi.campusList, params).then(resolveBusinessResponse)
}

export function saveCampusApi(data) {
  return post(hostingScopeApi.campusCreate, data).then(resolveBusinessResponse)
}

export function updateCampusApi(data) {
  return post(hostingScopeApi.campusUpdate, data).then(resolveBusinessResponse)
}

export function deleteCampusApi(id) {
  return post(hostingScopeApi.campusDelete, { id }).then(resolveBusinessResponse)
}

export function getAdminCampusScopeApi(sysUserId) {
  return get(hostingScopeApi.campusGet, { sysUserId }).then(resolveBusinessResponse)
}

export function saveAdminCampusScopeApi(data) {
  return post(hostingScopeApi.campusScopeSave, data).then(resolveBusinessResponse)
}

export function resetHostingAccountPasswordApi(phone) {
  return post(hostingScopeApi.resetPassword, { phone }).then(resolveBusinessResponse)
}
