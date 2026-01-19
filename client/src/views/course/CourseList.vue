<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getCoursePage, addCourse, updateCourse, deleteCourse } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const isAdmin = userStore.userInfo.role === 'ADMIN'
const isTeacher = userStore.userInfo.role === 'TEACHER'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const query = reactive({
  page: 1,
  pageSize: 10,
  name: ''
})

const dialogVisible = ref(false)
const dialogTitle = ref('新增课程')
const formRef = ref(null)
const form = reactive({
  id: null,
  courseNo: '',
  name: '',
  teacherName: ''
})

const rules = {
  courseNo: [{ required: true, message: '请输入课程编号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
  teacherName: [{ required: true, message: '请输入任课教师', trigger: 'blur' }]
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getCoursePage(query)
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

const handleAdd = () => {
  dialogTitle.value = '新增课程'
  form.id = null
  form.courseNo = ''
  form.name = ''
  form.teacherName = isTeacher ? userStore.userInfo.name : ''
  dialogVisible.value = true
}

const handleEdit = (row) => {
  dialogTitle.value = '编辑课程'
  Object.assign(form, row)
  dialogVisible.value = true
}

const handleDelete = (id) => {
  ElMessageBox.confirm('确认删除该课程吗？', '提示', {
    type: 'warning'
  }).then(async () => {
    await deleteCourse(id)
    ElMessage.success('删除成功')
    fetchData()
  })
}

const submitForm = () => {
  formRef.value.validate(async (valid) => {
    if (valid) {
      if (form.id) {
        await updateCourse(form)
        ElMessage.success('修改成功')
      } else {
        await addCourse(form)
        ElMessage.success('新增成功')
      }
      dialogVisible.value = false
      fetchData()
    }
  })
}

onMounted(() => {
  fetchData()
})

import { watch } from 'vue'
import { useRoute } from 'vue-router'
const route = useRoute()
watch(
  () => route.path,
  (newPath) => {
    if (newPath === '/course') {
      fetchData()
    }
  }
)
</script>

<template>
  <div>
    <el-card shadow="hover">
      <el-form :inline="true" :model="query">
        <el-form-item label="课程名称">
          <el-input v-model="query.name" placeholder="模糊查询" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button type="success" @click="handleAdd">新增</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="tableData" v-loading="loading" border>
        <el-table-column prop="courseNo" label="课程编号" width="150" />
        <el-table-column prop="name" label="课程名称" />
        <el-table-column prop="teacherName" label="任课教师" width="150" />
        <el-table-column label="操作" width="200">
          <template #default="{ row }">
            <el-button type="primary" link @click="handleEdit(row)">编辑</el-button>
            <el-button v-if="isAdmin" type="danger" link @click="handleDelete(row.id)">删除</el-button>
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
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="课程编号" prop="courseNo">
          <el-input v-model="form.courseNo" />
        </el-form-item>
        <el-form-item label="课程名称" prop="name">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="任课教师" prop="teacherName">
          <el-input v-model="form.teacherName" :disabled="isTeacher" :placeholder="isTeacher ? '自动填充' : ''"/>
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
