<template>
  <div>
    <div class="page-banner">
      <div class="page-banner-inner">
        <h1>购物车</h1>
        <div class="crumb">
          <router-link to="/">首页</router-link><span class="sep">/</span>购物车
        </div>
      </div>
    </div>

    <div class="page">
      <!-- 空购物车 -->
      <div v-if="!cart.items.length" class="empty-cart">
        <div class="empty-icon">
          <svg width="54" height="54" viewBox="0 0 24 24" fill="none" stroke="#c9c9c9" stroke-width="1.2" stroke-linecap="round" stroke-linejoin="round"><path d="M6 8h12l-1 12H7L6 8z"/><path d="M9 8V6a3 3 0 0 1 6 0v2"/></svg>
        </div>
        <h2>您的购物车还是空的</h2>
        <p class="muted">去挑几件喜欢的单品吧，满 199 包邮。</p>
        <router-link to="/products" class="btn btn-dark">去逛逛</router-link>
      </div>

      <!-- 有商品 -->
      <div v-else class="cart-layout">
        <div class="cart-card">
          <div class="cart-head">
            <el-checkbox :model-value="allSelected" @change="onToggleAll">全选</el-checkbox>
            <span class="col-info">商品信息</span>
            <span class="col-price">单价</span>
            <span class="col-qty">数量</span>
            <span class="col-sub">小计</span>
            <span class="col-op"></span>
          </div>

          <div v-for="it in cart.items" :key="it.id" class="cart-row">
            <el-checkbox :model-value="it.selected" @change="(v) => toggle(it, v)" />
            <div class="col-info row-info">
              <router-link :to="`/product/${it.productId}`" class="row-img-link">
                <img :src="it.mainImage" class="row-img" @error="onImgErr" />
              </router-link>
              <div class="row-txt">
                <router-link :to="`/product/${it.productId}`" class="row-name">{{ it.productName }}</router-link>
                <div class="row-sku muted">
                  <span>{{ it.color }}</span><i class="v-sep"></i><span>{{ it.size }}</span>
                </div>
                <div class="row-low" v-if="it.stock <= 3">仅剩 {{ it.stock }} 件</div>
              </div>
            </div>
            <div class="col-price row-price">¥{{ Number(it.price).toFixed(2) }}</div>
            <div class="col-qty">
              <el-input-number
                :model-value="it.quantity"
                :min="1"
                :max="Math.max(it.stock, 1)"
                size="small"
                @change="(v) => changeQty(it, v)"
              />
            </div>
            <div class="col-sub row-sub">¥{{ (Number(it.price) * it.quantity).toFixed(2) }}</div>
            <div class="col-op">
              <button class="del-btn" title="删除" @click="remove(it)">×</button>
            </div>
          </div>
        </div>

        <aside class="summary-card">
          <h3>订单摘要</h3>
          <div class="sum-row">
            <span>已选商品</span><b>{{ cart.selectedCount }} 件</b>
          </div>
          <div class="sum-row">
            <span>运费</span><b>{{ Number(cart.totalAmount) >= 199 ? '包邮' : '下单时计算' }}</b>
          </div>
          <div class="sum-total">
            <span>合计</span>
            <b>¥{{ Number(cart.totalAmount).toFixed(2) }}</b>
          </div>
          <button class="btn btn-brand checkout-btn" :disabled="cart.selectedCount === 0" @click="checkout">
            去结算
          </button>
          <router-link to="/products" class="continue-link">← 继续购物</router-link>
          <button class="clear-link" @click="clearAll">清空购物车</button>
        </aside>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useCartStore } from '../stores'

const cart = useCartStore()

const FALLBACK = 'data:image/svg+xml;utf8,' + encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" width="100" height="120"><rect width="100%" height="100%" fill="#F5F5F5"/><text x="50%" y="52%" font-size="12" fill="#b5b5b5" text-anchor="middle">SHOP2</text></svg>'
)

const allSelected = computed(() => cart.items.length > 0 && cart.items.every((i) => i.selected))

function onImgErr(e) {
  e.target.onerror = null
  e.target.src = FALLBACK
}

async function onToggleAll(v) {
  try {
    await cart.toggleAll(v ? 1 : 0)
  } catch (e) {
    ElMessage.error(e.message || '操作失败')
  }
}

async function toggle(it, v) {
  try {
    await cart.updateItem(it.id, { selected: v ? 1 : 0 })
  } catch (e) {
    ElMessage.error(e.message || '操作失败')
  }
}

async function changeQty(it, v) {
  if (!v) return
  try {
    await cart.updateItem(it.id, { quantity: v })
  } catch (e) {
    ElMessage.error(e.message || '操作失败')
    await cart.load()
  }
}

async function remove(it) {
  try {
    await cart.removeItem(it.id)
  } catch (e) {
    ElMessage.error(e.message || '删除失败')
  }
}

async function clearAll() {
  try {
    await ElMessageBox.confirm('确定清空购物车吗？', '提示', { type: 'warning' })
  } catch (e) {
    return
  }
  await cart.clear()
}

function checkout() {
  ElMessage.success('演示项目：下单与支付流程未开放，已选商品与金额见右侧摘要')
}

onMounted(async () => {
  try {
    await cart.load()
  } catch (e) {
    // 拦截器已提示
  }
})
</script>

<style scoped>
/* ---- 空态 ---- */
.empty-cart { text-align: center; padding: 60px 20px 70px; border: 1px solid var(--line); background: #fff; }
.empty-icon { margin-bottom: 14px; }
.empty-cart h2 { font-family: var(--font-display); font-size: 24px; color: var(--ink); margin: 0 0 8px; }
.empty-cart p { margin: 0 0 22px; }

/* ---- 布局 ---- */
.cart-layout { display: grid; grid-template-columns: 1fr 328px; gap: 28px; align-items: start; }

.cart-card { border: 1px solid var(--line); background: #fff; }
.cart-head, .cart-row {
  display: grid;
  grid-template-columns: 62px 1fr 100px 138px 110px 44px;
  align-items: center;
  gap: 10px;
  padding: 0 22px;
}
.cart-head {
  height: 50px;
  background: var(--soft);
  border-bottom: 1px solid var(--line);
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink);
  font-family: var(--font-display);
  letter-spacing: .3px;
}
.cart-row { padding-top: 18px; padding-bottom: 18px; border-bottom: 1px solid var(--line); }
.cart-row:last-child { border-bottom: none; }

.row-info { display: flex; align-items: center; gap: 14px; min-width: 0; }
.row-img-link { flex-shrink: 0; }
.row-img { width: 66px; height: 84px; object-fit: cover; background: var(--soft); display: block; border-radius: 2px; }
.row-txt { min-width: 0; }
.row-name { display: block; font-family: var(--font-display); font-size: 14.5px; font-weight: 600; color: var(--ink); }
.row-name:hover { color: var(--brand); }
.row-sku { display: flex; align-items: center; gap: 8px; font-size: 12.5px; margin-top: 5px; }
.v-sep { width: 1px; height: 10px; background: #ccc; display: inline-block; }
.row-low { font-size: 12px; color: var(--brand); margin-top: 4px; }

.row-price { font-size: 13.5px; color: #333; }
.row-sub { font-family: var(--font-display); font-weight: 700; color: var(--ink); font-size: 14.5px; }

.del-btn {
  width: 28px; height: 28px; border: 1px solid var(--line); background: #fff; color: var(--muted);
  cursor: pointer; font-size: 17px; line-height: 1; border-radius: 2px; transition: all .2s;
}
.del-btn:hover { border-color: var(--brand); color: var(--brand); }

/* ---- 摘要卡 ---- */
.summary-card {
  border: 1px solid var(--line); background: #fff; padding: 22px 22px 24px;
  position: sticky; top: 100px;
}
.summary-card h3 {
  font-family: var(--font-display); font-size: 17px; font-weight: 700; color: var(--ink);
  margin: 0 0 16px; padding-bottom: 14px; border-bottom: 1px solid var(--line);
}
.sum-row { display: flex; justify-content: space-between; font-size: 13.5px; padding: 7px 0; color: var(--muted); }
.sum-row b { color: var(--ink); font-weight: 600; }
.sum-total {
  display: flex; justify-content: space-between; align-items: baseline;
  border-top: 1px solid var(--line); margin-top: 12px; padding-top: 16px;
}
.sum-total span { font-size: 14px; color: var(--ink); font-weight: 600; }
.sum-total b { font-family: var(--font-display); font-size: 26px; font-weight: 800; color: var(--brand); }
.checkout-btn { width: 100%; margin-top: 18px; }
.continue-link { display: block; text-align: center; margin-top: 14px; font-size: 13px; color: var(--ink); }
.continue-link:hover { color: var(--brand); }
.clear-link {
  display: block; margin: 12px auto 0; background: none; border: 0; cursor: pointer;
  font-size: 12.5px; color: var(--muted); text-decoration: underline; font-family: var(--font-body);
}
.clear-link:hover { color: var(--brand); }

@media (max-width: 960px) {
  .cart-layout { grid-template-columns: 1fr; }
  .cart-head { display: none; }
  .cart-row { grid-template-columns: 40px 1fr 44px; row-gap: 10px; }
  .cart-row .col-price { grid-column: 2; }
  .cart-row .col-qty { grid-column: 2; }
  .cart-row .col-sub { grid-column: 2; }
  .cart-row .col-op { grid-column: 3; grid-row: 1; }
}
</style>
