<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getMyGrades, exportMyGradesPdf } from '@/api'

const tableData = ref([])
const loading = ref(false)

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getMyGrades()
    tableData.value = res
  } finally {
    loading.value = false
  }
}

const handleExport = async () => {
  try {
    const blob = await exportMyGradesPdf()
    const url = window.URL.createObjectURL(new Blob([blob]))
    const a = document.createElement('a')
    a.href = url
    a.download = 'my_grades.pdf'
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    window.URL.revokeObjectURL(url)
  } catch (err) {
    console.error(err)
    ElMessage.error('导出失败')
  }
}

// Calculate statistics
const avgScore = ref(0)
const refreshStats = () => {
  if (tableData.value.length > 0) {
    const scores = tableData.value.map(item => item.score).filter(s => s != null)
    if (scores.length > 0) {
      avgScore.value = (scores.reduce((a, b) => a + b, 0) / scores.length).toFixed(1)
    }
  }
}

onMounted(async () => {
  await fetchData()
  refreshStats()
})
</script>

<template>
  <div>
    <el-card shadow="hover" class="stats-row" v-if="tableData.length > 0">
      <div class="stats-item">
        <span class="stats-label">课程总数</span>
        <span class="stats-value">{{ tableData.length }}</span>
      </div>
      <div class="stats-item">
        <span class="stats-label">平均分</span>
        <span class="stats-value">{{ avgScore }}</span>
      </div>
      <div class="stats-item">
        <span class="stats-label">及格课程</span>
        <span class="stats-value">{{ tableData.filter(s => s.score >= 60).length }}</span>
      </div>
    </el-card>

    <el-card shadow="hover" style="margin-top: 16px;">
      <div style="margin-bottom: 16px; display: flex; justify-content: space-between; align-items: center;">
        <span style="font-size: 16px; font-weight: 600;">成绩详情</span>
        <el-button type="primary" @click="handleExport" :disabled="tableData.length === 0">导出成绩单 (PDF)</el-button>
      </div>
      <el-table :data="tableData" v-loading="loading" border empty-text="暂无成绩数据">
        <el-table-column prop="courseName" label="课程名称" min-width="150" />
        <el-table-column prop="score" label="成绩" width="120" sortable />
        <el-table-column prop="examDate" label="考试日期" width="150" />
        <el-table-column label="是否及格" width="120">
          <template #default="{ row }">
            <el-tag :type="row.score >= 60 ? 'success' : 'danger'">
              {{ row.score >= 60 ? '及格' : '不及格' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<style scoped>
.stats-row {
  display: flex;
  gap: 24px;
  padding: 24px 32px;
}

.stats-item {
  flex: 1;
  text-align: center;
}

.stats-label {
  display: block;
  font-size: 13px;
  color: #909399;
  margin-bottom: 8px;
}

.stats-value {
  display: block;
  font-size: 28px;
  font-weight: 600;
  color: #409EFF;
}
</style>
