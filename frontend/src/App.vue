<template>
  <div class="app-shell">
    <!-- 顶部黑色信息条 -->
    <div class="top-strip">
      <div class="container top-strip-inner">
        <a class="top-phone" href="javascript:;">
          <svg width="15" height="15" viewBox="0 0 20 20" fill="none"><path d="M16.25 15.53l-.42-.7c-.75-1.23-1.78-2.65-3.14-2.65-.25 0-.5.05-.75.16l-.73.31c-.07.03-.13.06-.2.1-.19.09-.4.19-.62.19-.53 0-1.16-.7-1.75-1.97-.58-1.24-.54-1.9-.41-2.22.15-.36.49-.52.86-.66l.14-.06.74-.31c1.92-.8 1.2-3.62.97-4.54l-.2-.79C10.58 1.73 10.13 0 8.63 0c-.28 0-.57.06-.88.19C7.55.27 4.8 1.4 3.8 3.37 2.6 5.73 2.82 8.88 4.45 12.75c1.62 3.88 3.71 6.24 6.23 7.04.43.14.92.21 1.45.21 1.74 0 3.45-.74 3.6-.8.6-.25.98-.64 1.15-1.15.28-.86-.19-1.8-.63-2.52z" fill="#fff"/></svg>
          <span>(323) 576-1942</span>
        </a>
        <div class="top-promo">
          注册即享 <b>首单立减 20%</b> 专属优惠。
          <router-link to="/login" class="top-link">立即注册</router-link>
        </div>
        <div class="top-right">
          <span>简体中文</span><i class="dot"></i><span>CNY ¥</span>
        </div>
      </div>
    </div>

    <!-- 主导航 -->
    <header class="main-nav">
      <div class="container main-nav-inner">
        <router-link to="/" class="logo">
          <span class="logo-box">S2</span>
          <span class="logo-txt"><span class="logo-word">SHOP<b>2</b></span><small>时尚服饰</small></span>
        </router-link>

        <nav class="menu">
          <router-link to="/" active-class="active" exact-active-class="active">首页</router-link>
          <router-link to="/products" active-class="active">商城</router-link>
          <router-link to="/cart" active-class="active">购物车</router-link>
          <router-link v-if="user.isLogin" to="/profile" active-class="active">我的</router-link>
          <router-link v-if="user.isAdmin" to="/admin" active-class="active">后台管理</router-link>
        </nav>

        <div class="nav-tools">
          <router-link to="/cart" class="cart-btn">
            <svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M6 8h12l-1 12H7L6 8z"/><path d="M9 8V6a3 3 0 0 1 6 0v2"/></svg>
            <span>购物车</span>
            <span class="cart-count" v-if="cart.badgeCount">{{ cart.badgeCount }}</span>
          </router-link>

          <template v-if="user.isLogin">
            <el-dropdown @command="onCommand">
              <span class="user-chip">
                <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"><circle cx="12" cy="8" r="4"/><path d="M4 21c0-4 3.6-6.5 8-6.5s8 2.5 8 6.5"/></svg>
                {{ user.user?.nickname || user.user?.username }}
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                  <el-dropdown-item v-if="user.isAdmin" command="admin">商品管理</el-dropdown-item>
                  <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <router-link v-else to="/login" class="login-btn">登录 / 注册</router-link>
        </div>
      </div>
    </header>

    <main class="main">
      <router-view />
    </main>

    <!-- 页脚 -->
    <footer class="site-footer">
      <div class="container">
        <!-- 订阅 -->
        <div class="subscribe">
          <div>
            <h2 class="subscribe-title">加入我们的社群</h2>
            <p class="subscribe-sub">订阅新品上架与专属优惠，第一时间收到第一手时尚资讯。</p>
          </div>
          <form class="subscribe-form" @submit.prevent="subscribe">
            <input v-model="email" type="email" placeholder="请输入邮箱地址" class="subscribe-input" />
            <button type="submit" class="btn btn-dark btn-sm">立即订阅</button>
          </form>
        </div>

        <div class="footer-cols">
          <div class="footer-brand">
            <div class="logo" style="margin-bottom: 14px">
              <span class="logo-box">S2</span>
              <span class="logo-txt"><span class="logo-word">SHOP<b>2</b></span><small>时尚服饰</small></span>
            </div>
            <p class="footer-desc">用我们的单品，展现你的专属风格。从利落剪裁到柔和色调，每一件单品都为自在表达而设计。</p>
          </div>
          <div class="footer-col">
            <h6>快速导航</h6>
            <router-link to="/">首页</router-link>
            <router-link to="/products">全部商品</router-link>
            <router-link to="/cart">购物车</router-link>
            <router-link to="/profile">个人中心</router-link>
          </div>
          <div class="footer-col">
            <h6>客户服务</h6>
            <a href="javascript:;">配送与退换货</a>
            <a href="javascript:;">尺码指南</a>
            <a href="javascript:;">隐私政策</a>
            <a href="javascript:;">常见问题</a>
          </div>
          <div class="footer-col">
            <h6>联系我们</h6>
            <span class="footer-contact">+001 123 456 987</span>
            <span class="footer-contact">service@shop2.cn</span>
            <span class="footer-contact muted">周一至周日 9:00–21:00</span>
          </div>
        </div>

        <div class="footer-bottom">
          <span>版权所有 © 2026 SHOP2 时尚服饰 · 保留所有权利</span>
          <span>Spring Boot 3 + Vue 3 全栈演示项目</span>
        </div>
      </div>
    </footer>

    <AiChatWidget />
  </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore, useCartStore } from './stores'
import AiChatWidget from './components/AiChatWidget.vue'

const user = useUserStore()
const cart = useCartStore()
const router = useRouter()
const email = ref('')

onMounted(async () => {
  if (user.isLogin) {
    await user.refresh()
    await cart.load()
  }
})

watch(
  () => user.token,
  async (t) => {
    if (t) await cart.load()
    else cart.apply({ items: [], totalCount: 0, selectedCount: 0, totalAmount: 0 })
  }
)

function onCommand(cmd) {
  if (cmd === 'profile') router.push('/profile')
  else if (cmd === 'admin') router.push('/admin')
  else {
    user.logout()
    router.push('/')
  }
}

function subscribe() {
  if (!email.value) {
    ElMessage.warning('请输入邮箱地址')
    return
  }
  ElMessage.success('订阅成功（演示环境，不会真实发送邮件）')
  email.value = ''
}
</script>

<style scoped>
.app-shell { min-height: 100vh; display: flex; flex-direction: column; }

/* ---- 顶部黑条 ---- */
.top-strip { background: var(--ink); color: #fff; font-size: 12.5px; }
.top-strip-inner {
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}
.top-phone { display: inline-flex; align-items: center; gap: 7px; color: #fff; opacity: .92; }
.top-promo { color: #d9d9d9; }
.top-promo b { color: var(--brand); }
.top-link { color: #fff; text-decoration: underline; text-underline-offset: 3px; margin-left: 4px; }
.top-right { display: inline-flex; align-items: center; gap: 10px; color: #d9d9d9; }
.top-right .dot { width: 3px; height: 3px; border-radius: 50%; background: #777; display: inline-block; }

/* ---- 主导航 ---- */
.main-nav { background: #fff; border-bottom: 1px solid var(--line); position: sticky; top: 0; z-index: 200; }
.main-nav-inner { height: 76px; display: flex; align-items: center; gap: 36px; }

.logo { display: inline-flex; align-items: center; gap: 10px; }
.logo-box {
  width: 38px; height: 38px; border-radius: 2px;
  background: var(--brand); color: #fff;
  font-family: var(--font-display); font-weight: 800; font-size: 16px; letter-spacing: .5px;
  display: flex; align-items: center; justify-content: center;
}
.logo-txt {
  font-family: var(--font-display); font-weight: 800; font-size: 21px; color: var(--ink);
  letter-spacing: 1px; line-height: 1; display: flex; flex-direction: column;
}
.logo-word { white-space: nowrap; line-height: 1.05; }
.logo-txt b { color: var(--brand); font-weight: 800; display: inline; }
.logo-txt small { font-family: var(--font-body); font-weight: 400; font-size: 10px; color: var(--muted); letter-spacing: 2px; margin-top: 4px; }

.menu { display: flex; gap: 4px; }
.menu a {
  position: relative; padding: 10px 16px; font-size: 14.5px; color: var(--ink);
  font-weight: 500; transition: color .2s;
}
.menu a:hover { color: var(--brand); }
.menu a.active { color: var(--brand); }
.menu a.active::after {
  content: ''; position: absolute; left: 16px; right: 16px; bottom: 2px; height: 2px; background: var(--brand);
}

.nav-tools { margin-left: auto; display: flex; align-items: center; gap: 18px; }
.cart-btn {
  display: inline-flex; align-items: center; gap: 7px;
  font-size: 14px; color: var(--ink); font-weight: 500;
}
.cart-btn:hover { color: var(--brand); }
.cart-count {
  min-width: 18px; height: 18px; padding: 0 5px; border-radius: 9px;
  background: var(--brand); color: #fff; font-size: 11px; font-weight: 600;
  display: inline-flex; align-items: center; justify-content: center;
}
.user-chip { display: inline-flex; align-items: center; gap: 6px; cursor: pointer; font-size: 14px; color: var(--ink); font-weight: 500; }
.user-chip:hover { color: var(--brand); }
.login-btn {
  display: inline-flex; align-items: center; height: 38px; padding: 0 20px;
  background: var(--ink); color: #fff; font-size: 13px; font-weight: 500; border-radius: 2px;
  transition: background .2s;
}
.login-btn:hover { background: var(--brand); }

.main { flex: 1; }

/* ---- 页脚 ---- */
.site-footer { background: var(--soft); border-top: 1px solid var(--line); margin-top: 70px; }
.subscribe {
  display: flex; align-items: center; justify-content: space-between; gap: 30px;
  padding: 40px 0 32px; border-bottom: 1px solid #e2e2e2;
}
.subscribe-title { font-family: var(--font-display); font-size: 26px; font-weight: 700; color: var(--ink); margin: 0 0 6px; }
.subscribe-sub { margin: 0; font-size: 13px; color: var(--muted); }
.subscribe-form { display: flex; gap: 0; flex: 0 0 420px; max-width: 100%; }
.subscribe-input {
  flex: 1; height: 46px; border: 1px solid #ddd; border-right: none; background: #fff;
  padding: 0 16px; font-size: 14px; font-family: var(--font-body); outline: none; border-radius: 2px 0 0 2px;
}
.subscribe-input:focus { border-color: var(--ink); }
.subscribe-form .btn { height: 46px; border-radius: 0 2px 2px 0; }

.footer-cols {
  display: grid; grid-template-columns: 1.6fr 1fr 1fr 1.2fr; gap: 38px; padding: 38px 0 30px;
}
.footer-desc { font-size: 13px; color: var(--muted); line-height: 1.8; margin: 0; max-width: 300px; }
.footer-col { display: flex; flex-direction: column; gap: 9px; }
.footer-col h6 { font-family: var(--font-display); font-size: 14px; font-weight: 700; color: var(--ink); margin: 0 0 6px; letter-spacing: .3px; }
.footer-col a, .footer-contact { font-size: 13px; color: #555; transition: color .2s; }
.footer-col a:hover { color: var(--brand); }

.footer-bottom {
  display: flex; justify-content: space-between; gap: 10px; flex-wrap: wrap;
  border-top: 1px solid #e2e2e2; padding: 18px 0 24px; font-size: 12px; color: #8a8a8a;
}

@media (max-width: 980px) {
  .menu { display: none; }
  .top-promo { display: none; }
  .footer-cols { grid-template-columns: 1fr 1fr; }
  .subscribe { flex-direction: column; align-items: flex-start; }
  .subscribe-form { flex: 1 1 auto; width: 100%; }
}
</style>
