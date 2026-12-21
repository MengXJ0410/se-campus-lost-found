import { defineStore } from 'pinia'
import { notificationApi } from '@/api'

export const useNotificationStore = defineStore('notification', {
  state: () => ({
    unreadCount: 0
  }),
  actions: {
    async refresh() {
      if (!localStorage.getItem('tt_token')) {
        this.unreadCount = 0
        return
      }
      try {
        const data = await notificationApi.unreadCount()
        this.unreadCount = Number(data?.unreadCount || 0)
      } catch {
        // 未登录或网络异常时保持现有角标即可
      }
    },
    clear() {
      this.unreadCount = 0
    }
  }
})
