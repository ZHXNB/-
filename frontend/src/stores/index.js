import { defineStore } from 'pinia'
import { api } from '../api'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('shop2_token') || '',
    user: JSON.parse(localStorage.getItem('shop2_user') || 'null')
  }),
  getters: {
    isLogin: (s) => !!s.token,
    isAdmin: (s) => s.user?.role === 'ADMIN'
  },
  actions: {
    setAuth(token, user) {
      this.token = token
      this.user = user
      localStorage.setItem('shop2_token', token)
      localStorage.setItem('shop2_user', JSON.stringify(user))
    },
    async login(form) {
      const r = await api.login(form)
      this.setAuth(r.token, r.user)
      return r
    },
    async register(form) {
      return api.register(form)
    },
    async refresh() {
      if (!this.token) return
      try {
        this.user = await api.getProfile()
        localStorage.setItem('shop2_user', JSON.stringify(this.user))
      } catch (e) {
        this.logout()
      }
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('shop2_token')
      localStorage.removeItem('shop2_user')
    }
  }
})

const LOCAL_KEY = 'shop2_local_cart'

export const useCartStore = defineStore('cart', {
  state: () => ({
    items: [],
    totalCount: 0,
    selectedCount: 0,
    totalAmount: 0,
    localItems: JSON.parse(localStorage.getItem(LOCAL_KEY) || '[]')
  }),
  getters: {
    badgeCount(state) {
      const user = useUserStore()
      if (user.isLogin) return state.totalCount
      return state.localItems.reduce((s, it) => s + it.quantity, 0)
    }
  },
  actions: {
    apply(view) {
      this.items = view.items || []
      this.totalCount = view.totalCount || 0
      this.selectedCount = view.selectedCount || 0
      this.totalAmount = Number(view.totalAmount || 0)
    },
    saveLocal() {
      localStorage.setItem(LOCAL_KEY, JSON.stringify(this.localItems))
    },
    async load() {
      const user = useUserStore()
      if (user.isLogin) {
        this.apply(await api.getCart())
      }
    },
    /** 未登录：写入 localStorage；已登录：调用后端 */
    async add(sku, quantity = 1) {
      const user = useUserStore()
      if (!user.isLogin) {
        const found = this.localItems.find((it) => it.skuId === sku.id)
        const next = (found ? found.quantity : 0) + quantity
        if (next > sku.stock) throw new Error(`库存不足，当前最多可购买 ${sku.stock} 件`)
        if (found) {
          found.quantity = next
        } else {
          this.localItems.push({
            skuId: sku.id,
            productId: sku.productId,
            productName: sku.productName || '',
            mainImage: sku.mainImage || '',
            color: sku.color,
            size: sku.size,
            price: Number(sku.price),
            stock: sku.stock,
            quantity,
            selected: true
          })
        }
        this.saveLocal()
        return
      }
      const view = await api.addToCart(sku.id, quantity)
      this.apply(view)
    },
    async updateItem(id, data) {
      const user = useUserStore()
      if (!user.isLogin) {
        const it = this.localItems.find((x) => x.skuId === id)
        if (!it) return
        if (data.quantity !== undefined) {
          if (data.quantity <= 0) {
            this.localItems = this.localItems.filter((x) => x.skuId !== id)
          } else {
            if (data.quantity > it.stock) throw new Error(`库存不足，当前最多可购买 ${it.stock} 件`)
            it.quantity = data.quantity
          }
        }
        if (data.selected !== undefined) it.selected = data.selected === 1
        this.saveLocal()
        return
      }
      const view = await api.updateCartItem(id, data)
      this.apply(view)
    },
    async removeItem(id) {
      const user = useUserStore()
      if (!user.isLogin) {
        this.localItems = this.localItems.filter((x) => x.skuId !== id)
        this.saveLocal()
        return
      }
      this.apply(await api.removeCartItem(id))
    },
    async toggleAll(selected) {
      const user = useUserStore()
      if (!user.isLogin) {
        this.localItems.forEach((it) => (it.selected = selected === 1))
        this.saveLocal()
        return
      }
      this.apply(await api.selectAllCart(selected))
    },
    async clear() {
      const user = useUserStore()
      if (!user.isLogin) {
        this.localItems = []
        this.saveLocal()
        return
      }
      this.apply(await api.clearCart())
    },
    /** 登录后把本地购物车合并进服务端，成功后清空本地 */
    async mergeAfterLogin() {
      if (this.localItems.length === 0) return
      try {
        const payload = this.localItems.map((it) => ({ skuId: it.skuId, quantity: it.quantity }))
        const view = await api.mergeCart(payload)
        this.apply(view)
        this.localItems = []
        this.saveLocal()
      } catch (e) {
        // 合并失败保留本地，不丢用户数据
      }
    }
  }
})

/** AI 导购浮窗状态（App 挂载全局组件，详情页等位置可调用 openWithProduct 打开） */
export const useAiStore = defineStore('ai', {
  state: () => ({ open: false, productId: null }),
  actions: {
    openWithProduct(productId) {
      this.productId = productId ?? null
      this.open = true
    },
    toggle(productId = null) {
      if (this.open) {
        this.open = false
      } else {
        this.productId = productId ?? null
        this.open = true
      }
    },
    close() {
      this.open = false
    }
  }
})
