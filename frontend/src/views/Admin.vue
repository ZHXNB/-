<template>
  <div>
    <div class="page-banner">
      <div class="page-banner-inner">
        <h1>后台管理</h1>
        <div class="crumb"><router-link to="/">首页</router-link><span class="sep">/</span>后台管理</div>
      </div>
    </div>

    <div class="page">
    <div class="card block">
      <div class="block-head">
        <h2 class="block-title">商品管理</h2>
        <el-button type="primary" @click="openProductDialog()">新增商品</el-button>
      </div>

      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="按商品名搜索"
          clearable
          style="width: 220px"
          @keyup.enter="reloadProducts"
        />
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px" @change="reloadProducts">
          <el-option label="上架中" :value="1" />
          <el-option label="已下架" :value="0" />
        </el-select>
        <el-button @click="reloadProducts">查询</el-button>
      </div>

      <el-table :data="products" v-loading="loading" style="width: 100%">
        <el-table-column prop="id" label="ID" width="64" />
        <el-table-column label="图片" width="76">
          <template #default="{ row }">
            <img :src="row.mainImage" class="tbl-img" @error="onImgErr" />
          </template>
        </el-table-column>
        <el-table-column label="商品名称" min-width="200">
          <template #default="{ row }">
            <div class="tbl-name">{{ row.name }}</div>
            <div class="muted tbl-sub">{{ row.subtitle }}</div>
          </template>
        </el-table-column>
        <el-table-column label="分类" width="100">
          <template #default="{ row }">{{ catName(row.categoryId) }}</template>
        </el-table-column>
        <el-table-column label="售价" width="100">
          <template #default="{ row }">¥{{ Number(row.price).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '上架中' : '已下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="推荐" width="70">
          <template #default="{ row }">
            <span :class="row.featured === 1 ? 'flag-on' : 'muted'">{{ row.featured === 1 ? '是' : '否' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openProductDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="removeProduct(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager" v-if="total > pageSize">
        <el-pagination
          background
          layout="prev, pager, next"
          :total="total"
          :page-size="pageSize"
          :current-page="page"
          @current-change="onPageChange"
        />
      </div>
    </div>

    <div class="card block" style="margin-top: 18px">
      <div class="block-head">
        <h2 class="block-title">分类管理</h2>
        <el-button type="primary" size="small" @click="openCatDialog()">新增分类</el-button>
      </div>
      <div class="cat-list">
        <div v-for="c in categories" :key="c.id" class="cat-row">
          <div class="cat-main">
            <b>{{ c.name }}</b>
            <span class="muted" style="font-size: 12px">ID {{ c.id }} · 排序 {{ c.sort }}</span>
            <span class="cat-children">
              <el-tag v-for="ch in c.children" :key="ch.id" size="small" type="info" style="margin-right: 6px">
                {{ ch.name }}
              </el-tag>
            </span>
          </div>
          <div>
            <el-button link type="danger" size="small" @click="removeCategory(c)">删除</el-button>
          </div>
        </div>
      </div>
    </div>

    <!-- 评价管理 -->
    <div class="card block" style="margin-top: 18px">
      <div class="block-head">
        <div>
          <h2 class="block-title">评价管理</h2>
          <p class="ai-kb-sub muted" v-if="reviewStats">
            共 {{ reviewStats.total }} 条评价 · 平均 {{ Number(reviewStats.avg || 0).toFixed(1) }} 分
          </p>
        </div>
      </div>
      <div class="toolbar">
        <el-input
          v-model="reviewQuery.keyword"
          placeholder="按内容 / 商品名 / 用户搜索"
          clearable
          style="width: 240px"
          @keyup.enter="reloadReviews"
        />
        <el-select v-model="reviewQuery.rating" placeholder="全部评分" clearable style="width: 120px" @change="reloadReviews">
          <el-option v-for="s in [5, 4, 3, 2, 1]" :key="s" :label="s + ' 星'" :value="s" />
        </el-select>
        <el-button @click="reloadReviews">查询</el-button>
      </div>
      <el-table :data="reviews" v-loading="reviewLoading" style="width: 100%">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column label="商品" min-width="150">
          <template #default="{ row }">{{ row.productName }}</template>
        </el-table-column>
        <el-table-column label="用户" width="110">
          <template #default="{ row }">{{ row.nickname }}</template>
        </el-table-column>
        <el-table-column label="评分" width="95">
          <template #default="{ row }"><span class="rv-stars">★</span> {{ row.rating }} 星</template>
        </el-table-column>
        <el-table-column label="评价内容" min-width="260" show-overflow-tooltip>
          <template #default="{ row }">{{ row.content }}</template>
        </el-table-column>
        <el-table-column label="时间" width="140">
          <template #default="{ row }">{{ fmtTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button link type="danger" @click="removeReview(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager" v-if="reviewTotal > reviewPageSize">
        <el-pagination
          background
          layout="prev, pager, next"
          :total="reviewTotal"
          :page-size="reviewPageSize"
          :current-page="reviewPage"
          @current-change="onReviewPage"
        />
      </div>
    </div>

    <!-- AI 知识库 -->
    <div class="card block" style="margin-top: 18px">
      <div class="block-head">
        <div>
          <h2 class="block-title">AI 知识库（导购回答依据）</h2>
          <p class="ai-kb-sub muted" v-if="aiStats">
            今日提问 {{ aiStats.todayQuestions }} · 会话 {{ aiStats.conversations }} · 消息 {{ aiStats.messages }} · 好评 {{ aiStats.feedbackUp }} / 差评 {{ aiStats.feedbackDown }} · 当前模型 {{ aiStats.provider }} / {{ aiStats.model }}
          </p>
        </div>
        <el-button type="primary" size="small" @click="openKDialog()">新增知识</el-button>
      </div>
      <el-table :data="knowledge" v-loading="kLoading" style="width: 100%">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column label="类型" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.type === 'faq' ? 'info' : 'success'">{{ row.type }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="140" />
        <el-table-column prop="keywords" label="关键词" min-width="160" show-overflow-tooltip />
        <el-table-column label="启用" width="70">
          <template #default="{ row }">
            <el-tag size="small" :type="row.enabled === 1 ? 'success' : 'info'">{{ row.enabled === 1 ? '是' : '否' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="70" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openKDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="removeK(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 商品编辑弹窗 -->
    <el-dialog v-model="productDialog" :title="pForm.id ? '编辑商品' : '新增商品'" width="620px" top="5vh">
      <el-form label-position="top">
        <div class="form-row">
          <el-form-item label="商品名称 *" style="flex: 2">
            <el-input v-model="pForm.name" maxlength="120" />
          </el-form-item>
          <el-form-item label="分类 *" style="flex: 1">
            <el-select v-model="pForm.categoryId" placeholder="选择分类" style="width: 100%">
              <el-option-group v-for="c in categories" :key="c.id" :label="c.name">
                <el-option :label="c.name" :value="c.id" />
                <el-option v-for="ch in c.children" :key="ch.id" :label="ch.name" :value="ch.id" />
              </el-option-group>
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="卖点副标题">
          <el-input v-model="pForm.subtitle" maxlength="255" />
        </el-form-item>
        <div class="form-row">
          <el-form-item label="售价 *" style="flex: 1">
            <el-input v-model="pForm.price" type="number" />
          </el-form-item>
          <el-form-item label="原价" style="flex: 1">
            <el-input v-model="pForm.originalPrice" type="number" />
          </el-form-item>
        </div>
        <el-form-item label="主图 URL">
          <el-input v-model="pForm.mainImage" placeholder="https://..." />
        </el-form-item>
        <el-form-item label="轮播图 URL（每行一个）">
          <el-input v-model="pForm.imagesText" type="textarea" :rows="2" placeholder="每行一个图片地址，留空则只用主图" />
        </el-form-item>
        <el-form-item label="商品描述">
          <el-input v-model="pForm.description" type="textarea" :rows="3" />
        </el-form-item>
        <div class="switch-row">
          <el-checkbox v-model="pForm.statusOn">上架销售</el-checkbox>
          <el-checkbox v-model="pForm.featuredOn">首页推荐</el-checkbox>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="productDialog = false">取消</el-button>
        <el-button type="primary" :loading="pSaving" @click="saveProduct">保存</el-button>
      </template>
    </el-dialog>

    <!-- 分类编辑弹窗 -->
    <el-dialog v-model="catDialog" title="新增分类" width="420px">
      <el-form label-position="top">
        <el-form-item label="分类名称 *">
          <el-input v-model="cForm.name" maxlength="50" />
        </el-form-item>
        <el-form-item label="父级分类">
          <el-select v-model="cForm.parentId" style="width: 100%">
            <el-option label="无（作为一级分类）" :value="0" />
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序值（越小越靠前）">
          <el-input v-model="cForm.sort" type="number" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="catDialog = false">取消</el-button>
        <el-button type="primary" :loading="cSaving" @click="saveCategory">保存</el-button>
      </template>
    </el-dialog>

    <!-- AI 知识弹窗 -->
    <el-dialog v-model="kDialog" :title="kForm.id ? '编辑知识' : '新增知识'" width="560px" top="6vh">
      <el-form label-position="top">
        <div class="form-row">
          <el-form-item label="类型 *" style="flex: 1">
            <el-select v-model="kForm.type" style="width: 100%">
              <el-option label="FAQ（店铺规则）" value="faq" />
              <el-option label="导购说明（guide）" value="guide" />
              <el-option label="尺码说明（size）" value="size" />
            </el-select>
          </el-form-item>
          <el-form-item label="排序（越小越靠前）" style="flex: 1">
            <el-input v-model="kForm.sort" type="number" />
          </el-form-item>
        </div>
        <el-form-item label="标题 *"><el-input v-model="kForm.title" maxlength="120" /></el-form-item>
        <el-form-item label="内容 *"><el-input v-model="kForm.content" type="textarea" :rows="4" /></el-form-item>
        <el-form-item label="关键词（逗号分隔，用户问题命中即采用）">
          <el-input v-model="kForm.keywords" placeholder="例如：退货,换货,退换" />
        </el-form-item>
        <el-checkbox v-model="kForm.enabledBool">启用</el-checkbox>
      </el-form>
      <template #footer>
        <el-button @click="kDialog = false">取消</el-button>
        <el-button type="primary" :loading="kSaving" @click="saveK">保存</el-button>
      </template>
    </el-dialog>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../api'

const FALLBACK = 'data:image/svg+xml;utf8,' + encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" width="60" height="76"><rect width="100%" height="100%" fill="#eef1f5"/><text x="50%" y="52%" font-size="10" fill="#9ca3af" text-anchor="middle">服装</text></svg>'
)

const loading = ref(false)
const products = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 10
const query = reactive({ keyword: '', status: null })

const categories = ref([])

const flatCats = computed(() => {
  const m = {}
  for (const c of categories.value) {
    m[c.id] = c.name
    for (const ch of c.children) m[ch.id] = ch.name
  }
  return m
})
function catName(id) { return flatCats.value[id] || '—' }

function onImgErr(e) {
  e.target.onerror = null
  e.target.src = FALLBACK
}

async function loadCategories() {
  try {
    categories.value = (await api.getCategories()) || []
  } catch (e) { /* ignore */ }
}

async function loadProducts() {
  loading.value = true
  try {
    const params = { page: page.value, size: pageSize }
    if (query.keyword) params.keyword = query.keyword
    if (query.status !== null && query.status !== '') params.status = query.status
    const r = await api.adminProducts(params)
    products.value = r.list || []
    total.value = r.total || 0
  } catch (e) {
    // 已提示
  } finally {
    loading.value = false
  }
}

function reloadProducts() {
  page.value = 1
  loadProducts()
}

function onPageChange(p) {
  page.value = p
  loadProducts()
}

// ---------------- 商品弹窗 ----------------
const productDialog = ref(false)
const pSaving = ref(false)
const pForm = reactive({
  id: null, name: '', subtitle: '', categoryId: null, price: '', originalPrice: '',
  mainImage: '', imagesText: '', description: '', statusOn: true, featuredOn: false
})

function openProductDialog(row) {
  if (row) {
    let imgs = []
    try {
      imgs = row.images ? JSON.parse(row.images) : []
    } catch (e) { imgs = [] }
    Object.assign(pForm, {
      id: row.id,
      name: row.name,
      subtitle: row.subtitle || '',
      categoryId: row.categoryId,
      price: String(row.price),
      originalPrice: row.originalPrice ? String(row.originalPrice) : '',
      mainImage: row.mainImage || '',
      imagesText: Array.isArray(imgs) ? imgs.join('\n') : '',
      description: row.description || '',
      statusOn: row.status === 1,
      featuredOn: row.featured === 1
    })
  } else {
    Object.assign(pForm, {
      id: null, name: '', subtitle: '', categoryId: null, price: '', originalPrice: '',
      mainImage: '', imagesText: '', description: '', statusOn: true, featuredOn: false
    })
  }
  productDialog.value = true
}

async function saveProduct() {
  if (!pForm.name) return ElMessage.warning('请填写商品名称')
  if (!pForm.categoryId) return ElMessage.warning('请选择分类')
  if (!pForm.price || Number(pForm.price) <= 0) return ElMessage.warning('请填写大于 0 的售价')

  const images = pForm.imagesText.split('\n').map((s) => s.trim()).filter(Boolean)
  const payload = {
    name: pForm.name,
    subtitle: pForm.subtitle,
    categoryId: pForm.categoryId,
    price: Number(pForm.price),
    originalPrice: pForm.originalPrice ? Number(pForm.originalPrice) : null,
    mainImage: pForm.mainImage,
    images: images.length ? JSON.stringify(images) : null,
    description: pForm.description,
    status: pForm.statusOn ? 1 : 0,
    featured: pForm.featuredOn ? 1 : 0
  }
  pSaving.value = true
  try {
    if (pForm.id) await api.adminUpdateProduct(pForm.id, payload)
    else await api.adminCreateProduct(payload)
    ElMessage.success('商品已保存')
    productDialog.value = false
    await loadProducts()
  } catch (e) {
    // 已提示
  } finally {
    pSaving.value = false
  }
}

async function removeProduct(row) {
  try {
    await ElMessageBox.confirm(`删除「${row.name}」？其 SKU 与购物车中的相关行会被一并清理。`, '提示', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await api.adminDeleteProduct(row.id)
    ElMessage.success('已删除')
    await loadProducts()
  } catch (e) { /* 已提示 */ }
}

// ---------------- 分类 ----------------
const catDialog = ref(false)
const cSaving = ref(false)
const cForm = reactive({ name: '', parentId: 0, sort: 0 })

function openCatDialog() {
  Object.assign(cForm, { name: '', parentId: 0, sort: 0 })
  catDialog.value = true
}

async function saveCategory() {
  if (!cForm.name) return ElMessage.warning('请填写分类名称')
  cSaving.value = true
  try {
    await api.adminAddCategory({ name: cForm.name, parentId: Number(cForm.parentId) || 0, sort: Number(cForm.sort) || 0 })
    ElMessage.success('分类已添加')
    catDialog.value = false
    await loadCategories()
  } catch (e) {
    // 已提示
  } finally {
    cSaving.value = false
  }
}

async function removeCategory(c) {
  try {
    await ElMessageBox.confirm(`删除分类「${c.name}」？`, '提示', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await api.adminDeleteCategory(c.id)
    ElMessage.success('已删除')
    await loadCategories()
  } catch (e) { /* 已提示（如存在子分类/商品会被拒绝） */ }
}

// ---------------- AI 知识库 ----------------
const knowledge = ref([])
const kLoading = ref(false)
const aiStats = ref(null)
const kDialog = ref(false)
const kSaving = ref(false)
const kForm = reactive({ id: null, type: 'faq', title: '', content: '', keywords: '', enabledBool: true, sort: 0 })

async function loadKnowledge() {
  kLoading.value = true
  try {
    knowledge.value = (await api.adminAiKnowledge()) || []
  } catch (e) {
    // 已提示
  } finally {
    kLoading.value = false
  }
}

async function loadAiStats() {
  try {
    aiStats.value = await api.adminAiStats()
  } catch (e) {
    aiStats.value = null
  }
}

function openKDialog(row) {
  if (row) {
    Object.assign(kForm, {
      id: row.id,
      type: row.type || 'faq',
      title: row.title,
      content: row.content,
      keywords: row.keywords || '',
      enabledBool: row.enabled === 1,
      sort: row.sort ?? 0
    })
  } else {
    Object.assign(kForm, { id: null, type: 'faq', title: '', content: '', keywords: '', enabledBool: true, sort: 0 })
  }
  kDialog.value = true
}

async function saveK() {
  if (!kForm.title || !kForm.content) return ElMessage.warning('请填写标题和内容')
  kSaving.value = true
  try {
    const payload = {
      type: kForm.type,
      title: kForm.title,
      content: kForm.content,
      keywords: kForm.keywords,
      enabled: kForm.enabledBool ? 1 : 0,
      sort: Number(kForm.sort) || 0
    }
    if (kForm.id) await api.adminAiUpdateKnowledge(kForm.id, payload)
    else await api.adminAiCreateKnowledge(payload)
    ElMessage.success('知识已保存')
    kDialog.value = false
    await loadKnowledge()
    await loadAiStats()
  } catch (e) {
    // 已提示
  } finally {
    kSaving.value = false
  }
}

async function removeK(row) {
  try {
    await ElMessageBox.confirm(`删除「${row.title}」？`, '提示', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await api.adminAiDeleteKnowledge(row.id)
    ElMessage.success('已删除')
    await loadKnowledge()
    await loadAiStats()
  } catch (e) {
    // 已提示
  }
}

// ---------------- 评价管理 ----------------
const reviews = ref([])
const reviewLoading = ref(false)
const reviewTotal = ref(0)
const reviewPage = ref(1)
const reviewPageSize = 10
const reviewQuery = reactive({ keyword: '', rating: null })
const reviewStats = ref(null)
const fmtTime = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '')

async function loadReviews() {
  reviewLoading.value = true
  try {
    const params = { page: reviewPage.value, size: reviewPageSize }
    if (reviewQuery.keyword) params.keyword = reviewQuery.keyword
    if (reviewQuery.rating) params.rating = reviewQuery.rating
    const r = await api.adminReviews(params)
    reviews.value = r.list || []
    reviewTotal.value = r.total || 0
  } catch (e) {
    // 已提示
  } finally {
    reviewLoading.value = false
  }
}

function reloadReviews() {
  reviewPage.value = 1
  loadReviews()
}

function onReviewPage(p) {
  reviewPage.value = p
  loadReviews()
}

async function loadReviewStats() {
  try {
    reviewStats.value = await api.adminReviewStats()
  } catch (e) {
    reviewStats.value = null
  }
}

async function removeReview(row) {
  try {
    await ElMessageBox.confirm(`删除「${row.nickname}」对「${row.productName}」的评价？`, '提示', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await api.adminDeleteReview(row.id)
    ElMessage.success('已删除')
    await loadReviews()
    await loadReviewStats()
  } catch (e) {
    // 已提示
  }
}

onMounted(async () => {
  await loadCategories()
  await loadProducts()
  await loadReviews()
  await loadReviewStats()
  await loadKnowledge()
  await loadAiStats()
})
</script>

<style scoped>
.block { padding: 24px 26px; border-radius: 2px; }
.block-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }
.block-title { font-family: var(--font-display); font-size: 17px; font-weight: 700; color: var(--ink); margin: 0; }
.toolbar { display: flex; gap: 10px; margin-bottom: 14px; }
.tbl-img { width: 44px; height: 56px; object-fit: cover; border-radius: 4px; background: #eef1f5; }
.tbl-name { font-weight: 600; }
.tbl-sub { font-size: 12px; }
.flag-on { color: #059669; font-weight: 600; }
.ai-kb-sub { font-size: 12px; margin: 4px 0 0; }
.rv-stars { color: var(--accent); }
.pager { display: flex; justify-content: center; margin-top: 16px; }

.cat-list { display: flex; flex-direction: column; }
.cat-row {
  display: flex; align-items: center; justify-content: space-between;
  padding: 10px 0; border-bottom: 1px solid var(--line);
}
.cat-row:last-child { border-bottom: none; }
.cat-main { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.cat-children { margin-left: 8px; }

.form-row { display: flex; gap: 14px; }
.switch-row { display: flex; gap: 22px; }
</style>
