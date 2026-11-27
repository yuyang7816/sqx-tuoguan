import { get, post, resolveBusinessResponse } from '@/api/http'

const hostingOrgApi = {
  gradeList: 'admin/hosting/org/grade/list',
  classList: 'admin/hosting/org/class/list',
  gradePage: 'admin/hosting/org/grade/page',
  classPage: 'admin/hosting/org/class/page',
}

export function getGradeListApi(params = {}) {
  return get(hostingOrgApi.gradeList, {
    institutionId: params.institutionId || undefined,
  })
    .then(resolveBusinessResponse)
    .then((data) => data?.list || data?.records || data || [])
}

export function getClassListApi(params = {}) {
  const schoolId = params.schoolId || params.institutionId || undefined
  return get(hostingOrgApi.classList, {
    schoolId,
    institutionId: schoolId,
    gradeId: params.gradeId || undefined,
  })
    .then(resolveBusinessResponse)
    .then((data) => data?.list || data?.records || data || [])
}

/** 年级分页（管理表格） */
export function getGradePageApi(params = {}) {
  return post(hostingOrgApi.gradePage, {
    page: params.page || 1,
    limit: params.limit || params.pageSize || 10,
    institutionId: params.institutionId || undefined,
    campusId: params.campusId || undefined,
    keyword: params.keyword || undefined,
  }).then(resolveBusinessResponse)
}

/** 班级分页（管理表格） */
export function getClassPageApi(params = {}) {
  return post(hostingOrgApi.classPage, {
    page: params.page || 1,
    limit: params.limit || params.pageSize || 10,
    institutionId: params.institutionId || params.schoolId || undefined,
    campusId: params.campusId || undefined,
    gradeId: params.gradeId || undefined,
    keyword: params.keyword || params.className || undefined,
    className: params.className || undefined,
  }).then(resolveBusinessResponse)
}
