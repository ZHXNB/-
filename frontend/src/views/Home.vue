<template>
  <!-- HERO -->
  <section class="hero">
    <div class="container hero-grid">
      <div class="hero-left">
        <p class="hero-eyebrow"><span class="star">✦</span> NEW ARRIVAL · 2026 秋冬系列</p>
        <h1 class="hero-title">用我们的单品，<br />展现 <span>你的专属风格</span></h1>
        <p class="hero-sub">
          从利落剪裁到柔和色调，每一件单品都为自在表达而设计。不被潮流定义，只穿出属于自己的节奏与态度。
        </p>
        <div class="hero-actions">
          <router-link to="/products" class="btn btn-brand">选购系列</router-link>
          <router-link :to="{ path: '/products', query: { categoryId: firstCatId } }" class="btn btn-ghost" v-if="firstCatId">浏览分类</router-link>
        </div>
        <div class="hero-marks">
          <div class="mark"><b>2026</b><span>秋冬新季</span></div>
          <div class="mark"><b>NEW</b><span>每周上新</span></div>
          <div class="mark"><b>199</b><span>满额包邮</span></div>
        </div>
      </div>
      <div class="hero-right">
        <img src="/images/hero.png" alt="秋冬新品穿搭" class="hero-img" />
      </div>
    </div>
  </section>

  <!-- BENEFITS 橙红条 -->
  <section class="benefits">
    <div class="container benefits-inner">
      <div class="benefit"><img src="/images/benefit-1.png" alt="" /><span>100% 安全支付</span></div>
      <div class="benefit"><img src="/images/benefit-2.png" alt="" /><span>全场满 199 包邮</span></div>
      <div class="benefit"><img src="/images/benefit-3.png" alt="" /><span>7 天无理由退换</span></div>
      <div class="benefit"><img src="/images/benefit-4.png" alt="" /><span>全天候贴心客服</span></div>
    </div>
  </section>

  <!-- 热门分类 -->
  <section class="container section">
    <div class="section-head">
      <h2>热门分类</h2>
      <router-link class="more" to="/products">查看全部 →</router-link>
    </div>
    <div class="cat-grid">
      <router-link
        v-for="(c, i) in categories"
        :key="c.id"
        :to="{ path: '/products', query: { categoryId: c.id } }"
        class="cat-card"
        :class="'cat-tone-' + (i % 4)"
      >
        <div class="cat-name">{{ c.name }}</div>
        <div class="cat-children">
          <span v-for="ch in c.children" :key="ch.id">{{ ch.name }}</span>
          <span v-if="!c.children.length">查看全部</span>
        </div>
        <span class="cat-arrow">→</span>
      </router-link>
    </div>
  </section>

  <!-- 精选商品 -->
  <section class="container section">
    <div class="section-head">
      <h2>精选商品</h2>
      <router-link class="more" to="/products">查看全部 →</router-link>
    </div>
    <div v-if="loading" class="empty">加载中…</div>
    <div v-else-if="!featured.length" class="empty">暂无推荐商品</div>
    <div v-else class="product-grid">
      <ProductCard v-for="p in featured" :key="p.id" :product="p" />
    </div>
  </section>

  <!-- 促销横幅 -->
  <section class="promo">
    <div class="container promo-inner">
      <div>
        <p class="promo-eyebrow">SEASON OFFER · 限时活动</p>
        <h2>秋冬新季上新，全场满 199 包邮</h2>
        <p class="promo-sub">精选面料 · 舒适版型 · 7 天无理由退换，穿得自在才好看。</p>
      </div>
      <router-link to="/products" class="btn btn-brand">立即选购</router-link>
    </div>
  </section>

  <!-- 人气商品（按销量） -->
  <section class="container section" v-if="popular.length">
    <div class="section-head">
      <h2>人气商品</h2>
      <router-link class="more" to="/products">查看全部 →</router-link>
    </div>
    <div class="product-grid">
      <ProductCard v-for="p in popular" :key="p.id" :product="p" />
    </div>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { api } from '../api'
import ProductCard from '../components/ProductCard.vue'

const categories = ref([])
const featured = ref([])
const popular = ref([])
const loading = ref(true)

const firstCatId = computed(() => categories.value[0]?.id)

onMounted(async () => {
  try {
    const [cats, feats, hot] = await Promise.all([
      api.getCategories(),
      api.getFeatured(),
      api.getProducts({ page: 1, size: 8, sort: 'sales' })
    ])
    categories.value = cats || []
    featured.value = feats || []
    popular.value = (hot?.list || []).slice(0, 4)
  } catch (e) {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
/* ---- HERO ---- */
.hero { background: #fff; padding: 34px 0 40px; overflow: hidden; }
.hero-grid { display: grid; grid-template-columns: 1.05fr .95fr; align-items: center; gap: 30px; }
.hero-eyebrow { display: flex; align-items: center; gap: 8px; color: var(--brand); font-family: var(--font-display); font-size: 12px; font-weight: 600; letter-spacing: 2.5px; margin: 0 0 18px; }
.hero-title {
  font-family: var(--font-display);
  font-size: clamp(34px, 4vw, 56px);
  font-weight: 700;
  line-height: 1.14;
  color: var(--ink);
  margin: 0 0 20px;
  letter-spacing: -.5px;
}
.hero-title span { color: var(--brand); }
.hero-sub { font-size: 15px; color: var(--muted); max-width: 470px; line-height: 1.75; margin: 0 0 28px; }
.hero-actions { display: flex; gap: 12px; margin-bottom: 36px; flex-wrap: wrap; }
.hero-marks { display: flex; gap: 34px; padding-top: 22px; border-top: 1px solid var(--line); }
.mark { display: flex; flex-direction: column; }
.mark b { font-family: var(--font-display); font-size: 26px; font-weight: 800; color: var(--ink); line-height: 1.1; }
.mark span { font-size: 12px; color: var(--muted); margin-top: 4px; letter-spacing: .3px; }
.hero-right { display: flex; justify-content: center; }
.hero-img { max-height: 520px; width: auto; max-width: 100%; object-fit: contain; }

/* ---- BENEFITS ---- */
.benefits { background: var(--brand); color: #fff; }
.benefits-inner { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; padding-top: 22px; padding-bottom: 22px; }
.benefit { display: flex; align-items: center; gap: 12px; justify-content: center; }
.benefit img { width: 34px; height: 34px; object-fit: contain; }
.benefit span { font-family: var(--font-display); font-size: 15px; font-weight: 600; letter-spacing: .3px; }

/* ---- 分类 ---- */
.section { padding-top: 56px; }
.cat-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 18px; }
.cat-card {
  position: relative; padding: 26px 22px 22px; border-radius: 2px; overflow: hidden;
  border: 1px solid var(--line); background: var(--soft);
  transition: background .25s, color .25s, border-color .25s;
}
.cat-card:hover { background: var(--ink); border-color: var(--ink); }
.cat-name { font-family: var(--font-display); font-size: 21px; font-weight: 700; color: var(--ink); margin-bottom: 10px; transition: color .25s; }
.cat-card:hover .cat-name { color: #fff; }
.cat-children { display: flex; flex-wrap: wrap; gap: 6px 12px; font-size: 12.5px; color: var(--muted); }
.cat-card:hover .cat-children { color: #cfcfcf; }
.cat-arrow {
  position: absolute; right: 18px; bottom: 16px; font-size: 18px; color: var(--brand); opacity: 0;
  transform: translateX(-6px); transition: all .25s;
}
.cat-card:hover .cat-arrow { opacity: 1; transform: none; }

/* ---- 促销 ---- */
.promo { margin: 64px 0 0; background: var(--ink); color: #fff; }
.promo-inner { display: flex; align-items: center; justify-content: space-between; gap: 24px; padding-top: 46px; padding-bottom: 46px; }
.promo-eyebrow { color: var(--brand); letter-spacing: 3px; font-size: 11px; font-weight: 600; margin: 0 0 10px; }
.promo-inner h2 { font-family: var(--font-display); font-size: 30px; font-weight: 700; color: #fff; margin: 0 0 8px; }
.promo-sub { margin: 0; font-size: 13.5px; color: #b9b9b9; }

@media (max-width: 980px) {
  .hero-grid { grid-template-columns: 1fr; }
  .hero-right { order: -1; }
  .hero-img { max-height: 360px; }
  .benefits-inner { grid-template-columns: repeat(2, 1fr); }
  .cat-grid { grid-template-columns: repeat(2, 1fr); }
  .promo-inner { flex-direction: column; align-items: flex-start; }
}
</style>
