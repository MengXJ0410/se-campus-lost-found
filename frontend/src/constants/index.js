export const POST_TYPES = [
  { value: 'LOST', label: '寻物启事', short: '寻物', tone: 'lost' },
  { value: 'FOUND', label: '失物招领', short: '招领', tone: 'found' }
]

export const POST_TYPE_MAP = Object.fromEntries(POST_TYPES.map((item) => [item.value, item]))

export const POST_STATUS = {
  PENDING_REVIEW: { label: '待审核', tone: 'pending' },
  PUBLISHED: { label: '公示中', tone: 'published' },
  RESERVED: { label: '交接中', tone: 'reserved' },
  COMPLETED: { label: '已完成', tone: 'completed' },
  REJECTED: { label: '审核驳回', tone: 'rejected' },
  OFF_SHELF: { label: '已下架', tone: 'offshelf' }
}

export const CLAIM_STATUS = {
  PENDING: { label: '待审核', tone: 'pending' },
  APPROVED: { label: '待交接', tone: 'approved' },
  REJECTED: { label: '已驳回', tone: 'rejected' },
  CANCELLED: { label: '已撤销', tone: 'cancelled' },
  COMPLETED: { label: '已完成', tone: 'completed' }
}

export const NOTIFICATION_TYPE_MAP = {
  CLAIM_SUBMITTED: { label: '认领申请', tone: 'info' },
  CLAIM_APPROVED: { label: '认领通过', tone: 'success' },
  CLAIM_REJECTED: { label: '认领驳回', tone: 'rejected' },
  CLAIM_CANCELLED: { label: '认领撤销', tone: 'muted' },
  HANDOVER_COMPLETED: { label: '交接完成', tone: 'completed' },
  POST_APPROVED: { label: '审核通过', tone: 'info' },
  POST_REJECTED: { label: '审核驳回', tone: 'rejected' },
  POST_OFF_SHELF: { label: '违规下架', tone: 'rejected' },
  POST_CLOSED: { label: '信息关闭', tone: 'muted' }
}

export const DEFAULT_POST_IMAGE = '/seed/default.svg'
