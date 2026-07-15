<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { getAnalyticsKpi, getGradeTrend } from '@/api'
import * as echarts from 'echarts'
import KpiCard from '@/components/KpiCard.vue'

const kpi = ref({ totalStudents: 0, totalCourses: 0, avgScore: 0, passRate: 0 })
const loading = ref(true)
const trendChartRef = ref(null)
let trendChart = null

const fetchKpi = async () => {
  try {
    const res = await getAnalyticsKpi()
    kpi.value = res || kpi.value
  } catch (e) { console.error(e) }
}

const fetchTrend = async () => {
  if (!trendChartRef.value) return
  if (!trendChart) trendChart = echarts.init(trendChartRef.value)
  try {
    const res = await getGradeTrend({})
    const data = res || []
    trendChart.setOption({
      title: { text: '全校成绩趋势', left: 'center', textStyle: { fontSize: 14 } },
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: data.map(d => d.date) },
      yAxis: { type: 'value', name: '平均分' },
      series: [{
        name: '平均分', type: 'line', data: data.map(d => d.avg),
        smooth: true, itemStyle: { color: '#409EFF' }
      }]
    })
  } catch (e) { console.error(e) }
}

const initCharts = async () => {
  await nextTick()
  fetchTrend()
}

onMounted(async () => {
  loading.value = true
  await fetchKpi()
  await initCharts()
  loading.value = false
})

onUnmounted(() => {
  if (trendChart) { trendChart.dispose(); trendChart = null }
})
</script>

<template>
  <div v-loading="loading">
    <div class="kpi-grid">
      <KpiCard label="学生总数" :value="kpi.totalStudents" unit="人" color="#409EFF" />
      <KpiCard label="课程总数" :value="kpi.totalCourses" unit="门" color="#67C23A" />
      <KpiCard label="全校平均分" :value="kpi.avgScore" unit="分" color="#E6A23C" />
      <KpiCard label="整体及格率" :value="kpi.passRate" unit="%" color="#F56C6C" />
    </div>
    <el-row :gutter="20" style="margin-top: var(--space-6)">
      <el-col :span="24">
        <el-card shadow="hover">
          <div ref="trendChartRef" class="chart-wrapper"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--space-4);
}

@media (max-width: 900px) {
  .kpi-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

.chart-wrapper {
  width: 100%;
  height: 360px;
}
</style>
