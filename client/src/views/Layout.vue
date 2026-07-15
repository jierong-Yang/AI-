<script setup>
import { useUserStore } from '@/store/user'
import { useRouter, useRoute } from 'vue-router'
import { computed, ref } from 'vue'
import {
  House,
  Reading,
  DataLine,
  Trophy,
  Expand,
  Fold,
  ArrowDown,
  Setting,
  ChatDotRound,
  Service
} from '@element-plus/icons-vue'
import { ElMessageBox } from 'element-plus'

const userStore = useUserStore()
const router = useRouter()
const route = useRoute()

const isCollapse = ref(false)
const activeMenu = computed(() => route.path)
const role = computed(() => userStore.userInfo.role)

const breadcrumbs = computed(() => {
  return route.matched.filter(item => item.meta && item.meta.title)
})

const toggleSidebar = () => {
  isCollapse.value = !isCollapse.value
}

const handleLogout = () => {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    userStore.logout()
  })
}
</script>

<template>
  <el-container class="layout-container">
    <el-aside :width="isCollapse ? '64px' : '220px'" class="aside-container">
      <el-menu
        :default-active="activeMenu"
        class="el-menu-vertical"
        :collapse="isCollapse"
        background-color="#304156"
        text-color="#bfcbd9"
        active-text-color="#409EFF"
        :collapse-transition="false"
        router
      >
        <div class="logo-container">
          <span class="logo-text" v-if="!isCollapse">SGMS System</span>
          <span class="logo-text-mini" v-else>S</span>
        </div>
        
        <el-menu-item index="/dashboard">
          <el-icon><House /></el-icon>
          <template #title>首页</template>
        </el-menu-item>

        <template v-if="role === 'ADMIN'">
          <el-sub-menu index="system">
            <template #title>
              <el-icon><Setting /></el-icon>
              <span>系统管理</span>
            </template>
            <el-menu-item index="/system/user">用户管理</el-menu-item>
            <el-menu-item index="/system/log">系统日志</el-menu-item>
          </el-sub-menu>
          <el-sub-menu index="edu-admin">
            <template #title>
              <el-icon><Reading /></el-icon>
              <span>教务管理</span>
            </template>
            <el-menu-item index="/student">学生管理</el-menu-item>
            <el-menu-item index="/course">课程管理</el-menu-item>
            <el-menu-item index="/grade">成绩管理</el-menu-item>
          </el-sub-menu>
          <el-sub-menu index="analytics">
            <template #title>
              <el-icon><DataLine /></el-icon>
              <span>数据分析</span>
            </template>
            <el-menu-item index="/analytics/overview">数据驾驶舱</el-menu-item>
            <el-menu-item index="/analytics/grades">成绩分析</el-menu-item>
          </el-sub-menu>
          <el-menu-item index="/ai-assistant">
            <el-icon><Service /></el-icon>
            <template #title>智能助手</template>
          </el-menu-item>
          <el-menu-item index="/interaction">
            <el-icon><ChatDotRound /></el-icon>
            <template #title>互动中心</template>
          </el-menu-item>
        </template>

        <template v-if="role === 'TEACHER'">
          <el-sub-menu index="teaching">
            <template #title>
              <el-icon><Reading /></el-icon>
              <span>教学中心</span>
            </template>
            <el-menu-item index="/course">我的课程</el-menu-item>
            <el-menu-item index="/student">班级学生</el-menu-item>
            <el-menu-item index="/grade">成绩录入</el-menu-item>
          </el-sub-menu>
          <el-sub-menu index="analytics">
            <template #title>
              <el-icon><DataLine /></el-icon>
              <span>数据分析</span>
            </template>
            <el-menu-item index="/analytics/overview">数据驾驶舱</el-menu-item>
            <el-menu-item index="/analytics/grades">成绩分析</el-menu-item>
          </el-sub-menu>
          <el-menu-item index="/ai-assistant">
            <el-icon><Service /></el-icon>
            <template #title>智能助手</template>
          </el-menu-item>
          <el-menu-item index="/interaction">
            <el-icon><ChatDotRound /></el-icon>
            <template #title>互动中心</template>
          </el-menu-item>
        </template>

        <template v-if="role === 'STUDENT'">
          <el-menu-item index="/my-grade">
            <el-icon><Trophy /></el-icon>
            <template #title>我的成绩</template>
          </el-menu-item>
          <el-menu-item index="/ai-assistant">
            <el-icon><Service /></el-icon>
            <template #title>智能助手</template>
          </el-menu-item>
          <el-menu-item index="/interaction">
            <el-icon><ChatDotRound /></el-icon>
            <template #title>互动中心</template>
          </el-menu-item>
        </template>
      </el-menu>
    </el-aside>
    
    <el-container>
      <el-header class="header-container">
        <div class="header-left">
          <div class="collapse-btn" @click="toggleSidebar">
            <el-icon size="20">
              <Expand v-if="isCollapse" />
              <Fold v-else />
            </el-icon>
          </div>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-for="(item, index) in breadcrumbs" :key="index">
              {{ item.meta.title }}
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        
        <div class="header-right">
          <el-dropdown trigger="click">
            <div class="avatar-wrapper">
              <el-avatar :size="32" style="margin-right: 8px; background: #409EFF;">
                {{ (userStore.userInfo.name || 'U').charAt(0) }}
              </el-avatar>
              <span class="username">{{ userStore.userInfo.name || 'User' }}</span>
              <el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="router.push('/dashboard')">首页</el-dropdown-item>
                <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      
      <el-main class="main-container">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.layout-container {
  height: 100vh;
  overflow: hidden;
}

.aside-container {
  background-color: var(--bg-sidebar);
  transition: width 0.3s;
  overflow: hidden;
}

.el-menu-vertical {
  border-right: none;
}

.logo-container {
  height: var(--header-height);
  line-height: var(--header-height);
  background: #2d3748;
  text-align: center;
  overflow: hidden;
}

.logo-text {
  color: #fff;
  font-weight: 600;
  font-size: var(--text-base);
  vertical-align: middle;
}

.logo-text-mini {
  color: #fff;
  font-weight: 600;
  font-size: var(--text-lg);
  vertical-align: middle;
}

.header-container {
  background-color: var(--bg-card);
  border-bottom: 1px solid var(--border-color);
  box-shadow: var(--shadow-1);
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: var(--header-height);
  padding: 0 var(--space-6);
}

.header-left {
  display: flex;
  align-items: center;
}

.collapse-btn {
  margin-right: var(--space-6);
  cursor: pointer;
  display: flex;
  align-items: center;
  transition: color 0.3s;
}

.collapse-btn:hover {
  color: var(--color-primary);
}

.header-right {
  display: flex;
  align-items: center;
}

.avatar-wrapper {
  cursor: pointer;
  display: flex;
  align-items: center;
  color: var(--text-secondary);
  transition: color 0.3s;
}

.avatar-wrapper:hover {
  color: var(--color-primary);
}

.username {
  font-weight: 500;
  margin-right: var(--space-1);
}

.main-container {
  background-color: var(--bg-page);
  padding: var(--space-6);
  overflow-y: auto;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
