import axios from 'axios'
import { ElMessage } from 'element-plus'

const http = axios.create({ baseURL: '/api', timeout: 15000 })

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('shop2_token')
  if (token) config.headers.Authorization = 'Bearer ' + token
  return config
})

http.interceptors.response.use(
  (res) => {
    const body = res.data
    if (body && body.code !== undefined) {
      if (body.code === 200) return body.data
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body
  },
  (err) => {
    const status = err.response?.status
    const msg = err.response?.data?.message || err.message || '网络错误'
    if (status === 401) {
      localStorage.removeItem('shop2_token')
      localStorage.removeItem('shop2_user')
      if (!location.hash.includes('/login')) location.hash = '#/login'
    }
    ElMessage.error(msg)
    return Promise.reject(err)
  }
)

export const api = {
  health: () => http.get('/health'),
  // auth
  login: (data) => http.post('/auth/login', data),
  register: (data) => http.post('/auth/register', data),
  // user
  getProfile: () => http.get('/user/profile'),
  updateProfile: (data) => http.put('/user/profile', data),
  // address
  listAddresses: () => http.get('/addresses'),
  addAddress: (data) => http.post('/addresses', data),
  updateAddress: (id, data) => http.put(`/addresses/${id}`, data),
  deleteAddress: (id) => http.delete(`/addresses/${id}`),
  setDefaultAddress: (id) => http.put(`/addresses/${id}/default`),
  // catalog
  getCategories: () => http.get('/categories'),
  getProducts: (params) => http.get('/products', { params }),
  getFeatured: () => http.get('/products/featured'),
  getProduct: (id) => http.get(`/products/${id}`),
  // cart
  getCart: () => http.get('/cart'),
  addToCart: (skuId, quantity = 1) => http.post('/cart/items', { skuId, quantity }),
  updateCartItem: (id, data) => http.put(`/cart/items/${id}`, data),
  selectAllCart: (selected) => http.put('/cart/select-all', null, { params: { selected } }),
  removeCartItem: (id) => http.delete(`/cart/items/${id}`),
  clearCart: () => http.delete('/cart/clear'),
  mergeCart: (items) => http.post('/cart/merge', { items }),
  // admin
  adminProducts: (params) => http.get('/admin/products', { params }),
  adminCreateProduct: (data) => http.post('/admin/products', data),
  adminUpdateProduct: (id, data) => http.put(`/admin/products/${id}`, data),
  adminDeleteProduct: (id) => http.delete(`/admin/products/${id}`),
  adminAddCategory: (data) => http.post('/admin/categories', data),
  adminUpdateCategory: (id, data) => http.put(`/admin/categories/${id}`, data),
  adminDeleteCategory: (id) => http.delete(`/admin/categories/${id}`),
  // try-on（一键试穿）
  createTryOn: (formData) => http.post('/tryon', formData),
  getTryOn: (id) => http.get(`/tryon/${id}`),
  myTryOns: (params) => http.get('/tryon/mine', { params }),
  deleteTryOn: (id) => http.delete(`/tryon/${id}`),
  // AI 问答
  aiConversations: () => http.get('/ai/conversations'),
  aiMessages: (id) => http.get(`/ai/conversations/${id}/messages`),
  aiDeleteConversation: (id) => http.delete(`/ai/conversations/${id}`),
  aiFeedback: (data) => http.post('/ai/feedback', data),
  // 管理端 AI 知识库
  adminAiKnowledge: () => http.get('/admin/ai/knowledge'),
  adminAiCreateKnowledge: (data) => http.post('/admin/ai/knowledge', data),
  adminAiUpdateKnowledge: (id, data) => http.put(`/admin/ai/knowledge/${id}`, data),
  adminAiDeleteKnowledge: (id) => http.delete(`/admin/ai/knowledge/${id}`),
  adminAiStats: () => http.get('/admin/ai/stats'),
  // 商品评价（公开读、登录写）
  getProductReviews: (productId, params) => http.get(`/products/${productId}/reviews`, { params }),
  getMyReview: (productId) => http.get('/reviews/mine', { params: { productId } }),
  saveReview: (data) => http.post('/reviews', data),
  deleteReview: (id) => http.delete(`/reviews/${id}`),
  // 管理端评价管理
  adminReviews: (params) => http.get('/admin/reviews', { params }),
  adminReviewStats: () => http.get('/admin/reviews/stats'),
  adminDeleteReview: (id) => http.delete(`/admin/reviews/${id}`)
}

/**
 * AI 问答流式请求（SSE over fetch）
 * 事件：delta {text} / done {conversationId, messageId, products, ...} / error {message}
 */
export async function streamAiChat({ message, conversationId, productId, token, onDelta, onDone, onError, signal }) {
  let resp
  try {
    resp = await fetch('/api/ai/chat', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: 'Bearer ' + token
      },
      body: JSON.stringify({ message, conversationId, productId }),
      signal
    })
  } catch (e) {
    onError && onError('网络异常，请稍后重试')
    return
  }
  if (!resp.ok || !resp.body) {
    onError && onError(resp.status === 401 ? '登录已过期，请重新登录' : '请求失败（' + resp.status + '）')
    return
  }

  const reader = resp.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buf = ''

  const handleBlock = (block) => {
    let event = 'message'
    const dataLines = []
    for (const raw of block.split('\n')) {
      const line = raw.replace(/\r$/, '')
      if (line.startsWith('event:')) event = line.slice(6).trim()
      else if (line.startsWith('data:')) dataLines.push(line.slice(5).trim())
    }
    if (!dataLines.length) return
    let payload = dataLines.join('\n')
    try {
      payload = JSON.parse(payload)
    } catch (e) {
      // 保留原字符串
    }
    if (event === 'delta') onDelta && onDelta(payload.text || '')
    else if (event === 'done') onDone && onDone(payload)
    else if (event === 'error') onError && onError(payload.message || 'AI 服务异常')
  }

  while (true) {
    const { value, done } = await reader.read()
    if (done) break
    buf += decoder.decode(value, { stream: true })
    let idx
    while ((idx = buf.indexOf('\n\n')) >= 0) {
      handleBlock(buf.slice(0, idx))
      buf = buf.slice(idx + 2)
    }
  }
  if (buf.trim()) handleBlock(buf)
}

export default http
