import { defineStore } from 'pinia'
import { authApi, userApi } from '@/api'

function readUser() {
  try {
    return JSON.parse(localStorage.getItem('tt_user') || 'null')
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('tt_token') || '',
    user: readUser()
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.token),
    isAdmin: (state) => state.user?.role === 'ADMIN',
    displayName: (state) => state.user?.realName || state.user?.username || ''
  },
  actions: {
    setSession(payload) {
      this.token = payload.token
      this.user = payload.user
      localStorage.setItem('tt_token', payload.token)
      localStorage.setItem('tt_user', JSON.stringify(payload.user))
    },
    updateUser(user) {
      this.user = user
      localStorage.setItem('tt_user', JSON.stringify(user))
    },
    clearSession() {
      this.token = ''
      this.user = null
      localStorage.removeItem('tt_token')
      localStorage.removeItem('tt_user')
    },
    async login(form) {
      const data = await authApi.login(form)
      this.setSession(data)
      return data
    },
    async register(form) {
      const data = await authApi.register(form)
      this.setSession(data)
      return data
    },
    async refreshProfile() {
      const user = await userApi.getProfile()
      this.updateUser(user)
      return user
    },
    logout() {
      this.clearSession()
    }
  }
})
