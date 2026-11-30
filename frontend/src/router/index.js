import { createRouter, createWebHistory } from 'vue-router'
import MainLayout from '@/layout/MainLayout.vue'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/Login.vue'),
    meta: { public: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/login/Register.vue'),
    meta: { public: true }
  },
  {
    path: '/',
    component: MainLayout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/Dashboard.vue'),
        meta: { title: '仪表盘', roles: ['ADMIN', 'COUNSELOR', 'REVIEWER', 'ARCHIVIST', 'STUDENT'] }
      },
      {
        path: 'students',
        name: 'StudentList',
        component: () => import('@/views/student/StudentList.vue'),
        meta: { title: '学生列表', roles: ['ADMIN', 'COUNSELOR', 'REVIEWER', 'ARCHIVIST'] }
      },
      {
        path: 'students/import',
        name: 'StudentImport',
        component: () => import('@/views/student/StudentImport.vue'),
        meta: { title: '学生导入', roles: ['ADMIN'] }
      },
      {
        path: 'students/:id',
        name: 'StudentDetail',
        component: () => import('@/views/student/StudentDetail.vue'),
        meta: { title: '学生详情', roles: ['ADMIN', 'COUNSELOR', 'REVIEWER', 'ARCHIVIST', 'STUDENT'] }
      },
      {
        path: 'grades/import',
        name: 'GradeImport',
        component: () => import('@/views/student/GradeImport.vue'),
        meta: { title: '成绩导入', roles: ['ADMIN', 'COUNSELOR'] }
      },
      {
        path: 'rewards/entry',
        name: 'RewardEntry',
        component: () => import('@/views/student/RewardEntry.vue'),
        meta: { title: '奖惩录入', roles: ['ADMIN', 'COUNSELOR'] }
      },
      {
        path: 'materials',
        name: 'MaterialList',
        component: () => import('@/views/material/MaterialList.vue'),
        meta: { title: '材料列表', roles: ['ADMIN', 'COUNSELOR', 'REVIEWER', 'ARCHIVIST'] }
      },
      {
        path: 'materials/upload',
        name: 'MaterialUpload',
        component: () => import('@/views/material/MaterialUpload.vue'),
        meta: { title: '上传材料', roles: ['ADMIN', 'COUNSELOR'] }
      },
      {
        path: 'materials/batch-upload',
        name: 'MaterialBatchUpload',
        component: () => import('@/views/material/MaterialBatchUpload.vue'),
        meta: { title: '批量上传', roles: ['ADMIN', 'COUNSELOR'] }
      },
      {
        path: 'materials/review',
        name: 'MaterialReview',
        component: () => import('@/views/material/MaterialReview.vue'),
        meta: { title: '材料审核', roles: ['ADMIN', 'REVIEWER', 'ARCHIVIST'] }
      },
      {
        path: 'transfer/apply',
        name: 'TransferApply',
        component: () => import('@/views/transfer/TransferApply.vue'),
        meta: { title: '调档申请', roles: ['ADMIN', 'STUDENT'] }
      },
      {
        path: 'transfer',
        name: 'TransferList',
        component: () => import('@/views/transfer/TransferList.vue'),
        meta: { title: '转递记录', roles: ['ADMIN', 'ARCHIVIST', 'STUDENT'] }
      },
      {
        path: 'resume',
        name: 'StudentResume',
        component: () => import('@/views/student/StudentResume.vue'),
        meta: { title: '我的简历', roles: ['STUDENT'] }
      },
      {
        path: 'search',
        name: 'SearchPage',
        component: () => import('@/views/search/SearchPage.vue'),
        meta: { title: '档案查询', roles: ['ADMIN', 'COUNSELOR', 'REVIEWER', 'ARCHIVIST', 'STUDENT'] }
      },
      {
        path: 'system/users',
        name: 'UserManage',
        component: () => import('@/views/system/UserManage.vue'),
        meta: { title: '用户管理', roles: ['ADMIN'] }
      },
      {
        path: 'system/logs',
        name: 'LogManage',
        component: () => import('@/views/system/LogManage.vue'),
        meta: { title: '系统日志', roles: ['ADMIN'] }
      },
      {
        path: 'system/knowledge',
        name: 'KnowledgeManage',
        component: () => import('@/views/system/KnowledgeManage.vue'),
        meta: { title: '知识库管理', roles: ['ADMIN'] }
      }
    ]
  },
  {
    path: '/transfer/letter/:id',
    name: 'TransferLetter',
    component: () => import('@/views/transfer/TransferLetter.vue'),
    meta: { title: '调档函打印', roles: ['ADMIN', 'ARCHIVIST'] }
  },
  {
    path: '/403',
    name: 'Forbidden',
    component: () => import('@/views/error/403.vue'),
    meta: { public: true }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/error/404.vue'),
    meta: { public: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

const PUBLIC_PATHS = ['/login', '/register', '/403', '/404']

router.beforeEach(async (to, from, next) => {
  if (PUBLIC_PATHS.includes(to.path) || to.meta.public) {
    return next()
  }

  const { TOKEN_KEY } = await import('@/api/request')
  const token = localStorage.getItem(TOKEN_KEY)

  if (!token) {
    return next('/login')
  }

  const { useUserStore } = await import('@/stores/userStore')
  const userStore = useUserStore()

  if (!userStore.userInfo) {
    userStore.token = token
    userStore.userInfo = JSON.parse(localStorage.getItem('archive_user') || 'null')
  }

  if (!userStore.userInfo) {
    return next('/login')
  }

  const requiredRoles = to.meta.roles
  if (requiredRoles && !requiredRoles.includes(userStore.userInfo.roleCode)) {
    return next('/403')
  }

  next()
})

export default router
