import http from './http'

const clean = (params = {}) =>
  Object.fromEntries(
    Object.entries(params).filter(([, value]) => value !== '' && value !== null && value !== undefined)
  )

export const authApi = {
  login: (data) => http.post('/auth/login', data, { skipAuthHandler: true }),
  register: (data) => http.post('/auth/register', data, { skipAuthHandler: true })
}

export const userApi = {
  getProfile: () => http.get('/users/me'),
  updateProfile: (data) => http.put('/users/me', data),
  changePassword: (data) => http.put('/users/me/password', data)
}

export const stationApi = {
  listEnabled: () => http.get('/stations')
}

export const ticketApi = {
  search: (params) => http.get('/tickets/search', { params: clean(params) }),
  detail: (scheduleId) => http.get(`/tickets/schedules/${scheduleId}`)
}

export const orderApi = {
  create: (data) => http.post('/orders', data),
  list: (params) => http.get('/orders', { params: clean(params) }),
  detail: (orderId) => http.get(`/orders/${orderId}`),
  pay: (orderId, data) => http.post(`/orders/${orderId}/pay`, data),
  cancel: (orderId) => http.post(`/orders/${orderId}/cancel`),
  refundPreview: (orderId) => http.get(`/orders/${orderId}/refund-preview`),
  refund: (orderId, data) => http.post(`/orders/${orderId}/refund`, data)
}

export const adminApi = {
  dashboard: () => http.get('/admin/dashboard'),

  users: (params) => http.get('/admin/users', { params: clean(params) }),
  createUser: (data) => http.post('/admin/users', data),
  updateUser: (id, data) => http.put(`/admin/users/${id}`, data),
  updateUserStatus: (id, status) => http.patch(`/admin/users/${id}/status`, { status }),
  resetUserPassword: (id, data) => http.post(`/admin/users/${id}/reset-password`, data),

  stations: (params) => http.get('/admin/stations', { params: clean(params) }),
  createStation: (data) => http.post('/admin/stations', data),
  updateStation: (id, data) => http.put(`/admin/stations/${id}`, data),
  deleteStation: (id) => http.delete(`/admin/stations/${id}`),

  trains: (params) => http.get('/admin/trains', { params: clean(params) }),
  trainOptions: () => http.get('/admin/trains/options'),
  createTrain: (data) => http.post('/admin/trains', data),
  updateTrain: (id, data) => http.put(`/admin/trains/${id}`, data),
  updateTrainStatus: (id, status) => http.patch(`/admin/trains/${id}/status`, { status }),
  deleteTrain: (id) => http.delete(`/admin/trains/${id}`),

  schedules: (params) => http.get('/admin/schedules', { params: clean(params) }),
  scheduleDetail: (id) => http.get(`/admin/schedules/${id}`),
  createSchedule: (data) => http.post('/admin/schedules', data),
  updateScheduleStatus: (id, status) => http.patch(`/admin/schedules/${id}/status`, { status }),
  updateInventory: (scheduleId, inventoryId, data) =>
    http.put(`/admin/schedules/${scheduleId}/inventories/${inventoryId}`, data),
  deleteSchedule: (id) => http.delete(`/admin/schedules/${id}`),

  orders: (params) => http.get('/admin/orders', { params: clean(params) }),
  orderDetail: (id) => http.get(`/admin/orders/${id}`),
  cancelOrder: (id) => http.post(`/admin/orders/${id}/cancel`)
}
