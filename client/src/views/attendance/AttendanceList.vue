<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { getAttendancePage, addAttendance, updateAttendance, deleteAttendance } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRoute } from 'vue-router'

const route = useRoute()
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const queryParams = reactive({
  page: 1,
  pageSize: 10,
  name: ''
})

const dialogVisible = ref(false)
const formRef = ref(null)
const form = reactive({
  id: null,
  studentId: null,
  attendanceDate: '',
  status: 1
})

const rules = {
  studentId: [{ required: true, message: '请输入学生ID', trigger: 'blur' }],
  attendanceDate: [{ required: true, message: '请选择日期', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

const statusMap = {
  1: '正常',
  2: '迟到',
  3: '早退',
  4: '请假',
  5: '缺勤'
}

const statusOptions = [
  { value: 1, label: '正常' },
  { value: 2, label: '迟到' },
  { value: 3, label: '早退' },
  { value: 4, label: '请假' },
  { value: 5, label: '缺勤' }
]

const loadData = async () => {
  loading.value = true
  try {
    const res = await getAttendancePage(queryParams)
    tableData.value = res.list
    total.value = res.total
  } catch (error) {
    console.error(error)
  }
  loading.value = false
}

const handleSearch = () => {
  queryParams.page = 1
  loadData()
}

const handleAdd = () => {
  form.id = null
  form.studentId = null
  form.attendanceDate = new Date().toISOString().split('T')[0]
  form.status = 1
  dialogVisible.value = true
}

const handleEdit = (row) => {
  form.id = row.id
  form.studentId = row.studentId
  form.attendanceDate = row.attendanceDate
  form.status = row.status
  dialogVisible.value = true
}

const handleDelete = (row) => {
  ElMessageBox.confirm('确认删除该记录吗?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    await deleteAttendance(row.id)
    ElMessage.success('删除成功')
    loadData()
  })
}

const handleSubmit = () => {
  formRef.value.validate(async (valid) => {
    if (valid) {
      if (form.id) {
        await updateAttendance(form)
        ElMessage.success('更新成功')
      } else {
        await addAttendance(form)
        ElMessage.success('添加成功')
      }
      dialogVisible.value = false
      loadData()
    }
  })
}

const handleCurrentChange = (val) => {
  queryParams.page = val
  loadData()
}

onMounted(() => {
  loadData()
})
</script>

<template>
  <el-card class="app-container" shadow="hover">
    <div class="filter-container">
      <el-input v-model="queryParams.name" placeholder="学生姓名" style="width: 200px;" class="filter-item" @keyup.enter="handleSearch" />
      <el-button type="primary" class="filter-item" @click="handleSearch">搜索</el-button>
      <el-button type="success" class="filter-item" @click="handleAdd">新增考勤</el-button>
    </div>

    <el-table v-loading="loading" :data="tableData" border style="width: 100%">
      <el-table-column prop="studentName" label="学生姓名" />
      <el-table-column prop="studentNo" label="学号" />
      <el-table-column prop="className" label="班级" />
      <el-table-column prop="attendanceDate" label="日期" />
      <el-table-column prop="status" label="状态">
        <template #default="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : (scope.row.status === 5 ? 'danger' : 'warning')">
            {{ statusMap[scope.row.status] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180">
        <template #default="scope">
          <el-button size="small" @click="handleEdit(scope.row)">编辑</el-button>
          <el-button size="small" type="danger" @click="handleDelete(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-container">
      <el-pagination
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.pageSize"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="handleCurrentChange"
      />
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑考勤' : '新增考勤'" width="500px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="80px">
        <el-form-item label="学生ID" prop="studentId">
          <el-input v-model="form.studentId" placeholder="请输入学生ID (暂时手动输入)" />
        </el-form-item>
        <el-form-item label="日期" prop="attendanceDate">
          <el-date-picker v-model="form.attendanceDate" type="date" placeholder="选择日期" value-format="YYYY-MM-DD" style="width: 100%"/>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" placeholder="请选择状态" style="width: 100%">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit">确定</el-button>
        </span>
      </template>
    </el-dialog>
  </el-card>
</template>

<style scoped>
.filter-container {
  margin-bottom: 20px;
  display: flex;
  gap: 10px;
}
.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
