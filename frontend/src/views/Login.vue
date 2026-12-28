<template>
  <div class="auth-wrap">
    <!-- 左：品牌区 -->
    <div class="auth-brand">
      <div class="brand-top">
        <span class="logo-box">S2</span>
        <span class="logo-txt">SHOP<b>2</b><small>时尚服饰</small></span>
      </div>
      <div class="brand-mid">
        <p class="brand-eyebrow">MEMBER CENTER</p>
        <h1>加入 SHOP2，<br />解锁你的<span>专属风格</span></h1>
        <ul class="brand-points">
          <li>注册即享首单立减 20% 专属优惠</li>
          <li>购物车云端同步，换设备也不丢</li>
          <li>收货地址簿一键管理，下单更省心</li>
        </ul>
      </div>
      <div class="brand-foot">SHOP2 · 秋冬新季 · 满 199 包邮</div>
    </div>

    <!-- 右：表单 -->
    <div class="auth-panel">
      <div class="auth-card">
        <h2 class="auth-title">{{ tab === 'login' ? '欢迎回来' : '创建账号' }}</h2>
        <p class="auth-sub">{{ tab === 'login' ? '登录后同步购物车、地址与订单' : '半分钟完成注册，立即开始选购' }}</p>

        <div class="auth-tabs">
          <button class="auth-tab" :class="{ active: tab === 'login' }" @click="tab = 'login'">登录</button>
          <button class="auth-tab" :class="{ active: tab === 'register' }" @click="tab = 'register'">注册</button>
        </div>

        <!-- 登录 -->
        <form v-if="tab === 'login'" @submit.prevent="doLogin" class="auth-form">
          <label class="form-label">用户名</label>
          <input v-model="loginForm.username" class="form-input" placeholder="请输入用户名" autocomplete="username" />

          <label class="form-label">密码</label>
          <input v-model="loginForm.password" class="form-input" type="password" placeholder="请输入密码" autocomplete="current-password" @keyup.enter="doLogin" />

          <button type="submit" class="btn btn-brand auth-submit" :disabled="loading">
            {{ loading ? '登录中…' : '登 录' }}
          </button>
        </form>

        <!-- 注册 -->
        <form v-else @submit.prevent="doRegister" class="auth-form">
          <label class="form-label">用户名（3-20 位）</label>
          <input v-model="regForm.username" class="form-input" placeholder="用户名" autocomplete="username" />

          <label class="form-label">密码（6-32 位）</label>
          <input v-model="regForm.password" class="form-input" type="password" placeholder="密码" autocomplete="new-password" />

          <label class="form-label">手机号（可选）</label>
          <input v-model="regForm.phone" class="form-input" placeholder="11 位手机号" />

          <label class="form-label">昵称（可选）</label>
          <input v-model="regForm.nickname" class="form-input" placeholder="昵称" />

          <button type="submit" class="btn btn-dark auth-submit" :disabled="loading">
            {{ loading ? '注册中…' : '注册并登录' }}
          </button>
        </form>

        <div class="auth-hint">
          演示账号：<b>admin / 123456</b>（管理员）<br />
          <b>zhangsan / 123456</b>（普通用户）
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useCartStore, useUserStore } from '../stores'

const route = useRoute()
const router = useRouter()
const user = useUserStore()
const cart = useCartStore()

const tab = ref('login')
const loading = ref(false)
const loginForm = reactive({ username: '', password: '' })
const regForm = reactive({ username: '', password: '', phone: '', nickname: '' })

async function afterLogin() {
  await cart.mergeAfterLogin()
  await cart.load()
  const redirect = route.query.redirect
  router.replace(typeof redirect === 'string' && redirect ? redirect : '/')
}

async function doLogin() {
  if (!loginForm.username || !loginForm.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loading.value = true
  try {
    await user.login({ username: loginForm.username, password: loginForm.password })
    ElMessage.success('登录成功')
    await afterLogin()
  } catch (e) {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

async function doRegister() {
  if (!regForm.username || !regForm.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  if (regForm.username.length < 3 || regForm.username.length > 20) {
    ElMessage.warning('用户名长度需在 3-20 之间')
    return
  }
  if (regForm.password.length < 6) {
    ElMessage.warning('密码至少 6 位')
    return
  }
  loading.value = true
  try {
    const payload = { username: regForm.username, password: regForm.password }
    if (regForm.phone) payload.phone = regForm.phone
    if (regForm.nickname) payload.nickname = regForm.nickname
    await user.register(payload)
    await user.login({ username: regForm.username, password: regForm.password })
    ElMessage.success('注册成功，已自动登录')
    await afterLogin()
  } catch (e) {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-wrap { display: grid; grid-template-columns: 1fr 1fr; min-height: calc(100vh - 76px); }

/* ---- 左品牌 ---- */
.auth-brand {
  background: var(--ink);
  color: #fff;
  padding: 54px 60px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  position: relative;
  overflow: hidden;
}
.auth-brand::after {
  content: '';
  position: absolute;
  right: -120px; bottom: -120px;
  width: 360px; height: 360px; border-radius: 50%;
  background: radial-gradient(circle, rgba(239,100,64,.45), rgba(239,100,64,0) 70%);
  pointer-events: none;
}
.brand-top { display: inline-flex; align-items: center; gap: 10px; }
.brand-top .logo-box {
  width: 38px; height: 38px; border-radius: 2px; background: var(--brand); color: #fff;
  font-family: var(--font-display); font-weight: 800; display: flex; align-items: center; justify-content: center;
}
.brand-top .logo-txt { color: #fff; }
.brand-top .logo-txt b { color: var(--brand); }
.brand-top .logo-txt small { color: #9a9a9a; }

.brand-mid { max-width: 440px; }
.brand-eyebrow { color: var(--brand); letter-spacing: 3px; font-size: 11px; font-weight: 600; margin: 0 0 14px; }
.brand-mid h1 { font-family: var(--font-display); font-size: clamp(30px, 3.2vw, 44px); font-weight: 700; line-height: 1.2; color: #fff; margin: 0 0 26px; }
.brand-mid h1 span { color: var(--brand); }
.brand-points { list-style: none; padding: 0; margin: 0; display: flex; flex-direction: column; gap: 12px; }
.brand-points li { font-size: 14px; color: #c9c9c9; padding-left: 20px; position: relative; }
.brand-points li::before { content: '✓'; position: absolute; left: 0; color: var(--brand); font-weight: 700; }
.brand-foot { font-size: 12px; color: #8a8a8a; letter-spacing: 1px; }

/* ---- 右表单 ---- */
.auth-panel { display: flex; align-items: center; justify-content: center; padding: 40px 24px; background: #fff; }
.auth-card { width: 400px; max-width: 100%; }
.auth-title { font-family: var(--font-display); font-size: 30px; font-weight: 700; color: var(--ink); margin: 0 0 6px; }
.auth-sub { font-size: 13.5px; color: var(--muted); margin: 0 0 22px; }

.auth-tabs { display: flex; border-bottom: 1px solid var(--line); margin-bottom: 24px; }
.auth-tab {
  flex: 1; background: none; border: 0; padding: 12px 0; cursor: pointer;
  font-family: var(--font-display); font-size: 15px; font-weight: 600; color: var(--muted);
  position: relative;
}
.auth-tab.active { color: var(--ink); }
.auth-tab.active::after { content: ''; position: absolute; left: 0; right: 0; bottom: -1px; height: 2px; background: var(--brand); }

.auth-form { display: flex; flex-direction: column; }
.form-label { font-size: 12.5px; font-weight: 600; color: var(--ink); margin: 0 0 7px; font-family: var(--font-display); letter-spacing: .3px; }
.form-input {
  height: 44px; border: 1px solid #ddd; border-radius: 2px; padding: 0 14px; margin-bottom: 16px;
  font-size: 14px; font-family: var(--font-body); color: var(--ink); outline: none; transition: border-color .2s;
  background: #fff;
}
.form-input:focus { border-color: var(--ink); }
.auth-submit { width: 100%; height: 46px; margin-top: 6px; }

.auth-hint {
  margin-top: 20px; padding: 12px 14px; background: var(--soft); font-size: 12.5px; color: var(--muted);
  line-height: 1.8;
}
.auth-hint b { color: var(--ink); font-weight: 600; }

@media (max-width: 900px) {
  .auth-wrap { grid-template-columns: 1fr; }
  .auth-brand { display: none; }
}
</style>
