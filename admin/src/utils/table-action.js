/**
 * 列表操作按钮类型映射（仅 UI，不改业务语义）
 */
const DANGER_ACTIONS = new Set([
  'delete',
  '删除',
  '移除用户',
  '注销用户',
  '驳回',
  '取消签到',
  '拒绝',
])

const SUCCESS_ACTIONS = new Set([
  '通过',
  '签到',
  '同意',
  '启用',
])

const WARNING_ACTIONS = new Set([
  '请假',
  '退款',
  '修改状态',
  '修改优惠金额',
  '部分退款',
  '退全款',
  '重置密码',
])

const INFO_ACTIONS = new Set([
  '查看',
  '作业详情',
  '聊天详情',
  '用户详情',
  '选择',
])

const PRIMARY_ACTIONS = new Set([
  'edit',
  '编辑',
  '修改',
  '新增',
])

export function resolveActionButtonType(action) {
  const key = String(action || '').trim()
  if (DANGER_ACTIONS.has(key)) return 'danger'
  if (SUCCESS_ACTIONS.has(key)) return 'success'
  if (WARNING_ACTIONS.has(key)) return 'warning'
  if (INFO_ACTIONS.has(key)) return 'info'
  if (PRIMARY_ACTIONS.has(key)) return 'primary'
  // 业务子入口（作业管理、学员列表等）用品牌主色
  return 'primary'
}

export function formatActionLabel(action) {
  if (action === 'edit') return '编辑'
  if (action === 'delete') return '删除'
  return String(action || '')
}

/** 操作列宽度：按按钮数量估算 */
export function resolveActionColumnWidth(actions = [], min = 168, per = 76, max = 420) {
  const count = Array.isArray(actions) ? actions.length : 0
  if (count <= 0) return min
  return Math.min(max, Math.max(min, count * per))
}
