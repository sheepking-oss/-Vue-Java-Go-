import { defineStore } from 'pinia'
import { login, getUserInfo, logout } from '@/api/user'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    userInfo: null,
    permissions: [],
    roles: []
  }),

  actions: {
    async login(loginForm) {
      try {
        const res = await login(loginForm)
        this.token = res.data.token
        localStorage.setItem('token', res.data.token)
        return res
      } catch (error) {
        throw error
      }
    },

    async getUserInfo() {
      try {
        const res = await getUserInfo()
        this.userInfo = res.data.userInfo
        this.permissions = res.data.permissions || []
        this.roles = res.data.roles || []
        return res
      } catch (error) {
        throw error
      }
    },

    async logout() {
      try {
        await logout()
      } finally {
        this.token = ''
        this.userInfo = null
        this.permissions = []
        this.roles = []
        localStorage.removeItem('token')
      }
    },

    hasPermission(permission) {
      if (!permission) return true
      return this.permissions.includes(permission)
    },

    hasRole(role) {
      if (!role) return true
      return this.roles.includes(role)
    }
  }
})
