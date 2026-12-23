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

export const categoryApi = {
  listEnabled: () => http.get('/categories')
}

export const locationApi = {
  listEnabled: () => http.get('/locations'),
  hot: () => http.get('/locations/hot')
}

export const postApi = {
  search: (params) => http.get('/posts', { params: clean(params) }),
  detail: (postId) => http.get(`/posts/${postId}`),
  create: (data) => http.post('/posts', data),
  update: (postId, data) => http.put(`/my/posts/${postId}`, data),
  mine: (params) => http.get('/my/posts', { params: clean(params) }),
  mineDetail: (postId) => http.get(`/my/posts/${postId}`),
  offShelf: (postId) => http.patch(`/my/posts/${postId}/off-shelf`),
  relist: (postId) => http.patch(`/my/posts/${postId}/relist`),
  remove: (postId) => http.delete(`/my/posts/${postId}`),
  uploadImage: (formData) => http.post('/files/images', formData)
}

export const claimApi = {
  create: (data) => http.post('/claims', data),
  list: (params) => http.get('/claims', { params: clean(params) }),
  detail: (claimId) => http.get(`/claims/${claimId}`),
  approve: (claimId, data) => http.post(`/claims/${claimId}/approve`, data),
  reject: (claimId, data) => http.post(`/claims/${claimId}/reject`, data),
  cancel: (claimId, data) => http.post(`/claims/${claimId}/cancel`, data || {}),
  complete: (claimId, data) => http.post(`/claims/${claimId}/complete`, data || {})
}

export const notificationApi = {
  list: (params) => http.get('/notifications', { params: clean(params) }),
  unreadCount: () => http.get('/notifications/unread-count'),
  markRead: (id) => http.patch(`/notifications/${id}/read`),
  markAllRead: () => http.post('/notifications/read-all')
}

export const adminApi = {
  dashboard: () => http.get('/admin/dashboard'),

  users: (params) => http.get('/admin/users', { params: clean(params) }),
  createUser: (data) => http.post('/admin/users', data),
  updateUser: (id, data) => http.put(`/admin/users/${id}`, data),
  updateUserStatus: (id, status) => http.patch(`/admin/users/${id}/status`, { status }),
  resetUserPassword: (id, data) => http.post(`/admin/users/${id}/reset-password`, data),
  deleteUser: (id) => http.delete(`/admin/users/${id}`),

  categories: (params) => http.get('/admin/categories', { params: clean(params) }),
  createCategory: (data) => http.post('/admin/categories', data),
  updateCategory: (id, data) => http.put(`/admin/categories/${id}`, data),
  deleteCategory: (id) => http.delete(`/admin/categories/${id}`),

  locations: (params) => http.get('/admin/locations', { params: clean(params) }),
  createLocation: (data) => http.post('/admin/locations', data),
  updateLocation: (id, data) => http.put(`/admin/locations/${id}`, data),
  deleteLocation: (id) => http.delete(`/admin/locations/${id}`),

  posts: (params) => http.get('/admin/posts', { params: clean(params) }),
  reviewPost: (id, data) => http.post(`/admin/posts/${id}/review`, data),
  offShelfPost: (id, data) => http.patch(`/admin/posts/${id}/off-shelf`, data || {}),
  deletePost: (id) => http.delete(`/admin/posts/${id}`),

  claims: (params) => http.get('/admin/claims', { params: clean(params) }),
  claimDetail: (id) => http.get(`/admin/claims/${id}`)
}
