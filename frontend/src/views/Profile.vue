<template>
  <div>
    <div class="page-banner">
      <div class="page-banner-inner">
        <h1>个人中心</h1>
        <div class="crumb">
          <router-link to="/">首页</router-link><span class="sep">/</span>个人中心
        </div>
      </div>
    </div>
    <div class="page">
      <div class="grid">
      <section class="card block">
        <h2 class="block-title">基本资料</h2>
        <el-form label-position="top" @submit.prevent>
          <el-form-item label="用户名">
            <el-input :model-value="user.user?.username" disabled />
          </el-form-item>
          <el-form-item label="账号角色">
            <el-tag size="small" :type="user.isAdmin ? 'danger' : 'info'">
              {{ user.isAdmin ? '管理员' : '普通用户' }}
            </el-tag>
          </el-form-item>
          <el-form-item label="昵称">
            <el-input v-model="profile.nickname" maxlength="50" placeholder="怎么称呼你" />
          </el-form-item>
          <el-form-item label="头像 URL">
            <el-input v-model="profile.avatar" placeholder="https://...（选填）" />
          </el-form-item>
          <el-button type="primary" :loading="saving" @click="saveProfile">保存资料</el-button>
        </el-form>
      </section>

      <section class="card block">
        <div class="block-head">
          <h2 class="block-title" style="margin: 0">收货地址</h2>
          <el-button type="primary" size="small" @click="openAddrDialog()">新增地址</el-button>
        </div>

        <div v-if="!addresses.length" class="empty">还没有收货地址</div>
        <div v-for="a in addresses" :key="a.id" class="addr-item">
          <div class="addr-main">
            <div>
              <b>{{ a.receiver }}</b>
              <span class="muted" style="margin-left: 8px">{{ a.phone }}</span>
              <el-tag v-if="a.isDefault === 1" size="small" type="success" style="margin-left: 8px">默认</el-tag>
            </div>
            <div class="muted addr-detail">
              {{ a.province }} {{ a.city }} {{ a.district || '' }} {{ a.detail }}
            </div>
          </div>
          <div class="addr-ops">
            <el-button v-if="a.isDefault !== 1" link type="primary" @click="setDefault(a)">设为默认</el-button>
            <el-button link @click="openAddrDialog(a)">编辑</el-button>
            <el-button link type="danger" @click="removeAddr(a)">删除</el-button>
          </div>
        </div>
      </section>
    </div>

    <el-dialog v-model="addrDialog" :title="addrForm.id ? '编辑地址' : '新增地址'" width="480px">
      <el-form label-position="top">
        <el-form-item label="收货人 *">
          <el-input v-model="addrForm.receiver" />
        </el-form-item>
        <el-form-item label="手机号 *">
          <el-input v-model="addrForm.phone" maxlength="20" />
        </el-form-item>
        <div class="form-row">
          <el-form-item label="省份 *" style="flex: 1">
            <el-input v-model="addrForm.province" />
          </el-form-item>
          <el-form-item label="城市 *" style="flex: 1">
            <el-input v-model="addrForm.city" />
          </el-form-item>
        </div>
        <el-form-item label="区 / 县">
          <el-input v-model="addrForm.district" />
        </el-form-item>
        <el-form-item label="详细地址 *">
          <el-input v-model="addrForm.detail" type="textarea" :rows="2" />
        </el-form-item>
        <el-checkbox v-model="addrForm.isDefaultBool">设为默认地址</el-checkbox>
      </el-form>
      <template #footer>
        <el-button @click="addrDialog = false">取消</el-button>
        <el-button type="primary" :loading="addrSaving" @click="saveAddr">保存</el-button>
      </template>
    </el-dialog>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../api'
import { useUserStore } from '../stores'

const user = useUserStore()

const saving = ref(false)
const profile = reactive({ nickname: '', avatar: '' })
const addresses = ref([])
const addrDialog = ref(false)
const addrSaving = ref(false)
const addrForm = reactive({
  id: null,
  receiver: '',
  phone: '',
  province: '',
  city: '',
  district: '',
  detail: '',
  isDefaultBool: false
})

async function loadAddresses() {
  try {
    addresses.value = (await api.listAddresses()) || []
  } catch (e) { /* 拦截器已提示 */ }
}

async function saveProfile() {
  saving.value = true
  try {
    const updated = await api.updateProfile({ nickname: profile.nickname, avatar: profile.avatar })
    user.user = updated
    localStorage.setItem('shop2_user', JSON.stringify(updated))
    ElMessage.success('资料已保存')
  } catch (e) {
    // 已提示
  } finally {
    saving.value = false
  }
}

function openAddrDialog(a) {
  if (a) {
    Object.assign(addrForm, {
      id: a.id,
      receiver: a.receiver,
      phone: a.phone,
      province: a.province,
      city: a.city,
      district: a.district || '',
      detail: a.detail,
      isDefaultBool: a.isDefault === 1
    })
  } else {
    Object.assign(addrForm, {
      id: null, receiver: '', phone: '', province: '', city: '', district: '', detail: '', isDefaultBool: false
    })
  }
  addrDialog.value = true
}

async function saveAddr() {
  if (!addrForm.receiver || !addrForm.phone || !addrForm.province || !addrForm.city || !addrForm.detail) {
    ElMessage.warning('请填写带 * 的必填项')
    return
  }
  addrSaving.value = true
  try {
    const payload = {
      receiver: addrForm.receiver,
      phone: addrForm.phone,
      province: addrForm.province,
      city: addrForm.city,
      district: addrForm.district,
      detail: addrForm.detail,
      isDefault: addrForm.isDefaultBool ? 1 : 0
    }
    if (addrForm.id) await api.updateAddress(addrForm.id, payload)
    else await api.addAddress(payload)
    ElMessage.success('地址已保存')
    addrDialog.value = false
    await loadAddresses()
  } catch (e) {
    // 已提示
  } finally {
    addrSaving.value = false
  }
}

async function setDefault(a) {
  try {
    await api.setDefaultAddress(a.id)
    ElMessage.success('已设为默认地址')
    await loadAddresses()
  } catch (e) { /* 已提示 */ }
}

async function removeAddr(a) {
  try {
    await ElMessageBox.confirm(`确定删除「${a.receiver}」的这条地址吗？`, '提示', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await api.deleteAddress(a.id)
    ElMessage.success('已删除')
    await loadAddresses()
  } catch (e) { /* 已提示 */ }
}

onMounted(async () => {
  await user.refresh()
  profile.nickname = user.user?.nickname || ''
  profile.avatar = user.user?.avatar || ''
  await loadAddresses()
})
</script>

<style scoped>
.grid { display: grid; grid-template-columns: 360px 1fr; gap: 24px; align-items: start; }
.block { padding: 24px 26px; border-radius: 2px; }
.block-title { font-family: var(--font-display); font-size: 17px; font-weight: 700; color: var(--ink); margin: 0 0 18px; }
.block-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; }

.addr-item {
  display: flex; align-items: center; justify-content: space-between; gap: 10px;
  padding: 14px 0; border-bottom: 1px solid var(--line);
}
.addr-item:last-child { border-bottom: none; }
.addr-detail { font-size: 13px; margin-top: 4px; }
.addr-ops { white-space: nowrap; }

.form-row { display: flex; gap: 12px; }

@media (max-width: 900px) {
  .grid { grid-template-columns: 1fr; }
}
</style>
