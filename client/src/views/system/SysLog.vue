<template>
  <div>
    <div class="sys-log-header">
      <h2>系统日志</h2>
      <div class="search-box">
        <el-input v-model="query.username" placeholder="搜索用户名" style="width: 200px" clearable @clear="handleSearch" @keyup.enter="handleSearch" />
        <el-button type="primary" @click="handleSearch" style="margin-left: 10px">搜索</el-button>
        <el-button @click="handleReset">重置</el-button>
      </div>
    </div>

    <el-card>
      <el-table :data="tableData" style="width: 100%" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="操作用户" width="120">
          <template #default="scope">
            <el-tag size="small">{{ scope.row.username }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="operation" label="操作内容" width="180" />
        <el-table-column prop="method" label="请求方法" show-overflow-tooltip />
        <el-table-column prop="params" label="请求参数" show-overflow-tooltip />
        <el-table-column prop="time" label="耗时(ms)" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.time > 1000 ? 'danger' : 'success'" size="small">{{ scope.row.time }}ms</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="操作时间" width="180" />
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getLogPage } from '@/api'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const query = reactive({
  page: 1,
  pageSize: 10,
  username: ''
})

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getLogPage(query)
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
  query.username = ''
  handleSearch()
}

const handleSizeChange = (val) => {
  query.pageSize = val
  fetchData()
}

const handleCurrentChange = (val) => {
  query.page = val
  fetchData()
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.sys-log-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}
.sys-log-header h2 {
  margin: 0;
}
.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
