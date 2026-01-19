import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import router from '@/router'

const service = axios.create({
  baseURL: '/api',
  timeout: 5000
})

service.interceptors.request.use(
  (config) => {
    const store = useUserStore()
    if (store.token) {
      config.headers['Authorization'] = store.token
    }
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

service.interceptors.response.use(
  async (response) => {
    if (response.config.responseType === 'blob') {
      const contentType = response.headers['content-type']
      if (contentType && contentType.includes('application/json')) {
        const text = await response.data.text()
        try {
          const res = JSON.parse(text)
          if (res.code === 401) {
            const store = useUserStore()
            store.logout()
            return Promise.reject(new Error(res.message || '未登录'))
          } else {
            ElMessage.error(res.message || 'Error')
            return Promise.reject(new Error(res.message || 'Error'))
          }
        } catch (e) {
          return Promise.reject(e)
        }
      }
      return response.data
    }
    const res = response.data
    if (res.code === 200) {
      return res.data
    } else {
      ElMessage.error(res.message || 'Error')
      if (res.code === 401) {
        const store = useUserStore()
        store.logout()
      }
      return Promise.reject(new Error(res.message || 'Error'))
    }
  },
  (error) => {
    ElMessage.error(error.message)
    return Promise.reject(error)
  }
)

export default service
