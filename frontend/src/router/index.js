import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录', requiresAuth: false }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/Register.vue'),
    meta: { title: '注册', requiresAuth: false }
  },
  {
    path: '/',
    component: () => import('@/views/Layout.vue'),
    redirect: '/home',
    children: [
      {
        path: 'home',
        name: 'Home',
        component: () => import('@/views/Home.vue'),
        meta: { title: '首页', requiresAuth: true }
      },
      {
        path: 'books',
        name: 'Books',
        component: () => import('@/views/Books.vue'),
        meta: { title: '图书列表', requiresAuth: true }
      },
      {
        path: 'book-manage',
        name: 'BookManage',
        component: () => import('@/views/BookManage.vue'),
        meta: { title: '图书管理', requiresAuth: true, roles: ['admin'] }
      },
      {
        path: 'borrow-manage',
        name: 'BorrowManage',
        component: () => import('@/views/BorrowManage.vue'),
        meta: { title: '借阅管理', requiresAuth: true }
      },
      {
        path: 'category-manage',
        name: 'CategoryManage',
        component: () => import('@/views/CategoryManage.vue'),
        meta: { title: '分类管理', requiresAuth: true, roles: ['admin'] }
      },
      {
        path: 'user-manage',
        name: 'UserManage',
        component: () => import('@/views/UserManage.vue'),
        meta: { title: '用户管理', requiresAuth: true, roles: ['admin'] }
      },
      {
        path: 'review-manage',
        name: 'ReviewManage',
        component: () => import('@/views/ReviewManage.vue'),
        meta: { title: '评论审核', requiresAuth: true, roles: ['admin'] }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/Profile.vue'),
        meta: { title: '个人中心', requiresAuth: true }
      },
      {
        path: 'my-reservations',
        name: 'MyReservations',
        component: () => import('@/views/MyReservations.vue'),
        meta: { title: '我的预约', requiresAuth: true }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

let isInitialized = false

async function initAuth() {
  if (isInitialized) return
  isInitialized = true
  
  const userStore = useUserStore()
  const token = localStorage.getItem('token')
  
  if (token && userStore.isLoggedIn) {
    try {
      if (!userStore.userInfo || Object.keys(userStore.userInfo).length === 0) {
        await userStore.fetchUserInfo()
      }
    } catch (error) {
      console.error('初始化用户信息失败:', error)
      userStore.logout()
    }
  }
}

router.beforeEach(async (to, from, next) => {
  const userStore = useUserStore()
  const token = localStorage.getItem('token')

  document.title = to.meta.title ? `${to.meta.title} - 图书馆管理系统` : '图书馆管理系统'

  if (token && !isInitialized) {
    await initAuth()
  }

  if (to.meta.requiresAuth && !token) {
    next('/login')
  } else if (to.meta.roles && to.meta.roles.length > 0) {
    const userRole = userStore.userInfo?.role || localStorage.getItem('userRole')
    if (!to.meta.roles.includes(userRole)) {
      next('/home')
    } else {
      next()
    }
  } else if (token && (to.path === '/login' || to.path === '/register')) {
    next('/home')
  } else {
    next()
  }
})

export default router
