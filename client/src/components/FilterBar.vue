<script setup>
import { ref, onMounted } from 'vue'
import { getCourseList, getStudentClasses } from '@/api'

const emit = defineEmits(['filter-change'])
const courses = ref([])
const classes = ref([])
const selectedClass = ref('')
const selectedCourse = ref(null)

const fetchOptions = async () => {
  try {
    const [courseRes, classRes] = await Promise.all([getCourseList(), getStudentClasses()])
    courses.value = courseRes || []
    classes.value = classRes || []
  } catch (e) {
    console.error(e)
  }
}

const handleChange = () => {
  emit('filter-change', {
    className: selectedClass.value || undefined,
    courseId: selectedCourse.value
  })
}

onMounted(fetchOptions)
</script>

<template>
  <div class="filter-bar">
    <el-select v-model="selectedClass" placeholder="选择班级" clearable class="filter-select" @change="handleChange">
      <el-option v-for="c in classes" :key="c" :label="c" :value="c" />
    </el-select>
    <el-select v-model="selectedCourse" placeholder="选择课程" clearable class="filter-select-course" @change="handleChange">
      <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
    </el-select>
  </div>
</template>

<style scoped>
.filter-bar {
  display: flex;
  align-items: center;
  margin-bottom: var(--space-4);
}

.filter-select {
  width: 180px;
}

.filter-select-course {
  width: 200px;
  margin-left: var(--space-3);
}
</style>
