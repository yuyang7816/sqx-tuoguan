import { get, post, resolveBusinessResponse } from '@/api/http'

export const eduBusinessApi = {
  page: 'admin/hosting/edu/page',
  save: 'admin/hosting/edu/save',
  update: 'admin/hosting/edu/update',
  delete: 'admin/hosting/edu/delete',
  info: 'admin/hosting/edu/info',
}

export const childModuleMap = {
  年级管理: 'grades',
  班级管理: 'classes',
  服务管理: 'services',
  服务合约: 'services',
  订单管理: 'orders',
  教师管理: 'teachers',
  消息通知: 'notices',
  餐品管理: 'meals',
  任课班级: 'classes',
  在托学生: 'students',
  学员管理: 'students',
  孩子列表: 'children',
  缴费记录: 'payments',
  作业管理: 'homework',
  考勤明细: 'attendance',
  已提交学员: 'submitted',
  未提交学员: 'pending',
  学员列表: 'students',
}

function buildPagePayload(module, filters = {}, pagination = {}, extra = {}) {
  const payload = {
    module,
    page: pagination.page || 1,
    limit: pagination.limit || 10,
    ...extra,
  }

  Object.entries(filters || {}).forEach(([key, value]) => {
    if (value === '' || value === null || typeof value === 'undefined') {
      return
    }
    if (Array.isArray(value) && value.length === 2) {
      payload.startTime = value[0]
      payload.endTime = value[1]
      return
    }
    payload[key] = value
  })

  return payload
}

export function pageEduBusinessApi(module, filters = {}, pagination = {}, extra = {}) {
  return post(eduBusinessApi.page, buildPagePayload(module, filters, pagination, extra))
    .then(resolveBusinessResponse)
    .then((data) => ({
      list: data?.list || data?.records || [],
      total: Number(data?.total || data?.totalCount || 0),
    }))
}

export function saveEduBusinessApi(module, data, extra = {}) {
  return post(eduBusinessApi.save, { module, data, ...extra }).then(resolveBusinessResponse)
}

export function updateEduBusinessApi(module, data, extra = {}) {
  return post(eduBusinessApi.update, { module, data, ...extra }).then(resolveBusinessResponse)
}

export function deleteEduBusinessApi(module, id, extra = {}) {
  return post(eduBusinessApi.delete, { module, id, ...extra }).then(resolveBusinessResponse)
}

export function infoEduBusinessApi(module, id) {
  return post(eduBusinessApi.info, { module, id }).then(resolveBusinessResponse)
}

export function pageEduChildApi(module, childModule, parentRow, filters = {}, pagination = {}, relationFilters = []) {
  const extra = {
    childModule,
    parentId: parentRow?.id,
    schoolId: parentRow?.schoolId || parentRow?.id,
  }
  if (module === 'schools' && childModule === 'grades') {
    extra.institutionId = parentRow?.id
  }
  if (childModule === 'classes') {
    extra.gradeId = parentRow?.gradeId || parentRow?.id
  }
  if (module === 'homework') {
    extra.homeworkId = parentRow?.id
  }
  if (module === 'mistakes') {
    extra.mistakeId = parentRow?.id
  }
  if (Array.isArray(relationFilters) && relationFilters.length) {
    relationFilters.forEach((field) => {
      if (parentRow?.[field] !== undefined && parentRow?.[field] !== null) {
        extra.relationField = field
        extra.relationValue = String(parentRow[field])
      }
    })
  }
  return pageEduBusinessApi(module, filters, pagination, extra)
}
