<script setup>
import { useUserStore } from '@/store/user'
import { ref, onMounted } from 'vue'
import { getPostPage } from '@/api'
import { Bell } from '@element-plus/icons-vue'

const userStore = useUserStore()
const announcements = ref([])
const loading = ref(false)

const roleLabels = { ADMIN: '管理员', TEACHER: '教师', STUDENT: '学生' }
const roleTypes = { ADMIN: 'danger', TEACHER: 'success', STUDENT: '' }

const fetchAnnouncements = async () => {
  loading.value = true
  try {
    const res = await getPostPage({
      page: 1,
      pageSize: 5,
      type: 'ANNOUNCEMENT'
    })
    announcements.value = res.list || []
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchAnnouncements()
})
</script>

<template>
  <div>
    <el-card shadow="hover" class="welcome-card">
      <div class="welcome-content">
        <div class="welcome-info">
          <h2>欢迎回来，{{ userStore.userInfo.name }}</h2>
          <p class="welcome-subtitle">学生成绩管理系统</p>
          <el-tag :type="roleTypes[userStore.userInfo.role] || 'info'" size="large">
            {{ roleLabels[userStore.userInfo.role] || userStore.userInfo.role }}
          </el-tag>
        </div>
        <div class="welcome-icon">
          <el-icon :size="64" color="#409EFF"><Bell /></el-icon>
        </div>
      </div>
    </el-card>

    <el-card shadow="hover" v-loading="loading">
      <template #header>
        <div class="card-header">
          <span class="card-title">最新公告</span>
          <el-tag size="small" type="info">{{ announcements.length }} 条</el-tag>
        </div>
      </template>
      <div v-if="announcements.length > 0">
        <div v-for="item in announcements" :key="item.id" class="announcement-item">
          <div class="announcement-header">
            <h4>{{ item.title }}</h4>
            <span class="announcement-date">{{ item.createTime?.split('T')[0] }}</span>
          </div>
          <p class="announcement-content">{{ item.content }}</p>
        </div>
      </div>
      <el-empty v-else description="暂无公告" :image-size="80" />
    </el-card>
  </div>
</template>

<style scoped>
.welcome-card {
  margin-bottom: 20px;
  background: linear-gradient(135deg, #409EFF 0%, #337ecc 100%);
  color: #fff;
}

.welcome-card :deep(.el-card__body) {
  padding: 28px 32px;
}

.welcome-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.welcome-info h2 {
  margin: 0 0 8px 0;
  font-size: 22px;
  font-weight: 600;
}

.welcome-subtitle {
  margin: 0 0 12px 0;
  opacity: 0.85;
  font-size: 14px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
}

.announcement-item {
  border-bottom: 1px solid #ebeef5;
  padding: 12px 0;
}

.announcement-item:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.announcement-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.announcement-header h4 {
  margin: 0;
  font-size: 15px;
}

.announcement-date {
  font-size: 12px;
  color: #909399;
  white-space: nowrap;
  margin-left: 16px;
}

.announcement-content {
  margin: 0;
  color: #606266;
  font-size: 13px;
  line-height: 1.6;
}
</style>
