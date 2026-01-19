<script setup>
import { ref, onMounted, reactive, watch, computed } from 'vue'
import { MagicStick, DataAnalysis } from '@element-plus/icons-vue'
import { getStudentClasses, getCourseList, getGradeStats, streamClassAnalysis } from '@/api'
import * as echarts from 'echarts'
import MarkdownIt from 'markdown-it'
import { useUserStore } from '@/store/user'
import { ElMessage } from 'element-plus'

const md = new MarkdownIt({
    breaks: true, // Enable line breaks
    html: true
})
const userStore = useUserStore()

const courses = ref([])
const classOptions = ref([])
const activeTab = ref('class')
const classStats = reactive({
  className: '',
  data: {}
})
const courseStats = reactive({
  courseId: null,
  data: {}
})

const chartRef = ref(null)
let chartInstance = null

const fetchClasses = async () => {
  try {
    const res = await getStudentClasses()
    classOptions.value = res
    if (res.length > 0) {
      classStats.className = res[0]
    }
  } catch (error) {
    console.error(error)
  }
}

const fetchCourses = async () => {
  const res = await getCourseList()
  courses.value = res
  if (courses.value.length > 0) {
    courseStats.courseId = courses.value[0].id
  }
}

const fetchStats = async () => {
  if (!chartInstance) {
    chartInstance = echarts.init(chartRef.value)
  }
  
  if (activeTab.value === 'class' && !classStats.className) return
  if (activeTab.value === 'course' && !courseStats.courseId) return

  const res = await getGradeStats({
    className: activeTab.value === 'class' ? classStats.className : undefined,
    courseId: activeTab.value === 'course' ? courseStats.courseId : undefined
  })

  const data = res || {}
  
  const option = {
    title: { text: '成绩统计' },
    tooltip: {},
    legend: { data: ['分数'] },
    xAxis: {
      data: ['平均分', '最高分', '最低分']
    },
    yAxis: {},
    series: [
      {
        name: '分数',
        type: 'bar',
        data: [data.avg || 0, data.max || 0, data.min || 0],
        itemStyle: {
          color: (params) => {
             const colors = ['#409EFF', '#67C23A', '#F56C6C']
             return colors[params.dataIndex % 3]
          }
        },
        label: {
          show: true,
          position: 'top'
        }
      }
    ]
  }
  
  chartInstance.setOption(option)
}

const analysisResult = ref(null)
const streamingContent = ref('')
const loadingAnalysis = ref(false)

const renderedContent = computed(() => {
    return md.render(streamingContent.value)
})

const generateAnalysis = async () => {
  if (activeTab.value === 'class' && !classStats.className) return
  if (activeTab.value === 'course' && !courseStats.courseId) return

  loadingAnalysis.value = true
  streamingContent.value = ''
  analysisResult.value = null
  
  try {
    const res = await getGradeStats({
      className: activeTab.value === 'class' ? classStats.className : undefined,
      courseId: activeTab.value === 'course' ? courseStats.courseId : undefined
    })
    
    const statsData = res || {}
    statsData.className = classStats.className
    statsData.courseName = courses.value.find(c => c.id === courseStats.courseId)?.name || '所有课程'
    
    // Use fetch for streaming
    await streamClassAnalysis(statsData, userStore.token, (content) => {
      streamingContent.value += content
    })
  } catch (error) {
    console.error(error)
    ElMessage.error('生成分析报告失败')
  } finally {
    loadingAnalysis.value = false
  }
}

onMounted(() => {
  fetchClasses()
  fetchCourses()
  setTimeout(() => {
    fetchStats()
  }, 500)
})

watch([() => activeTab.value, () => classStats.className, () => courseStats.courseId], () => {
  fetchStats()
  streamingContent.value = ''
  analysisResult.value = null
})

</script>

<template>
  <el-card shadow="hover">
    <div style="display: flex; justify-content: space-between; align-items: flex-start;">
        <el-tabs v-model="activeTab" style="flex: 1;">
          <el-tab-pane label="按班级统计" name="class">
            <el-select v-model="classStats.className" placeholder="选择班级" style="width: 200px; margin-bottom: 20px;" @change="fetchStats">
              <el-option v-for="item in classOptions" :key="item" :label="item" :value="item" />
            </el-select>
          </el-tab-pane>
          <el-tab-pane label="按课程统计" name="course">
            <el-select v-model="courseStats.courseId" placeholder="选择课程" style="width: 200px; margin-bottom: 20px;" @change="fetchStats">
              <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-tab-pane>
        </el-tabs>
        
        <el-button 
            type="primary" 
            :loading="loadingAnalysis"
            @click="generateAnalysis"
            style="margin-top: 5px;">
            <el-icon style="margin-right: 5px;"><MagicStick /></el-icon>
            生成智能分析报告
        </el-button>
    </div>
    
    <div ref="chartRef" style="width: 100%; height: 400px;"></div>
    
    <!-- AI Analysis Result -->
    <div v-if="streamingContent || analysisResult" style="margin-top: 30px; border-top: 1px solid #eee; padding-top: 20px;">
        <h3><el-icon><DataAnalysis /></el-icon> 智能分析报告</h3>
        
        <!-- Markdown Rendered Content -->
        <div class="markdown-body" v-html="renderedContent"></div>
    </div>
  </el-card>
</template>

<style scoped>
.markdown-body {
  font-family: "SimSun", "Songti SC", "STSong", serif;
  font-size: 15px;
  line-height: 1.8;
  color: #333;
}
.markdown-body :deep(h1) {
  font-size: 18px;
  font-weight: bold;
  border-bottom: 2px solid #eaecef;
  padding-bottom: 0.3em;
  margin-top: 1em;
  margin-bottom: 1em;
  color: #000;
}
.markdown-body :deep(h2) {
  font-size: 16px;
  font-weight: bold;
  margin-top: 1.2em;
  margin-bottom: 0.8em;
  background-color: #f5f7fa;
  padding: 8px 12px;
  border-left: 4px solid #409EFF;
  border-radius: 0 4px 4px 0;
  color: #333;
}
.markdown-body :deep(ul) {
  padding-left: 20px;
  margin-bottom: 1em;
}
.markdown-body :deep(li) {
  margin-top: 0.5em;
}
.markdown-body :deep(strong) {
  font-weight: 900;
  color: #000;
  margin-right: 4px;
}
.markdown-body :deep(p) {
  margin-bottom: 1em;
  text-align: justify;
}
</style>
