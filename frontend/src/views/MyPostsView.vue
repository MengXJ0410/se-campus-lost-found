<template>
  <div class="my-posts-page">
    <div class="container page-shell">
      <div class="page-head">
        <div>
          <span class="section-heading__eyebrow">MY POSTS</span>
          <h1>我的发布</h1>
          <p>管理你发布的寻物启事与失物招领信息，查看审核状态、认领申请与交接进度。</p>
        </div>
        <router-link :to="{ name: 'publish' }">
          <el-button type="primary" size="large">
            <el-icon style="margin-right: 5px"><Plus /></el-icon>发布新信息
          </el-button>
        </router-link>
      </div>

      <div class="my-toolbar card">
        <div class="status-tabs">
          <button
            v-for="tab in tabs"
            :key="tab.value"
            type="button"
            class="status-tab"
            :class="{ active: status === tab.value }"
            @click="changeStatus(tab.value)"
          >
            {{ tab.label }}
          </button>
        </div>
        <div class="my-search">
          <el-input
            v-model="keywordInput"
            placeholder="搜索标题 / 描述"
            clearable
            :prefix-icon="Search"
            @keyup.enter="searchPosts"
            @clear="searchPosts"
          />
          <el-button type="primary" plain @click="searchPosts">搜索</el-button>
        </div>
      </div>

      <div v-if="loading" class="post-grid">
        <div v-for="n in 3" :key="n" class="card my-skeleton"><el-skeleton :rows="4" animated /></div>
      </div>

      <div v-else-if="posts.length === 0" class="card empty-state">
        <div class="empty-state__icon"><el-icon><Tickets /></el-icon></div>
        <h3>{{ keyword ? '没有找到匹配的信息' : '还没有发布过信息' }}</h3>
        <p>{{ keyword ? '请尝试更换关键词，或清空搜索条件查看全部发布。' : '丢失了物品或捡到了东西？发布一条信息，让更多同学看到。' }}</p>
        <el-button v-if="keyword" @click="clearSearch">清空搜索</el-button>
        <router-link v-else :to="{ name: 'publish' }"><el-button type="primary">发布第一条信息</el-button></router-link>
      </div>

      <template v-else>
        <div class="post-grid">
          <PostCard v-for="post in posts" :key="post.id" :post="post" :show-status="true" :link-to-detail="false">
            <template #actions>
              <el-button
                v-if="['PUBLISHED', 'RESERVED', 'COMPLETED'].includes(post.status)"
                size="small"
                @click="router.push({ name: 'postDetail', params: { postId: post.id } })"
              >
                查看详情
              </el-button>
              <el-button
                v-if="['PENDING_REVIEW', 'REJECTED', 'OFF_SHELF', 'PUBLISHED'].includes(post.status)"
                size="small"
                type="primary"
                plain
                @click="router.push({ name: 'postEdit', params: { postId: post.id } })"
              >
                {{ post.status === 'PUBLISHED' ? '编辑 / 换图' : '编辑' }}
              </el-button>
              <el-button
                v-if="post.status === 'PUBLISHED'"
                size="small"
                @click="handleOffShelf(post)"
              >
                下架
              </el-button>
              <el-button
                v-if="post.status === 'OFF_SHELF' && !post.auditRemark"
                size="small"
                type="success"
                plain
                @click="handleRelist(post)"
              >
                重新公示
              </el-button>
              <el-button
                v-if="post.claimCount > 0"
                size="small"
                type="warning"
                plain
                @click="router.push({ name: 'claims', query: { partyRole: 'PUBLISHER', postId: String(post.id) } })"
              >
                认领申请 {{ post.pendingClaimCount > 0 ? `(${post.pendingClaimCount} 待审)` : `(${post.claimCount})` }}
              </el-button>
              <el-button
                v-if="post.claimCount === 0"
                size="small"
                type="danger"
                text
                @click="handleDelete(post)"
              >
                删除
              </el-button>
            </template>
          </PostCard>
        </div>

        <div class="my-pager">
          <el-pagination
            background
            layout="total, prev, pager, next"
            :total="total"
            :page-size="size"
            :current-page="page"
            @current-change="changePage"
          />
        </div>

        <div v-if="posts.some((p) => p.status === 'REJECTED' || (p.status === 'OFF_SHELF' && p.auditRemark))" class="remark-list card">
          <h3><el-icon><Warning /></el-icon> 审核 / 下架备注</h3>
          <div v-for="post in posts.filter((p) => p.status === 'REJECTED' || (p.status === 'OFF_SHELF' && p.auditRemark))" :key="post.id" class="remark-item">
            <div>
              <strong>{{ post.title }}</strong>
              <StatusBadge :status="post.status" />
            </div>
            <p>{{ post.auditRemark || '未填写备注' }}</p>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Tickets, Warning } from '@element-plus/icons-vue'
import { postApi } from '@/api'
import PostCard from '@/components/PostCard.vue'
import StatusBadge from '@/components/StatusBadge.vue'

const router = useRouter()

const tabs = [
  { value: '', label: '全部' },
  { value: 'PENDING_REVIEW', label: '待审核' },
  { value: 'PUBLISHED', label: '公示中' },
  { value: 'RESERVED', label: '交接中' },
  { value: 'COMPLETED', label: '已完成' },
  { value: 'REJECTED', label: '审核驳回' },
  { value: 'OFF_SHELF', label: '已下架' }
]

const loading = ref(true)
const posts = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(6)
const status = ref('')
const keyword = ref('')
const keywordInput = ref('')

async function loadPosts() {
  loading.value = true
  try {
    const data = await postApi.mine({
      keyword: keyword.value || undefined,
      status: status.value || undefined,
      page: page.value,
      size: size.value
    })
    posts.value = data.records || []
    total.value = data.total || 0
    if (page.value > 1 && posts.value.length === 0 && total.value > 0) {
      page.value = Math.max(1, Math.ceil(total.value / size.value))
      await loadPosts()
    }
  } catch {
    posts.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function changeStatus(value) {
  if (status.value === value) return
  status.value = value
  page.value = 1
  loadPosts()
}

function searchPosts() {
  keyword.value = keywordInput.value.trim()
  page.value = 1
  loadPosts()
}

function clearSearch() {
  keywordInput.value = ''
  keyword.value = ''
  page.value = 1
  loadPosts()
}

function changePage(next) {
  page.value = next
  loadPosts()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

async function handleOffShelf(post) {
  try {
    await ElMessageBox.confirm(
      `下架后《${post.title}》将不再公示，待审核的认领申请会自动关闭并通知申请人。确认下架吗？`,
      '下架信息',
      { confirmButtonText: '确认下架', cancelButtonText: '再想想', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await postApi.offShelf(post.id)
    ElMessage.success('信息已下架，待处理的认领申请已自动关闭')
    await loadPosts()
  } catch {
    await loadPosts()
  }
}

async function handleRelist(post) {
  try {
    await ElMessageBox.confirm(`重新公示后《${post.title}》将再次出现在信息大厅。确认重新公示吗？`, '重新公示', {
      confirmButtonText: '确认公示',
      cancelButtonText: '取消',
      type: 'info'
    })
  } catch {
    return
  }
  try {
    await postApi.relist(post.id)
    ElMessage.success('信息已重新公示')
    await loadPosts()
  } catch {
    await loadPosts()
  }
}

async function handleDelete(post) {
  try {
    await ElMessageBox.confirm(`删除后《${post.title}》无法恢复，确认删除吗？`, '删除信息', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await postApi.remove(post.id)
    ElMessage.success('信息已删除')
    await loadPosts()
  } catch {
    await loadPosts()
  }
}

onMounted(loadPosts)
</script>

<style scoped>
.my-posts-page {
  min-height: 70vh;
  background:
    radial-gradient(600px 280px at 92% 0%, rgba(16, 149, 127, 0.06), transparent 65%),
    var(--bg);
}

.page-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 18px;
  flex-wrap: wrap;
  margin-bottom: 20px;
}

.page-head h1 {
  font-size: 29px;
  line-height: 1.25;
  letter-spacing: -0.02em;
  color: var(--ink-900);
}

.page-head p {
  margin-top: 5px;
  font-size: 13.5px;
  color: var(--ink-500);
}

.my-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 11px 14px;
  margin-bottom: 16px;
  border-radius: 16px;
  box-shadow: var(--shadow-xs);
}

.status-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 3px;
}

.status-tab {
  padding: 7px 12px;
  border: none;
  border-radius: 9px;
  background: transparent;
  color: var(--ink-500);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.16s ease;
}

.status-tab:hover {
  color: var(--ink-900);
  background: var(--surface-soft);
}

.status-tab.active {
  color: #0e7d72;
  background: #e8f7f3;
}

.my-search {
  display: flex;
  gap: 8px;
}

.my-search .el-input {
  width: 210px;
}

.post-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.my-skeleton {
  padding: 18px;
  min-height: 300px;
}

.my-pager {
  display: flex;
  justify-content: center;
  padding-top: 20px;
}

.remark-list {
  margin-top: 18px;
  padding: 18px 20px;
}

.remark-list h3 {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 10px;
  font-size: 14px;
  font-weight: 700;
  color: #9a5b05;
}

.remark-item {
  padding: 10px 12px;
  border-radius: 11px;
  background: #fffaf0;
  border: 1px solid #f5e7cb;
}

.remark-item + .remark-item {
  margin-top: 8px;
}

.remark-item > div {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.remark-item strong {
  font-size: 13px;
  color: var(--ink-800);
}

.remark-item p {
  margin-top: 4px;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--ink-600);
}

@media (max-width: 1024px) {
  .post-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .page-head h1 {
    font-size: 24px;
  }

  .post-grid {
    grid-template-columns: 1fr;
  }

  .my-search {
    width: 100%;
  }

  .my-search .el-input {
    flex: 1;
    width: auto;
  }
}
</style>
