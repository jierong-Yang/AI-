<script setup>
import { useUserStore } from '@/store/user'
import { useRouter, useRoute } from 'vue-router'
import { computed, ref } from 'vue'
import {
  House,
  User,
  Reading,
  EditPen,
  Calendar,
  DataLine,
  Trophy,
  Expand,
  Fold,
  ArrowDown,
  SwitchButton,
  Setting,
  ChatDotRound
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
          <img src="https://element-plus.org/images/element-plus-logo.svg" alt="logo" class="logo-img" v-if="false"/>
          <span class="logo-text" v-if="!isCollapse">SGMS System</span>
          <span class="logo-text-mini" v-else>S</span>
        </div>
        
        <el-menu-item index="/dashboard">
          <el-icon><House /></el-icon>
          <template #title>首页</template>
        </el-menu-item>

        <template v-if="role === 'ADMIN'">
          <el-menu-item index="/system/user">
            <el-icon><Setting /></el-icon>
            <template #title>用户管理</template>
          </el-menu-item>
          <el-sub-menu index="edu-admin">
            <template #title>
              <el-icon><Reading /></el-icon>
              <span>教务管理</span>
            </template>
            <el-menu-item index="/student">学生管理</el-menu-item>
            <el-menu-item index="/course">课程管理</el-menu-item>
            <el-menu-item index="/grade">成绩管理</el-menu-item>
            <el-menu-item index="/attendance">考勤管理</el-menu-item>
          </el-sub-menu>
          <el-menu-item index="/stats">
            <el-icon><DataLine /></el-icon>
            <template #title>数据统计</template>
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
            <el-menu-item index="/attendance">考勤打卡</el-menu-item>
          </el-sub-menu>
          <el-menu-item index="/interaction">
            <el-icon><ChatDotRound /></el-icon>
            <template #title>互动中心</template>
          </el-menu-item>
          <el-menu-item index="/stats">
            <el-icon><DataLine /></el-icon>
            <template #title>个人数据</template>
          </el-menu-item>
        </template>

        <template v-if="role === 'STUDENT'">
          <el-menu-item index="/my-grade">
            <el-icon><Trophy /></el-icon>
            <template #title>我的成绩</template>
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
            <el-breadcrumb-item v-for="(item, index) in breadcrumbs" :key="index" :to="item.path !== route.path ? item.path : null">
              {{ item.meta.title }}
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        
        <div class="header-right">
          <el-dropdown trigger="click">
            <div class="avatar-wrapper">
              <span class="username">{{ userStore.userInfo.name || 'User' }}</span>
              <el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="router.push('/dashboard')">首页</el-dropdown-item>
                <el-dropdown-item divided @click="handleLogout">
                  <span style="display:block;">退出登录</span>
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      
      <el-main class="main-container">
        <router-view v-slot="{ Component }">
          <transition name="fade-transform" mode="out-in">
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
}

.aside-container {
  background-color: #304156;
  transition: width 0.3s;
  overflow: hidden;
}

.el-menu-vertical {
  border-right: none;
}

.logo-container {
  height: 60px;
  line-height: 60px;
  background: #2b3649;
  text-align: center;
  overflow: hidden;
}

.logo-text {
  color: #fff;
  font-weight: 600;
  font-size: 20px;
  vertical-align: middle;
}

.logo-text-mini {
  color: #fff;
  font-weight: 600;
  font-size: 20px;
  vertical-align: middle;
}

.header-container {
  background-color: #fff;
  border-bottom: 1px solid #d8dce5;
  box-shadow: 0 1px 4px rgba(0,21,41,.08);
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 60px;
  padding: 0 20px;
}

.header-left {
  display: flex;
  align-items: center;
}

.collapse-btn {
  margin-right: 20px;
  cursor: pointer;
  display: flex;
  align-items: center;
}

.collapse-btn:hover {
  color: #409EFF;
}

.header-right {
  display: flex;
  align-items: center;
}

.avatar-wrapper {
  cursor: pointer;
  display: flex;
  align-items: center;
  color: #5a5e66;
}

.avatar-wrapper:hover {
  color: #409EFF;
}

.username {
  font-weight: 500;
  margin-right: 5px;
}

.main-container {
  background-color: #f0f2f5;
  padding: 20px;
  overflow-y: auto;
}

/* Transition */
.fade-transform-enter-active,
.fade-transform-leave-active {
  transition: all 0.5s;
}

.fade-transform-enter-from {
  opacity: 0;
  transform: translateX(-30px);
}

.fade-transform-leave-to {
  opacity: 0;
  transform: translateX(30px);
}
</style>
