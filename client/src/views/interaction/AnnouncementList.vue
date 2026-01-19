<template>
  <div class="app-container">
    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <el-tab-pane label="公告" name="ANNOUNCEMENT" />
      <el-tab-pane label="在线答疑" name="QA" />
      <el-tab-pane label="讨论区" name="DISCUSSION" />
    </el-tabs>

    <div class="filter-container" style="margin-top: 10px;">
      <el-button 
        type="primary" 
        :icon="Plus" 
        @click="handleAdd" 
        v-if="canPost"
      >
        发布{{ tabName }}
      </el-button>
    </div>

    <el-timeline style="margin-top: 20px;">
      <el-timeline-item v-for="(item, index) in list" :key="index" :timestamp="item.createTime" placement="top">
        <el-card>
          <div style="display: flex; justify-content: space-between; align-items: center;">
            <h4>{{ item.title }}</h4>
            <el-tag v-if="item.authorRole === 'TEACHER'" type="success" size="small">教师</el-tag>
            <el-tag v-else-if="item.authorRole === 'ADMIN'" type="danger" size="small">管理员</el-tag>
            <el-tag v-else type="info" size="small">学生</el-tag>
          </div>
          <p>{{ item.content }}</p>
          <p style="text-align: right; color: #999; font-size: 12px;">
            发布人: {{ item.authorName }} 
            <el-button type="text" size="small" @click="handleDelete(item.id)" v-if="canDelete(item)">删除</el-button>
            <el-button type="text" size="small" @click="toggleReplies(item)" v-if="activeTab !== 'ANNOUNCEMENT'">
               {{ item.showReplies ? '收起回复' : '查看回复' }}
            </el-button>
          </p>
          
          <!-- Replies Section -->
          <div v-if="item.showReplies" style="margin-top: 10px; background: #f9f9f9; padding: 10px; border-radius: 4px;">
            <div v-if="item.replies && item.replies.length > 0">
                <div v-for="reply in item.replies" :key="reply.id" style="border-bottom: 1px solid #eee; padding: 5px 0;">
                <div style="display: flex; justify-content: space-between;">
                    <span style="font-weight: bold;">{{ reply.authorName }} <el-tag v-if="reply.authorRole === 'TEACHER'" size="small" type="success">教师</el-tag></span>
                    <span style="color: #999; font-size: 12px;">{{ reply.createTime }}</span>
                </div>
                <p style="margin: 5px 0;">{{ reply.content }}</p>
                </div>
            </div>
            <div v-else style="text-align: center; color: #999; padding: 10px;">暂无回复</div>
            
            <!-- Reply Input -->
            <div style="margin-top: 10px; display: flex;">
              <el-input v-model="item.replyContent" placeholder="写下你的回复..." size="small" />
              <el-button type="primary" size="small" style="margin-left: 10px;" @click="handleReply(item)">回复</el-button>
            </div>
          </div>
        </el-card>
      </el-timeline-item>
    </el-timeline>

    <div style="display: flex; justify-content: center; margin-top: 20px;">
        <el-pagination
          background
          layout="prev, pager, next"
          :total="total"
          :page-size="pageSize"
          @current-change="handlePageChange"
        />
    </div>

    <el-dialog v-model="dialogVisible" :title="'发布' + tabName">
      <el-form :model="form">
        <el-form-item label="标题">
          <el-input v-model="form.title" />
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="form.content" type="textarea" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit">发布</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { getPostPage, addPost, deletePost, replyPost } from '@/api'
import { useUserStore } from '@/store/user'
import { ElMessage, ElMessageBox } from 'element-plus'

const userStore = useUserStore()
const role = userStore.userInfo.role
const activeTab = ref('ANNOUNCEMENT')
const list = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)

const tabName = computed(() => {
  const map = {
    'ANNOUNCEMENT': '公告',
    'QA': '提问',
    'DISCUSSION': '话题'
  }
  return map[activeTab.value]
})

const canPost = computed(() => {
  if (activeTab.value === 'ANNOUNCEMENT') {
    return role === 'TEACHER' || role === 'ADMIN'
  }
  return true // QA and DISCUSSION open to all
})

const canDelete = (item) => {
  if (role === 'ADMIN') return true
  // Check if current user is author (need user ID in post response but simplified to name check or relying on backend)
  // Ideally backend checks, but for UI visibility:
  return userStore.userInfo.name === item.authorName
}

const fetchData = async () => {
  try {
    const res = await getPostPage({
      page: page.value,
      pageSize: pageSize.value,
      type: activeTab.value
    })
    list.value = res.list
    total.value = res.total
  } catch (error) {
    console.error(error)
  }
}

const handleTabChange = () => {
  page.value = 1
  fetchData()
}

const handlePageChange = (val) => {
  page.value = val
  fetchData()
}

const dialogVisible = ref(false)
const form = reactive({
  title: '',
  content: ''
})

const handleAdd = () => {
  form.title = ''
  form.content = ''
  dialogVisible.value = true
}

const handleSubmit = async () => {
  if (!form.title || !form.content) {
    ElMessage.warning('请填写完整信息')
    return
  }
  
  try {
    await addPost({
      title: form.title,
      content: form.content,
      type: activeTab.value
    })
    ElMessage.success('发布成功')
    dialogVisible.value = false
    fetchData()
  } catch (error) {
    console.error(error)
  }
}

const handleDelete = (id) => {
  ElMessageBox.confirm('确认删除?', '提示', { type: 'warning' })
    .then(async () => {
      await deletePost(id)
      ElMessage.success('删除成功')
      fetchData()
    })
}

const fetchReplies = async (item) => {
    try {
      const res = await getPostPage({
        page: 1,
        pageSize: 100,
        replyTo: item.id
      })
      item.replies = res.list
    } catch (error) {
      console.error(error)
    }
}

const toggleReplies = async (item) => {
  item.showReplies = !item.showReplies
  if (item.showReplies) {
      await fetchReplies(item)
  }
}

const handleReply = async (item) => {
  if (!item.replyContent) return
  try {
    await replyPost({
      content: item.replyContent,
      replyTo: item.id,
      type: item.type
    })
    ElMessage.success('回复成功')
    item.replyContent = ''
    await fetchReplies(item)
  } catch (error) {
    console.error(error)
  }
}

onMounted(() => {
  fetchData()
})
</script>
