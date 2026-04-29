<template>
  <el-container class="layout-container">
    <el-aside :width="isCollapse ? '64px' : '200px'" class="aside-container">
      <div class="logo">
        <el-icon v-if="isCollapse" :size="28"><Reading /></el-icon>
        <span v-else class="logo-text">图书馆管理系统</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        :collapse-transition="false"
        router
        background-color="#304156"
        text-color="#bfcbd9"
        active-text-color="#409eff"
      >
        <el-menu-item index="/home">
          <el-icon><HomeFilled /></el-icon>
          <template #title>首页</template>
        </el-menu-item>
        
        <el-sub-menu index="book-service">
          <template #title>
            <el-icon><Reading /></el-icon>
            <span>图书服务</span>
          </template>
          <el-menu-item index="/books">
            <el-icon><Collection /></el-icon>
            <template #title>图书列表</template>
          </el-menu-item>
          <el-menu-item index="/borrow-manage">
            <el-icon><Document /></el-icon>
            <template #title>我的借阅</template>
          </el-menu-item>
          <el-menu-item index="/my-reservations">
            <el-icon><Clock /></el-icon>
            <template #title>我的预约</template>
          </el-menu-item>
        </el-sub-menu>
        
        <el-sub-menu v-if="isAdmin" index="admin">
          <template #title>
            <el-icon><Setting /></el-icon>
            <span>系统管理</span>
          </template>
          <el-menu-item index="/book-manage">
            <el-icon><Management /></el-icon>
            <template #title>图书管理</template>
          </el-menu-item>
          <el-menu-item index="/category-manage">
            <el-icon><Grid /></el-icon>
            <template #title>分类管理</template>
          </el-menu-item>
          <el-menu-item index="/user-manage">
            <el-icon><User /></el-icon>
            <template #title>用户管理</template>
          </el-menu-item>
          <el-menu-item index="/review-manage">
            <el-icon><ChatDotRound /></el-icon>
            <template #title>评论审核</template>
          </el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>
    
    <el-container>
      <el-header class="header-container">
        <div class="header-left">
          <el-icon class="collapse-icon" @click="toggleCollapse">
            <Fold v-if="!isCollapse" />
            <Expand v-else />
          </el-icon>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/home' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-if="currentPageTitle">{{ currentPageTitle }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        
        <div class="header-right">
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              <el-icon><UserFilled /></el-icon>
              {{ userInfo.name || userInfo.username }}
              <el-tag :type="userInfo.role === 'admin' ? 'danger' : 'success'" size="small" class="role-tag">
                {{ userInfo.role === 'admin' ? '管理员' : '读者' }}
              </el-tag>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">
                  <el-icon><User /></el-icon>
                  个人中心
                </el-dropdown-item>
                <el-dropdown-item command="logout" divided>
                  <el-icon><SwitchButton /></el-icon>
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      
      <el-main class="main-container">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const isCollapse = ref(false)
const userInfo = computed(() => userStore.userInfo)
const isAdmin = computed(() => userStore.isAdmin)

const activeMenu = computed(() => route.path)

const pageTitleMap = {
  '/home': '首页',
  '/books': '图书列表',
  '/book-manage': '图书管理',
  '/borrow-manage': '借阅管理',
  '/my-reservations': '我的预约',
  '/category-manage': '分类管理',
  '/user-manage': '用户管理',
  '/review-manage': '评论审核',
  '/profile': '个人中心'
}

const currentPageTitle = computed(() => pageTitleMap[route.path] || '')

const toggleCollapse = () => {
  isCollapse.value = !isCollapse.value
}

const handleCommand = (command) => {
  if (command === 'profile') {
    router.push('/profile')
  } else if (command === 'logout') {
    ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(() => {
      userStore.logout()
      router.push('/login')
    }).catch(() => {})
  }
}

watch(
  () => route.path,
  () => {
    if (userStore.isLoggedIn && Object.keys(userStore.userInfo).length === 0) {
      userStore.fetchUserInfo()
    }
  },
  { immediate: true }
)
</script>

<style scoped>
.layout-container {
  height: 100vh;
}

.aside-container {
  background-color: #304156;
  transition: width 0.3s;
}

.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 18px;
  font-weight: bold;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.logo-text {
  margin-left: 10px;
}

.header-container {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background-color: #fff;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
  padding: 0 20px;
}

.header-left {
  display: flex;
  align-items: center;
}

.collapse-icon {
  font-size: 20px;
  cursor: pointer;
  margin-right: 20px;
  color: #606266;
}

.user-info {
  display: flex;
  align-items: center;
  cursor: pointer;
  color: #606266;
}

.role-tag {
  margin-left: 10px;
}

.main-container {
  background-color: #f0f2f5;
  padding: 20px;
  overflow-y: auto;
}
</style>
