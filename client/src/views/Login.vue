<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { login } from '@/api'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'

const router = useRouter()
const userStore = useUserStore()

const form = reactive({
  username: '',
  password: '',
  rememberMe: false
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const formRef = ref(null)
const loading = ref(false)

const handleLogin = () => {
  formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const token = await login({
          username: form.username,
          password: form.password
        })
        // Need to parse token to get user info
        // Fix for UTF-8 characters (like Chinese names) in JWT payload
        const base64Url = token.split('.')[1]
        const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/')
        const jsonPayload = decodeURIComponent(atob(base64).split('').map(function(c) {
            return '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2)
        }).join(''))
        
        const payload = JSON.parse(jsonPayload)
        
        userStore.setToken(token)
        userStore.setUserInfo({
          id: payload.id,
          username: payload.username,
          role: payload.role,
          name: payload.name
        })
        
        if (form.rememberMe) {
          localStorage.setItem('remembered_username', form.username)
        } else {
          localStorage.removeItem('remembered_username')
        }

        ElMessage.success('登录成功')
        router.push('/')
      } catch (e) {
        console.error(e)
      } finally {
        loading.value = false
      }
    }
  })
}

// Load remembered username if exists
const savedUsername = localStorage.getItem('remembered_username')
if (savedUsername) {
  form.username = savedUsername
  form.rememberMe = true
}
</script>

<template>
  <div class="login-container">
    <div class="login-card">
      <div class="login-header">
        <h1 class="app-title">SGMS</h1>
        <p class="app-subtitle">学生成绩管理系统</p>
      </div>
      
      <el-form :model="form" :rules="rules" ref="formRef" size="large" class="login-form">
        <el-form-item prop="username">
          <el-input 
            v-model="form.username" 
            placeholder="用户名" 
            :prefix-icon="User"
            class="minimal-input"
          />
        </el-form-item>
        <el-form-item prop="password">
          <el-input 
            v-model="form.password" 
            type="password" 
            placeholder="密码" 
            :prefix-icon="Lock" 
            show-password 
            @keyup.enter="handleLogin"
            class="minimal-input"
          />
        </el-form-item>
        
        <div class="form-options">
          <el-checkbox v-model="form.rememberMe" label="记住我" size="default" />
          <a href="#" class="forgot-password" @click.prevent="ElMessage.info('请联系管理员重置密码')">忘记密码?</a>
        </div>

        <el-form-item>
          <el-button type="primary" :loading="loading" class="login-btn" @click="handleLogin">
            登 录
          </el-button>
        </el-form-item>
      </el-form>
      
      <div class="login-footer">
        <span class="copyright">© 2024 SGMS. All rights reserved.</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.login-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: var(--bg-page);
  padding: var(--space-6);
}

.login-card {
  width: 100%;
  max-width: 400px;
  background: var(--bg-card);
  padding: var(--space-8);
  border-radius: var(--border-radius);
  border: 1px solid var(--border-color);
  box-shadow: var(--shadow-1);
}

.login-header {
  text-align: center;
  margin-bottom: var(--space-8);
}

.app-title {
  font-size: var(--text-xl);
  font-weight: 600;
  color: var(--text-primary);
  margin: 0 0 var(--space-2) 0;
  letter-spacing: 1px;
}

.app-subtitle {
  font-size: var(--text-sm);
  color: var(--text-tertiary);
  margin: 0;
  font-weight: 400;
}

.login-form {
  margin-bottom: var(--space-6);
}

.minimal-input :deep(.el-input__wrapper) {
  box-shadow: 0 0 0 1px var(--border-color) inset;
  transition: all 0.2s;
}

.minimal-input :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px var(--color-primary) inset;
}

.form-options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--space-6);
}

.forgot-password {
  font-size: var(--text-sm);
  color: var(--text-tertiary);
  transition: color 0.3s;
}

.forgot-password:hover {
  color: var(--color-primary);
}

.login-btn {
  width: 100%;
  font-weight: 500;
  letter-spacing: 2px;
  height: 44px;
}

.login-footer {
  text-align: center;
  margin-top: var(--space-8);
}

.copyright {
  font-size: var(--text-xs);
  color: var(--text-tertiary);
}

@media (max-width: 480px) {
  .login-card {
    padding: var(--space-6);
    box-shadow: none;
    background: transparent;
  }
  
  .login-container {
    background-color: var(--bg-card);
    align-items: flex-start;
    padding-top: 60px;
  }
}
</style>
