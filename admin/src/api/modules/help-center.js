import { post, resolveBusinessResponse } from '@/api/http'

export const helpCenterApi = {
  categoryPage: 'admin/helpCategory/page',
  categorySave: 'admin/helpCategory/save',
  categoryUpdate: 'admin/helpCategory/update',
  categoryDelete: 'admin/helpCategory/delete',
  articlePage: 'admin/helpArticle/page',
  articleSave: 'admin/helpArticle/save',
  articleUpdate: 'admin/helpArticle/update',
  articleDelete: 'admin/helpArticle/delete',
  uploadImage: 'file/upload',
}

function normalizeMybatisPage(data) {
  return {
    list: data?.records || data?.list || [],
    total: Number(data?.total || data?.totalCount || 0),
  }
}

export function getHelpClassifyPage(params = {}) {
  const payload = {
    page: params.page || 1,
    limit: params.limit || 100,
    clientType: params.clientType ?? 1,
  }
  const name = (params.name || params.helpClassifyName || '').trim()
  if (name) {
    payload.name = name
  }
  return post(helpCenterApi.categoryPage, payload)
    .then(resolveBusinessResponse)
    .then(normalizeMybatisPage)
}

export function createHelpClassifyApi(data = {}) {
  return post(helpCenterApi.categorySave, {
    name: (data.name || data.helpClassifyName || '').trim(),
    sort: Number(data.sort || 0),
    clientType: data.clientType ?? 1,
  }).then(resolveBusinessResponse)
}

export function updateHelpClassifyApi(data = {}) {
  return post(helpCenterApi.categoryUpdate, {
    id: data.id || data.helpClassifyId,
    name: (data.name || data.helpClassifyName || '').trim(),
    sort: Number(data.sort || 0),
    clientType: data.clientType ?? 1,
  }).then(resolveBusinessResponse)
}

export function deleteHelpClassifyApi(id) {
  const categoryId = typeof id === 'object' ? (id.id || id.helpClassifyId) : id
  return post(helpCenterApi.categoryDelete, { id: categoryId }).then(resolveBusinessResponse)
}

export function getHelpWordPage(params = {}) {
  const page = Number(params.page || 1)
  const limit = Number(params.limit || 10)
  const categoryId = params.categoryId || params.helpClassifyId || ''
  const title = (params.title || params.helpWordTitle || '').trim()
  const hasFilter = Boolean(categoryId || title)

  const request = hasFilter
    ? post(helpCenterApi.articlePage, { page: 1, limit: 500 })
    : post(helpCenterApi.articlePage, { page, limit })

  return request
    .then(resolveBusinessResponse)
    .then(normalizeMybatisPage)
    .then((data) => {
      if (!hasFilter) {
        return data
      }
      let list = data.list || []
      if (categoryId) {
        list = list.filter((item) => String(item.categoryId) === String(categoryId))
      }
      if (title) {
        list = list.filter((item) => String(item.title || '').includes(title))
      }
      const start = (page - 1) * limit
      return {
        list: list.slice(start, start + limit),
        total: list.length,
      }
    })
}

export function createHelpWordApi(data = {}) {
  return post(helpCenterApi.articleSave, {
    categoryId: data.categoryId || data.helpClassifyId,
    title: (data.title || data.helpWordTitle || '').trim(),
    content: data.content || data.helpWordContent || '',
    sort: Number(data.sort || 0),
  }).then(resolveBusinessResponse)
}

export function updateHelpWordApi(data = {}) {
  return post(helpCenterApi.articleUpdate, {
    id: data.id || data.helpWordId,
    categoryId: data.categoryId || data.helpClassifyId,
    title: (data.title || data.helpWordTitle || '').trim(),
    content: data.content || data.helpWordContent || '',
    sort: Number(data.sort || 0),
  }).then(resolveBusinessResponse)
}

export function deleteHelpWordApi(id) {
  const articleId = typeof id === 'object' ? (id.id || id.helpWordId) : id
  return post(helpCenterApi.articleDelete, { id: articleId }).then(resolveBusinessResponse)
}

export function uploadHelpEditorImageApi(file) {
  const formData = new FormData()
  formData.append('file', file)
  return post(helpCenterApi.uploadImage, formData).then(resolveBusinessResponse)
}
