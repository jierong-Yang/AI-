<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { getGradeDistribution, getGradeRanking, getGradeCompare, getCourseList, getStudentClasses } from '@/api'
import * as echarts from 'echarts'
import FilterBar from '@/components/FilterBar.vue'

const loading = ref(false)
const filters = ref({ className: undefined, courseId: undefined })
const courses = ref([])
const classOptions = ref([])

const distChartRef = ref(null)
const compareChartRef = ref(null)
const rankingTable = ref([])
let distChart = null, compareChart = null

const fetchOptions = async () => {
  const [cr, cl] = await Promise.all([getCourseList(), getStudentClasses()])
  courses.value = cr || []
  classOptions.value = cl || []
}

const segLabels = ['0-59', '60-69', '70-79', '80-89', '90-100']
const segKeys = ['below60', 's60to69', 's70to79', 's80to89', 'above90']

const fetchDistribution = async () => {
  if (!distChartRef.value) return
  if (!distChart) distChart = echarts.init(distChartRef.value)
  try {
    const res = await getGradeDistribution({ courseId: filters.value.courseId, className: filters.value.className })
    distChart.setOption({
      title: { text: '成绩分段分布', left: 'center' },
      tooltip: {},
      xAxis: { data: segLabels },
      yAxis: { type: 'value' },
      series: [{
        name: '人数', type: 'bar',
        data: segKeys.map(k => res[k] || 0),
        itemStyle: { color: (p) => ['#F56C6C', '#E6A23C', '#409EFF', '#67C23A', '#409EFF'][p.dataIndex] }
      }]
    })
  } catch (e) { console.error(e) }
}

const fetchRanking = async () => {
  if (!filters.value.courseId) return
  try {
    const res = await getGradeRanking({ courseId: filters.value.courseId, className: filters.value.className, topN: 20 })
    rankingTable.value = res || []
  } catch (e) { console.error(e) }
}

const fetchCompare = async () => {
  if (!classOptions.value.length || !filters.value.courseId) return
  if (!compareChartRef.value) return
  if (!compareChart) compareChart = echarts.init(compareChartRef.value)
  try {
    const compareClasses = classOptions.value.slice(0, 5)
    const res = await getGradeCompare({ classNames: compareClasses.join(','), courseId: filters.value.courseId })
    const data = res || []
    compareChart.setOption({
      title: { text: '班级对比', left: 'left', textStyle: { fontSize: 14, fontWeight: 600 } },
      tooltip: {},
      legend: { data: ['平均分', '及格率'], bottom: 0, left: 0 },
      radar: {
        indicator: data.map(d => ({ name: d.className, max: 100 }))
      },
      series: [{
        type: 'radar',
        data: [
          { name: '平均分', value: data.map(d => d.avg) },
          { name: '及格率', value: data.map(d => d.passRate) }
        ]
      }]
    })
  } catch (e) { console.error(e) }
}

const fetchAll = async () => {
  loading.value = true
  try {
    const tasks = []
    tasks.push(fetchDistribution())
    if (filters.value.courseId) {
      tasks.push(fetchRanking())
      tasks.push(fetchCompare())
    }
    await Promise.all(tasks)
  } finally {
    loading.value = false
  }
}

const onFilterChange = (val) => {
  filters.value = val
  if (filters.value.courseId == null && !filters.value.className) {
    rankingTable.value = []
    return
  }
  fetchAll()
}

const initCharts = async () => {
  await nextTick()
  // Only fetch distribution on initial load (no heavy queries)
  await fetchDistribution()
}

onMounted(async () => {
  await fetchOptions()
  await initCharts()
})

onUnmounted(() => {
  if (distChart) { distChart.dispose(); distChart = null }
  if (compareChart) { compareChart.dispose(); compareChart = null }
})
</script>

<template>
  <div v-loading="loading">
    <FilterBar @filter-change="onFilterChange" />
    <el-row :gutter="20">
      <el-col :span="12">
        <el-card shadow="hover">
          <div ref="distChartRef" class="chart-box"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover">
          <div ref="compareChartRef" class="chart-box"></div>
        </el-card>
      </el-col>
    </el-row>
    <el-row style="margin-top: var(--space-6)">
      <el-col :span="24">
        <el-card shadow="hover">
          <template #header><span class="section-title">学生排名 TOP-20</span></template>
          <el-table :data="rankingTable" border empty-text="请先选择课程">
            <el-table-column type="index" label="#" width="50" />
            <el-table-column prop="studentName" label="姓名" width="120" />
            <el-table-column prop="studentNo" label="学号" width="120" />
            <el-table-column prop="className" label="班级" width="120" />
            <el-table-column prop="score" label="分数" width="100" sortable />
            <el-table-column prop="examDate" label="考试日期" width="130" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
.chart-box {
  width: 100%;
  height: 360px;
}

.section-title {
  font-weight: 600;
}
</style>
