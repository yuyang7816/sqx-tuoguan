import { get, resolveBusinessResponse } from '@/api/http'

export const hostingDashboardApi = {
  summary: 'dashboard/summary',
  userAnalysis: 'dashboard/user-analysis',
  schoolAnalysis: 'dashboard/school-analysis',
  paymentAnalysis: 'dashboard/payment-analysis',
  orderGrowth: 'dashboard/order-growth',
  userGrowth: 'dashboard/user-growth',
  operationOverview: 'dashboard/operation-overview',
  businessOverview: 'dashboard/business-overview',
  trendOverview: 'dashboard/trend-overview',
  billStatusDistribution: 'dashboard/bill-status-distribution',
}

export function getHostingDashboardSummary() {
  return get(hostingDashboardApi.summary).then(resolveBusinessResponse)
}

export function getHostingUserAnalysis(params = {}) {
  return get(hostingDashboardApi.userAnalysis, params).then(resolveBusinessResponse)
}

export function getHostingSchoolAnalysis(params = {}) {
  return get(hostingDashboardApi.schoolAnalysis, params).then(resolveBusinessResponse)
}

export function getHostingPaymentAnalysis(params = {}) {
  return get(hostingDashboardApi.paymentAnalysis, params).then(resolveBusinessResponse)
}

export function getHostingOrderGrowth() {
  return get(hostingDashboardApi.orderGrowth).then(resolveBusinessResponse)
}

export function getHostingUserGrowth() {
  return get(hostingDashboardApi.userGrowth).then(resolveBusinessResponse)
}

export function getHostingOperationOverview(params = {}) {
  return get(hostingDashboardApi.operationOverview, params).then(resolveBusinessResponse)
}

export function getHostingBusinessOverview(params = {}) {
  return get(hostingDashboardApi.businessOverview, params).then(resolveBusinessResponse)
}

export function getHostingTrendOverview(params = {}) {
  return get(hostingDashboardApi.trendOverview, params).then(resolveBusinessResponse)
}

export function getHostingBillStatusDistribution() {
  return get(hostingDashboardApi.billStatusDistribution).then(resolveBusinessResponse)
}
