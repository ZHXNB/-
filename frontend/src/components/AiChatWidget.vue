<template>
  <div class="ai-root">
    <!-- 悬浮按钮 -->
    <button class="ai-fab" :class="{ active: ai.open }" :title="ai.open ? '收起 AI 导购' : 'AI 导购'" @click="onFabClick">
      <svg v-if="!ai.open" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
        <path d="M21 12a8.5 8.5 0 0 1-8.5 8.5c-1.4 0-2.7-.3-3.9-.9L3 21l1.5-4.6A8.5 8.5 0 1 1 21 12z"/>
        <path d="M8.5 11h.01M12.5 11h.01M16.5 11h.01" stroke-width="2.2"/>
      </svg>
      <span v-else class="ai-fab-x">×</span>
      <span class="ai-fab-label">{{ ai.open ? '关闭' : 'AI 导购' }}</span>
    </button>

    <!-- 面板 -->
    <transition name="ai-pop">
      <section v-if="ai.open" class="ai-panel" aria-label="AI 导购">
        <header class="ai-head">
          <div class="ai-head-left">
            <span class="ai-dot"></span>
            <div>
              <b>AI 导购</b>
              <small>{{ providerLabel }}</small>
            </div>
          </div>
          <div class="ai-head-tools">
            <button title="新对话" @click="newChat">新对话</button>
            <button title="历史会话" @click="toggleHistory">历史</button>
            <button title="关闭" class="ai-close" @click="ai.close()">×</button>
          </div>
        </header>

        <!-- 历史会话 -->
        <div v-if="showHistory" class="ai-history">
          <div class="ai-history-head">
            <span>我的会话（{{ conversations.length }}）</span>
            <button @click="loadConversations">刷新</button>
          </div>
          <div v-if="!conversations.length" class="ai-history-empty">还没有会话，先去问个问题吧</div>
          <div
            v-for="c in conversations"
            :key="c.id"
            class="ai-history-item"
            :class="{ active: c.id === currentConvId }"
            @click="openConversation(c)"
          >
            <span class="ai-history-title">{{ c.title }}</span>
            <button class="ai-history-del" title="删除会话" @click.stop="removeConversation(c)">×</button>
          </div>
        </div>

        <!-- 消息区 -->
        <div v-else class="ai-msgs" ref="msgBox">
          <div v-if="!messages.length" class="ai-welcome">
            <div class="ai-welcome-avatar">AI</div>
            <p class="ai-welcome-title">你好，我是 SHOP2 AI 导购</p>
            <p class="ai-welcome-sub">可以问我商品推荐、尺码、搭配、库存和店铺规则</p>
            <div class="ai-chips">
              <button v-for="q in suggestions" :key="q" @click="sendText(q)">{{ q }}</button>
            </div>
          </div>

          <div v-for="(m, i) in messages" :key="i" class="ai-msg" :class="m.role">
            <div class="ai-bubble">
              <div v-if="m.content" class="ai-text">{{ m.content }}<span v-if="m.loading" class="ai-cursor">▍</span></div>
              <div v-else-if="m.loading" class="ai-thinking"><i></i><i></i><i></i> 正在思考…</div>
              <div v-if="m.error" class="ai-err">{{ m.error }}</div>

              <div v-if="m.products && m.products.length" class="ai-products">
                <router-link
                  v-for="p in m.products"
                  :key="p.id"
                  :to="`/product/${p.id}`"
                  class="ai-prod"
                  @click="ai.close()"
                >
                  <img :src="p.mainImage" alt="" />
                  <div class="ai-prod-info">
                    <div class="ai-prod-name">{{ p.name }}</div>
                    <div class="ai-prod-price">¥{{ Number(p.price).toFixed(2) }}</div>
                  </div>
                </router-link>
              </div>

              <div v-if="m.role === 'assistant' && m.messageId && !m.loading" class="ai-fb">
                <button :class="{ on: m.fb === 1 }" @click="giveFeedback(m, 1)">有用</button>
                <button :class="{ on: m.fb === -1 }" @click="giveFeedback(m, -1)">没用</button>
                <span v-if="m.model" class="ai-model">{{ m.model }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 输入区 -->
        <footer class="ai-foot">
          <template v-if="user.isLogin">
            <textarea
              ref="ta"
              v-model="input"
              class="ai-input"
              rows="1"
              placeholder="问问商品推荐、尺码、库存…（Enter 发送，Shift+Enter 换行）"
              @keydown.enter.exact="onEnter"
              @input="autoGrow"
            ></textarea>
            <button class="ai-send" :disabled="streaming || !input.trim()" @click="onSend">
              {{ streaming ? '…' : '发送' }}
            </button>
          </template>
          <div v-else class="ai-login-tip">
            <span>登录后即可使用 AI 导购</span>
            <button class="btn btn-brand btn-sm" @click="goLogin">去登录</button>
          </div>
        </footer>
        <div class="ai-disclaimer">内容由 AI 生成，仅供参考 · 价格与库存以商城页面为准</div>
      </section>
    </transition>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api, streamAiChat } from '../api'
import { useAiStore, useUserStore } from '../stores'

const ai = useAiStore()
const user = useUserStore()
const route = useRoute()
const router = useRouter()

const messages = ref([])
const conversations = ref([])
const showHistory = ref(false)
const currentConvId = ref(null)
const streaming = ref(false)
const input = ref('')
const msgBox = ref(null)
const ta = ref(null)
const providerInfo = ref('')

const suggestions = computed(() => {
  if (ai.productId) {
    return ['这件有什么颜色和尺码', '这件适合什么场合穿', '怎么选尺码', '退换货政策是什么']
  }
  return ['300 以内有什么裤子推荐', '怎么选尺码', '退换货政策是什么', '外套怎么搭配']
})

const providerLabel = computed(() => {
  if (!user.isLogin) return '登录后可用'
  return providerInfo.value || '基于商城实时商品回答'
})

onMounted(() => {
  router.isReady().then(() => {
    if (route.query.ai) {
      const pid = route.name === 'product' && route.params.id ? Number(route.params.id) : null
      ai.toggle(pid)
    }
  })
})

function onFabClick() {
  if (ai.open) {
    ai.close()
    return
  }
  const pid = route.name === 'product' && route.params.id ? Number(route.params.id) : null
  ai.toggle(pid)
}

watch(
  () => ai.open,
  (v) => {
    if (v) {
      scrollBottom()
      if (user.isLogin) loadConversations()
    }
  }
)

watch(
  () => ai.productId,
  (pid, old) => {
    if (ai.open && pid !== old) {
      newChat()
    }
  }
)

watch(
  () => user.token,
  (t) => {
    if (!t) {
      newChat()
      conversations.value = []
      providerInfo.value = ''
    }
  }
)

function scrollBottom() {
  nextTick(() => {
    if (msgBox.value) msgBox.value.scrollTop = msgBox.value.scrollHeight
  })
}

function autoGrow() {
  const el = ta.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = Math.min(el.scrollHeight, 90) + 'px'
}

function onEnter(e) {
  if (e.isComposing || e.shiftKey) return
  e.preventDefault()
  onSend()
}

async function onSend() {
  const text = input.value.trim()
  if (!text || streaming.value) return
  input.value = ''
  nextTick(autoGrow)
  await sendText(text)
}

async function sendText(text) {
  if (!user.isLogin) {
    goLogin()
    return
  }
  if (streaming.value) return

  messages.value.push({ role: 'user', content: text })
  messages.value.push({
    role: 'assistant',
    content: '',
    loading: true,
    products: [],
    messageId: null,
    error: '',
    fb: null,
    model: ''
  })
  const m = messages.value[messages.value.length - 1]
  streaming.value = true
  showHistory.value = false
  scrollBottom()
  const timer = setInterval(scrollBottom, 150)

  await streamAiChat({
    message: text,
    conversationId: currentConvId.value,
    productId: ai.productId,
    token: user.token,
    onDelta: (t) => {
      m.content += t
    },
    onDone: (d) => {
      m.loading = false
      m.messageId = d.messageId
      m.products = d.products || []
      m.model = d.provider === 'mock' ? 'Mock 演示' : d.model || ''
      currentConvId.value = d.conversationId
      providerInfo.value = d.provider === 'mock' ? 'Mock 演示模式（未调用真实大模型）' : '模型：' + d.model
    },
    onError: (msg) => {
      m.loading = false
      m.error = msg
      if (msg && msg.includes('登录')) user.logout()
    }
  })

  clearInterval(timer)
  streaming.value = false
  m.loading = false
  scrollBottom()
  loadConversations()
}

async function loadConversations() {
  if (!user.isLogin) {
    conversations.value = []
    return
  }
  try {
    conversations.value = (await api.aiConversations()) || []
  } catch (e) {
    conversations.value = []
  }
}

function toggleHistory() {
  showHistory.value = !showHistory.value
  if (showHistory.value) loadConversations()
}

function newChat() {
  messages.value = []
  currentConvId.value = null
  showHistory.value = false
  input.value = ''
}

async function openConversation(c) {
  try {
    const list = (await api.aiMessages(c.id)) || []
    messages.value = list.map((x) => ({
      role: x.role,
      content: x.content,
      messageId: x.role === 'assistant' ? x.id : null,
      products: [],
      loading: false,
      error: '',
      fb: null,
      model: ''
    }))
    currentConvId.value = c.id
    showHistory.value = false
    scrollBottom()
  } catch (e) {
    // 拦截器已提示
  }
}

async function removeConversation(c) {
  try {
    await ElMessageBox.confirm('删除这个会话？', '提示', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await api.aiDeleteConversation(c.id)
    if (currentConvId.value === c.id) newChat()
    await loadConversations()
  } catch (e) {
    // 已提示
  }
}

async function giveFeedback(m, rating) {
  if (!m.messageId) return
  try {
    await api.aiFeedback({ messageId: m.messageId, rating })
    m.fb = rating
    ElMessage.success(rating === 1 ? '感谢反馈' : '已记录，我们会继续改进')
  } catch (e) {
    // 拦截器已提示
  }
}

function goLogin() {
  ai.close()
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}
</script>

<style scoped>
.ai-root { position: fixed; right: 22px; bottom: 22px; z-index: 900; }

/* 悬浮球 */
.ai-fab {
  display: inline-flex; align-items: center; gap: 8px;
  height: 48px; padding: 0 18px;
  background: var(--ink); color: #fff;
  border: 0; border-radius: 24px; cursor: pointer;
  box-shadow: 0 8px 24px rgba(15, 15, 15, .22);
  font-size: 14px; font-family: var(--font-body); font-weight: 500;
  transition: background .2s, transform .15s;
}
.ai-fab:hover { background: var(--brand); transform: translateY(-1px); }
.ai-fab.active { background: var(--brand); }
.ai-fab-x { font-size: 20px; line-height: 1; margin-top: -2px; }

/* 面板 */
.ai-panel {
  position: absolute; right: 0; bottom: 62px;
  width: 384px; height: 590px; max-height: calc(100vh - 110px);
  background: #fff; border: 1px solid var(--line); border-radius: 6px;
  box-shadow: 0 18px 48px rgba(15, 15, 15, .18);
  display: flex; flex-direction: column; overflow: hidden;
}

.ai-head {
  display: flex; align-items: center; justify-content: space-between; gap: 8px;
  padding: 12px 14px; background: var(--ink); color: #fff;
}
.ai-head-left { display: flex; align-items: center; gap: 10px; }
.ai-dot { width: 8px; height: 8px; border-radius: 50%; background: #4ade80; box-shadow: 0 0 0 3px rgba(74, 222, 128, .2); }
.ai-head b { font-family: var(--font-display); font-size: 15px; display: block; line-height: 1.2; }
.ai-head small { font-size: 11px; color: #b5b5b5; display: block; margin-top: 1px; }
.ai-head-tools { display: flex; align-items: center; gap: 6px; }
.ai-head-tools button {
  background: rgba(255, 255, 255, .1); border: 0; color: #e5e5e5; font-size: 12px;
  padding: 4px 9px; border-radius: 2px; cursor: pointer; font-family: var(--font-body);
}
.ai-head-tools button:hover { background: var(--brand); color: #fff; }
.ai-head-tools .ai-close { font-size: 17px; padding: 1px 9px; line-height: 1.3; }

/* 消息区 */
.ai-msgs { flex: 1; overflow-y: auto; padding: 14px; background: #fafafa; display: flex; flex-direction: column; gap: 10px; }
.ai-welcome { text-align: center; padding: 22px 8px 6px; }
.ai-welcome-avatar {
  width: 44px; height: 44px; border-radius: 50%; margin: 0 auto 10px;
  background: var(--brand); color: #fff; font-family: var(--font-display); font-weight: 700;
  display: flex; align-items: center; justify-content: center;
}
.ai-welcome-title { font-family: var(--font-display); font-size: 16px; font-weight: 600; color: var(--ink); margin: 0 0 4px; }
.ai-welcome-sub { font-size: 12.5px; color: var(--muted); margin: 0 0 16px; }
.ai-chips { display: flex; flex-wrap: wrap; gap: 8px; justify-content: center; }
.ai-chips button {
  background: #fff; border: 1px solid var(--line); border-radius: 14px;
  padding: 6px 12px; font-size: 12.5px; color: #444; cursor: pointer;
  font-family: var(--font-body); transition: all .2s;
}
.ai-chips button:hover { border-color: var(--brand); color: var(--brand); }

.ai-msg { display: flex; }
.ai-msg.user { justify-content: flex-end; }
.ai-msg.assistant { justify-content: flex-start; }
.ai-bubble { max-width: 88%; }
.ai-msg.user .ai-bubble {
  background: var(--ink); color: #fff; border-radius: 10px 10px 2px 10px;
  padding: 9px 12px; font-size: 13.5px; line-height: 1.6; white-space: pre-wrap; word-break: break-word;
}
/* 用户气泡内的正文继承自己的颜色，避免被 .ai-text 的深色覆盖成黑底黑字 */
.ai-msg.user .ai-text { color: #fff; }
.ai-msg.user .ai-err { color: #ffb4a0; }
.ai-msg.assistant .ai-bubble {
  background: #fff; border: 1px solid var(--line); border-radius: 10px 10px 10px 2px;
  padding: 10px 12px;
}
.ai-text { font-size: 13.5px; line-height: 1.7; color: var(--ink); white-space: pre-wrap; word-break: break-word; }
.ai-cursor { display: inline-block; color: var(--brand); animation: ai-blink 1s steps(2) infinite; }
@keyframes ai-blink { 50% { opacity: 0; } }
.ai-thinking { font-size: 13px; color: var(--muted); display: flex; align-items: center; gap: 4px; }
.ai-thinking i { width: 5px; height: 5px; border-radius: 50%; background: #bbb; animation: ai-bounce 1.2s infinite; }
.ai-thinking i:nth-child(2) { animation-delay: .15s; }
.ai-thinking i:nth-child(3) { animation-delay: .3s; }
@keyframes ai-bounce { 0%, 60%, 100% { transform: translateY(0); } 30% { transform: translateY(-4px); } }
.ai-err { color: var(--brand); font-size: 12.5px; margin-top: 6px; }

.ai-products { display: flex; flex-direction: column; gap: 6px; margin-top: 8px; }
.ai-prod {
  display: flex; align-items: center; gap: 8px; padding: 6px;
  border: 1px solid var(--line); border-radius: 4px; background: #fafafa; transition: border-color .2s;
}
.ai-prod:hover { border-color: var(--brand); }
.ai-prod img { width: 40px; height: 50px; object-fit: cover; background: var(--soft); flex-shrink: 0; }
.ai-prod-info { min-width: 0; }
.ai-prod-name { font-size: 12.5px; font-weight: 600; color: var(--ink); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 200px; }
.ai-prod-price { font-size: 12.5px; color: var(--brand); font-weight: 700; font-family: var(--font-display); }

.ai-fb { display: flex; align-items: center; gap: 6px; margin-top: 8px; padding-top: 6px; border-top: 1px dashed var(--line); }
.ai-fb button {
  background: #fff; border: 1px solid var(--line); border-radius: 10px;
  font-size: 11.5px; padding: 2px 9px; cursor: pointer; color: var(--muted); font-family: var(--font-body);
}
.ai-fb button:hover { border-color: var(--ink); color: var(--ink); }
.ai-fb button.on { border-color: var(--brand); color: var(--brand); background: #fdeee9; }
.ai-model { margin-left: auto; font-size: 10.5px; color: #b5b5b5; }

/* 历史会话 */
.ai-history { flex: 1; overflow-y: auto; padding: 10px 12px; background: #fff; }
.ai-history-head { display: flex; justify-content: space-between; align-items: center; font-size: 12.5px; color: var(--muted); margin-bottom: 8px; }
.ai-history-head button { background: none; border: 0; color: var(--brand); font-size: 12px; cursor: pointer; }
.ai-history-empty { text-align: center; color: var(--muted); font-size: 13px; padding: 30px 0; }
.ai-history-item {
  display: flex; align-items: center; justify-content: space-between; gap: 8px;
  padding: 10px 10px; border-radius: 4px; cursor: pointer; font-size: 13px; color: var(--ink);
}
.ai-history-item:hover { background: var(--soft); }
.ai-history-item.active { background: #fdeee9; color: var(--brand); }
.ai-history-title { flex: 1; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.ai-history-del {
  width: 22px; height: 22px; border: 0; background: none; color: #bbb; font-size: 15px;
  cursor: pointer; border-radius: 50%; line-height: 1;
}
.ai-history-del:hover { color: var(--brand); background: #fdeee9; }

/* 输入 */
.ai-foot { display: flex; align-items: flex-end; gap: 8px; padding: 10px 12px; border-top: 1px solid var(--line); background: #fff; }
.ai-input {
  flex: 1; resize: none; border: 1px solid var(--line); border-radius: 4px;
  padding: 8px 10px; font-size: 13.5px; font-family: var(--font-body); color: var(--ink);
  outline: none; line-height: 1.5; max-height: 90px;
}
.ai-input:focus { border-color: var(--ink); }
.ai-send {
  height: 36px; padding: 0 16px; border: 0; border-radius: 4px; background: var(--brand);
  color: #fff; font-size: 13px; font-family: var(--font-body); cursor: pointer; transition: background .2s;
  flex-shrink: 0;
}
.ai-send:hover { background: var(--brand-dark); }
.ai-send:disabled { opacity: .45; cursor: not-allowed; }
.ai-login-tip { flex: 1; display: flex; align-items: center; justify-content: space-between; font-size: 13px; color: var(--muted); }

.ai-disclaimer { text-align: center; font-size: 11px; color: #b5b5b5; padding: 0 8px 8px; background: #fff; }

.ai-pop-enter-active, .ai-pop-leave-active { transition: opacity .18s ease, transform .18s ease; }
.ai-pop-enter-from, .ai-pop-leave-to { opacity: 0; transform: translateY(8px); }

@media (max-width: 480px) {
  .ai-root { right: 12px; bottom: 12px; }
  .ai-panel { width: calc(100vw - 24px); height: calc(100vh - 100px); }
  .ai-fab-label { display: none; }
  .ai-fab { padding: 0 14px; }
}
</style>
