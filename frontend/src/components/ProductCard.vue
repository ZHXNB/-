<template>
  <router-link :to="`/product/${product.id}`" class="p-card">
    <div class="p-img">
      <img :src="product.mainImage" :alt="product.name" loading="lazy" @error="onErr" />
      <span class="p-sale" v-if="discount > 0">-{{ discount }}%</span>
      <span class="p-cta">查看商品</span>
    </div>
    <div class="p-body">
      <span class="p-name">{{ product.name }}</span>
      <div class="p-price-row">
        <span class="now">¥{{ fmt(product.price) }}</span>
        <span class="old" v-if="product.originalPrice">¥{{ fmt(product.originalPrice) }}</span>
      </div>
      <div class="p-cat" v-if="product.subtitle">{{ product.subtitle }}</div>
      <div class="p-stars">
        <template v-if="product.reviewCount">
          <span class="star">★</span>
          <span class="avg">{{ Number(product.ratingAvg).toFixed(1) }}</span>
          <span>({{ product.reviewCount }} 条评价)</span>
        </template>
        <span v-else class="no-rate">暂无评价</span>
        <span class="dot" v-if="product.sales">·</span>
        <span v-if="product.sales">已售 {{ product.sales }} 件</span>
      </div>
    </div>
  </router-link>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({ product: { type: Object, required: true } })

const FALLBACK = 'data:image/svg+xml;utf8,' + encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" width="300" height="400"><rect width="100%" height="100%" fill="#F5F5F5"/><text x="50%" y="52%" font-size="16" fill="#b5b5b5" text-anchor="middle">SHOP2</text></svg>'
)

const discount = computed(() => {
  const o = Number(props.product.originalPrice || 0)
  const p = Number(props.product.price || 0)
  if (!o || o <= p || p <= 0) return 0
  return Math.round((1 - p / o) * 100)
})

const fmt = (n) => Number(n || 0).toFixed(2)

function onErr(e) {
  e.target.onerror = null
  e.target.src = FALLBACK
}
</script>

<style scoped>
.p-stars { color: var(--muted); font-size: 12px; margin-top: 4px; display: flex; align-items: center; gap: 4px; flex-wrap: wrap; }
.p-stars .star { color: var(--accent); font-size: 12.5px; }
.p-stars .avg { color: var(--ink); font-weight: 600; }
.p-stars .dot { color: #ccc; }
</style>
