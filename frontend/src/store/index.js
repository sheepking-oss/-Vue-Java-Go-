import { createPinia } from 'pinia'
import { useUserStore } from './modules/user'
import { useAppStore } from './modules/app'
import { useApprovalStore } from './modules/approval'

const pinia = createPinia()

export {
  useUserStore,
  useAppStore,
  useApprovalStore
}

export default pinia
