<script setup>
import { ref, onMounted, onUnmounted, reactive, watch, nextTick } from 'vue'
import { getStudentClasses, getCourseList, getGradeStats } from '@/api'
import * as echarts from 'echarts'

const courses = ref([])
const classOptions = ref([])
const loading = ref(false)
const activeTab = ref('class')
const classStats = reactive({
  className: '',
  courseId: null,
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
    if (res.length > 0 && !classStats.className) {
      classStats.className = res[0]
    }
  } catch (error) {
    console.error(error)
  }
}

const fetchCourses = async () => {
  try {
    const res = await getCourseList()
    courses.value = res
    if (courses.value.length > 0 && !courseStats.courseId) {
      courseStats.courseId = courses.value[0].id
    }
  } catch (e) {
    console.error(e)
  }
}

const fetchStats = async () => {
  if (!chartRef.value) return

  if (activeTab.value === 'class' && !classStats.className) return
  if (activeTab.value === 'course' && !courseStats.courseId) return

  loading.value = true
  try {
    const res = await getGradeStats({
      className: activeTab.value === 'class' ? classStats.className : undefined,
      courseId: activeTab.value === 'class' ? classStats.courseId || undefined : courseStats.courseId
    })

    const data = res || {}
    const courseName = activeTab.value === 'class'
      ? (classStats.courseId ? (courses.value.find(c => c.id === classStats.courseId)?.name || '未知课程') : '全部课程')
      : (courses.value.find(c => c.id === courseStats.courseId)?.name || '所有课程')

    const title = activeTab.value === 'class'
      ? `成绩统计（${classStats.className} - ${courseName}）`
      : `成绩统计（${courseName}）`

    chartInstance.setOption({
      title: { text: title, left: 'center' },
      tooltip: { trigger: 'axis' },
      xAxis: { data: ['平均分', '最高分', '最低分', '及格率'] },
      yAxis: { type: 'value' },
      series: [
        {
          name: '数值',
          type: 'bar',
          data: [
            { value: parseFloat(data.avg) || 0, itemStyle: { color: '#409EFF' } },
            { value: data.max || 0, itemStyle: { color: '#67C23A' } },
            { value: data.min || 0, itemStyle: { color: '#F56C6C' } },
            { value: parseFloat(data.passRate) ? (parseFloat(data.passRate) * 100).toFixed(0) : 0, itemStyle: { color: '#E6A23C' } }
          ],
          label: { show: true, position: 'top' }
        }
      ]
    })
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const initChart = async () => {
  await nextTick()
  if (chartRef.value) {
    chartInstance = echarts.init(chartRef.value)
    await fetchStats()
  }
}

onMounted(async () => {
  await Promise.all([fetchClasses(), fetchCourses()])
  await initChart()
})

onUnmounted(() => {
  if (chartInstance) {
    chartInstance.dispose()
    chartInstance = null
  }
})

watch([() => activeTab.value, () => classStats.className, () => classStats.courseId, () => courseStats.courseId], () => {
  fetchStats()
})

</script>

<template>
  <el-card shadow="hover" v-loading="loading">
    <el-tabs v-model="activeTab">
      <el-tab-pane label="按班级统计" name="class">
        <el-select v-model="classStats.className" placeholder="选择班级" style="width: 200px; margin-bottom: 20px;">
          <el-option v-for="item in classOptions" :key="item" :label="item" :value="item" />
        </el-select>
        <el-select v-model="classStats.courseId" placeholder="选择课程（可选）" style="width: 240px; margin-left: 12px; margin-bottom: 20px;">
          <el-option label="全部课程" :value="null" />
          <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
      </el-tab-pane>
      <el-tab-pane label="按课程统计" name="course">
        <el-select v-model="courseStats.courseId" placeholder="选择课程" style="width: 200px; margin-bottom: 20px;">
          <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
      </el-tab-pane>
    </el-tabs>
    <div ref="chartRef" style="width: 100%; height: 400px;"></div>
  </el-card>
</template>
