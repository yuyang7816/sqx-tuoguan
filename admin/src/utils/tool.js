export function getUUID() {
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const random = (Math.random() * 16) | 0
    const value = c === 'x' ? random : (random & 0x3) | 0x8
    return value.toString(16)
  })
}

export function getApiBaseUrl() {
  const baseUrl = import.meta.env.VITE_API_BASE_URL || 'https://tgadmin.xianmaxiong.com/sqx_fast/'
  // const baseUrl = import.meta.env.VITE_API_BASE_URL || 'http://192.168.0.127:9135/sqx_fast/'
  return baseUrl.endsWith('/') ? baseUrl : `${baseUrl}/`
}

export function getCaptchaUrl(uuid) {
  return `${getApiBaseUrl()}captcha.jpg?uuid=${uuid}`
}

export function isAuth(key) {
  return JSON.parse(window.sessionStorage.getItem('permissions') || '[]').indexOf(key) !== -1 || false
}

export function setPermissions(permissions = []) {
  window.sessionStorage.setItem('permissions', JSON.stringify(permissions))
}

export function clearPermissions() {
  window.sessionStorage.removeItem('permissions')
}

export function clearAuthCache() {
  window.sessionStorage.removeItem('admin-auth')
  clearPermissions()
}

const routePathMap = {
  home: '/dashboard',
  orderCenter: '/orders',
  firstPayment: '/first-payment',
  renewPayment: '/renew-payment',
  financeList: '/finance',
  schoolManagement: '/schools',
  TeacherManagement: '/teachers',
  classManagement: '/classes',
  gradeManagement: '/grades',
  StudentManagement: '/students',
  ParentalControl: '/parents',
  studentAttendance: '/attendance',
  TransferRecord: '/transfer-records',
  HomeworkManagement: '/homework',
  mistakeNotebook: '/mistake-notebook',
  mistakeBatchImport: '/mistake-notebook/batch-import',
  leaveManagement: '/leaves',
  LeaveManagement: '/leaves',
  ConfigurationManagement: '/configs',
  ServiceManagement: '/services',
  merchantList: '/merchants',
  merchantEnter: '/merchants/applications',
  devices: '/merchants/devices',
  localityJlfw: '/coaches/services',
  dispatchMission: '/coaches/orders',
  musicActivity: '/music/categories',
  musicLibrary: '/music/library',
  musicPlay: '/music/plays',
  aboutTheBall: '/about-the-ball',
  displayCabinet: '/cabinets/display',
  commodity: '/cabinets/goods',
  orderCenterCommodity: '/cabinets/orders',
  userList: '/users',
  autonym: '/users/certifications',
  userCertification: '/users/certifications',
  integral: '/users/integrals',
  integralDetails: '/users/integrals',
  points: '/users/integrals',
  chatRecord: '/users/chats',
  transferGift: '/users/transfers',
  message: '/users/messages',
  messageList: '/users/messages',
  messageZx: '/users/cancellations',
  bannerList: '/content/decorations',
  memberDetails: '/members/cards',
  IntegralGoods: '/members/recharges',
  exchangeList: '/members/exchange-records',
  memberDetailsVip: '/members/period-cards',
  vipPrivilegeVip: '/members/privileges',
  couponPoints: '/coupon-points',
  coupon: '/coupons/maker',
  couponissue: '/coupons/issues',
  couponuser: '/coupons/users',
  timedGiftCoupon: '/coupons/activities',
  couponFk: '/coupons/card-manager',
  couponTg: '/coupons/verify',
  paihang: '/rankings/open',
  xiaofei: '/rankings/consume',
  loveRecord: '/rankings/love-wallet',
  materialsList: '/content/help-center',
  help: '/content/help-center',
  citys: '/content/cities',
  city: '/content/cities',
  app: '/system/upgrades',
  appinfo: '/system/upgrades',
  allocationList: '/system/configs',
  common: '/system/configs',
  'sys/user': '/system/admins',
  'sys/role': '/system/roles',
  'sys/menu': '/system/menus',
}

export function mapMenuUrlToPath(url) {
  return routePathMap[url] || ''
}

export function buildMissingPagePath(menuUrl = '', title = '') {
  const query = new URLSearchParams({
    menuUrl,
    title,
  })
  return `/404?${query.toString()}`
}

export function normalizeMenuTree(menuList = []) {
  return menuList
    .map((item) => ({
      id: item.menuId,
      title: item.name,
      icon: item.icon,
      type: item.type,
      perms: item.perms || '',
      path: item.type === 1 ? mapMenuUrlToPath(item.url) || buildMissingPagePath(item.url, item.name) : '',
      children: normalizeMenuTree(item.list || []),
    }))
    .filter((item) => item.type !== 2)
    .filter((item) => item.path !== '/users/integrals' && item.title !== '积分明细')
}
