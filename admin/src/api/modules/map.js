import { get } from '@/api/http'

const mapApi = {
  reverseGeocode: 'app/map/reverseGeocode',
  geocode: 'app/map/geocode',
  search: 'app/map/search',
  ipLocation: 'app/map/ipLocation',
  config: 'app/hosting/common/map/config',
}

/** 地图 SDK 配置（腾讯 JS Key 等） */
export function mapConfigApi() {
  return get(mapApi.config, {}, { silentError: true })
}

/** 逆地理编码：经纬度 → 地址 */
export function reverseGeocodeApi(lat, lng) {
  return get(mapApi.reverseGeocode, { lat, lng }, { silentError: true })
}

/** 正地理编码：地址 → 经纬度 */
export function geocodeApi(address) {
  return get(mapApi.geocode, { address }, { silentError: true })
}

/** 地点搜索 */
export function searchPlaceApi(params = {}) {
  return get(mapApi.search, params, { silentError: true })
}

/** IP 城市定位（浏览器无法定位时的兜底） */
export function ipLocationApi() {
  return get(mapApi.ipLocation, {}, { silentError: true })
}
