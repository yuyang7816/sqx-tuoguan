import { ref } from 'vue'
import { infoEduBusinessApi, pageEduBusinessApi, pageEduChildApi } from '@/api/modules/edu-business'
import { isImageFieldKey, isImageUrl, splitImageList } from '@/utils/image'
import { showError } from '@/utils/modal'

const TEACHER_PREVIEW_FIELDS = [
  ['teacherName', '教师名称'],
  ['schoolName', '学校名称'],
  ['gradeName', '绑定年级'],
  ['className', '绑定班级'],
  ['phone', '手机号'],
  ['jobNo', '工号'],
  ['teacherType', '教师类型'],
  ['gender', '性别'],
  ['status', '状态'],
  ['avatar', '头像'],
  ['createdAt', '创建时间'],
]

const PARENT_PREVIEW_FIELDS = [
  ['parentName', '家长名称'],
  ['phone', '手机号'],
  ['points', '积分'],
  ['childrenCount', '关联孩子数'],
  ['childrenText', '孩子姓名'],
  ['avatar', '头像'],
  ['createdAt', '创建时间'],
]

const STUDENT_PREVIEW_FIELDS = [
  ['studentName', '学员名称'],
  ['schoolName', '学校名称'],
  ['gradeName', '年级'],
  ['className', '所在班级'],
  ['teacherName', '任课教师'],
  ['sex', '性别'],
  ['parentName', '家长姓名'],
  ['parentPhone', '家长手机号'],
  ['allergyHistory', '过敏史'],
  ['healthNote', '特殊禁忌'],
  ['packageName', '当前套餐'],
  ['contractExpire', '合约到期'],
  ['studentNo', '学籍号'],
  ['points', '积分'],
  ['height', '身高'],
  ['weight', '体重'],
  ['avatar', '学员头像'],
  ['status', '状态'],
  ['createdAt', '创建时间'],
]

function formatSex(value) {
  if (Number(value) === 1) return '男'
  if (Number(value) === 2) return '女'
  return value || '-'
}

function buildPreviewItem(label, value) {
  const list = splitImageList(value)
  const images = list.filter((item) => isImageUrl(item))
  const showAsImage = images.length > 0 && (isImageFieldKey(label) || images.length === list.length)
  return {
    label,
    value: value ?? '-',
    isImage: showAsImage,
    images: showAsImage ? images : [],
  }
}

function displayPreviewValue(key, value) {
  if (key === 'status' && value !== '' && value != null) {
    return Number(value) === 1 ? '启用' : '停用'
  }
  if (key === 'sex') return formatSex(value)
  if (key === 'schoolName' && (value === '' || value == null)) return '未关联机构'
  if (value === '' || value === null || typeof value === 'undefined') return '-'
  return value
}

function applyChildrenToParentDetail(detail = {}, children = []) {
  const list = Array.isArray(children) ? children : []
  detail.children = list
  detail.childrenCount = list.length
  detail.childrenText = list.map((item) => item.studentName).filter(Boolean).join('、') || '暂无'
  return detail
}

async function loadParentChildrenBrief(parentRow) {
  if (!parentRow?.id && !parentRow?.parentId) return []
  const { list } = await pageEduChildApi(
    'parents',
    'children',
    parentRow,
    {},
    { page: 1, limit: 200 },
  )
  return Array.isArray(list) ? list : []
}

export function useHostingPersonDetail() {
  const previewVisible = ref(false)
  const previewTitle = ref('')
  const previewRows = ref([])
  const previewChildren = ref([])

  function showPersonPreview(title, fields, detail = {}, children = []) {
    previewTitle.value = title
    previewRows.value = fields.map(([key, label]) => buildPreviewItem(label, displayPreviewValue(key, detail[key])))
    previewChildren.value = Array.isArray(children) ? children : []
    previewVisible.value = true
  }

  async function lookupTeacherDetail(teacher) {
    if (teacher?.id) {
      const detail = await infoEduBusinessApi('teachers', teacher.id)
      if (detail?.id || detail?.teacherName) return detail
    }
    if (!teacher?.name && !teacher?.phone && !teacher?.userId) return null
    const filters = {}
    if (teacher.name) filters.teacherName = teacher.name
    const { list } = await pageEduBusinessApi('teachers', filters, { page: 1, limit: 50 })
    return (list || []).find((item) => {
      if (teacher.userId && Number(item.userId) === Number(teacher.userId)) return true
      if (teacher.phone && item.phone && String(item.phone) === String(teacher.phone)) return true
      return teacher.name && item.teacherName === teacher.name
    }) || null
  }

  async function lookupParentDetail(parent) {
    if (parent?.id) {
      const detail = await infoEduBusinessApi('parents', parent.id)
      if (detail?.id || detail?.parentName) return detail
    }
    if (!parent?.name && !parent?.phone && !parent?.userId) return null
    const filters = {}
    if (parent.name) filters.parentName = parent.name
    const { list } = await pageEduBusinessApi('parents', filters, { page: 1, limit: 50 })
    return (list || []).find((item) => {
      if (parent.userId && Number(item.userId) === Number(parent.userId)) return true
      if (parent.phone && item.phone && String(item.phone) === String(parent.phone)) return true
      return parent.name && item.parentName === parent.name
    }) || null
  }

  async function lookupStudentDetail(student) {
    if (student?.id) {
      const detail = await infoEduBusinessApi('students', student.id)
      if (detail?.id || detail?.studentName) return detail
    }
    if (!student?.name) return null
    const { list } = await pageEduBusinessApi('students', { studentName: student.name }, { page: 1, limit: 30 })
    return (list || []).find((item) => item.studentName === student.name) || null
  }

  async function openTeacherDetail(teacher) {
    if (!teacher) return
    try {
      const detail = await lookupTeacherDetail(teacher) || {
        teacherName: teacher.name,
        phone: teacher.phone || '',
        schoolName: '',
      }
      showPersonPreview(
        `${detail.teacherName || teacher.name || '教师'} · 教师详情`,
        TEACHER_PREVIEW_FIELDS,
        detail,
      )
    } catch (error) {
      showError(error?.msg || error?.message || '获取教师详情失败')
    }
  }

  async function openParentDetail(parent) {
    if (!parent) return
    try {
      const detail = await lookupParentDetail(parent) || {
        parentName: parent.name,
        phone: parent.phone || '',
        id: parent.id || null,
        children: [],
        childrenCount: 0,
        childrenText: '暂无',
      }
      let children = Array.isArray(detail.children) ? detail.children : []
      if (!children.length && Array.isArray(parent.children) && parent.children.length) {
        children = parent.children
      }
      if (!children.length) {
        try {
          children = await loadParentChildrenBrief({
            id: detail.id || parent.id,
            parentId: detail.parentId || parent.id,
            parentName: detail.parentName || parent.name,
            phone: detail.phone || parent.phone,
          })
        } catch (_) {
          children = []
        }
      }
      applyChildrenToParentDetail(detail, children)
      showPersonPreview(
        `${detail.parentName || parent.name || '家长'} · 家长详情`,
        PARENT_PREVIEW_FIELDS,
        detail,
        children,
      )
    } catch (error) {
      showError(error?.msg || error?.message || '获取家长详情失败')
    }
  }

  async function openStudentDetail(student) {
    if (!student) return
    try {
      const detail = await lookupStudentDetail(student) || {
        studentName: student.name,
      }
      showPersonPreview(
        `${detail.studentName || student.name || '学员'} · 学员详情`,
        STUDENT_PREVIEW_FIELDS,
        detail,
      )
    } catch (error) {
      showError(error?.msg || error?.message || '获取学员详情失败')
    }
  }

  /** 消息中心等：按档案 id / userId / roleType 打开家长或教师详情 */
  async function openHostingUserDetail(payload = {}) {
    const {
      userId,
      roleType,
      userName,
      phone,
      parentId,
      teacherId,
    } = payload
    if (!userId && !parentId && !teacherId && !userName) return

    const preferTeacher = Number(roleType) === 2 || !!teacherId
    if (preferTeacher) {
      await openTeacherDetail({
        id: teacherId || null,
        userId,
        name: userName || '',
        phone: phone || '',
      })
      return
    }

    // 未明确角色时：有教师档案优先教师，否则家长
    if (!roleType && teacherId && !parentId) {
      await openTeacherDetail({ id: teacherId, userId, name: userName || '', phone: phone || '' })
      return
    }

    await openParentDetail({
      id: parentId || null,
      userId,
      name: userName || '',
      phone: phone || '',
    })
  }

  return {
    previewVisible,
    previewTitle,
    previewRows,
    previewChildren,
    openTeacherDetail,
    openParentDetail,
    openStudentDetail,
    openHostingUserDetail,
  }
}
