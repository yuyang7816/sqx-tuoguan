import { get, post, resolveBusinessResponse } from '@/api/http'

/** 将后端 sys_dict 字段映射为管理端表格字段 */
function normalizeDictRow(item = {}) {
  return {
    id: item.id,
    name: item.name || '',
    type: item.type || '',
    value: item.value || '',
    label: item.code || item.label || item.value || '',
    sort: Number(item.orderNum ?? item.sort ?? 0),
    status: Number(item.delFlag) === 1 ? 'disabled' : 'enabled',
    remark: item.remark || '',
  }
}

function toDictPayload(data = {}) {
  return {
    id: data.id,
    name: data.name,
    type: data.type,
    code: data.label || data.code || data.value,
    value: data.value,
    orderNum: Number(data.sort || data.orderNum || 1),
    remark: data.remark || '',
  }
}

export const dictApi = {
  page: 'sys/dict/list',
  create: 'sys/dict/save',
  update: 'sys/dict/update',
  delete: 'sys/dict/delete',
}

/** 字典分页列表 */
export function getDictPage(params = {}) {
  const query = {
    page: params.pageNum || params.page || 1,
    limit: params.pageSize || params.limit || 10,
    name: params.keyword || '',
    type: params.type || '',
  }
  return get(dictApi.page, query)
    .then(resolveBusinessResponse)
    .then((data) => {
      const page = data?.page || data || {}
      const list = (page.list || page.records || []).map(normalizeDictRow)
      return {
        list,
        total: Number(page.totalCount || page.total || list.length),
      }
    })
}

export function createDictApi(data) {
  return post(dictApi.create, toDictPayload(data)).then(resolveBusinessResponse)
}

export function updateDictApi(id, data) {
  return post(dictApi.update, toDictPayload({ ...data, id: id || data.id })).then(resolveBusinessResponse)
}

export function deleteDictApi(id) {
  return post(dictApi.delete, [id]).then(resolveBusinessResponse)
}
