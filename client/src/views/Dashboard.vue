<script setup>
import { useUserStore } from '@/store/user'
import { ref, onMounted } from 'vue'
import { getPostPage } from '@/api'

const userStore = useUserStore()
const announcements = ref([])

const fetchAnnouncements = async () => {
  try {
    const res = await getPostPage({
      page: 1,
      pageSize: 5,
      type: 'ANNOUNCEMENT'
    })
    announcements.value = res.list || []
  } catch (e) {
    console.error(e)
  }
}

onMounted(() => {
  fetchAnnouncements()
})
</script>

<template>
  <div>
    <el-card shadow="hover" style="margin-bottom: 20px;">
      <h2>欢迎使用学生成绩管理系统</h2>
      <div style="display: flex; gap: 20px; align-items: center;">
        <p>当前登录用户：<strong>{{ userStore.userInfo.name }}</strong></p>
        <p>角色：<el-tag>{{ userStore.userInfo.role }}</el-tag></p>
      </div>
    </el-card>

    <el-card shadow="hover" header="最新公告">
      <div v-if="announcements.length > 0">
        <div v-for="item in announcements" :key="item.id" style="border-bottom: 1px solid #eee; padding: 10px 0;">
          <div style="display: flex; justify-content: space-between; align-items: center;">
            <h4 style="margin: 0;">{{ item.title }}</h4>
            <span style="font-size: 12px; color: #999;">{{ item.createTime?.split('T')[0] }}</span>
          </div>
          <p style="margin: 5px 0; color: #666;">{{ item.content }}</p>
        </div>
      </div>
      <el-empty v-else description="暂无公告" />
    </el-card>
  </div>
</template>
