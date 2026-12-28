<template>
  <div>
    <div class="page-banner">
      <div class="page-banner-inner">
        <h1>商城</h1>
        <div class="crumb">
          <router-link to="/">首页</router-link><span class="sep">/</span>商品列表
        </div>
      </div>
    </div>

    <div class="page">
      <div class="shop-layout">
        <!-- 侧栏 -->
        <aside class="sidebar">
          <div class="side-block">
            <h3>商品分类</h3>
            <button class="cat-link" :class="{ active: !filters.categoryId }" @click="pickCat(null)">全部商品</button>
            <template v-for="c in categories" :key="c.id">
              <button class="cat-link parent" :class="{ active: filters.categoryId === c.id }" @click="pickCat(c.id)">
                {{ c.name }}
              </button>
              <button
                v-for="ch in c.children"
                :key="ch.id"
                class="cat-link child"
                :class="{ active: filters.categoryId === ch.id }"
                @click="pickCat(ch.id)"
              >{{ ch.name }}</button>
            </template>
          </div>

          <div class="side-block">
            <h3>价格区间</h3>
            <div class="price-range">
              <input v-model="filters.minPrice" class="field-input" type="number" placeholder="最低" />
              <span class="dash">—</span>
              <input v-model="filters.maxPrice" class="field-input" type="number" placeholder="最高" />
            </div>
            <button class="btn btn-dark btn-sm" style="width: 100%" @click="search">按价格筛选</button>
          </div>

          <button class="btn btn-ghost btn-sm reset-btn" @click="reset">重置全部条件</button>
        </aside>

        <!-- 商品区 -->
        <section class="shop-main">
          <div class="toolbar">
            <div class="search-box">
              <input
                v-model="filters.keyword"
                class="field-input search-input"
                placeholder="搜索商品名称 / 卖点"
                @keyup.enter="search"
              />
              <button class="search-go" @click="search">搜索</button>
            </div>
            <div class="toolbar-right">
              <span class="muted result">共 {{ total }} 件商品</span>
              <select v-model="filters.sort" class="field-input sort-select" @change="search">
                <option value="newest">最新上架</option>
                <option value="sales">销量优先</option>
                <option value="price_asc">价格从低到高</option>
                <option value="price_desc">价格从高到低</option>
              </select>
            </div>
          </div>

          <div v-loading="loading" class="list-wrap">
            <div v-if="!list.length && !loading" class="empty">没有找到符合条件的商品，试试调整筛选条件</div>
            <div v-else class="product-grid">
              <ProductCard v-for="p in list" :key="p.id" :product="p" />
            </div>
          </div>

          <div class="pager" v-if="total > size">
            <el-pagination
              background
              layout="prev, pager, next"
              :total="total"
              :page-size="size"
              :current-page="page"
              @current-change="onPageChange"
            />
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '../api'
import ProductCard from '../components/ProductCard.vue'

const route = useRoute()

const categories = ref([])
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 12
const loading = ref(false)

const filters = reactive({
  keyword: '',
  categoryId: null,
  minPrice: '',
  maxPrice: '',
  sort: 'newest'
})

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size }
    if (filters.keyword) params.keyword = filters.keyword
    if (filters.categoryId) params.categoryId = filters.categoryId
    if (filters.minPrice !== '' && filters.minPrice !== null) params.minPrice = filters.minPrice
    if (filters.maxPrice !== '' && filters.maxPrice !== null) params.maxPrice = filters.maxPrice
    if (filters.sort && filters.sort !== 'newest') params.sort = filters.sort
    const r = await api.getProducts(params)
    list.value = r.list || []
    total.value = r.total || 0
  } catch (e) {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function pickCat(id) {
  filters.categoryId = id
  search()
}

function reset() {
  filters.keyword = ''
  filters.categoryId = null
  filters.minPrice = ''
  filters.maxPrice = ''
  filters.sort = 'newest'
  search()
}

function onPageChange(p) {
  page.value = p
  load()
  window.scrollTo({ top: 0 })
}

onMounted(async () => {
  if (route.query.categoryId) filters.categoryId = Number(route.query.categoryId)
  if (route.query.keyword) filters.keyword = String(route.query.keyword)
  try {
    categories.value = (await api.getCategories()) || []
  } catch (e) { /* ignore */ }
  load()
})
</script>

<style scoped>
.shop-layout { display: grid; grid-template-columns: 248px 1fr; gap: 34px; align-items: start; }

/* ---- 侧栏 ---- */
.side-block { border: 1px solid var(--line); padding: 20px 20px 16px; margin-bottom: 18px; background: #fff; }
.side-block h3 {
  font-family: var(--font-display); font-size: 15px; font-weight: 700; color: var(--ink);
  margin: 0 0 14px; padding-bottom: 12px; border-bottom: 1px solid var(--line); letter-spacing: .3px;
}
.cat-link {
  display: block; width: 100%; text-align: left; background: none; border: 0; cursor: pointer;
  padding: 7px 0; font-size: 13.5px; color: #555; font-family: var(--font-body);
  transition: color .2s, padding-left .2s;
}
.cat-link:hover { color: var(--brand); padding-left: 4px; }
.cat-link.parent { color: var(--ink); font-weight: 600; font-size: 14px; }
.cat-link.child { padding-left: 16px; font-size: 13px; }
.cat-link.active { color: var(--brand); font-weight: 600; }
.cat-link.child.active { padding-left: 16px; }

.price-range { display: flex; align-items: center; gap: 8px; margin-bottom: 14px; }
.price-range .field-input { width: 100%; min-width: 0; }
.price-range .dash { color: var(--muted); }
.reset-btn { width: 100%; }

/* ---- 工具条 ---- */
.toolbar {
  display: flex; align-items: center; justify-content: space-between; gap: 16px; flex-wrap: wrap;
  margin-bottom: 22px; padding-bottom: 18px; border-bottom: 1px solid var(--line);
}
.search-box { display: flex; }
.search-input { width: 260px; border-right: none; border-radius: 2px 0 0 2px; }
.search-go {
  height: 40px; padding: 0 20px; background: var(--ink); color: #fff; border: 0; cursor: pointer;
  font-size: 13px; font-family: var(--font-body); border-radius: 0 2px 2px 0; transition: background .2s;
}
.search-go:hover { background: var(--brand); }
.toolbar-right { display: flex; align-items: center; gap: 14px; }
.result { font-size: 13px; }
.sort-select { width: 158px; }

.list-wrap { min-height: 260px; }
.pager { display: flex; justify-content: center; margin-top: 36px; }

@media (max-width: 900px) {
  .shop-layout { grid-template-columns: 1fr; }
  .sidebar { order: 2; }
}
</style>
