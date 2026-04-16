<template>
  <div class="auth-page">
    <div class="auth-card">
      <h2 class="auth-title">重置密码</h2>
      <p class="auth-subtitle">通过邮箱验证码设置新密码</p>

      <form @submit.prevent="handleReset" class="auth-form">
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
            placeholder="请输入 6 位验证码"
            required
          />
        </div>

        <div class="form-group">
          <label for="newPassword">新密码</label>
          <div class="password-input-wrapper">
            <input
              :type="showNewPassword ? 'text' : 'password'"
              id="newPassword"
              v-model="form.newPassword"
              placeholder="至少 6 位"
              required
            />
            <button
              type="button"
              class="pwd-toggle"
              @click="showNewPassword = !showNewPassword"
              :aria-label="showNewPassword ? '隐藏密码' : '显示密码'"
            >
              <svg v-if="!showNewPassword" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2">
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
          <label for="confirmPassword">确认新密码</label>
          <div class="password-input-wrapper">
            <input
              :type="showConfirmPassword ? 'text' : 'password'"
              id="confirmPassword"
              v-model="form.confirmPassword"
              placeholder="再次输入新密码"
              required
            />
            <button
              type="button"
              class="pwd-toggle"
              @click="showConfirmPassword = !showConfirmPassword"
              :aria-label="showConfirmPassword ? '隐藏密码' : '显示密码'"
            >
              <svg v-if="!showConfirmPassword" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2">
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

        <button type="submit" class="submit-btn" :disabled="loading">
          {{ loading ? '提交中...' : '重置密码' }}
        </button>
      </form>

      <div class="auth-footer">
        想起来了？<router-link to="/login" class="link">返回登录</router-link>
      </div>

      <div v-if="errorMsg" class="error-msg">{{ errorMsg }}</div>
      <div v-if="successMsg" class="success-msg">{{ successMsg }}</div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const errorMsg = ref('')
const successMsg = ref('')
const codeCooldown = ref(0)
const showNewPassword = ref(false)
const showConfirmPassword = ref(false)

const form = ref({
  email: '',
  code: '',
  newPassword: '',
  confirmPassword: '',
})

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const isValidEmail = (value) => EMAIL_REGEX.test((value || '').trim())
const canSendCode = computed(() => isValidEmail(form.value.email))

onMounted(() => {
  const presetEmail = (route.query.email || '').toString().trim()
  if (presetEmail && isValidEmail(presetEmail)) {
    form.value.email = presetEmail
  }
})

const sendCode = async () => {
  errorMsg.value = ''
  successMsg.value = ''

  if (!isValidEmail(form.value.email)) {
    errorMsg.value = '请输入正确的邮箱地址。'
    return
  }

  try {
    const response = await fetch('/api/auth/forgot-password/send-code', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: form.value.email.trim() }),
    })

    if (!response.ok) {
      const message = await response.text()
      throw new Error(message || '发送失败')
    }

    codeCooldown.value = 60
    const timer = setInterval(() => {
      if (codeCooldown.value > 0) {
        codeCooldown.value -= 1
      } else {
        clearInterval(timer)
      }
    }, 1000)

    successMsg.value = '验证码已发送，请查收邮箱。'
  } catch (error) {
    errorMsg.value = error.message || '发送验证码失败，请稍后重试。'
    codeCooldown.value = 0
  }
}

const handleReset = async () => {
  errorMsg.value = ''
  successMsg.value = ''

  if (!isValidEmail(form.value.email)) {
    errorMsg.value = '邮箱格式不正确。'
    return
  }
  if (!form.value.code.trim()) {
    errorMsg.value = '请输入验证码。'
    return
  }
  if (form.value.newPassword.trim().length < 6) {
    errorMsg.value = '新密码至少 6 位。'
    return
  }
  if (form.value.newPassword !== form.value.confirmPassword) {
    errorMsg.value = '两次输入的密码不一致。'
    return
  }

  loading.value = true
  try {
    const response = await fetch('/api/auth/forgot-password/reset', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        email: form.value.email.trim(),
        code: form.value.code.trim(),
        newPassword: form.value.newPassword,
        confirmPassword: form.value.confirmPassword,
      }),
    })

    if (!response.ok) {
      const message = await response.text()
      throw new Error(message || '重置失败')
    }

    successMsg.value = '密码已重置，正在跳转登录页...'
    setTimeout(() => {
      router.push('/login')
    }, 1000)
  } catch (error) {
    errorMsg.value = error.message || '重置失败，请重试。'
  } finally {
    loading.value = false
  }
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
  max-width: 700px;
  background: transparent;
  padding: 40px;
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

.form-group input {
  padding: 12px;
  border: 1px solid #dce8ff;
  border-radius: 6px;
  font-size: 1rem;
  background: #f2f7ff;
  width: 100%;
  transition: all 0.2s;
  box-sizing: border-box;
}

.form-group input:focus {
  outline: none;
  background: #ffffff;
  border-color: #1865f2;
  box-shadow: 0 0 0 3px rgba(24, 101, 242, 0.1);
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

.code-btn:disabled {
  border-color: #ccc;
  color: #ccc;
  cursor: not-allowed;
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
}

.submit-btn:disabled {
  background-color: #a0c4ff;
  cursor: not-allowed;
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

.error-msg {
  color: #e55c3c;
  margin-top: 16px;
}

.success-msg {
  color: #3eaf7c;
  margin-top: 16px;
}
</style>

