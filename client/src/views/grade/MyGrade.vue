<script setup>
import { ref, onMounted, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { getMyGrades, getStudentAdvice, exportMyGradesPdf } from '@/api'
import * as echarts from 'echarts'

const tableData = ref([])
const loading = ref(false)
const activeTab = ref('list')
const adviceResult = ref(null)
const loadingAdvice = ref(false)
const chartRef = ref(null)

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getMyGrades()
    tableData.value = res
  } finally {
    loading.value = false
  }
}

const initChart = () => {
    if (!chartRef.value) return
    const chart = echarts.init(chartRef.value)
    
    // Process data for chart
    // Sort by date
    const sortedData = [...tableData.value].sort((a, b) => new Date(a.examDate) - new Date(b.examDate))
    
    const option = {
        title: { text: '成绩趋势' },
        tooltip: { trigger: 'axis' },
        grid: { bottom: 80 }, // Increase bottom margin for labels
        xAxis: {
            type: 'category',
            boundaryGap: false, // Make data points align with ticks
            data: sortedData.map(item => {
                // Shorten date to MM-DD
                const date = item.examDate ? item.examDate.substring(5) : '';
                return item.courseName + '\n' + date;
            }),
            axisLabel: {
                interval: 0, // Force show all labels
                rotate: 30, // Rotate labels
                lineHeight: 16
            },
            axisTick: {
                alignWithLabel: true
            }
        },
        yAxis: { type: 'value' },
        series: [{
            data: sortedData.map(item => item.score),
            type: 'line',
            smooth: true,
            label: { show: true, position: 'top' } // Show score values on points
        }]
    }
    chart.setOption(option)
}

const generateAdvice = async () => {
    loadingAdvice.value = true
    try {
        const res = await getStudentAdvice({ grades: tableData.value })
        adviceResult.value = res
    } catch (error) {
        console.error(error)
    } finally {
        loadingAdvice.value = false
    }
}

const handleTabChange = (tab) => {
    if (tab.paneName === 'analysis') {
        nextTick(() => {
            initChart()
            if (!adviceResult.value) {
                generateAdvice()
            }
        })
    }
}

const handleExport = () => {
    // ... existing export logic
    exportMyGradesPdf()
      .then(blob => {
        const url = window.URL.createObjectURL(new Blob([blob]))
        const a = document.createElement('a')
        a.href = url
        a.download = 'my_grades.pdf'
        document.body.appendChild(a)
        a.click()
        document.body.removeChild(a)
        window.URL.revokeObjectURL(url)
      })
      .catch(err => {
        console.error(err)
        ElMessage.error('导出失败')
      })
}

onMounted(() => {
  fetchData()
})
</script>

<template>
  <el-card shadow="hover">
    <el-tabs v-model="activeTab" @tab-click="handleTabChange">
        <el-tab-pane label="成绩列表" name="list">
            <div style="margin-bottom: 20px; text-align: right;">
                <el-button type="primary" @click="handleExport">导出成绩单 (PDF)</el-button>
            </div>
            <el-table :data="tableData" v-loading="loading" border>
              <el-table-column prop="courseName" label="课程名称" />
              <el-table-column prop="score" label="成绩" />
              <el-table-column prop="examDate" label="考试日期" />
              <el-table-column label="是否及格">
                <template #default="{ row }">
                  <el-tag :type="row.score >= 60 ? 'success' : 'danger'">
                    {{ row.score >= 60 ? '及格' : '不及格' }}
                  </el-tag>
                </template>
              </el-table-column>
            </el-table>
        </el-tab-pane>
        
        <el-tab-pane label="智能分析 & 建议" name="analysis">
            <div style="display: flex; gap: 20px;">
                <div style="flex: 1;">
                    <div ref="chartRef" style="width: 100%; height: 400px;"></div>
                </div>
                <div style="flex: 1; border-left: 1px solid #eee; padding-left: 20px;">
                    <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px;">
                        <h3><el-icon><Trophy /></el-icon> AI 学习建议</h3>
                        <el-button size="small" @click="generateAdvice" :loading="loadingAdvice">重新生成</el-button>
                    </div>
                    
                    <div v-if="loadingAdvice" style="padding: 20px; text-align: center;">
                        <el-icon class="is-loading" size="30"><Loading /></el-icon>
                        <p>正在分析您的成绩趋势...</p>
                    </div>
                    
                    <div v-else-if="adviceResult">
                        <el-card shadow="never" style="margin-bottom: 10px; background-color: #f0f9eb; border-color: #e1f3d8;">
                            <template #header>
                                <span style="font-weight: bold; color: #67c23a;">进步分析</span>
                            </template>
                            {{ adviceResult.progress_analysis }}
                        </el-card>
                        
                        <el-card shadow="never" style="margin-bottom: 10px; background-color: #fef0f0; border-color: #fde2e2;">
                            <template #header>
                                <span style="font-weight: bold; color: #f56c6c;">需关注</span>
                            </template>
                            {{ adviceResult.regression_analysis }}
                        </el-card>
                        
                        <h4>学习建议</h4>
                        <ul style="padding-left: 20px; line-height: 1.8;">
                            <li v-for="(item, index) in adviceResult.advices" :key="index">{{ item }}</li>
                        </ul>
                        
                        <el-divider />
                        <div style="font-style: italic; color: #409eff;">
                            "{{ adviceResult.encouragement }}"
                        </div>
                    </div>
                </div>
            </div>
        </el-tab-pane>
    </el-tabs>
  </el-card>
</template>
