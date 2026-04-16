<template>
  <div class="auth-page">
    <div class="auth-card">
      <h2 class="auth-title">加入 Nekova</h2>
      <p class="auth-subtitle">创建账号，开启您的探索之旅</p>

      <form @submit.prevent="handleRegister" class="auth-form">

        <div class="form-group">
          <label for="nickname">昵称</label>
          <input
            type="text"
            id="nickname"
            v-model="form.nickname"
            placeholder="如何称呼您？"
            required
          />
        </div>

        <div class="form-group">
          <label for="email">邮箱地址</label>
          <div class="input-with-btn">
            <input
              type="email"
              id="email"
              v-model="form.email"
              placeholder="your@email.com"
              required
            />
            <button
              type="button"
              class="code-btn"
              @click="sendCode"
              :disabled="codeCooldown > 0 || !canSendCode"
            >
              {{ codeCooldown > 0 ? `${codeCooldown}s` : '发送验证码' }}
            </button>
          </div>
        </div>

        <div class="form-group">
          <label for="code">验证码</label>
          <input
            type="text"
            id="code"
            v-model="form.code"
            placeholder="请输入验证码"
            required
          />
        </div>

        <div class="form-group">
          <label for="password">密码</label>
          <div class="password-input-wrapper">
            <input
              :type="showPassword ? 'text' : 'password'"
              id="password"
              v-model="form.password"
              placeholder="设置密码"
              required
            />
            <button
              type="button"
              class="pwd-toggle"
              @click="showPassword = !showPassword"
              :aria-label="showPassword ? '隐藏密码' : '显示密码'"
            >
              <svg v-if="!showPassword" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8S1 12 1 12z" />
                <circle cx="12" cy="12" r="3" />
              </svg>
              <svg v-else viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M17.94 17.94A10.94 10.94 0 0 1 12 20C5 20 1 12 1 12a21.8 21.8 0 0 1 5.06-6.94" />
                <path d="M9.9 4.24A10.94 10.94 0 0 1 12 4c7 0 11 8 11 8a21.77 21.77 0 0 1-2.16 3.19" />
                <line x1="1" y1="1" x2="23" y2="23" />
              </svg>
            </button>
          </div>
        </div>

        <div class="form-group">
          <label for="role">我是...</label>
          <select id="role" v-model="form.role" required>
            <option value="LEARNER">初学者</option>
            <option value="DEVELOPER">开发者</option>
            <option value="RESEARCHER">研究员</option>
          </select>
        </div>

        <button type="submit" class="submit-btn" :disabled="loading || !isFormComplete">
          {{ loading ? '注册中...' : '注册' }}
        </button>

        <div class="divider">
            <span>or</span>
        </div>

        <button type="button" class="github-btn" @click="handleGithubLogin">
            <span class="github-btn-content">
              <img :src="githubIcon" alt="GitHub" class="github-btn-icon" />
              <span>以 GitHub 继续</span>
            </span>
        </button>
      </form>

      <div class="auth-footer">
        已经有账号？ <router-link to="/login" class="link">直接登录</router-link>
      </div>
      <div v-if="errorMsg" class="error-msg">{{ errorMsg }}</div>
      <div v-if="successMsg" class="success-msg">{{ successMsg }}</div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import githubIcon from '../assets/icons/github.svg'

const router = useRouter()
const route = useRoute()

const loading = ref(false)
const errorMsg = ref('')
const successMsg = ref('')
const codeCooldown = ref(0)
const showPassword = ref(false)
const githubClientId = import.meta.env.VITE_GITHUB_CLIENT_ID || ''
const githubRedirectUri = import.meta.env.VITE_GITHUB_REDIRECT_URI || `${window.location.origin}/login`

const form = ref({
  nickname: '',
  email: '',
  password: '',
  role: 'LEARNER',
  code: ''
})

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

const isValidEmail = (value) => EMAIL_REGEX.test((value || '').trim())

const isFormComplete = computed(() => {
  return Boolean(
    form.value.nickname?.trim() &&
    form.value.email?.trim() &&
    form.value.password?.trim() &&
    form.value.code?.trim() &&
    form.value.role
  )
})

const canSendCode = computed(() => isValidEmail(form.value.email))

const validateRegisterForm = () => {
  if (!isFormComplete.value) {
    errorMsg.value = '请完整填写昵称、邮箱、验证码、密码和角色。'
    return false
  }
  if (!isValidEmail(form.value.email)) {
    errorMsg.value = '邮箱格式不正确，请检查后重试。'
    return false
  }
  if (form.value.password.trim().length < 6) {
    errorMsg.value = '密码至少需要 6 位。'
    return false
  }
  return true
}

onMounted(() => {
  if (route.query.role) {
    const roleMap = {
      'learner': 'LEARNER',
      'developer': 'DEVELOPER',
      'researcher': 'RESEARCHER'
    }
    // Handle specific query param if mapped, or default
    if (roleMap[route.query.role]) {
       form.value.role = roleMap[route.query.role]
    }
  }
})

const sendCode = async () => {
    errorMsg.value = ''
    successMsg.value = ''
    if (!isValidEmail(form.value.email)) {
      errorMsg.value = '请输入正确的邮箱格式后再发送验证码。'
      return
    }

    try {
        const res = await fetch('/api/auth/send-code', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ email: form.value.email.trim() })
        })
        if (!res.ok) throw new Error('Failed to send code')

        // Start cooldown after successful send only.
        codeCooldown.value = 60
        const interval = setInterval(() => {
          if (codeCooldown.value > 0) codeCooldown.value--
          else clearInterval(interval)
        }, 1000)

        successMsg.value = '验证码已发送至您的邮箱'
        setTimeout(() => successMsg.value = '', 3000)
    } catch (e) {
        errorMsg.value = '发送验证码失败，请重试'
        codeCooldown.value = 0
    }
}

const handleRegister = async () => {
  if (!validateRegisterForm()) return

  loading.value = true
  errorMsg.value = ''

  try {
    const response = await fetch('/api/auth/register', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        ...form.value,
        nickname: form.value.nickname.trim(),
        email: form.value.email.trim(),
        password: form.value.password.trim(),
        code: form.value.code.trim(),
      })
    })

    if (!response.ok) {
        throw new Error('Registration failed')
    }

    // Auto login or redirect to login? Let's redirect to login for simplicity
    successMsg.value = '注册成功！正在跳转登录页面...'
    setTimeout(() => {
        router.push('/login')
    }, 1500)

  } catch (err) {
    errorMsg.value = '注册失败，请检查输入或验证码。'
  } finally {
    loading.value = false
  }
}

const handleGithubLogin = () => {
    if (!githubClientId) {
      errorMsg.value = '缺少 GitHub Client ID，请先配置 VITE_GITHUB_CLIENT_ID。'
      return
    }
    const redirect = encodeURIComponent(githubRedirectUri)
    window.location.href = `https://github.com/login/oauth/authorize?client_id=${githubClientId}&redirect_uri=${redirect}&scope=read:user user:email`
}
</script>

<style scoped>
.auth-page {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 80vh;
}

.auth-card {
  width: 100%;
  max-width: 700px; /* Widen the container */
  background: transparent; /* Remove background */
  padding: 40px;
  border-radius: 0;
  box-shadow: none; /* Remove shadow */
  text-align: center;
}

.auth-title {
  font-family: Georgia, "Times New Roman", serif;
  font-size: 2.5rem;
  color: #21242c;
  margin-bottom: 12px;
}

.auth-subtitle {
  color: #4a4f5a;
  margin-bottom: 24px;
}

.auth-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
  text-align: left;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.form-group label {
  font-size: 0.9rem;
  font-weight: 600;
  color: #21242c;
}

.form-group input, .form-group select {
  padding: 12px;
  border: 1px solid #dce8ff;
  border-radius: 6px;
  font-size: 1rem;
  background: #f2f7ff;
  width: 100%;
  transition: all 0.2s;
  box-sizing: border-box; /* Important */
}

.form-group input:focus, .form-group select:focus {
  outline: none;
  background: #ffffff;
  border-color: #1865f2;
  box-shadow: 0 0 0 3px rgba(24, 101, 242, 0.1);
}

.password-input-wrapper {
  position: relative;
}

.password-input-wrapper input {
  padding-right: 42px;
}

.pwd-toggle {
  position: absolute;
  right: 10px;
  top: 50%;
  transform: translateY(-50%);
  border: none;
  background: transparent;
  color: #64748b;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.input-with-btn {
  display: flex;
  gap: 10px;
}

.input-with-btn input {
  flex: 1;
}

.code-btn {
  white-space: nowrap;
  padding: 0 16px;
  background-color: white;
  border: 1px solid #1865f2;
  color: #1865f2;
  border-radius: 6px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}

.code-btn:hover:not(:disabled) {
  background-color: #f2f7ff;
}

.code-btn:disabled {
  border-color: #ccc;
  color: #ccc;
  cursor: not-allowed;
}

.submit-btn {
  margin-top: 10px;
  padding: 14px;
  background-color: #1865f2;
  color: white;
  border: none;
  border-radius: 6px;
  font-size: 1rem;
  font-weight: 600;
  cursor: pointer;
  transition: background-color 0.2s;
}

.submit-btn:hover:not(:disabled) {
  background-color: #104eb0;
}

.submit-btn:disabled {
  background-color: #a0c4ff;
  cursor: not-allowed;
}

.divider {
    display: flex;
    align-items: center;
    text-align: center;
    margin: 20px 0;
    color: #4a4f5a;
    font-size: 0.9rem;
}
.divider::before, .divider::after {
    content: '';
    flex: 1;
    border-bottom: 1px solid #dce8ff;
}
.divider span {
    padding: 0 10px;
}

.github-btn {
    padding: 14px;
    background-color: #2da44e; /* GitHub Green */
    color: white;
    border: none;
    border-radius: 6px;
    font-size: 1rem;
    font-weight: 600;
    cursor: pointer;
    transition: background-color 0.2s;
    width: 100%;
}

.github-btn-content {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
}

.github-btn-icon {
    width: 18px;
    height: 18px;
    flex-shrink: 0;
}

.github-btn:hover {
    background-color: #2c974b;
}

.auth-footer {
  margin-top: 24px;
  font-size: 0.95rem;
  color: #4a4f5a;
}

.link {
  color: #1865f2;
  font-weight: 600;
  text-decoration: none;
}

.link:hover {
  text-decoration: underline;
}

.error-msg {
  color: #e55c3c;
  margin-top: 16px;
  font-size: 0.9rem;
}

.success-msg {
  color: #3eaf7c;
  margin-top: 16px;
  font-size: 0.9rem;
}
</style>

