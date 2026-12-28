<template>
  <el-dialog
    :model-value="modelValue"
    width="860px"
    top="6vh"
    class="tryon-dialog"
    :show-close="false"
    :close-on-click-modal="step !== 'generating'"
    :close-on-press-escape="step !== 'generating'"
    append-to-body
    @update:model-value="onVisibleChange"
  >
    <div class="tryon">
      <!-- 头部 -->
      <div class="tryon-head">
        <div>
          <p class="tryon-eyebrow">AI VIRTUAL TRY-ON</p>
          <h3 class="tryon-title">一键试穿 <span class="tryon-sub">{{ product?.name }}</span></h3>
        </div>
        <button class="tryon-close" :disabled="step === 'generating'" @click="close" title="关闭">×</button>
      </div>

      <!-- 步骤 1：上传 -->
      <div v-if="step === 'select'" class="tryon-body">
        <div class="tryon-pick">
          <div
            v-if="!previewUrl"
            class="tryon-drop"
            @click="pickFile"
          >
            <div class="tryon-drop-icon">
              <svg width="42" height="42" viewBox="0 0 24 24" fill="none" stroke="#EF6440" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="16" rx="2"/><circle cx="9" cy="10" r="1.6"/><path d="M21 15l-4.5-4.5L7 20"/></svg>
            </div>
            <p class="tryon-drop-title">点击上传你的照片</p>
            <p class="tryon-drop-sub">正面清晰照效果最好 · 支持 jpg / png / webp · 不超过 10MB</p>
          </div>

          <div v-else class="tryon-preview">
            <img :src="previewUrl" alt="你的人像" />
            <div class="tryon-preview-bar">
              <button class="btn btn-ghost btn-sm" @click="pickFile">更换照片</button>
              <button class="btn btn-ghost btn-sm" @click="clearFile">移除</button>
            </div>
          </div>
          <input ref="fileInput" type="file" accept="image/jpeg,image/png,image/webp" style="display: none" @change="onFileChange" />
        </div>

        <div class="tryon-side">
          <div class="tryon-goods">
            <img :src="product?.mainImage" alt="" />
            <div>
              <div class="tryon-goods-name">{{ product?.name }}</div>
              <div class="tryon-goods-price">¥{{ Number(product?.price || 0).toFixed(2) }}</div>
            </div>
          </div>

          <div class="tryon-tips">
            <p><b>怎么拍效果更好？</b></p>
            <p>· 正面站立，全身或半身入镜</p>
            <p>· 光线充足，背景尽量简洁</p>
            <p>· 衣服合身、不要被其他物品遮挡</p>
          </div>

          <label class="tryon-consent">
            <el-checkbox v-model="agreed" />
            <span>我授权将这张照片用于 AI 试穿生成。生成图仅用于预览（标注「AI 生成效果，仅供参考」），源图与结果 7 天后自动清理。</span>
          </label>

          <button class="btn btn-brand tryon-submit" :disabled="!selectedFile || !agreed" @click="submit">
            开始试穿
          </button>
          <p class="tryon-note" v-if="!user.isLogin">需要登录后才能使用一键试穿</p>
        </div>
      </div>

      <!-- 步骤 2：生成中 -->
      <div v-else-if="step === 'generating'" class="tryon-body tryon-center">
        <div class="tryon-spinner"></div>
        <p class="tryon-loading-title">AI 正在为你试穿…</p>
        <p class="tryon-loading-sub">通常需要几秒钟，请稍候</p>
      </div>

      <!-- 步骤 3：结果 -->
      <div v-else-if="step === 'done'" class="tryon-body">
        <div class="tryon-result">
          <div class="tryon-result-col">
            <p class="tryon-col-label">你的照片</p>
            <img :src="previewUrl || task?.personImageUrl" alt="原图" class="tryon-result-img" />
          </div>
          <div class="tryon-result-col">
            <p class="tryon-col-label">
              试穿效果
              <span class="tryon-mock-tag" v-if="task?.provider === 'mock'">Mock 演示</span>
            </p>
            <img v-if="task?.resultImageUrl" :src="task.resultImageUrl" alt="试穿结果" class="tryon-result-img" />
            <div v-else class="tryon-result-empty">暂无结果图</div>
          </div>
        </div>

        <div class="tryon-done-foot">
          <p class="tryon-disclaimer">
            AI 生成效果，仅供参考，请以实物为准。<span v-if="task?.provider === 'mock'">当前为 Mock 适配器，未调用真实 AiTryOn 模型。</span>
          </p>
          <div class="tryon-done-btns">
            <a
              v-if="task?.resultImageUrl"
              class="btn btn-dark btn-sm"
              :href="task.resultImageUrl"
              :download="`tryon-${task.id}.${extOf(task.resultImageUrl)}`"
            >保存结果图</a>
            <button class="btn btn-ghost btn-sm" @click="reset">重新试穿</button>
            <button class="btn btn-brand btn-sm" @click="close">完成</button>
          </div>
        </div>
      </div>

      <!-- 步骤 4：失败 -->
      <div v-else class="tryon-body tryon-center">
        <div class="tryon-err-icon">!</div>
        <p class="tryon-loading-title">试穿失败</p>
        <p class="tryon-loading-sub">{{ errorMsg || '请稍后重试' }}</p>
        <div style="margin-top: 18px">
          <button class="btn btn-ghost btn-sm" @click="close">关闭</button>
          <button class="btn btn-brand btn-sm" @click="reset">重新试穿</button>
        </div>
      </div>

      <!-- 我的试穿记录 -->
      <div v-if="history.length && step !== 'generating'" class="tryon-history">
        <p class="tryon-history-title">我的试穿记录</p>
        <div class="tryon-history-row">
          <button
            v-for="h in history"
            :key="h.id"
            class="tryon-hist-item"
            :class="{ active: task?.id === h.id }"
            @click="openHistory(h)"
          >
            <img :src="h.status === 'SUCCESS' ? h.resultImageUrl : h.personImageUrl" alt="" />
          </button>
        </div>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { api } from '../api'
import { useUserStore } from '../stores'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  product: { type: Object, default: null }
})
const emit = defineEmits(['update:modelValue'])

const route = useRoute()
const router = useRouter()
const user = useUserStore()

const fileInput = ref(null)
const selectedFile = ref(null)
const previewUrl = ref('')
const agreed = ref(false)
const step = ref('select') // select | generating | done | error
const task = ref(null)
const errorMsg = ref('')
const history = ref([])

const MAX_SIZE = 10 * 1024 * 1024

function onVisibleChange(v) {
  emit('update:modelValue', v)
}

function close() {
  if (step.value === 'generating') return
  emit('update:modelValue', false)
  reset()
}

function reset() {
  step.value = 'select'
  task.value = null
  errorMsg.value = ''
}

function clearFile() {
  selectedFile.value = null
  if (previewUrl.value) URL.revokeObjectURL(previewUrl.value)
  previewUrl.value = ''
  if (fileInput.value) fileInput.value.value = ''
}

function pickFile() {
  fileInput.value && fileInput.value.click()
}

function onFileChange(e) {
  const f = e.target.files && e.target.files[0]
  if (!f) return
  const okType = ['image/jpeg', 'image/png', 'image/webp'].includes(f.type)
  if (!okType) {
    ElMessage.warning('仅支持 jpg / png / webp 格式的图片')
    e.target.value = ''
    return
  }
  if (f.size > MAX_SIZE) {
    ElMessage.warning('图片不能超过 10MB')
    e.target.value = ''
    return
  }
  if (previewUrl.value) URL.revokeObjectURL(previewUrl.value)
  selectedFile.value = f
  previewUrl.value = URL.createObjectURL(f)
}

function extOf(url) {
  if (!url) return 'png'
  const m = String(url).match(/\.([a-z0-9]+)(\?|$)/i)
  return m ? m[1] : 'png'
}

async function submit() {
  if (!selectedFile.value) {
    ElMessage.warning('请先上传你的照片')
    return
  }
  if (!agreed.value) {
    ElMessage.warning('请先勾选授权同意')
    return
  }
  if (!user.isLogin) {
    ElMessage.warning('请先登录后再试穿')
    emit('update:modelValue', false)
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  step.value = 'generating'
  errorMsg.value = ''
  try {
    const fd = new FormData()
    fd.append('personImage', selectedFile.value)
    fd.append('productId', props.product.id)
    const res = await api.createTryOn(fd)
    task.value = res
    if (res.status === 'SUCCESS') {
      step.value = 'done'
    } else {
      errorMsg.value = res.errorMsg || '试穿生成失败'
      step.value = 'error'
    }
    await loadHistory()
  } catch (e) {
    errorMsg.value = e.message || '网络异常，请稍后重试'
    step.value = 'error'
  }
}

function openHistory(h) {
  task.value = h
  if (h.status === 'SUCCESS') {
    step.value = 'done'
  } else {
    errorMsg.value = h.errorMsg || '该次试穿失败'
    step.value = 'error'
  }
}

async function loadHistory() {
  if (!user.isLogin || !props.product) return
  try {
    history.value = (await api.myTryOns({ productId: props.product.id, size: 6 })) || []
  } catch (e) {
    history.value = []
  }
}

watch(
  () => props.modelValue,
  (v) => {
    if (v) {
      reset()
      loadHistory()
    } else {
      clearFile()
      agreed.value = false
    }
  },
  { immediate: true }
)
</script>

<style scoped>
.tryon { margin: -8px -4px -4px; }

.tryon-head { display: flex; align-items: flex-start; justify-content: space-between; padding-bottom: 16px; border-bottom: 1px solid var(--line); }
.tryon-eyebrow { color: var(--brand); font-size: 11px; font-weight: 600; letter-spacing: 2.5px; margin: 0 0 6px; }
.tryon-title { font-family: var(--font-display); font-size: 22px; font-weight: 700; color: var(--ink); margin: 0; }
.tryon-sub { font-size: 14px; color: var(--muted); font-weight: 500; margin-left: 8px; }
.tryon-close {
  width: 34px; height: 34px; border: 1px solid var(--line); background: #fff; border-radius: 2px;
  font-size: 20px; line-height: 1; color: var(--muted); cursor: pointer; transition: all .2s;
}
.tryon-close:hover { border-color: var(--ink); color: var(--ink); }
.tryon-close:disabled { opacity: .4; cursor: not-allowed; }

.tryon-body { display: grid; grid-template-columns: 1fr 1fr; gap: 22px; padding-top: 18px; }
.tryon-body.tryon-center { display: flex; flex-direction: column; align-items: center; padding: 46px 0 30px; }

/* 上传区 */
.tryon-drop {
  border: 1.5px dashed #d9d9d9; background: var(--soft); min-height: 300px;
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  cursor: pointer; padding: 20px; text-align: center; transition: border-color .2s, background .2s;
}
.tryon-drop:hover { border-color: var(--brand); background: #fff6f2; }
.tryon-drop-icon { margin-bottom: 10px; }
.tryon-drop-title { font-family: var(--font-display); font-size: 16px; font-weight: 600; color: var(--ink); margin: 0 0 6px; }
.tryon-drop-sub { font-size: 12.5px; color: var(--muted); margin: 0; line-height: 1.6; }

.tryon-preview { border: 1px solid var(--line); background: var(--soft); }
.tryon-preview img { width: 100%; height: 300px; object-fit: contain; display: block; background: #fff; }
.tryon-preview-bar { display: flex; gap: 8px; padding: 10px; justify-content: center; border-top: 1px solid var(--line); }

/* 右侧信息 */
.tryon-goods { display: flex; align-items: center; gap: 12px; border: 1px solid var(--line); padding: 10px; margin-bottom: 14px; }
.tryon-goods img { width: 54px; height: 68px; object-fit: cover; background: var(--soft); }
.tryon-goods-name { font-family: var(--font-display); font-weight: 600; color: var(--ink); font-size: 14.5px; margin-bottom: 4px; }
.tryon-goods-price { color: var(--brand); font-weight: 700; font-family: var(--font-display); }

.tryon-tips { background: var(--soft); padding: 12px 14px; font-size: 12.5px; color: #555; line-height: 1.9; margin-bottom: 14px; }
.tryon-tips p { margin: 0; }
.tryon-tips b { color: var(--ink); }

.tryon-consent { display: flex; align-items: flex-start; gap: 8px; font-size: 12.5px; color: var(--muted); line-height: 1.6; margin-bottom: 16px; cursor: pointer; }
.tryon-consent :deep(.el-checkbox) { height: 18px; margin-top: 1px; }
.tryon-submit { width: 100%; }
.tryon-submit:disabled { opacity: .45; cursor: not-allowed; }
.tryon-note { font-size: 12px; color: var(--brand); margin: 8px 0 0; text-align: center; }

/* 生成中 */
.tryon-spinner {
  width: 46px; height: 46px; border: 3px solid #f1f1f1; border-top-color: var(--brand);
  border-radius: 50%; animation: tryon-spin .8s linear infinite; margin-bottom: 18px;
}
@keyframes tryon-spin { to { transform: rotate(360deg); } }
.tryon-loading-title { font-family: var(--font-display); font-size: 17px; font-weight: 600; color: var(--ink); margin: 0 0 6px; }
.tryon-loading-sub { font-size: 13px; color: var(--muted); margin: 0; }

/* 结果 */
.tryon-result { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.tryon-col-label { font-family: var(--font-display); font-size: 13px; font-weight: 600; color: var(--ink); margin: 0 0 8px; display: flex; align-items: center; gap: 8px; }
.tryon-mock-tag { font-family: var(--font-body); font-size: 11px; font-weight: 500; color: var(--brand); border: 1px solid var(--brand); padding: 1px 6px; border-radius: 2px; }
.tryon-result-img { width: 100%; height: 340px; object-fit: contain; background: var(--soft); border: 1px solid var(--line); display: block; }
.tryon-result-empty { height: 340px; display: flex; align-items: center; justify-content: center; border: 1px dashed var(--line); color: var(--muted); }

.tryon-done-foot { display: flex; align-items: center; justify-content: space-between; gap: 16px; margin-top: 16px; flex-wrap: wrap; }
.tryon-disclaimer { font-size: 12px; color: var(--muted); margin: 0; flex: 1; min-width: 220px; line-height: 1.6; }
.tryon-done-btns { display: flex; gap: 8px; flex-wrap: wrap; }

/* 错误 */
.tryon-err-icon {
  width: 44px; height: 44px; border-radius: 50%; background: #fdeee9; color: var(--brand);
  display: flex; align-items: center; justify-content: center; font-size: 22px; font-weight: 700; margin-bottom: 14px;
}

/* 历史 */
.tryon-history { margin-top: 18px; padding-top: 14px; border-top: 1px solid var(--line); }
.tryon-history-title { font-size: 12.5px; color: var(--muted); margin: 0 0 8px; }
.tryon-history-row { display: flex; gap: 8px; flex-wrap: wrap; }
.tryon-hist-item {
  width: 56px; height: 70px; padding: 0; border: 1px solid var(--line); background: var(--soft);
  cursor: pointer; overflow: hidden; border-radius: 2px; transition: border-color .2s;
}
.tryon-hist-item img { width: 100%; height: 100%; object-fit: cover; display: block; }
.tryon-hist-item.active, .tryon-hist-item:hover { border-color: var(--brand); }

@media (max-width: 760px) {
  .tryon-body { grid-template-columns: 1fr; }
}
</style>
