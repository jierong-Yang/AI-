<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getStudentPage, addStudent, updateStudent, deleteStudent, exportStudents, getStudentClasses } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as XLSX from 'xlsx'
import { useUserStore } from '@/store/user'
import { watch } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
watch(
  () => route.path,
  (newPath) => {
    if (newPath === '/student') {
      fetchData()
    }
  }
)

const userStore = useUserStore()
const isAdmin = userStore.userInfo.role === 'ADMIN'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const classOptions = ref([]) // Add class options
const query = reactive({
  page: 1,
  pageSize: 10,
  name: '',
  studentNo: '',
  className: ''
})

const fetchClasses = async () => {
  try {
    const res = await getStudentClasses()
    classOptions.value = res
  } catch (error) {
    console.error('Failed to fetch classes', error)
  }
}

const dialogVisible = ref(false)
const dialogTitle = ref('新增学生')
const formRef = ref(null)
const form = reactive({
  id: null,
  studentNo: '',
  name: '',
  gender: 1,
  age: 18,
  phone: '',
  className: ''
})

const rules = {
  studentNo: [{ required: true, message: '请输入学号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  age: [
    { required: true, message: '请输入年龄', trigger: 'blur' },
    { type: 'number', min: 15, max: 30, message: '年龄必须在15-30岁之间', trigger: 'blur' }
  ],
  phone: [{ pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }]
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getStudentPage(query)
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

const handleReset = () => {
  query.name = ''
  query.studentNo = ''
  query.className = ''
  handleSearch()
}

const handleAdd = () => {
  dialogTitle.value = '新增学生'
  form.id = null
  form.studentNo = ''
  form.name = ''
  form.gender = 1
  form.age = 18
  form.phone = ''
  form.className = ''
  dialogVisible.value = true
}

const handleEdit = (row) => {
  dialogTitle.value = '编辑学生'
  Object.assign(form, row)
  dialogVisible.value = true
}

const handleDelete = (id) => {
  ElMessageBox.confirm('确认删除该学生吗？', '提示', {
    type: 'warning'
  }).then(async () => {
    await deleteStudent(id)
    ElMessage.success('删除成功')
    fetchData()
  })
}

const handleSelectionChange = (val) => {
  // Store selected rows if needed for bulk delete/export
}

const submitForm = () => {
  formRef.value.validate(async (valid) => {
    if (valid) {
      if (form.id) {
        await updateStudent(form)
        ElMessage.success('修改成功')
      } else {
        await addStudent(form)
        ElMessage.success('新增成功')
      }
      dialogVisible.value = false
      fetchData()
    }
  })
}

const handleExport = async () => {
  try {
    const res = await exportStudents()
    const url = window.URL.createObjectURL(new Blob([res]))
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', '学生信息.xlsx')
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
  } catch (error) {
    console.error('Export failed', error)
    ElMessage.error('导出失败')
  }
}

const handleImportSuccess = () => {
  ElMessage.success('导入成功')
  fetchData()
}

const beforeUpload = (file) => {
  const isExcel = file.type === 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' || file.type === 'application/vnd.ms-excel'
  if (!isExcel) {
    ElMessage.error('只能上传xlsx/xls文件!')
  }
  return isExcel
}

onMounted(() => {
  fetchData()
  fetchClasses()
})
</script>

<template>
  <div>
    <el-card shadow="hover">
      <el-form :inline="true" :model="query">
        <el-form-item label="学号">
          <el-input v-model="query.studentNo" placeholder="精确查询" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="query.name" placeholder="模糊查询" />
        </el-form-item>
        <el-form-item label="班级">
          <el-select v-model="query.className" placeholder="班级名称" clearable @change="handleSearch">
            <el-option v-for="item in classOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
          <template v-if="isAdmin">
            <el-button type="success" @click="handleAdd">新增</el-button>
            <el-button type="warning" @click="handleExport">导出</el-button>
            <el-upload
              action="/api/student/import"
              :headers="{ Authorization: userStore.token }"
              :show-file-list="false"
              :on-success="handleImportSuccess"
              :before-upload="beforeUpload"
              style="display: inline-block; margin-left: 10px;"
            >
              <el-button type="info">导入</el-button>
            </el-upload>
          </template>
        </el-form-item>
      </el-form>

      <el-table :data="tableData" v-loading="loading" border @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" />
        <el-table-column prop="studentNo" label="学号" width="120" />
        <el-table-column prop="name" label="姓名" width="120" />
        <el-table-column prop="gender" label="性别" width="80">
          <template #default="{ row }">
            {{ row.gender === 1 ? '男' : '女' }}
          </template>
        </el-table-column>
        <el-table-column prop="age" label="年龄" width="80" />
        <el-table-column prop="className" label="班级" width="120" />
        <el-table-column prop="phone" label="手机号" width="150" />
        <el-table-column label="操作" width="200" fixed="right" v-if="isAdmin">
          <template #default="{ row }">
            <el-button type="primary" link @click="handleEdit(row)">编辑</el-button>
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

    <el-dialog :title="dialogTitle" v-model="dialogVisible" width="500px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="80px">
        <el-form-item label="学号" prop="studentNo">
          <el-input v-model="form.studentNo" />
        </el-form-item>
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="性别" prop="gender">
          <el-radio-group v-model="form.gender">
            <el-radio :label="1">男</el-radio>
            <el-radio :label="2">女</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="年龄" prop="age">
          <el-input-number v-model="form.age" :min="15" :max="30" />
        </el-form-item>
        <el-form-item label="班级" prop="className">
           <el-input v-model="form.className" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm">确定</el-button>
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
