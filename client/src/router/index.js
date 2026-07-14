import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/user'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'

NProgress.configure({ showSpinner: false })

const routes = [
  {
    path: '/login',
    component: () => import('@/views/Login.vue')
  },
  {
    path: '/',
    component: () => import('@/views/Layout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '首页' }
      },
      {
        path: 'student',
        component: () => import('@/views/student/StudentList.vue'),
        meta: { title: '学生管理', roles: ['ADMIN', 'TEACHER'] }
      },
      {
        path: 'course',
        component: () => import('@/views/course/CourseList.vue'),
        meta: { title: '课程管理', roles: ['ADMIN', 'TEACHER'] }
      },
      {
        path: 'grade',
        component: () => import('@/views/grade/GradeList.vue'),
        meta: { title: '成绩管理', roles: ['ADMIN', 'TEACHER'] }
      },
      {
        path: 'my-grade',
        component: () => import('@/views/grade/MyGrade.vue'),
        meta: { title: '我的成绩', roles: ['STUDENT'] }
      },
      {
        path: 'stats',
        component: () => import('@/views/stats/Stats.vue'),
        meta: { title: '数据统计', roles: ['ADMIN', 'TEACHER'] }
      },
      {
        path: 'system/user',
        component: () => import('@/views/system/UserList.vue'),
        meta: { title: '用户管理', roles: ['ADMIN'] }
      },
      {
        path: 'system/log',
        component: () => import('@/views/system/SysLog.vue'),
        meta: { title: '系统日志', roles: ['ADMIN'] }
      },
      {
        path: 'ai-assistant',
        component: () => import('@/views/ai/AiAssistant.vue'),
        meta: { title: '智能助手', roles: ['ADMIN', 'TEACHER', 'STUDENT'], keepAlive: true }
      },
      {
        path: 'interaction',
        component: () => import('@/views/interaction/AnnouncementList.vue'),
        meta: { title: '互动中心', roles: ['TEACHER', 'ADMIN', 'STUDENT'] }
      },
      {
        path: 'analytics/overview',
        component: () => import('@/views/analytics/Overview.vue'),
        meta: { title: '数据驾驶舱', roles: ['ADMIN', 'TEACHER'] }
      },
      {
        path: 'analytics/grades',
        component: () => import('@/views/analytics/GradesAnalysis.vue'),
        meta: { title: '成绩分析', roles: ['ADMIN', 'TEACHER'] }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  NProgress.start()
  const userStore = useUserStore()
  if (to.path === '/login') {
    next()
  } else {
    if (userStore.token) {
      if (to.meta.roles && !to.meta.roles.includes(userStore.userInfo.role)) {
        next('/dashboard')
      } else {
        next()
      }
    } else {
      next('/login')
    }
  }
})

router.afterEach(() => {
  NProgress.done()
})

export default router
