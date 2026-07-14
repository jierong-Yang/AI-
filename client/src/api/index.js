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

export const getPostPage = (params) => request.get('/post/page', { params })
export const addPost = (data) => request.post('/post', data)
export const deletePost = (id) => request.delete(`/post/${id}`)
export const replyPost = (data) => request.post('/post/reply', data)

export const getLogPage = (params) => request.get('/log/page', { params })

// Analytics APIs
export const getAnalyticsKpi = () => request.get('/analytics/kpi')
export const getGradeDistribution = (params) => request.get('/analytics/grades/distribution', { params })
export const getGradeTrend = (params) => request.get('/analytics/grades/trend', { params })
export const getGradeRanking = (params) => request.get('/analytics/grades/ranking', { params })
export const getGradeCompare = (params) => request.get('/analytics/grades/compare', { params })

export const streamAiAssistant = async (data, token, onEvent) => {
  const response = await fetch('/api/ai/assistant/stream', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: token
    },
    body: JSON.stringify(data)
  })

  if (!response.ok || !response.body) {
    throw new Error('AI Assistant request failed')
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
        const content = line.slice(5).trim()
        if (!content) continue
        try {
          if (content.startsWith('{')) {
             const json = JSON.parse(content)
             onEvent(json)
          } else {
             onEvent({ type: 'answer', content })
          }
        } catch (e) {
           console.error("Stream parse error", e)
        }
      }
    }
  }
}
