<script setup>
import { ref, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { sendResetCode, resetPassword } from '@/api/auth'

const router = useRouter()

const form = ref({
  email: '',
  code: '',
  newPassword: '',
  confirmPassword: ''
})
const sending = ref(false)
const submitting = ref(false)
const countdown = ref(0)
const error = ref('')
const success = ref('')
let timer = null

onUnmounted(() => {
  if (timer) clearInterval(timer)
})

const emailPattern = /^[a-zA-Z0-9_.-]+@([a-zA-Z0-9-]+\.)+[a-zA-Z]{2,}$/
const passwordPattern = /^(?=.*[A-Z])(?=.*[^a-zA-Z0-9]).{6,12}$/

async function handleSendCode() {
  if (!emailPattern.test(form.value.email.trim())) {
    error.value = '请输入正确的邮箱'
    return
  }
  error.value = ''
  sending.value = true
  try {
    await sendResetCode(form.value.email.trim())
    success.value = '验证码已发送，请查收邮箱'
    countdown.value = 60
    timer = setInterval(() => {
      countdown.value -= 1
      if (countdown.value <= 0) {
        clearInterval(timer)
        timer = null
      }
    }, 1000)
  } catch (e) {
    error.value = e.message || '验证码发送失败'
  } finally {
    sending.value = false
  }
}

async function handleSubmit() {
  success.value = ''
  if (!emailPattern.test(form.value.email.trim())) {
    error.value = '请输入正确的邮箱'
    return
  }
  if (!form.value.code.trim()) {
    error.value = '请输入验证码'
    return
  }
  if (!passwordPattern.test(form.value.newPassword)) {
    error.value = '密码需为 6-12 位，且包含大写字母和特殊字符'
    return
  }
  if (form.value.newPassword !== form.value.confirmPassword) {
    error.value = '两次输入的密码不一致'
    return
  }
  error.value = ''
  submitting.value = true
  try {
    await resetPassword({
      email: form.value.email.trim(),
      code: form.value.code.trim(),
      newPassword: form.value.newPassword
    })
    success.value = '密码已重置，正在返回登录页'
    setTimeout(() => router.push('/login'), 1200)
  } catch (e) {
    error.value = e.message || '重置失败'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-card">
      <span class="index-mark">RESET PASSWORD</span>
      <h1 class="auth-title">找回密码</h1>
      <p class="auth-note">通过绑定邮箱接收验证码，验证后设置新密码。</p>

      <form @submit.prevent="handleSubmit">
        <div class="form-group">
          <label class="label">邮箱</label>
          <input v-model="form.email" class="input" placeholder="请输入注册时绑定的邮箱" autocomplete="email" />
        </div>

        <div class="form-group">
          <label class="label">验证码</label>
          <div class="code-row">
            <input v-model="form.code" class="input" placeholder="6 位验证码" maxlength="6" />
            <button
              type="button"
              class="btn btn-secondary code-btn"
              :disabled="sending || countdown > 0"
              @click="handleSendCode"
            >
              {{ countdown > 0 ? countdown + 's' : (sending ? '发送中' : '获取验证码') }}
            </button>
          </div>
        </div>

        <div class="form-group">
          <label class="label">新密码</label>
          <input
            v-model="form.newPassword"
            type="password"
            class="input"
            placeholder="6-12 位，含大写字母和特殊字符"
            autocomplete="new-password"
          />
        </div>

        <div class="form-group">
          <label class="label">确认新密码</label>
          <input
            v-model="form.confirmPassword"
            type="password"
            class="input"
            placeholder="再次输入新密码"
            autocomplete="new-password"
          />
        </div>

        <div v-if="error" class="error-msg">{{ error }}</div>
        <div v-if="success" class="success-msg">{{ success }}</div>

        <button type="submit" class="btn btn-primary btn-block" :disabled="submitting">
          {{ submitting ? '提交中...' : '重置密码' }}
        </button>
      </form>

      <div class="auth-footer">
        <router-link to="/login">返回登录</router-link>
      </div>
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 48px 20px;
}

.auth-card {
  width: 100%;
  max-width: 460px;
  background: var(--surface-card);
  border: var(--border-w) solid var(--umber);
  border-radius: var(--radius-card);
  box-shadow: 10px 10px 0 var(--ochre);
  padding: 40px 32px;
}

.auth-title {
  font-size: 32px;
  font-weight: 900;
  text-transform: uppercase;
  letter-spacing: -0.01em;
  margin-top: 14px;
}

.auth-note {
  font-size: 13px;
  color: var(--ochre);
  margin: 10px 0 28px;
  line-height: 1.6;
}

.code-row {
  display: flex;
  gap: 10px;
}

.code-row .input {
  flex: 1;
  min-width: 0;
}

.code-btn {
  white-space: nowrap;
  padding: 0 14px;
}

.btn-block {
  width: 100%;
  margin-top: 10px;
}

.error-msg {
  font-size: 13px;
  font-weight: 700;
  color: var(--brick);
  padding: 8px 0 8px 10px;
  border-left: 6px solid var(--brick);
  background: rgba(155, 61, 37, 0.08);
  margin-bottom: 16px;
}

.success-msg {
  font-size: 13px;
  font-weight: 700;
  color: #2f6b46;
  padding: 8px 0 8px 10px;
  border-left: 6px solid #2f6b46;
  background: rgba(47, 107, 70, 0.08);
  margin-bottom: 16px;
}

.auth-footer {
  margin-top: 24px;
  font-size: 13px;
  text-align: right;
}

.auth-footer a {
  color: var(--brick);
  font-weight: 700;
  text-decoration: none;
  border-bottom: 2px solid var(--brick);
  padding-bottom: 1px;
}

@media (max-width: 640px) {
  .auth-card {
    padding: 28px 18px;
    box-shadow: 6px 6px 0 var(--ochre);
  }
}
</style>
