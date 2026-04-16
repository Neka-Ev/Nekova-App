<template>
  <div class="auth-page">
    <div class="auth-card">
      <h2 class="auth-title">欢迎回来</h2>
      <p class="auth-subtitle">登录 Nekova 继续您的学习旅程</p>

      <form @submit.prevent="handleLogin" class="auth-form">
        <div class="form-group">
          <label for="email">邮箱地址</label>
          <input
            type="email"
            id="email"
            v-model="form.email"
            placeholder="your@email.com"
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
              placeholder="••••••••"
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

        <div class="forgot-row">
          <router-link to="/reset-password" class="forgot-link">忘记密码？</router-link>
        </div>

        <button type="submit" class="submit-btn" :disabled="loading">
          {{ loading ? '登录中...' : '登录' }}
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
        还没有账号？ <router-link to="/register" class="link">立即注册</router-link>
      </div>
      <div v-if="errorMsg" class="error-msg">{{ errorMsg }}</div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { trackEvent, flushTelemetryQueue } from '../services/userTelemetryService'
import githubIcon from '../assets/icons/github.svg'

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const errorMsg = ref('')
const showPassword = ref(false)
const githubClientId = import.meta.env.VITE_GITHUB_CLIENT_ID || ''
const githubRedirectUri = import.meta.env.VITE_GITHUB_REDIRECT_URI || `${window.location.origin}/login`
const GITHUB_LOGIN_FLOW_KEY = 'github_login_flow'
const GITHUB_ROLE_PENDING_KEY = 'github_role_pending'

onMounted(async () => {
    // Check for GitHub callback code
    const code = route.query.code;
    if (code) {
        loading.value = true;
        try {
            // Retrieve pending role if any (from register page)
            const role = localStorage.getItem('pending_role');
            localStorage.removeItem('pending_role'); // Clear it

            const response = await fetch('/api/auth/login/github', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ code, role })
            });

            if (!response.ok) {
              const errorText = await response.text()
              throw new Error(errorText || `GitHub login failed (${response.status})`)
            }

            const data = await response.json();
            localStorage.setItem('user', JSON.stringify(data));
            trackEvent('login_success', { source: 'github' })
            flushTelemetryQueue()
            // Only open role panel when backend confirms this GitHub account is newly created.
            const shouldOpenRoleSelection = Boolean(data.githubRoleSelectionRequired)
            if (shouldOpenRoleSelection) {
                sessionStorage.setItem(GITHUB_ROLE_PENDING_KEY, '1')
                router.replace({
                    path: '/',
                    query: { github_role_pending: '1' }
                })
            } else {
                sessionStorage.removeItem(GITHUB_ROLE_PENDING_KEY)
                router.push('/')
            }
        } catch (err) {
          errorMsg.value = err?.message || 'GitHub 登录失败，请重试。';
        } finally {
            sessionStorage.removeItem(GITHUB_LOGIN_FLOW_KEY)
            loading.value = false;
        }
    }
})

const form = ref({
  email: '',
  password: ''
})

const handleLogin = async () => {
  loading.value = true
  errorMsg.value = ''

  try {
    const response = await fetch('/api/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(form.value)
    })

    if (!response.ok) {
        throw new Error('Login failed')
    }

    const data = await response.json()
    // Storing token - in a real app, use Pinia or Vuex
    localStorage.setItem('user', JSON.stringify(data))
    trackEvent('login_success', { source: 'password' })
    flushTelemetryQueue()

    router.push('/')
  } catch (err) {
    errorMsg.value = '登录失败，请检查邮箱或密码。'
  } finally {
    loading.value = false
  }
}

const handleGithubLogin = () => {
    if (!githubClientId) {
      errorMsg.value = '缺少 GitHub Client ID，请先配置 VITE_GITHUB_CLIENT_ID。'
      return
    }
    sessionStorage.setItem(GITHUB_LOGIN_FLOW_KEY, '1')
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
  max-width: 800px; /* Widen the container */
  background: transparent; /* Remove background for borderless feel */
  padding: 40px;
  border-radius: 0; /* Remove border radius */
  box-shadow: none; /* Remove shadow */
  text-align: center;
}

.auth-title {
  font-family: Georgia, "Times New Roman", serif;
  font-size: 2.5rem; /* Larger title */
  color: #21242c;
  margin-bottom: 12px;
}

.auth-subtitle {
  color: #4a4f5a;
  margin-bottom: 32px;
}

.auth-form {
  display: flex;
  flex-direction: column;
  gap: 20px;
  text-align: left;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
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

.forgot-row {
  margin-top: -6px;
  text-align: right;
}

.forgot-link {
  color: #64748b;
  font-size: 0.85rem;
  text-decoration: none;
}

.forgot-link:hover {
  color: #475569;
  text-decoration: underline;
}

.form-group input:focus, .form-group select:focus {
  outline: none;
  background: #ffffff;
  border-color: #1865f2;
  box-shadow: 0 0 0 3px rgba(24, 101, 242, 0.1);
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
</style>
