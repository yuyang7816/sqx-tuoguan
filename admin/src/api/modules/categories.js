import { post, resolveBusinessResponse } from '@/api/http'
import { getHelpClassifyPage } from '@/api/modules/help-center'

export const categoryApi = {
  page: 'admin/helpCategory/page',
  create: 'admin/helpCategory/save',
  update: 'admin/helpCategory/update',
  delete: 'admin/helpCategory/delete',
}

function normalizeCategoryRow(item = {}) {
  return {
    id: item.id || item.helpClassifyId || '',
    name: item.name || item.classifyName || '',
    type: item.type || 'help',
    sort: Number(item.sort ?? 0),
    status: Number(item.status) === 0 ? 'disabled' : 'enabled',
    remark: item.remark || item.description || '',
  }
}

/** 帮助分类分页（内容分类） */
export function getCategoryPage(params = {}) {
  return getHelpClassifyPage({
    page: params.pageNum || params.page || 1,
    limit: params.pageSize || params.limit || 10,
    name: params.keyword || '',
  }).then((data) => ({
    list: (data?.list || []).map(normalizeCategoryRow),
    total: Number(data?.total || 0),
  }))
}

export function createCategoryApi(data) {
  return post(categoryApi.create, {
    name: data.name,
    sort: data.sort || 1,
    status: data.status === 'disabled' ? 0 : 1,
    remark: data.remark || '',
  }).then(resolveBusinessResponse)
}

export function updateCategoryApi(id, data) {
  return post(categoryApi.update, {
    id: id || data.id,
    name: data.name,
    sort: data.sort || 1,
    status: data.status === 'disabled' ? 0 : 1,
    remark: data.remark || '',
  }).then(resolveBusinessResponse)
}

export function deleteCategoryApi(id) {
  return post(categoryApi.delete, { id }).then(resolveBusinessResponse)
}
