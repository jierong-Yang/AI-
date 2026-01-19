<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getCourseList, getGradePage, exportGrades, updateGrade, deleteGrade, getStudentPage, addGradeBatch } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as XLSX from 'xlsx'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const courses = ref([])
const query = reactive({
  page: 1,
  pageSize: 10,
  studentName: '',
  className: '',
  courseId: null
})

// Batch Entry
const batchDialogVisible = ref(false)
const batchForm = reactive({
  courseId: null,
  className: '',
  examDate: new Date().toISOString().split('T')[0]
})
const batchStudents = ref([]) // List of { studentId, name, score }

const fetchCourses = async () => {
  const res = await getCourseList()
  courses.value = res
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getGradePage(query)
    tableData.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  query.page = 1
  fetchData()
}

const handleExport = async () => {
    try {
        const res = await exportGrades(query)
        const url = window.URL.createObjectURL(new Blob([res]))
        const link = document.createElement('a')
        link.href = url
        link.setAttribute('download', '学生成绩.xlsx')
        document.body.appendChild(link)
        link.click()
        document.body.removeChild(link)
    } catch (error) {
        console.error('Export failed', error)
        ElMessage.error('导出失败')
    }
}

// Inline Edit
const handleScoreChange = async (row) => {
    if (row.score === null || row.score === '') return
    try {
        await updateGrade(row)
        ElMessage.success('保存成功')
    } catch (e) {
        // revert?
    }
}

const handleDelete = (id) => {
    ElMessageBox.confirm('确认删除？').then(async () => {
        await deleteGrade(id)
        ElMessage.success('删除成功')
        fetchData()
    })
}

// Batch Logic
const openBatchDialog = () => {
    batchDialogVisible.value = true
    batchStudents.value = []
    batchForm.courseId = null
    batchForm.className = ''
}

const loadStudentsForBatch = async () => {
    if (!batchForm.className) {
        ElMessage.warning('请输入班级')
        return
    }
    const res = await getStudentPage({ page: 1, pageSize: 100, className: batchForm.className })
    // Transform to grade entry objects
    batchStudents.value = res.list.map(s => ({
        studentId: s.id,
        studentName: s.name,
        studentNo: s.studentNo,
        score: null
    }))
}

const submitBatch = async () => {
    if (!batchForm.courseId) {
        ElMessage.warning('请选择课程')
        return
    }
    const grades = batchStudents.value
        .filter(s => s.score !== null && s.score !== '')
        .map(s => ({
            studentId: s.studentId,
            courseId: batchForm.courseId,
            score: s.score,
            examDate: batchForm.examDate
        }))
    
    if (grades.length === 0) {
        ElMessage.warning('请录入至少一个成绩')
        return
    }
    
    await addGradeBatch(grades)
    ElMessage.success('录入成功')
    batchDialogVisible.value = false
    fetchData()
}

onMounted(() => {
  fetchCourses()
  fetchData()
})
</script>

<template>
  <div>
    <el-card shadow="hover">
      <el-form :inline="true" :model="query">
        <el-form-item label="课程">
          <el-select v-model="query.courseId" placeholder="选择课程" clearable>
            <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="班级">
          <el-input v-model="query.className" placeholder="班级" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="query.studentName" placeholder="学生姓名" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button type="success" @click="openBatchDialog">批量录入</el-button>
          <el-button type="warning" @click="handleExport">导出</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="tableData" v-loading="loading" border>
        <el-table-column prop="studentName" label="姓名" width="120" />
        <el-table-column prop="studentNo" label="学号" width="120" />
        <el-table-column prop="className" label="班级" width="120" />
        <el-table-column prop="courseName" label="课程" width="150" />
        <el-table-column prop="score" label="分数" width="150">
           <template #default="{ row }">
               <el-input-number v-model="row.score" :min="0" :max="100" size="small" @change="handleScoreChange(row)" />
           </template>
        </el-table-column>
        <el-table-column prop="examDate" label="考试时间" width="150" />
        <el-table-column label="操作">
           <template #default="{ row }">
               <el-button type="danger" link @click="handleDelete(row.id)">删除</el-button>
           </template>
        </el-table-column>
      </el-table>
      
      <div class="pagination">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @size-change="fetchData"
          @current-change="fetchData"
        />
      </div>
    </el-card>
    
    <el-dialog title="批量录入成绩" v-model="batchDialogVisible" width="800px">
        <el-form :inline="true" :model="batchForm">
            <el-form-item label="课程">
                 <el-select v-model="batchForm.courseId" placeholder="选择课程">
                    <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
                 </el-select>
            </el-form-item>
            <el-form-item label="班级">
                <el-input v-model="batchForm.className" placeholder="班级名称" />
            </el-form-item>
            <el-form-item>
                <el-button type="primary" @click="loadStudentsForBatch">加载学生</el-button>
            </el-form-item>
        </el-form>
        
        <el-table :data="batchStudents" height="400">
            <el-table-column prop="studentName" label="姓名" />
            <el-table-column prop="studentNo" label="学号" />
            <el-table-column label="分数">
                <template #default="{ row }">
                    <el-input-number v-model="row.score" :min="0" :max="100" />
                </template>
            </el-table-column>
        </el-table>
        <template #footer>
            <el-button @click="batchDialogVisible = false">取消</el-button>
            <el-button type="primary" @click="submitBatch">提交录入</el-button>
        </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
