<script setup>
import { ref, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { sendLoginCode } from '@/api/auth'

const router = useRouter()
const authStore = useAuthStore()

const mode = ref('password')
const form = ref({ username: '', password: '' })
const phoneForm = ref({ phone: '', code: '' })
const loading = ref(false)
const sending = ref(false)
const countdown = ref(0)
const error = ref('')
let timer = null

onUnmounted(() => {
  if (timer) clearInterval(timer)
})

async function handleLogin() {
  if (!form.value.username || !form.value.password) {
    error.value = '请输入用户名和密码'
    return
  }
  error.value = ''
  loading.value = true
  try {
    await authStore.doLogin(form.value)
    router.push('/')
  } catch (e) {
    error.value = e.message || '登录失败'
  } finally {
    loading.value = false
  }
}

async function handleSmsLogin() {
  if (!/^1[3-9]\d{9}$/.test(phoneForm.value.phone)) {
    error.value = '请输入正确的手机号'
    return
  }
  if (!phoneForm.value.code) {
    error.value = '请输入验证码'
    return
  }
  error.value = ''
  loading.value = true
  try {
    await authStore.doLoginBySms(phoneForm.value)
    router.push('/')
  } catch (e) {
    error.value = e.message || '登录失败'
  } finally {
    loading.value = false
  }
}

async function handleSendCode() {
  if (!/^1[3-9]\d{9}$/.test(phoneForm.value.phone)) {
    error.value = '请输入正确的手机号'
    return
  }
  error.value = ''
  sending.value = true
  try {
    await sendLoginCode(phoneForm.value.phone)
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
</script>

<template>
  <div class="auth-page">
    <div class="auth-frame">
      <section class="auth-intro">
        <span class="index-mark">EST. 2026 — CAMPUS LEAVE</span>
        <h1 class="auth-display">请假办理<br />清晰而有序</h1>
        <hr class="intro-rule" />
        <p class="intro-text">
          以请假申请为主线，贯通证明材料、人工审核与进度查询。
          少一次补交，多一分从容。
        </p>
        <ul class="flow-list">
          <li><span class="flow-index">01</span>提交请假</li>
          <li><span class="flow-index">02</span>材料预检</li>
          <li><span class="flow-index">03</span>人工审核</li>
          <li><span class="flow-index">04</span>结果反馈</li>
        </ul>
      </section>

      <section class="auth-form-wrap">
        <span class="index-mark">01 — SIGN IN</span>
        <h2 class="form-title">欢迎回来</h2>
        <p class="form-note">校园学生请假管理系统</p>

        <div class="auth-tabs">
          <button
            type="button"
            class="auth-tab"
            :class="{ active: mode === 'password' }"
            @click="mode = 'password'; error = ''"
          >
            密码登录
          </button>
          <button
            type="button"
            class="auth-tab"
            :class="{ active: mode === 'phone' }"
            @click="mode = 'phone'; error = ''"
          >
            手机号登录
          </button>
        </div>

        <form v-if="mode === 'password'" @submit.prevent="handleLogin">
          <div class="form-group">
            <label class="label">学号 / 账号</label>
            <input
              v-model="form.username"
              class="input"
              placeholder="请输入学号或账号"
              autocomplete="username"
            />
          </div>

          <div class="form-group">
            <label class="label">密码</label>
            <input
              v-model="form.password"
              type="password"
              class="input"
              placeholder="请输入密码"
              autocomplete="current-password"
            />
          </div>

          <div v-if="error" class="error-msg">{{ error }}</div>

          <button type="submit" class="btn btn-primary btn-block" :disabled="loading">
            {{ loading ? '登录中...' : '登 录' }}
          </button>

          <div class="form-links">
            <router-link to="/forgot-password">忘记密码</router-link>
          </div>
        </form>

        <form v-else @submit.prevent="handleSmsLogin">
          <div class="form-group">
            <label class="label">手机号</label>
            <input
              v-model="phoneForm.phone"
              class="input"
              placeholder="请输入绑定的手机号"
              maxlength="11"
              autocomplete="tel"
            />
          </div>

          <div class="form-group">
            <label class="label">验证码</label>
            <div class="code-row">
              <input
                v-model="phoneForm.code"
                class="input"
                placeholder="6 位验证码"
                maxlength="6"
                autocomplete="one-time-code"
              />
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

          <div v-if="error" class="error-msg">{{ error }}</div>

          <button type="submit" class="btn btn-primary btn-block" :disabled="loading">
            {{ loading ? '登录中...' : '登 录' }}
          </button>
        </form>

        <div class="auth-footer">
          还没有账号？<router-link to="/register">立即注册</router-link>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: transparent;
  padding: 48px 40px;
}

.auth-frame {
  width: 100%;
  max-width: 1080px;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 420px;
  gap: 64px;
  align-items: center;
}

.auth-intro {
  min-width: 0;
  padding: 8px 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.auth-display {
  position: relative;
  isolation: isolate;
  font-size: var(--text-display);
  font-weight: 900;
  line-height: 1.05;
  letter-spacing: -0.01em;
  text-transform: uppercase;
  color: var(--umber);
}

/* 标题装饰：偏移硬边色块，不做文字重影 */
.auth-display::before {
  content: '';
  position: absolute;
  left: -22px;
  top: 4px;
  width: 128px;
  height: 132px;
  background: var(--ochre);
  opacity: 0.4;
  transform: skewX(-8deg);
  z-index: -1;
}

.intro-rule {
  width: 76px;
  height: 8px;
  border: 0;
  background: var(--umber);
  transform: skewX(-24deg);
  margin: 28px 0;
}

.intro-text {
  font-size: 16px;
  font-weight: var(--weight-regular);
  line-height: 1.55;
  color: var(--ochre);
  max-width: 380px;
}

.flow-list {
  list-style: none;
  margin-top: 32px;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px 24px;
  max-width: 400px;
}

.flow-list li {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: var(--umber);
}

.flow-index {
  font-family: var(--font-display);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.04em;
  color: var(--cream);
  background: var(--umber);
  padding: 2px 6px;
  clip-path: polygon(0 0, calc(100% - 6px) 0, 100% 6px, 100% 100%, 0 100%);
}

.auth-form-wrap {
  background: var(--surface-card);
  border: var(--border-w) solid var(--umber);
  border-radius: var(--radius-card);
  box-shadow: 10px 10px 0 var(--ochre);
  padding: 40px 32px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.form-title {
  font-size: 30px;
  font-weight: 900;
  letter-spacing: -0.01em;
  text-transform: uppercase;
  margin-top: 16px;
}

.form-note {
  font-size: 14px;
  color: var(--ochre);
  letter-spacing: 0.02em;
  margin: 10px 0 32px;
}

.btn-block {
  width: 100%;
  margin-top: 8px;
}

.auth-tabs {
  display: grid;
  grid-template-columns: 1fr 1fr;
  border: 2px solid var(--umber);
  margin-bottom: 26px;
}

.auth-tab {
  padding: 10px 8px;
  background: transparent;
  border: 0;
  font-family: var(--font-display);
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.06em;
  color: var(--ochre);
  cursor: pointer;
  text-transform: uppercase;
}

.auth-tab.active {
  background: var(--umber);
  color: var(--cream);
}

.code-row {
  display: flex;
  gap: 10px;
  align-items: stretch;
}

.code-row .input {
  flex: 1;
  min-width: 0;
}

.code-btn {
  white-space: nowrap;
  padding: 0 14px;
}

.form-links {
  margin-top: 16px;
  text-align: right;
  font-size: 12px;
}

.form-links a {
  color: var(--brick);
  font-weight: 700;
  text-decoration: none;
  border-bottom: 2px solid var(--brick);
  padding-bottom: 1px;
}

.error-msg {
  font-size: 13px;
  font-weight: 700;
  color: var(--brick);
  letter-spacing: 0.02em;
  margin: -4px 0 20px;
  padding: 8px 0 8px 10px;
  border-left: 6px solid var(--brick);
  background: rgba(155, 61, 37, 0.08);
}

.auth-footer {
  margin-top: 28px;
  font-size: 13px;
  letter-spacing: 0.02em;
  color: var(--ochre);
}

.auth-footer a {
  color: var(--brick);
  font-weight: 700;
  text-decoration: none;
  border-bottom: 2px solid var(--brick);
  padding-bottom: 1px;
}

.auth-footer a:hover {
  color: var(--umber);
  border-bottom-color: var(--umber);
}

@media (max-width: 900px) {
  .auth-page {
    padding: 32px 18px;
  }

  .auth-frame {
    grid-template-columns: 1fr;
    max-width: 480px;
  }

  .auth-intro {
    padding: 0 0 32px;
    text-align: left;
  }

  .auth-display {
    font-size: 40px;
  }

  .intro-text,
  .flow-list {
    display: none;
  }

  .intro-rule {
    margin: 24px 0;
  }

  .auth-form-wrap {
    padding: 32px 22px;
    box-shadow: 6px 6px 0 var(--ochre);
  }
}
</style>
