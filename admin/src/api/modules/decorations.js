import { get, post, resolveBusinessResponse } from '@/api/http'

export function getDecorationPageApi(params = {}) {
  return get('banner/selectBannerPage', params)
    .then(resolveBusinessResponse)
    .then((data) => ({
      list: data?.list || data?.records || [],
      total: Number(data?.totalCount || data?.total || 0),
    }))
}

export function createDecorationApi(data = {}) {
  return post('banner/insertBanner', data).then(resolveBusinessResponse)
}

export function updateDecorationApi(data = {}) {
  return post('banner/updateBannerById', data).then(resolveBusinessResponse)
}

export function deleteDecorationApi(ids) {
  return get(`banner/deleteBannerById?ids=${ids}`).then(resolveBusinessResponse)
}

export function toggleDecorationStatusApi(id) {
  return post(`banner/updateBannerStateById?id=${id}`, {}).then(resolveBusinessResponse)
}
