import { post, resolveBusinessResponse } from '@/api/http'

const hostingPaymentApi = {
  firstEntry: 'admin/hosting/payment/first-entry',
  renewEntry: 'admin/hosting/payment/renew-entry',
}

export function recordFirstPaymentApi(data) {
  return post(hostingPaymentApi.firstEntry, data).then(resolveBusinessResponse)
}

export function recordRenewPaymentApi(data) {
  return post(hostingPaymentApi.renewEntry, data).then(resolveBusinessResponse)
}
