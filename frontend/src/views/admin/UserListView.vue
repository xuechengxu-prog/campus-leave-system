<script setup>
import { ref, onMounted, computed } from 'vue'
import { getUserPage, toggleUserStatus, updateUser, deleteUser } from '@/api/admin'

const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)

const filters = ref({
  username: '',
  realName: '',
  phone: '',
  role: '',
  status: ''
})

const editingUser = ref(null)
const editForm = ref({})

onMounted(fetchData)

async function fetchData() {
  loading.value = true
  try {
    const params = {
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      ...Object.fromEntries(Object.entries(filters.value).filter(([, v]) => v !== ''))
    }
    const data = await getUserPage(params)
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

function search() {
  pageNum.value = 1
  fetchData()
}

function resetFilters() {
  filters.value = { username: '', realName: '', phone: '', role: '', status: '' }
  search()
}

async function handleToggleStatus(id) {
  try {
    await toggleUserStatus(id)
    fetchData()
  } catch (e) {
    alert(e.message || '操作失败')
  }
}

async function handleDelete(user) {
  const name = user.realName || user.username
  if (!confirm(`确定删除用户「${name}」吗？该用户的历史请假记录也会一并删除，且不可恢复。`)) {
    return
  }
  try {
    await deleteUser(user.id)
    if (list.value.length === 1 && pageNum.value > 1) {
      pageNum.value -= 1
    }
    fetchData()
  } catch (e) {
    alert(e.message || '删除失败')
  }
}

function openEdit(user) {
  editingUser.value = user
  editForm.value = {
    id: user.id,
    realName: user.realName || '',
    phone: user.phone || '',
    email: user.email || '',
    role: user.role || '',
    status: user.status
  }
}

function closeEdit() {
  editingUser.value = null
}

async function handleUpdate() {
  try {
    await updateUser(editForm.value)
    closeEdit()
    fetchData()
  } catch (e) {
    alert(e.message || '更新失败')
  }
}

const totalPages = computed(() => Math.ceil(total.value / pageSize.value) || 1)

function changePage(p) {
  if (p < 1 || p > totalPages.value) return
  pageNum.value = p
  fetchData()
}

function formatDate(date) {
  if (!date) return '-'
  return new Date(date).toLocaleString('zh-CN')
}
</script>

<template>
  <div class="page-container fade-in">
    <header class="page-header">
      <span class="index-mark">03 — USERS</span>
      <h1 class="page-title">用户管理</h1>
      <p class="page-subtitle">共 {{ total }} 位用户，可查看资料、调整角色与启用状态。</p>
    </header>

    <div class="filter-bar">
      <input v-model="filters.username" class="input filter-input" placeholder="学号 / 账号" @keyup.enter="search" />
      <input v-model="filters.realName" class="input filter-input" placeholder="真实姓名" @keyup.enter="search" />
      <input v-model="filters.phone" class="input filter-input" placeholder="手机号" @keyup.enter="search" />
      <select v-model="filters.role" class="input filter-input">
        <option value="">全部角色</option>
        <option value="admin">管理员</option>
        <option value="student">学生</option>
      </select>
      <select v-model="filters.status" class="input filter-input">
        <option value="">全部状态</option>
        <option value="1">正常</option>
        <option value="0">禁用</option>
      </select>
      <button class="btn btn-primary btn-sm" @click="search">查询</button>
      <button class="btn btn-secondary btn-sm" @click="resetFilters">重置</button>
    </div>

    <div class="card">
      <div v-if="loading && list.length === 0" class="empty-state">加载中...</div>
      <div v-else-if="list.length === 0" class="empty-state">
        <div class="empty-state-icon">◇</div>
        <div>暂无用户数据</div>
      </div>
      <div v-else class="table-container">
        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>学号 / 账号</th>
              <th>真实姓名</th>
              <th>手机号</th>
              <th>角色</th>
              <th>状态</th>
              <th>注册时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="user in list" :key="user.id">
              <td class="mono">#{{ String(user.id).padStart(3, '0') }}</td>
              <td>{{ user.username }}</td>
              <td>{{ user.realName || '-' }}</td>
              <td>{{ user.phone || '-' }}</td>
              <td>
                <span :class="['badge', user.role === 'admin' ? 'badge-warning' : 'badge-info']">
                  {{ user.role === 'admin' ? '管理员' : '学生' }}
                </span>
              </td>
              <td>
                <span :class="['badge', user.status === 1 ? 'badge-success' : 'badge-danger']">
                  {{ user.status === 1 ? '正常' : '禁用' }}
                </span>
              </td>
              <td class="muted">{{ formatDate(user.createTime) }}</td>
              <td>
                <div class="table-actions">
                  <button class="btn btn-sm btn-secondary" @click="openEdit(user)">编辑</button>
                  <button
                    class="btn btn-sm"
                    :class="user.status === 1 ? 'btn-danger' : 'btn-secondary'"
                    @click="handleToggleStatus(user.id)"
                  >
                    {{ user.status === 1 ? '禁用' : '启用' }}
                  </button>
                  <button class="btn btn-sm btn-danger" @click="handleDelete(user)">删除</button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-if="totalPages > 1" class="pagination">
        <button :disabled="pageNum === 1" @click="changePage(pageNum - 1)">‹</button>
        <button
          v-for="p in totalPages"
          :key="p"
          :class="{ active: p === pageNum }"
          @click="changePage(p)"
        >
          {{ p }}
        </button>
        <button :disabled="pageNum === totalPages" @click="changePage(pageNum + 1)">›</button>
      </div>
    </div>

    <div v-if="editingUser" class="modal-overlay" @click.self="closeEdit">
      <div class="modal-card">
        <div class="modal-header">
          <div>
            <span class="index-mark">EDIT USER</span>
            <h3>编辑用户资料</h3>
          </div>
          <button class="modal-close" @click="closeEdit">×</button>
        </div>

        <div class="form-group">
          <label class="label">真实姓名</label>
          <input v-model="editForm.realName" class="input" />
        </div>
        <div class="form-group">
          <label class="label">手机号</label>
          <input v-model="editForm.phone" class="input" />
        </div>
        <div class="form-group">
          <label class="label">邮箱</label>
          <input v-model="editForm.email" class="input" />
        </div>
        <div class="form-row">
          <div class="form-group">
            <label class="label">角色</label>
            <select v-model="editForm.role" class="input">
              <option value="student">学生</option>
              <option value="admin">管理员</option>
            </select>
          </div>
          <div class="form-group">
            <label class="label">状态</label>
            <select v-model="editForm.status" class="input">
              <option :value="1">正常</option>
              <option :value="0">禁用</option>
            </select>
          </div>
        </div>

        <div class="modal-actions">
          <button class="btn btn-secondary" @click="closeEdit">取消</button>
          <button class="btn btn-primary" @click="handleUpdate">保存</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.filter-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  padding: 16px;
  margin-bottom: 28px;
  border: 2px solid var(--umber);
  background: var(--surface-card);
}

.filter-input {
  width: auto;
  min-width: 132px;
}

.mono {
  font-family: var(--font-display);
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.02em;
  color: var(--ochre);
}

.muted {
  font-size: 13px;
  color: var(--ochre);
  white-space: nowrap;
}

.table-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(92, 64, 51, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  padding: 20px;
}

.modal-card {
  width: 100%;
  max-width: 480px;
  max-height: 90vh;
  overflow-y: auto;
  background: var(--surface-card);
  border: 2px solid var(--umber);
  border-radius: 4px;
  box-shadow: 10px 10px 0 var(--umber);
  padding: 32px 26px;
  animation: fadeIn 200ms linear;
}

.modal-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 24px;
}

.modal-header h3 {
  font-size: 24px;
  font-weight: 900;
  letter-spacing: -0.01em;
  text-transform: uppercase;
  line-height: 1.2;
  margin-top: 10px;
}

.modal-close {
  background: none;
  border: 0;
  color: var(--umber);
  font-family: var(--font-display);
  font-size: 24px;
  font-weight: 700;
  line-height: 1;
  cursor: pointer;
  padding: 0 4px;
}

.modal-close:hover {
  color: var(--brick);
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.modal-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
  margin-top: 8px;
  flex-wrap: wrap;
}

@media (max-width: 640px) {
  .form-row {
    grid-template-columns: 1fr;
    gap: 0;
  }

  .modal-overlay {
    padding: 14px;
  }

  .modal-card {
    padding: 22px 16px;
    box-shadow: 6px 6px 0 var(--umber);
  }
}
</style>
