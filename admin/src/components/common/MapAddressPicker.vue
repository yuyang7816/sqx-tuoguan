<template>
  <div class="map-address-picker">
    <div class="map-picker-toolbar">
      <el-input
        v-model="keyword"
        clearable
        placeholder="搜索地址 / 学校 / 地点"
        @keyup.enter="handleSearch"
      >
        <template #append>
          <el-button :loading="searching" @click="handleSearch">搜索</el-button>
        </template>
      </el-input>
      <el-button class="map-picker-locate" :loading="locating" @click="locateCurrent()">定位当前位置</el-button>
    </div>

    <div class="map-picker-body">
      <div ref="mapEl" class="map-picker-map" />
      <div class="map-picker-side">
        <div class="map-picker-side-title">搜索结果</div>
        <div v-if="!searchResults.length" class="map-picker-empty">
          {{ searching ? '搜索中…' : locateHint }}
        </div>
        <button
          v-for="(item, index) in searchResults"
          :key="`${item.name}-${index}`"
          type="button"
          class="map-picker-result"
          :class="{ active: pendingAddress === item.address && pendingLat === item.lat && pendingLng === item.lng }"
          @click="selectPoi(item)"
        >
          <strong>{{ item.name }}</strong>
          <span>{{ item.address }}</span>
        </button>
      </div>
    </div>

    <div class="map-picker-selected">
      <div>已选地址：{{ pendingAddress || '尚未选择' }}</div>
      <div v-if="pendingLat != null && pendingLng != null" class="map-picker-coords">
        经纬度：{{ Number(pendingLng).toFixed(6) }}, {{ Number(pendingLat).toFixed(6) }}
      </div>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onMounted, onUnmounted, ref } from 'vue'
import { geocodeApi, ipLocationApi, mapConfigApi, reverseGeocodeApi, searchPlaceApi } from '@/api/modules/map'

const props = defineProps({
  modelValue: { type: String, default: '' },
  longitude: { type: [Number, String], default: null },
  latitude: { type: [Number, String], default: null },
  placeholder: { type: String, default: '请选择地址' },
})

const emit = defineEmits(['update:modelValue', 'update:longitude', 'update:latitude'])

const DEFAULT_CENTER = { lat: 23.1291, lng: 113.2644 }

const keyword = ref('')
const searching = ref(false)
const locating = ref(false)
const searchResults = ref([])
const pendingAddress = ref('')
const pendingLat = ref(null)
const pendingLng = ref(null)
const mapEl = ref(null)
const locateHint = ref('可搜索地点，或直接点击地图选点')

let map = null
let marker = null
let clickListener = null
let resizeObserver = null
let resizeTimer = null
let disposed = false
let lastCityName = ''

/** 必须有 Map 构造器才算就绪；仅有 qq.maps={} 空壳不算 */
function getQqMaps() {
  const maps = typeof window !== 'undefined' ? window.qq?.maps : null
  return maps?.Map ? maps : null
}

let qqMapScriptPromise = null

/**
 * 按后端下发的 JS Key 动态加载腾讯地图。
 * 必须带 callback：无 callback 时官方 loader 会用 document.write 拉 main.js，
 * 在弹窗/异步插入场景下写不进页面，地图会一直停在「加载中」。
 */
function loadQqMapScript(key) {
  if (getQqMaps()) return Promise.resolve()
  if (!key) return Promise.reject(new Error('未配置腾讯地图 JS Key（map_tencent_js_key）'))
  if (qqMapScriptPromise) return qqMapScriptPromise

  qqMapScriptPromise = new Promise((resolve, reject) => {
    const callbackName = `__onQqMapReady_${Date.now()}`
    let settled = false

    const finish = (err) => {
      if (settled) return
      settled = true
      try {
        delete window[callbackName]
      } catch {
        window[callbackName] = undefined
      }
      if (err) {
        qqMapScriptPromise = null
        reject(err)
      } else {
        resolve()
      }
    }

    window[callbackName] = () => {
      if (getQqMaps()) finish()
      else finish(new Error('腾讯地图 SDK 初始化失败'))
    }

    const existing = document.getElementById('qq-map-script')
    if (existing) {
      // 旧版无 callback 的脚本只会留下空壳，需移除后按 callback 方式重载
      if (!getQqMaps()) {
        existing.remove()
      } else {
        finish()
        return
      }
    }

    const script = document.createElement('script')
    script.id = 'qq-map-script'
    script.charset = 'utf-8'
    script.async = true
    script.src = `https://map.qq.com/api/js?v=2.exp&key=${encodeURIComponent(key)}&callback=${callbackName}`
    script.onerror = () => {
      script.remove()
      finish(new Error('腾讯地图脚本加载失败'))
    }
    window.setTimeout(() => {
      if (!settled && !getQqMaps()) {
        finish(new Error('腾讯地图 SDK 初始化超时'))
      }
    }, 15000)
    document.head.appendChild(script)
  })

  return qqMapScriptPromise
}

async function ensureQqMapReady() {
  const res = await mapConfigApi()
  const cfg = unwrapData(res) || {}
  const key = String(cfg.tencentJsKey || cfg.tencent_js_key || '').trim()
  await loadQqMapScript(key)
}

function canUseGeolocation() {
  if (typeof window === 'undefined' || !navigator.geolocation) return false
  if (window.isSecureContext) return true
  const host = window.location.hostname
  return host === 'localhost' || host === '127.0.0.1' || host === '[::1]'
}

function toNumber(value) {
  if (value === null || value === undefined || value === '') return null
  const num = Number(value)
  return Number.isFinite(num) ? num : null
}

function unwrapData(res) {
  return res?.data ?? res?.result ?? res
}

function formatAddressFromVo(vo) {
  if (!vo) return ''
  if (vo.address) return String(vo.address).trim()
  return [vo.province, vo.city, vo.district, vo.town, vo.road].filter(Boolean).join('')
}

function emitSelection(address, lat, lng) {
  emit('update:modelValue', address || '')
  emit('update:longitude', lng)
  emit('update:latitude', lat)
}

async function waitForMapReady(maxMs = 5000) {
  const start = Date.now()
  while (!disposed && Date.now() - start < maxMs) {
    if (getQqMaps() && mapEl.value) return true
    await new Promise((resolve) => setTimeout(resolve, 80))
  }
  return Boolean(getQqMaps() && mapEl.value)
}

function triggerMapResize() {
  const qqMaps = getQqMaps()
  if (!map || !qqMaps) return
  qqMaps.event.trigger(map, 'resize')
  const lat = pendingLat.value ?? DEFAULT_CENTER.lat
  const lng = pendingLng.value ?? DEFAULT_CENTER.lng
  map.panTo(new qqMaps.LatLng(lat, lng))
}

function initMap() {
  const qqMaps = getQqMaps()
  if (!qqMaps || !mapEl.value || map) return false

  const startLat = pendingLat.value ?? DEFAULT_CENTER.lat
  const startLng = pendingLng.value ?? DEFAULT_CENTER.lng
  const center = new qqMaps.LatLng(startLat, startLng)
  map = new qqMaps.Map(mapEl.value, {
    center,
    zoom: 16,
    mapTypeControl: false,
    panControl: false,
    zoomControl: true,
  })

  window.setTimeout(() => {
    if (!disposed) triggerMapResize()
  }, 120)

  clickListener = qqMaps.event.addListener(map, 'click', (event) => {
    if (!event?.latLng) return
    const lat = event.latLng.getLat()
    const lng = event.latLng.getLng()
    setMarker(event.latLng)
    resolveByLatLng(lat, lng, true)
  })

  if (typeof ResizeObserver !== 'undefined' && mapEl.value) {
    resizeObserver = new ResizeObserver(() => {
      if (resizeTimer) window.clearTimeout(resizeTimer)
      resizeTimer = window.setTimeout(() => {
        if (!disposed) triggerMapResize()
      }, 80)
    })
    resizeObserver.observe(mapEl.value)
  }

  return true
}

function destroyMap() {
  disposed = true
  if (resizeObserver) {
    resizeObserver.disconnect()
    resizeObserver = null
  }
  if (resizeTimer) {
    window.clearTimeout(resizeTimer)
    resizeTimer = null
  }
  const qqMaps = getQqMaps()
  if (qqMaps && clickListener) {
    qqMaps.event.removeListener(clickListener)
  }
  clickListener = null
  marker = null
  map = null
}

function setMarker(latLng) {
  const qqMaps = getQqMaps()
  if (!qqMaps || !map || !latLng) return
  if (marker) {
    marker.setPosition(latLng)
  } else {
    marker = new qqMaps.Marker({
      map,
      position: latLng,
    })
  }
}

function setPending(address, lat, lng, moveMap = false, shouldEmit = false) {
  const qqMaps = getQqMaps()
  pendingAddress.value = address || ''
  pendingLat.value = lat
  pendingLng.value = lng
  if (qqMaps && lat != null && lng != null) {
    const latLng = new qqMaps.LatLng(lat, lng)
    setMarker(latLng)
    if (moveMap && map) {
      map.panTo(latLng)
      map.setZoom(16)
    }
  }
  if (shouldEmit && address && lat != null && lng != null) {
    emitSelection(address, lat, lng)
  }
}

function fallbackDefaultCenter() {
  const qqMaps = getQqMaps()
  locateHint.value = '可搜索地点，或直接点击地图选点'
  if (map && qqMaps) {
    map.panTo(new qqMaps.LatLng(DEFAULT_CENTER.lat, DEFAULT_CENTER.lng))
  }
}

/** 经纬度 → 地址（后端腾讯逆地理编码） */
async function resolveByLatLng(lat, lng, shouldEmit = true) {
  locating.value = true
  locateHint.value = '正在解析地址…'
  try {
    const res = await reverseGeocodeApi(String(lat), String(lng))
    if (disposed) return
    const vo = unwrapData(res)
    const address = formatAddressFromVo(vo)
    if (!address) {
      locateHint.value = '未能解析该位置，请搜索或点击地图选点'
      return
    }
    if (vo?.city) lastCityName = vo.city
    setPending(address, toNumber(vo?.lat) ?? lat, toNumber(vo?.lng) ?? lng, true, shouldEmit)
    locateHint.value = '已定位，可搜索或点击地图修改'
  } catch {
    if (!disposed) {
      locateHint.value = '地址解析失败，请搜索或点击地图选点'
    }
  } finally {
    if (!disposed) locating.value = false
  }
}

/** IP 城市定位（后端） */
async function locateByIp() {
  locating.value = true
  locateHint.value = '正在定位当前位置…'
  try {
    const res = await ipLocationApi()
    if (disposed) return
    const vo = unwrapData(res)
    const lat = toNumber(vo?.lat)
    const lng = toNumber(vo?.lng)
    if (lat == null || lng == null) {
      fallbackDefaultCenter()
      return
    }
    if (vo?.city) lastCityName = vo.city
    const roughAddress = formatAddressFromVo(vo)
    setPending(roughAddress, lat, lng, true, false)
    await resolveByLatLng(lat, lng, true)
  } catch {
    if (!disposed) fallbackDefaultCenter()
  } finally {
    if (!disposed) locating.value = false
  }
}

function locateByBrowser() {
  locating.value = true
  locateHint.value = '正在获取当前位置…'
  navigator.geolocation.getCurrentPosition(
    async (pos) => {
      if (disposed) {
        locating.value = false
        return
      }
      const lat = pos.coords.latitude
      const lng = pos.coords.longitude
      setPending(pendingAddress.value || '', lat, lng, true, false)
      await resolveByLatLng(lat, lng, true)
    },
    async () => {
      if (disposed) {
        locating.value = false
        return
      }
      // 浏览器定位失败：改走后端 IP 定位，不弹错
      await locateByIp()
    },
    { enableHighAccuracy: true, timeout: 10000, maximumAge: 60000 },
  )
}

/** 一进来 / 点击定位：优先浏览器定位，否则后端 IP 定位 */
function locateCurrent() {
  if (!map) {
    locateHint.value = '地图加载中，请稍候再试'
    return
  }
  if (canUseGeolocation()) {
    locateByBrowser()
    return
  }
  locateByIp()
}

function selectPoi(item) {
  if (!item) return
  setPending(item.address, item.lat, item.lng, true, true)
  locateHint.value = '已选中搜索结果，可继续点选或搜索'
}

async function handleSearch() {
  const text = keyword.value.trim()
  if (!text) {
    locateHint.value = '请输入搜索关键词'
    return
  }
  searching.value = true
  searchResults.value = []
  locateHint.value = '搜索中…'
  try {
    const params = { keyword: text }
    if (pendingLat.value != null && pendingLng.value != null) {
      params.lat = String(pendingLat.value)
      params.lng = String(pendingLng.value)
    }
    if (lastCityName) {
      params.region = lastCityName
    }
    const res = await searchPlaceApi(params)
    if (disposed) return
    const list = unwrapData(res)
    const rows = Array.isArray(list) ? list : []
    searchResults.value = rows
      .map((item) => {
        const lat = toNumber(item?.lat)
        const lng = toNumber(item?.lng)
        if (lat == null || lng == null) return null
        return {
          name: item.name || item.address || '',
          address: item.address || item.name || '',
          lat,
          lng,
        }
      })
      .filter((item) => item && item.address)

    if (!searchResults.value.length) {
      locateHint.value = '未找到相关地点，可直接点击地图选点'
      return
    }
    const first = searchResults.value[0]
    setPending(first.address, first.lat, first.lng, true, true)
    locateHint.value = '已选中搜索结果，可继续点选或搜索'
  } catch {
    if (!disposed) {
      locateHint.value = '搜索暂不可用，可直接点击地图选点'
    }
  } finally {
    if (!disposed) searching.value = false
  }
}

async function geocodeAddress(address) {
  locating.value = true
  locateHint.value = '正在解析已有地址…'
  try {
    const res = await geocodeApi(address)
    if (disposed) return
    const vo = unwrapData(res)
    const lat = toNumber(vo?.lat)
    const lng = toNumber(vo?.lng)
    const text = formatAddressFromVo(vo) || address
    if (lat == null || lng == null) {
      locateHint.value = '未能解析该地址，请搜索或点击地图选点'
      return
    }
    if (vo?.city) lastCityName = vo.city
    setPending(text, lat, lng, true, true)
    locateHint.value = '已加载学校地址，可搜索或点击地图修改'
  } catch {
    if (!disposed) {
      locateHint.value = '地址解析失败，请搜索或点击地图选点'
    }
  } finally {
    if (!disposed) locating.value = false
  }
}

async function bootstrap() {
  pendingAddress.value = props.modelValue || ''
  pendingLat.value = toNumber(props.latitude)
  pendingLng.value = toNumber(props.longitude)
  keyword.value = ''
  searchResults.value = []
  locateHint.value = '可搜索地点，或直接点击地图选点'

  try {
    locateHint.value = '地图加载中…'
    await ensureQqMapReady()
  } catch (err) {
    if (!disposed) {
      const msg = err?.message || ''
      locateHint.value = msg.includes('未配置')
        ? '未配置腾讯地图 JS Key，请在系统配置中设置 map_tencent_js_key'
        : (msg || '地图加载失败，请刷新后重试')
    }
    return
  }
  if (disposed) return

  const ready = await waitForMapReady()
  if (!ready || disposed) {
    locateHint.value = '地图服务未加载，请刷新页面重试'
    return
  }

  await nextTick()
  await new Promise((resolve) => setTimeout(resolve, 220))
  if (disposed) return

  try {
    if (!initMap()) {
      locateHint.value = '地图初始化失败，请关闭后重试'
      return
    }
  } catch {
    if (!disposed) locateHint.value = '地图初始化失败，请关闭后重试'
    return
  }

  const hasCoords = pendingLat.value != null && pendingLng.value != null
  if (hasCoords) {
    setPending(pendingAddress.value || props.modelValue || '', pendingLat.value, pendingLng.value, true, false)
    if (!pendingAddress.value) {
      await resolveByLatLng(pendingLat.value, pendingLng.value, true)
    } else {
      locateHint.value = '已加载学校地址，可搜索或点击地图修改'
    }
    return
  }

  if (props.modelValue) {
    await geocodeAddress(props.modelValue)
    return
  }

  locateCurrent()
}

onMounted(() => {
  disposed = false
  bootstrap()
})

onUnmounted(() => {
  destroyMap()
})
</script>

<style scoped>
.map-address-picker {
  width: 100%;
}

.map-picker-toolbar {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}

.map-picker-toolbar :deep(.el-input) {
  flex: 1;
}

.map-picker-locate {
  flex-shrink: 0;
}

.map-picker-body {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 220px;
  gap: 12px;
  height: 360px;
}

.map-picker-map {
  width: 100%;
  height: 100%;
  border-radius: 12px;
  overflow: hidden;
  border: 1px solid var(--el-border-color-light);
  background: #f5f7fa;
}

.map-picker-side {
  display: flex;
  flex-direction: column;
  gap: 8px;
  overflow: auto;
  padding: 4px;
  border: 1px solid var(--el-border-color-light);
  border-radius: 12px;
  background: var(--el-fill-color-blank);
}

.map-picker-side-title {
  padding: 4px 6px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.map-picker-empty {
  padding: 16px 10px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
  line-height: 1.5;
}

.map-picker-result {
  display: flex;
  flex-direction: column;
  gap: 4px;
  width: 100%;
  padding: 10px;
  border: 1px solid transparent;
  border-radius: 10px;
  background: transparent;
  text-align: left;
  cursor: pointer;
}

.map-picker-result:hover,
.map-picker-result.active {
  border-color: var(--el-color-primary-light-5);
  background: var(--el-color-primary-light-9);
}

.map-picker-result strong {
  color: var(--el-text-color-primary);
  font-size: 13px;
  font-weight: 600;
}

.map-picker-result span {
  color: var(--el-text-color-secondary);
  font-size: 12px;
  line-height: 1.4;
  word-break: break-all;
}

.map-picker-selected {
  margin-top: 12px;
  padding: 10px 12px;
  border-radius: 10px;
  background: var(--el-fill-color-light);
  color: var(--el-text-color-regular);
  font-size: 13px;
  word-break: break-all;
}

.map-picker-coords {
  margin-top: 4px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}
</style>
