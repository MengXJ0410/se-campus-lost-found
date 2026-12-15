export const TRAIN_TYPES = [
  { value: 'HIGH_SPEED', label: '高铁', short: 'G' },
  { value: 'INTERCITY', label: '城际', short: 'C' },
  { value: 'BULLET', label: '动车', short: 'D' },
  { value: 'DIRECT', label: '直达', short: 'Z' },
  { value: 'EXPRESS', label: '特快', short: 'T' },
  { value: 'FAST', label: '快速', short: 'K' }
]

export const TRAIN_TYPE_MAP = Object.fromEntries(TRAIN_TYPES.map((item) => [item.value, item]))

export const SEAT_TYPES = [
  { value: 'BUSINESS_CLASS', label: '商务座' },
  { value: 'FIRST_CLASS', label: '一等座' },
  { value: 'SECOND_CLASS', label: '二等座' },
  { value: 'SOFT_SLEEPER', label: '软卧' },
  { value: 'HARD_SLEEPER', label: '硬卧' },
  { value: 'HARD_SEAT', label: '硬座' }
]

export const SEAT_TYPE_MAP = Object.fromEntries(SEAT_TYPES.map((item) => [item.value, item]))

export const ORDER_STATUS = {
  PENDING_PAYMENT: { label: '待支付', tone: 'pending' },
  PAID: { label: '已支付', tone: 'paid' },
  CANCELLED: { label: '已取消', tone: 'cancelled' },
  REFUNDED: { label: '已退票', tone: 'refunded' }
}

export const SCHEDULE_STATUS = {
  OPEN: { label: '售票中', tone: 'success' },
  SUSPENDED: { label: '停售', tone: 'warning' },
  CANCELLED: { label: '停运', tone: 'muted' }
}

export const PAYMENT_METHODS = [
  { value: 'ALIPAY', label: '支付宝', desc: '模拟支付宝付款', mark: '支', color: '#1677ff' },
  { value: 'WECHAT', label: '微信支付', desc: '模拟微信支付', mark: '微', color: '#07c160' },
  { value: 'BANK_CARD', label: '银行卡', desc: '模拟储蓄卡快捷支付', mark: '卡', color: '#6b5ce7' }
]

export const PAYMENT_METHOD_MAP = Object.fromEntries(PAYMENT_METHODS.map((item) => [item.value, item]))

export const REFUND_POLICY = [
  { label: '距发车 48 小时以上', rate: '5%' },
  { label: '距发车 24–48 小时', rate: '10%' },
  { label: '距发车 2–24 小时', rate: '20%' },
  { label: '距发车不足 2 小时或已发车', rate: '不可退票' }
]
