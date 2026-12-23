<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const form = ref({
  username: '',
  password: '',
  confirmPassword: '',
  email: '',
  phone: '',
  realName: '',
  gender: '男'
})

const loading = ref(false)
const error = ref('')

async function handleRegister() {
  if (form.value.password !== form.value.confirmPassword) {
    error.value = '两次输入的密码不一致'
    return
  }
  error.value = ''
  loading.value = true
  try {
    const payload = {
      ...form.value,
      username: form.value.username.trim(),
      realName: form.value.realName.trim(),
      phone: form.value.phone.trim(),
      email: form.value.email.trim() || undefined
    }
    await authStore.doRegister(payload)
    await authStore.doLogin({
      username: payload.username,
      password: form.value.password
    })
    router.push('/')
  } catch (e) {
    error.value = e.message || '注册失败'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-frame">
      <section class="auth-intro">
        <span class="index-mark">EST. 2026 — CAMPUS LEAVE</span>
        <h1 class="auth-display">创建账号<br />开始请假</h1>
        <hr class="intro-rule" />
        <p class="intro-text">
          注册后即可提交请假申请、上传证明材料，并随时查看审核进度与结果。
        </p>
        <ul class="flow-list">
          <li><span class="flow-index">01</span>填写信息</li>
          <li><span class="flow-index">02</span>提交请假</li>
          <li><span class="flow-index">03</span>等待审核</li>
        </ul>
      </section>

      <section class="auth-form-wrap">
        <span class="index-mark">02 — REGISTER</span>
        <h2 class="form-title">创建学生账号</h2>
        <p class="form-note">请填写真实信息，便于辅导员审核</p>

        <form @submit.prevent="handleRegister">
          <div class="form-row">
            <div class="form-group">
              <label class="label">学号</label>
              <input v-model="form.username" class="input" placeholder="请输入 8 位学号" maxlength="8" />
            </div>
            <div class="form-group">
              <label class="label">真实姓名</label>
              <input v-model="form.realName" class="input" placeholder="请输入真实姓名" />
            </div>
          </div>

          <div class="form-row">
            <div class="form-group">
              <label class="label">密码</label>
              <input
                v-model="form.password"
                type="password"
                class="input"
                placeholder="6-12 位，含大写与特殊字符"
              />
            </div>
            <div class="form-group">
              <label class="label">确认密码</label>
              <input
                v-model="form.confirmPassword"
                type="password"
                class="input"
                placeholder="再次输入密码"
              />
            </div>
          </div>

          <div class="form-row">
            <div class="form-group">
              <label class="label">手机号</label>
              <input v-model="form.phone" class="input" placeholder="11 位手机号" />
            </div>
            <div class="form-group">
              <label class="label">性别</label>
              <select v-model="form.gender" class="input">
                <option value="男">男</option>
                <option value="女">女</option>
              </select>
            </div>
          </div>

          <div class="form-group">
            <label class="label">邮箱</label>
            <input v-model="form.email" class="input" placeholder="请输入邮箱地址" />
          </div>

          <div v-if="error" class="error-msg">{{ error }}</div>

          <button type="submit" class="btn btn-primary btn-block" :disabled="loading">
            {{ loading ? '注册中...' : '注 册' }}
          </button>
        </form>

        <div class="auth-footer">
          已有账号？<router-link to="/login">立即登录</router-link>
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
  padding: 40px;
}

.auth-frame {
  width: 100%;
  max-width: 1120px;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 480px;
  gap: 56px;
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
  margin: 26px 0;
}

.intro-text {
  font-size: 16px;
  font-weight: var(--weight-regular);
  line-height: 1.55;
  color: var(--ochre);
  max-width: 360px;
}

.flow-list {
  list-style: none;
  margin-top: 30px;
  display: flex;
  flex-wrap: wrap;
  gap: 12px 24px;
  max-width: 360px;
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
  padding: 32px 26px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.form-title {
  font-size: 28px;
  font-weight: 900;
  letter-spacing: -0.01em;
  text-transform: uppercase;
  margin-top: 14px;
}

.form-note {
  font-size: 14px;
  color: var(--ochre);
  letter-spacing: 0.02em;
  margin: 10px 0 26px;
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}

.form-row .form-group {
  margin-bottom: 20px;
}

.btn-block {
  width: 100%;
  margin-top: 8px;
}

.error-msg {
  font-size: 13px;
  font-weight: 700;
  color: var(--brick);
  letter-spacing: 0.02em;
  margin: -4px 0 18px;
  padding: 8px 0 8px 10px;
  border-left: 6px solid var(--brick);
  background: rgba(155, 61, 37, 0.08);
}

.auth-footer {
  margin-top: 24px;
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

@media (max-width: 980px) {
  .auth-frame {
    grid-template-columns: 1fr;
    max-width: 520px;
  }

  .auth-intro {
    padding: 0 0 32px;
  }

  .auth-display {
    font-size: 40px;
  }

  .intro-text,
  .flow-list {
    display: none;
  }

  .intro-rule {
    margin: 22px 0;
  }

  .auth-form-wrap {
    padding: 28px 20px;
    box-shadow: 6px 6px 0 var(--ochre);
  }
}

@media (max-width: 520px) {
  .auth-page {
    padding: 28px 16px;
  }

  .form-row {
    grid-template-columns: 1fr;
    gap: 0;
  }
}
</style>
