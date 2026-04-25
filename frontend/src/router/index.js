import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/modules/user'

const Layout = () => import('@/views/layout/Index.vue')

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/Index.vue'),
    meta: { title: '登录', hidden: true }
  },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/Index.vue'),
        meta: { title: '工作台', icon: 'HomeFilled' }
      }
    ]
  },
  {
    path: '/approval',
    component: Layout,
    redirect: '/approval/template',
    meta: { title: '审批管理', icon: 'Document' },
    children: [
      {
        path: 'template',
        name: 'ApprovalTemplate',
        component: () => import('@/views/approval/template/Index.vue'),
        meta: { title: '审批模板', icon: 'Postcard' }
      },
      {
        path: 'template/create',
        name: 'CreateTemplate',
        component: () => import('@/views/approval/template/Create.vue'),
        meta: { title: '创建模板', hidden: true }
      },
      {
        path: 'template/edit/:id',
        name: 'EditTemplate',
        component: () => import('@/views/approval/template/Edit.vue'),
        meta: { title: '编辑模板', hidden: true }
      },
      {
        path: 'process',
        name: 'ProcessManagement',
        component: () => import('@/views/approval/process/Index.vue'),
        meta: { title: '流程管理', icon: 'Connection' }
      }
    ]
  },
  {
    path: '/work',
    component: Layout,
    redirect: '/work/todo',
    meta: { title: '工作台', icon: 'Menu' },
    children: [
      {
        path: 'todo',
        name: 'TodoList',
        component: () => import('@/views/work/todo/Index.vue'),
        meta: { title: '待办事项', icon: 'Clock' }
      },
      {
        path: 'done',
        name: 'DoneList',
        component: () => import('@/views/work/done/Index.vue'),
        meta: { title: '已办事项', icon: 'CircleCheck' }
      },
      {
        path: 'my',
        name: 'MyApplications',
        component: () => import('@/views/work/my/Index.vue'),
        meta: { title: '我的申请', icon: 'User' }
      },
      {
        path: 'cc',
        name: 'CcList',
        component: () => import('@/views/work/cc/Index.vue'),
        meta: { title: '抄送我的', icon: 'Share' }
      }
    ]
  },
  {
    path: '/application',
    component: Layout,
    redirect: '/application/create',
    meta: { title: '申请管理', icon: 'EditPen', hidden: true },
    children: [
      {
        path: 'create/:templateId',
        name: 'CreateApplication',
        component: () => import('@/views/application/Create.vue'),
        meta: { title: '发起申请' }
      },
      {
        path: 'detail/:id',
        name: 'ApplicationDetail',
        component: () => import('@/views/application/Detail.vue'),
        meta: { title: '申请详情' }
      },
      {
        path: 'approve/:id',
        name: 'ApproveApplication',
        component: () => import('@/views/application/Approve.vue'),
        meta: { title: '审批申请' }
      }
    ]
  },
  {
    path: '/history',
    component: Layout,
    redirect: '/history/list',
    meta: { title: '审批历史', icon: 'Clock', hidden: true },
    children: [
      {
        path: 'list',
        name: 'HistoryList',
        component: () => import('@/views/history/Index.vue'),
        meta: { title: '历史记录' }
      },
      {
        path: 'flow/:id',
        name: 'FlowDiagram',
        component: () => import('@/views/history/Flow.vue'),
        meta: { title: '流程图' }
      }
    ]
  },
  {
    path: '/system',
    component: Layout,
    redirect: '/system/user',
    meta: { title: '系统管理', icon: 'Setting' },
    children: [
      {
        path: 'user',
        name: 'UserManagement',
        component: () => import('@/views/system/user/Index.vue'),
        meta: { title: '用户管理', icon: 'User' }
      },
      {
        path: 'department',
        name: 'DepartmentManagement',
        component: () => import('@/views/system/department/Index.vue'),
        meta: { title: '部门管理', icon: 'OfficeBuilding' }
      },
      {
        path: 'role',
        name: 'RoleManagement',
        component: () => import('@/views/system/role/Index.vue'),
        meta: { title: '角色管理', icon: 'UserFilled' }
      },
      {
        path: 'permission',
        name: 'PermissionManagement',
        component: () => import('@/views/system/permission/Index.vue'),
        meta: { title: '权限管理', icon: 'Lock' }
      }
    ]
  },
  {
    path: '/message',
    component: Layout,
    redirect: '/message/list',
    meta: { title: '消息中心', icon: 'Bell', hidden: true },
    children: [
      {
        path: 'list',
        name: 'MessageList',
        component: () => import('@/views/message/Index.vue'),
        meta: { title: '消息列表' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach(async (to, from, next) => {
  const userStore = useUserStore()
  const token = localStorage.getItem('token')

  if (to.path === '/login') {
    if (token) {
      next('/')
    } else {
      next()
    }
  } else {
    if (!token) {
      next('/login')
    } else {
      if (!userStore.userInfo) {
        try {
          await userStore.getUserInfo()
        } catch (error) {
          localStorage.removeItem('token')
          next('/login')
          return
        }
      }
      next()
    }
  }
})

export default router
