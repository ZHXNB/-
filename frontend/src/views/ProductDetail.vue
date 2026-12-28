<template>
  <div v-if="product">
    <div class="page-banner">
      <div class="page-banner-inner">
        <h1>商品详情</h1>
        <div class="crumb">
          <router-link to="/">首页</router-link><span class="sep">/</span>
          <router-link to="/products">商城</router-link><span class="sep">/</span>{{ product.name }}
        </div>
      </div>
    </div>

    <div class="page">
      <div class="detail-grid">
        <!-- 图集 -->
        <div class="gallery">
          <div class="main-img-wrap">
            <img class="main-img" :src="activeImg" :alt="product.name" @error="onImgErr" />
            <span class="discount-tag" v-if="discount">{{ discount }}% OFF</span>
          </div>
          <div class="thumbs" v-if="gallery.length > 1">
            <button
              v-for="(img, i) in gallery"
              :key="i"
              class="thumb-btn"
              :class="{ active: activeImg === img }"
              @mouseenter="activeImg = img"
            >
              <img :src="img" @error="onImgErr" />
            </button>
          </div>
        </div>

        <!-- 信息 -->
        <div class="info-pane">
          <p class="eyebrow">SHOP2 SELECTED · 秋冬系列</p>
          <h1 class="name">{{ product.name }}</h1>
          <p class="subtitle">{{ product.subtitle }}</p>
          <button class="ai-ask" @click="askAi"><span>✦</span> 问 AI：这件怎么搭配、怎么选码？</button>

          <div class="sales-row">
            <span class="stars" aria-hidden="true">{{ starText }}</span>
            <span class="muted" v-if="reviewSummary.count">
              {{ Number(reviewSummary.avg).toFixed(1) }} 分 · {{ reviewSummary.count }} 条评价
            </span>
            <span class="muted" v-else>暂无评价</span>
            <span class="muted">· 已售 {{ product.sales }} 件</span>
          </div>

          <div class="price-row">
            <span class="price now">¥{{ Number(displayPrice).toFixed(2) }}</span>
            <span class="price-old" v-if="product.originalPrice">¥{{ Number(product.originalPrice).toFixed(2) }}</span>
          </div>

          <div class="divider"></div>

          <div class="field">
            <div class="field-label">颜色</div>
            <div class="opts">
              <button
                v-for="c in colors"
                :key="c"
                class="opt"
                :class="{ active: selectedColor === c }"
                @click="pickColor(c)"
              >{{ c }}</button>
            </div>
          </div>

          <div class="field">
            <div class="field-label">尺码</div>
            <div class="opts">
              <button
                v-for="s in sizes"
                :key="s"
                class="opt"
                :class="{ active: selectedSize === s, disabled: skuStock(s) === 0 }"
                :disabled="skuStock(s) === 0"
                @click="selectedSize = s"
              >{{ s }}</button>
            </div>
          </div>

          <div class="field" v-if="currentSku">
            <div class="field-label">数量</div>
            <div class="qty-row">
              <div class="qty-stepper">
                <button class="qty-btn" @click="quantity = Math.max(1, quantity - 1)">−</button>
                <input class="qty-input" type="number" min="1" :max="currentSku.stock" v-model.number="quantity" />
                <button class="qty-btn" @click="quantity = Math.min(currentSku.stock, quantity + 1)">+</button>
              </div>
              <span class="stock" :class="{ out: currentSku.stock === 0 }">
                {{ currentSku.stock > 0 ? `库存 ${currentSku.stock} 件` : '暂时缺货' }}
              </span>
            </div>
          </div>

          <div class="actions-row">
            <button class="btn btn-dark" :disabled="!currentSku || currentSku.stock === 0" @click="addToCart">
              加入购物车
            </button>
            <button class="btn btn-brand" :disabled="!currentSku || currentSku.stock === 0" @click="buyNow">
              立即购买
            </button>
            <button class="btn btn-ghost tryon-entry" @click="openTryOn">
              <span class="tryon-spark">✦</span> 一键试穿
            </button>
          </div>

          <div class="service-row">
            <span>✓ 100% 正品保障</span>
            <span>✓ 7 天无理由退换</span>
            <span>✓ 满 199 包邮</span>
          </div>

          <div class="meta-row">
            <span>货号：S2-{{ String(product.id).padStart(4, '0') }}</span>
            <span>规格：{{ skus.length }} 个颜色尺码组合</span>
          </div>
        </div>
      </div>

      <!-- 详情描述 -->
      <div class="desc-block">
        <div class="desc-tabs">
          <span class="tab active">商品详情</span>
          <span class="tab muted">尺码说明</span>
          <span class="tab muted">配送与退换</span>
        </div>
        <p class="desc-text">{{ product.description || '暂无详细描述' }}</p>
      </div>

      <!-- 商品评价 -->
      <div class="reviews-block" id="reviews">
        <div class="reviews-head">
          <h2 class="reviews-title">商品评价 <span class="reviews-count">（{{ reviewSummary.count }}）</span></h2>
          <router-link
            v-if="!user.isLogin"
            class="btn btn-brand btn-sm"
            :to="{ path: '/login', query: { redirect: route.fullPath } }"
          >登录后评价</router-link>
          <button v-else class="btn btn-brand btn-sm" @click="openReviewDialog">
            {{ myReview ? '修改我的评价' : '写评价' }}
          </button>
        </div>

        <div class="reviews-overview">
          <div class="score-box">
            <div class="score-num">{{ reviewSummary.count ? Number(reviewSummary.avg).toFixed(1) : '—' }}</div>
            <div class="score-stars" aria-hidden="true">{{ starText }}</div>
            <div class="score-sub">{{ reviewSummary.count ? `共 ${reviewSummary.count} 条评价` : '暂无评价' }}</div>
          </div>
          <div class="dist-box" v-if="reviewSummary.count">
            <div v-for="d in reviewSummary.distribution" :key="d.star" class="dist-row">
              <span class="dist-label">{{ d.star }} 星</span>
              <div class="dist-bar"><i :style="{ width: d.percent + '%' }"></i></div>
              <span class="dist-cnt">{{ d.count }}</span>
            </div>
          </div>
          <div class="my-review-hint" v-if="myReview">
            <div class="mine-label">我的评价 · {{ '★'.repeat(myReview.rating) }}{{ '☆'.repeat(5 - myReview.rating) }}</div>
            <p class="mine-text">{{ myReview.content }}</p>
            <button class="link-btn danger" @click="removeMyReview">删除我的评价</button>
          </div>
        </div>

        <div v-if="reviews.length" class="review-list">
          <div v-for="r in reviews" :key="r.id" class="review-item">
            <div class="review-avatar">{{ (r.nickname || '用').slice(0, 1) }}</div>
            <div class="review-body">
              <div class="review-meta">
                <span class="review-name">{{ r.nickname }}</span>
                <span class="review-stars" aria-hidden="true">{{ '★'.repeat(r.rating) }}<span class="dim">{{ '★'.repeat(5 - r.rating) }}</span></span>
                <span class="review-time">{{ fmtTime(r.createdAt) }}</span>
              </div>
              <p class="review-text">{{ r.content }}</p>
            </div>
          </div>
        </div>
        <div v-else class="reviews-empty">
          <p>还没有评价，来做第一个评价的人吧～</p>
        </div>

        <div class="reviews-pager" v-if="reviewTotal > reviewSize">
          <el-pagination
            background
            layout="prev, pager, next"
            :total="reviewTotal"
            :page-size="reviewSize"
            :current-page="reviewPage"
            @current-change="onReviewPage"
          />
        </div>
      </div>
    </div>

    <TryOnDialog v-model="showTryOn" :product="product" />

    <!-- 写评价弹窗 -->
    <el-dialog v-model="reviewDialog" :title="myReview ? '修改我的评价' : '写评价'" width="520px">
      <div class="rv-form">
        <div class="rv-row">
          <span class="rv-label">商品</span>
          <span class="rv-product">{{ product.name }}</span>
        </div>
        <div class="rv-row">
          <span class="rv-label">评分 *</span>
          <el-rate v-model="reviewForm.rating" :texts="['很差', '较差', '一般', '不错', '超赞']" show-text />
        </div>
        <div class="rv-row col">
          <span class="rv-label">评价内容 *</span>
          <el-input
            v-model="reviewForm.content"
            type="textarea"
            :rows="5"
            maxlength="1000"
            show-word-limit
            placeholder="说说这件商品的材质、版型、尺码感受或搭配建议（最多 1000 字）"
          />
        </div>
        <p class="rv-tip">每个商品每人一条评价，提交后仍可修改；请勿包含个人隐私或广告信息。</p>
      </div>
      <template #footer>
        <el-button @click="reviewDialog = false">取消</el-button>
        <el-button type="primary" :loading="reviewSaving" @click="submitReview">
          {{ myReview ? '保存修改' : '发布评价' }}
        </el-button>
      </template>
    </el-dialog>
  </div>

  <div v-else>
    <div class="page-banner">
      <div class="page-banner-inner">
        <h1>商品详情</h1>
        <div class="crumb"><router-link to="/">首页</router-link><span class="sep">/</span><router-link to="/products">商城</router-link></div>
      </div>
    </div>
    <div class="page"><div class="empty">商品加载中或不存在…</div></div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../api'
import { useCartStore, useUserStore, useAiStore } from '../stores'
import TryOnDialog from '../components/TryOnDialog.vue'

const route = useRoute()
const router = useRouter()
const cart = useCartStore()
const user = useUserStore()

const FALLBACK = 'data:image/svg+xml;utf8,' + encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" width="300" height="400"><rect width="100%" height="100%" fill="#F5F5F5"/><text x="50%" y="52%" font-size="16" fill="#b5b5b5" text-anchor="middle">SHOP2</text></svg>'
)

const product = ref(null)
const skus = ref([])
const selectedColor = ref('')
const selectedSize = ref('')
const quantity = ref(1)
const activeImg = ref('')
const showTryOn = ref(false)
const aiStore = useAiStore()

function askAi() {
  if (product.value) aiStore.openWithProduct(product.value.id)
}

function openTryOn() {
  showTryOn.value = true
}

const gallery = computed(() => {
  if (!product.value) return []
  let imgs = []
  try {
    if (product.value.images) {
      const parsed = JSON.parse(product.value.images)
      if (Array.isArray(parsed)) imgs = parsed
    }
  } catch (e) { /* ignore bad json */ }
  if (!imgs.length && product.value.mainImage) imgs = [product.value.mainImage]
  return imgs
})

const colors = computed(() => [...new Set(skus.value.map((s) => s.color))])

const sizes = computed(() => {
  const pool = skus.value.filter((s) => s.color === selectedColor.value)
  return [...new Set(pool.map((s) => s.size))]
})

const currentSku = computed(() =>
  skus.value.find((s) => s.color === selectedColor.value && s.size === selectedSize.value)
)

const displayPrice = computed(() => currentSku.value?.price ?? product.value?.price ?? 0)

const discount = computed(() => {
  const o = Number(product.value?.originalPrice || 0)
  const p = Number(displayPrice.value || 0)
  if (!o || o <= p || p <= 0) return 0
  return Math.round((1 - p / o) * 100)
})

function skuStock(size) {
  const s = skus.value.find((x) => x.color === selectedColor.value && x.size === size)
  return s ? s.stock : 0
}

function pickColor(c) {
  selectedColor.value = c
}

watch(skus, () => {
  if (!skus.value.length) return
  selectedColor.value = skus.value[0].color
  const firstInStock =
    skus.value.find((s) => s.color === selectedColor.value && s.stock > 0) ||
    skus.value.find((s) => s.color === selectedColor.value)
  selectedSize.value = firstInStock?.size || ''
})

watch(selectedColor, (c) => {
  const avail = skus.value.filter((s) => s.color === c)
  if (!avail.some((s) => s.size === selectedSize.value)) {
    const inStock = avail.find((s) => s.stock > 0)
    selectedSize.value = (inStock || avail[0])?.size || ''
  }
  quantity.value = 1
})

function onImgErr(e) {
  e.target.onerror = null
  e.target.src = FALLBACK
}

async function doAdd() {
  if (!currentSku.value) {
    ElMessage.warning('请选择颜色和尺码')
    return false
  }
  if (currentSku.value.stock === 0) {
    ElMessage.warning('该规格暂时缺货')
    return false
  }
  try {
    await cart.add(
      {
        id: currentSku.value.id,
        productId: product.value.id,
        productName: product.value.name,
        mainImage: product.value.mainImage,
        color: currentSku.value.color,
        size: currentSku.value.size,
        price: currentSku.value.price,
        stock: currentSku.value.stock
      },
      quantity.value
    )
    ElMessage.success(user.isLogin ? '已加入购物车' : '已加入购物车（登录后自动合并到账号）')
    return true
  } catch (e) {
    ElMessage.error(e.message || '加入购物车失败')
    return false
  }
}

function addToCart() {
  doAdd()
}

async function buyNow() {
  const ok = await doAdd()
  if (ok) router.push('/cart')
}

// ---------------- 商品评价 ----------------
const reviewSummary = ref({ avg: 0, count: 0, distribution: [] })
const reviews = ref([])
const reviewTotal = ref(0)
const reviewPage = ref(1)
const reviewSize = 5
const myReview = ref(null)
const reviewDialog = ref(false)
const reviewSaving = ref(false)
const reviewForm = reactive({ rating: 5, content: '' })

const starText = computed(() => {
  const count = reviewSummary.value.count
  const avg = count ? Number(reviewSummary.value.avg) : Number(product.value?.ratingAvg || 0)
  const n = Math.min(5, Math.max(0, Math.round(avg)))
  return '★'.repeat(n) + '☆'.repeat(5 - n)
})

const fmtTime = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '')

async function loadReviews() {
  try {
    const data = await api.getProductReviews(route.params.id, { page: reviewPage.value, size: reviewSize })
    reviewSummary.value = data.summary || { avg: 0, count: 0, distribution: [] }
    reviews.value = data.list || []
    reviewTotal.value = data.total || 0
    if (product.value) {
      product.value.ratingAvg = reviewSummary.value.avg
      product.value.reviewCount = reviewSummary.value.count
    }
  } catch (e) {
    // 已统一提示
  }
}

function onReviewPage(p) {
  reviewPage.value = p
  loadReviews()
}

async function loadMyReview() {
  if (!user.isLogin) {
    myReview.value = null
    return
  }
  try {
    myReview.value = await api.getMyReview(route.params.id)
  } catch (e) {
    myReview.value = null
  }
}

function openReviewDialog() {
  if (!user.isLogin) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  reviewForm.rating = myReview.value?.rating || 5
  reviewForm.content = myReview.value?.content || ''
  reviewDialog.value = true
}

async function submitReview() {
  if (!reviewForm.rating) {
    ElMessage.warning('请选择评分')
    return
  }
  if (!reviewForm.content.trim()) {
    ElMessage.warning('请填写评价内容')
    return
  }
  reviewSaving.value = true
  try {
    const wasEdit = !!myReview.value
    const saved = await api.saveReview({
      productId: product.value.id,
      rating: reviewForm.rating,
      content: reviewForm.content.trim()
    })
    myReview.value = saved
    ElMessage.success(wasEdit ? '评价已更新' : '评价已发布')
    reviewDialog.value = false
    reviewPage.value = 1
    await loadReviews()
  } catch (e) {
    // 已统一提示
  } finally {
    reviewSaving.value = false
  }
}

async function removeMyReview() {
  if (!myReview.value) return
  try {
    await ElMessageBox.confirm('确定删除这条评价？', '提示', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await api.deleteReview(myReview.value.id)
    ElMessage.success('评价已删除')
    myReview.value = null
    reviewPage.value = 1
    await loadReviews()
  } catch (e) {
    // 已统一提示
  }
}

watch(
  () => user.isLogin,
  (v) => {
    if (v && product.value) loadMyReview()
    else myReview.value = null
  }
)

onMounted(async () => {
  try {
    const data = await api.getProduct(route.params.id)
    product.value = data.product
    skus.value = data.skus || []
    activeImg.value = product.value.mainImage || gallery.value[0] || ''
    if (route.query.tryon) showTryOn.value = true
    await loadReviews()
    await loadMyReview()
  } catch (e) {
    product.value = null
  }
})
</script>

<style scoped>
.detail-grid { display: grid; grid-template-columns: 500px 1fr; gap: 46px; align-items: start; }

/* ---- 图集 ---- */
.main-img-wrap { position: relative; aspect-ratio: 4 / 5; overflow: hidden; background: var(--soft); border: 1px solid var(--line); }
.main-img { width: 100%; height: 100%; object-fit: cover; display: block; }
.discount-tag {
  position: absolute; left: 14px; top: 14px; background: var(--brand); color: #fff;
  font-size: 11px; font-weight: 600; padding: 4px 9px; letter-spacing: .5px; border-radius: 2px;
}
.thumbs { display: flex; gap: 10px; margin-top: 12px; }
.thumb-btn {
  width: 72px; height: 90px; padding: 0; border: 1px solid var(--line); background: var(--soft);
  cursor: pointer; overflow: hidden; border-radius: 2px; transition: border-color .2s;
}
.thumb-btn img { width: 100%; height: 100%; object-fit: cover; display: block; }
.thumb-btn.active, .thumb-btn:hover { border-color: var(--brand); }

/* ---- 信息 ---- */
.eyebrow { color: var(--brand); font-size: 11px; font-weight: 600; letter-spacing: 2.5px; margin: 0 0 10px; }
.name { font-family: var(--font-display); font-size: 32px; font-weight: 700; color: var(--ink); margin: 0 0 8px; line-height: 1.25; }
.subtitle { font-size: 14.5px; color: var(--muted); margin: 0 0 8px; }
.ai-ask {
  display: inline-flex; align-items: center; gap: 6px; margin: 0 0 12px;
  background: #fdeee9; color: var(--brand); border: 1px solid #f6c8ba; border-radius: 16px;
  font-size: 12.5px; font-family: var(--font-body); padding: 4px 12px; cursor: pointer;
  transition: all .2s;
}
.ai-ask:hover { background: var(--brand); color: #fff; border-color: var(--brand); }
.sales-row { display: flex; align-items: center; gap: 12px; font-size: 12.5px; margin-bottom: 14px; }
.stars { color: var(--accent); letter-spacing: 2px; font-size: 13px; }

.price-row { display: flex; align-items: baseline; gap: 12px; }
.price.now { font-family: var(--font-display); font-size: 34px; font-weight: 800; color: var(--brand); }
.price-row .price-old { font-size: 15px; }

.divider { height: 1px; background: var(--line); margin: 20px 0; }

.field { margin-bottom: 18px; }
.field-label { font-size: 13px; font-weight: 600; color: var(--ink); margin-bottom: 9px; font-family: var(--font-display); letter-spacing: .3px; }
.opts { display: flex; flex-wrap: wrap; gap: 8px; }
.opt {
  min-width: 62px; height: 38px; padding: 0 16px; border: 1px solid #ddd; background: #fff;
  border-radius: 2px; cursor: pointer; font-size: 13px; color: var(--ink); font-family: var(--font-body);
  transition: all .2s;
}
.opt:hover { border-color: var(--ink); }
.opt.active { background: var(--ink); color: #fff; border-color: var(--ink); }
.opt.disabled { opacity: .38; cursor: not-allowed; text-decoration: line-through; }

.qty-row { display: flex; align-items: center; gap: 14px; }
.qty-stepper { display: inline-flex; border: 1px solid #ddd; height: 40px; border-radius: 2px; overflow: hidden; }
.qty-btn {
  width: 38px; border: 0; background: #fff; font-size: 16px; cursor: pointer; color: var(--ink);
  transition: background .15s;
}
.qty-btn:hover { background: var(--soft); }
.qty-input {
  width: 52px; border: 0; border-left: 1px solid #ddd; border-right: 1px solid #ddd; text-align: center;
  font-size: 14px; font-family: var(--font-body); color: var(--ink); outline: none;
  -moz-appearance: textfield; appearance: textfield;
}
.qty-input::-webkit-outer-spin-button, .qty-input::-webkit-inner-spin-button { -webkit-appearance: none; margin: 0; }
.stock { font-size: 13px; color: #0a8754; }
.stock.out { color: var(--brand); }

.actions-row { display: flex; gap: 12px; margin-top: 26px; flex-wrap: wrap; }
.actions-row .btn { flex: 1; min-width: 140px; }
.tryon-entry { border-color: var(--brand); color: var(--brand); }
.tryon-entry:hover { background: var(--brand); color: #fff; border-color: var(--brand); }
.tryon-spark { font-size: 13px; }

.service-row {
  display: flex; flex-wrap: wrap; gap: 8px 22px; margin-top: 22px; padding: 14px 16px;
  background: var(--soft); font-size: 12.5px; color: #555; border-radius: 2px;
}
.meta-row { display: flex; flex-wrap: wrap; gap: 8px 26px; margin-top: 14px; font-size: 12.5px; color: var(--muted); }

/* ---- 描述 ---- */
.desc-block { margin-top: 54px; border: 1px solid var(--line); border-radius: 2px; background: #fff; }
.desc-tabs { display: flex; gap: 30px; padding: 0 26px; border-bottom: 1px solid var(--line); }
.desc-tabs .tab { padding: 16px 0; font-size: 14px; font-family: var(--font-display); font-weight: 600; position: relative; }
.desc-tabs .tab.active { color: var(--ink); }
.desc-tabs .tab.active::after { content: ''; position: absolute; left: 0; right: 0; bottom: -1px; height: 2px; background: var(--brand); }
.desc-tabs .tab.muted { color: var(--muted); font-weight: 500; }
.desc-text { white-space: pre-wrap; line-height: 1.9; color: #555; font-size: 14px; padding: 24px 26px 30px; margin: 0; }

/* ---- 评价 ---- */
.reviews-block { margin-top: 26px; border: 1px solid var(--line); border-radius: 2px; background: #fff; padding: 26px; }
.reviews-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 18px; }
.reviews-title { font-family: var(--font-display); font-size: 20px; font-weight: 700; color: var(--ink); margin: 0; }
.reviews-count { font-size: 14px; color: var(--muted); font-weight: 500; }
.reviews-head .btn { display: inline-flex; align-items: center; justify-content: center; text-decoration: none; }
.reviews-overview { display: flex; flex-wrap: wrap; gap: 18px 44px; align-items: center; padding: 18px 20px; background: var(--soft); border-radius: 2px; margin-bottom: 8px; }
.score-box { text-align: center; min-width: 110px; }
.score-num { font-family: var(--font-display); font-size: 40px; font-weight: 800; color: var(--brand); line-height: 1.1; }
.score-stars { color: var(--accent); font-size: 15px; letter-spacing: 3px; margin: 2px 0; }
.score-sub { font-size: 12px; color: var(--muted); }
.dist-box { flex: 1; min-width: 220px; display: flex; flex-direction: column; gap: 6px; }
.dist-row { display: flex; align-items: center; gap: 10px; font-size: 12px; color: var(--muted); }
.dist-label { width: 34px; text-align: right; flex-shrink: 0; }
.dist-bar { flex: 1; height: 6px; background: #e6e6e6; border-radius: 3px; overflow: hidden; }
.dist-bar i { display: block; height: 100%; background: var(--accent); border-radius: 3px; }
.dist-cnt { width: 22px; flex-shrink: 0; }
.my-review-hint { flex-basis: 100%; border-top: 1px dashed #ddd; padding-top: 14px; }
.mine-label { font-size: 12.5px; font-weight: 600; color: var(--ink); font-family: var(--font-display); }
.mine-text { margin: 6px 0 4px; font-size: 13.5px; color: #555; line-height: 1.7; white-space: pre-wrap; }
.link-btn { background: none; border: 0; padding: 0; font-size: 12.5px; cursor: pointer; color: var(--muted); font-family: var(--font-body); }
.link-btn.danger:hover { color: var(--brand); text-decoration: underline; }
.review-list { display: flex; flex-direction: column; }
.review-item { display: flex; gap: 14px; padding: 18px 0; border-bottom: 1px solid var(--line); }
.review-item:last-child { border-bottom: 0; }
.review-avatar {
  width: 40px; height: 40px; border-radius: 50%; background: var(--ink); color: #fff;
  display: flex; align-items: center; justify-content: center; font-weight: 600; font-size: 15px; flex-shrink: 0;
}
.review-body { flex: 1; min-width: 0; }
.review-meta { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 6px; }
.review-name { font-size: 13.5px; font-weight: 600; color: var(--ink); }
.review-stars { color: var(--accent); font-size: 12.5px; letter-spacing: 2px; }
.review-stars .dim { color: #e2e2e2; }
.review-time { font-size: 12px; color: var(--muted); }
.review-text { margin: 0; font-size: 14px; line-height: 1.8; color: #444; white-space: pre-wrap; word-break: break-word; }
.reviews-empty { text-align: center; color: var(--muted); font-size: 13.5px; padding: 26px 0 10px; }
.reviews-pager { display: flex; justify-content: center; margin-top: 16px; }
.rv-form { display: flex; flex-direction: column; gap: 14px; }
.rv-row { display: flex; align-items: flex-start; gap: 14px; }
.rv-row.col { flex-direction: column; gap: 8px; }
.rv-label { width: 64px; flex-shrink: 0; font-size: 13px; color: var(--ink); font-family: var(--font-display); font-weight: 600; padding-top: 6px; }
.rv-row.col .rv-label { width: auto; padding-top: 0; }
.rv-product { font-size: 13.5px; color: #444; padding-top: 4px; }
.rv-tip { font-size: 12px; color: var(--muted); margin: 0; }

@media (max-width: 960px) {
  .detail-grid { grid-template-columns: 1fr; gap: 26px; }
  .reviews-block { padding: 18px; }
}
</style>
