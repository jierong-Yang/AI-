import request from '@/utils/request'

export const login = (data) => request.post('/login', data)

export const getUserPage = (params) => request.get('/user/page', { params })
export const addUser = (data) => request.post('/user', data)
export const updateUser = (data) => request.put('/user', data)
export const deleteUser = (id) => request.delete(`/user/${id}`)

export const getStudentPage = (params) => request.get('/student/page', { params })
export const addStudent = (data) => request.post('/student', data)
export const updateStudent = (data) => request.put('/student', data)
export const deleteStudent = (id) => request.delete(`/student/${id}`)
export const exportStudents = () => request.get('/student/export', { responseType: 'blob' })
export const getStudentClasses = () => request.get('/student/classes')

export const getCoursePage = (params) => request.get('/course/page', { params })
export const getCourseList = () => request.get('/course/list')
export const addCourse = (data) => request.post('/course', data)
export const updateCourse = (data) => request.put('/course', data)
export const deleteCourse = (id) => request.delete(`/course/${id}`)

export const getGradePage = (params) => request.get('/grade/page', { params })
export const updateGrade = (data) => request.put('/grade', data)
export const deleteGrade = (id) => request.delete(`/grade/${id}`)
export const addGradeBatch = (data) => request.post('/grade/batch', data)
export const exportGrades = (params) => request.get('/grade/export', { params, responseType: 'blob' })
export const getGradeStats = (params) => request.get('/grade/stats', { params })
export const getMyGrades = () => request.get('/grade/my')
export const exportMyGradesPdf = () => request.get('/grade/export/pdf', { responseType: 'blob' })

export const getAttendancePage = (params) => request.get('/attendance/page', { params })
export const addAttendance = (data) => request.post('/attendance', data)
export const updateAttendance = (data) => request.put('/attendance', data)
export const deleteAttendance = (id) => request.delete(`/attendance/${id}`)

export const getPostPage = (params) => request.get('/post/page', { params })
export const addPost = (data) => request.post('/post', data)
export const deletePost = (id) => request.delete(`/post/${id}`)
export const replyPost = (data) => request.post('/post/reply', data)

export const getStudentAdvice = (data) => request.post('/ai/student-advice', data)

export const streamClassAnalysis = async (data, token, onChunk) => {
  const response = await fetch('/api/ai/class-analysis/stream', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: token
    },
    body: JSON.stringify(data)
  })

  if (!response.ok || !response.body) {
    throw new Error('Analysis request failed')
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''

  while (true) {
    const { done, value } = await reader.read()
    if (done) break

    const chunk = decoder.decode(value, { stream: true })
    buffer += chunk
    const lines = buffer.split('\n')
    buffer = lines.pop() || ''

    for (const line of lines) {
      if (line.startsWith('data:')) {
        const content = line.slice(5)
        if (!content.trim()) continue
        try {
          const json = JSON.parse(content)
          if (json.text) {
            onChunk(json.text)
          }
        } catch (e) {
          onChunk(content)
        }
      }
    }
  }
}
