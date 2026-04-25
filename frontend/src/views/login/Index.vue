<template>
  <div class="login-container">
    <div class="login-box">
      <div class="login-header">
        <h2>企业内部审批流平台</h2>
        <p>Enterprise Approval Platform</p>
      </div>
      <el-form ref="loginFormRef" :model="loginForm" :rules="loginRules" class="login-form">
        <el-form-item prop="username">
          <el-input
            v-model="loginForm.username"
            placeholder="请输入用户名"
            prefix-icon="User"
            size="large"
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            placeholder="请输入密码"
            prefix-icon="Lock"
            size="large"
            show-password
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-form-item v-if="captchaEnabled">
          <div class="captcha-container">
            <el-input
              v-model="loginForm.code"
              placeholder="请输入验证码"
              prefix-icon="Key"
              size="large"
              @keyup.enter="handleLogin"
            />
            <img :src="captchaUrl" class="captcha-img" @click="refreshCaptcha" alt="验证码" />
          </div>
        </el-form-item>
        <el-form-item>
          <el-checkbox v-model="loginForm.rememberMe" class="remember-me">记住密码</el-checkbox>
        </el-form-item>
        <el-form-item>
          <el-button
            type="primary"
            size="large"
            :loading="loading"
            class="login-btn"
            @click="handleLogin"
          >
            {{ loading ? '登录中...' : '登 录' }}
          </el-button>
        </el-form-item>
      </el-form>
      <div class="login-footer">
        <p>© 2024 企业审批流平台 版权所有</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store'

const router = useRouter()
const userStore = useUserStore()

const loginFormRef = ref(null)
const loading = ref(false)
const captchaEnabled = ref(false)
const captchaUrl = ref('')

const loginForm = reactive({
  username: 'admin',
  password: '123456',
  code: '',
  uuid: '',
  rememberMe: false
})

const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

onMounted(() => {
  const savedUsername = localStorage.getItem('savedUsername')
  const savedPassword = localStorage.getItem('savedPassword')
  const savedRememberMe = localStorage.getItem('savedRememberMe')
  
  if (savedRememberMe === 'true') {
    loginForm.username = savedUsername || ''
    loginForm.password = savedPassword || ''
    loginForm.rememberMe = true
  }
})

const getCaptcha = () => {
  captchaUrl.value = `/api/captcha/image?uuid=${loginForm.uuid}`
}

const refreshCaptcha = () => {
  loginForm.uuid = Date.now().toString()
  getCaptcha()
}

const handleLogin = async () => {
  if (!loginFormRef.value) return
  
  await loginFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        await userStore.login({
          username: loginForm.username,
          password: loginForm.password,
          code: loginForm.code,
          uuid: loginForm.uuid
        })
        
        if (loginForm.rememberMe) {
          localStorage.setItem('savedUsername', loginForm.username)
          localStorage.setItem('savedPassword', loginForm.password)
          localStorage.setItem('savedRememberMe', 'true')
        } else {
          localStorage.removeItem('savedUsername')
          localStorage.removeItem('savedPassword')
          localStorage.removeItem('savedRememberMe')
        }
        
        ElMessage.success('登录成功')
        router.push('/')
      } catch (error) {
        console.error('Login error:', error)
        if (captchaEnabled.value) {
          refreshCaptcha()
        }
      } finally {
        loading.value = false
      }
    }
  })
}
</script>

<style lang="scss" scoped>
.login-container {
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  justify-content: center;
  align-items: center;
}

.login-box {
  width: 400px;
  background-color: #fff;
  border-radius: 10px;
  box-shadow: 0 15px 35px rgba(0, 0, 0, 0.2);
  padding: 40px;
}

.login-header {
  text-align: center;
  margin-bottom: 30px;

  h2 {
    color: #333;
    font-size: 24px;
    margin-bottom: 10px;
  }

  p {
    color: #999;
    font-size: 14px;
  }
}

.login-form {
  .captcha-container {
    display: flex;
    gap: 10px;

    .captcha-img {
      width: 120px;
      height: 40px;
      cursor: pointer;
      border-radius: 4px;
    }
  }

  .remember-me {
    color: #606266;
  }

  .login-btn {
    width: 100%;
  }
}

.login-footer {
  text-align: center;
  margin-top: 30px;
  padding-top: 20px;
  border-top: 1px solid #eee;

  p {
    color: #999;
    font-size: 12px;
  }
}
</style>
