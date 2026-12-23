<template>
  <div class="admin-page">
    <div class="admin-page__head">
      <div>
        <h1>审核首页</h1>
        <p>先查看并处理待审核信息，再浏览信息大厅中已公示的内容。</p>
      </div>
      <el-button :loading="pendingLoading || hallLoading" @click="reloadAll">
        <el-icon style="margin-right: 5px"><Refresh /></el-icon>刷新
      </el-button>
    </div>

    <!-- 待审核信息 -->
    <section class="review-card card">
      <div class="section-head">
        <div>
          <h2>待审核信息</h2>
          <p>用户新发布或修改后重新提交的信息需要审核通过后才会公示。</p>
        </div>
        <span class="count-tag" :class="{ 'count-tag--active': pendingTotal > 0 }">
          {{ pendingTotal }} 条待审核
        </span>
      </div>

      <div v-if="pendingLoading" class="pending-skeleton">
        <el-skeleton :rows="3" animated />
      </div>
      <div v-else-if="!pendingList.length" class="empty-line">暂无待审核信息</div>
      <div v-else class="pending-list">
        <article v-for="item in pendingList" :key="item.id" class="pending-item">
          <div class="pending-item__cover">
            <img v-if="item.coverImage" :src="item.coverImage" :alt="item.title" />
            <el-icon v-else :size="26"><Picture /></el-icon>
          </div>
          <div class="pending-item__main">
            <div class="pending-item__title-line">
              <span class="type-badge" :class="item.postType === 'LOST' ? 'type-badge--lost' : 'type-badge--found'">
                {{ item.postTypeLabel }}
              </span>
              <strong>{{ item.title }}</strong>
            </div>
            <p class="pending-item__desc">{{ item.description }}</p>
            <div class="pending-item__meta">
              <span>发布者：{{ item.publisherRealName || item.publisherUsername }}</span>
              <span>{{ item.categoryName }} · {{ item.locationName }}</span>
              <span>发生时间：{{ formatDateTime(item.eventTime) }}</span>
              <span>发布时间：{{ formatDateTime(item.createdAt) }}</span>
            </div>
          </div>
          <div class="pending-item__actions">
            <el-button type="primary" size="small" :loading="actingId === item.id" @click="approve(item)">通过</el-button>
            <el-button type="danger" plain size="small" :loading="actingId === item.id" @click="reject(item)">驳回</el-button>
          </div>
        </article>
      </div>
      <div class="review-card__foot">
        <router-link to="/admin/posts">
          <el-button text type="primary">进入信息管理（查看全部状态）</el-button>
        </router-link>
      </div>
    </section>

    <!-- 信息大厅 -->
    <section class="hall-section">
      <div class="section-head">
        <div>
          <h2>信息大厅</h2>
          <p>当前公示中的寻物启事与失物招领，共 {{ hallTotal }} 条。</p>
        </div>
        <router-link to="/posts" class="hall-link">查看完整信息大厅</router-link>
      </div>

      <div v-if="hallLoading" class="hall-grid">
        <div v-for="n in 4" :key="n" class="card hall-skeleton"><el-skeleton :rows="3" animated /></div>
      </div>
      <div v-else-if="hallList.length" class="hall-grid">
        <PostCard v-for="post in hallList" :key="post.id" :post="post" />
      </div>
      <div v-else class="empty-line card">信息大厅暂时没有公示信息</div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Picture, Refresh } from '@element-plus/icons-vue'
import { adminApi, postApi } from '@/api'
import PostCard from '@/components/PostCard.vue'
import { formatDateTime } from '@/utils/format'

const pendingLoading = ref(true)
const pendingList = ref([])
const pendingTotal = ref(0)
const actingId = ref(null)

const hallLoading = ref(true)
const hallList = ref([])
const hallTotal = ref(0)

async function loadPending() {
  pendingLoading.value = true
  try {
    const data = await adminApi.posts({ status: 'PENDING_REVIEW', page: 1, size: 20 })
    pendingList.value = data.records || []
    pendingTotal.value = data.total || 0
  } catch {
    pendingList.value = []
    pendingTotal.value = 0
  } finally {
    pendingLoading.value = false
  }
}

async function loadHall() {
  hallLoading.value = true
  try {
    const data = await postApi.search({ page: 1, size: 8, sort: 'latest' })
    hallList.value = data.records || []
    hallTotal.value = data.total || 0
  } catch {
    hallList.value = []
    hallTotal.value = 0
  } finally {
    hallLoading.value = false
  }
}

async function reloadAll() {
  await Promise.all([loadPending(), loadHall()])
}

async function approve(item) {
  try {
    await ElMessageBox.confirm(`通过审核后，《${item.title}》将立即在信息大厅公示，确认通过吗？`, '审核通过', {
      confirmButtonText: '确认通过',
      cancelButtonText: '取消',
      type: 'info'
    })
  } catch {
    return
  }
  actingId.value = item.id
  try {
    await adminApi.reviewPost(item.id, { approved: true })
    ElMessage.success('审核通过，信息已公示')
    await reloadAll()
  } catch {
    await reloadAll()
  } finally {
    actingId.value = null
  }
}

async function reject(item) {
  let remark = ''
  try {
    const result = await ElMessageBox.prompt('请填写驳回原因，发布者会收到站内通知。', '驳回信息', {
      confirmButtonText: '确认驳回',
      cancelButtonText: '取消',
      inputType: 'textarea',
      inputPlaceholder: '例如：信息描述过于简略，请补充物品特征后重新提交',
      inputValidator: (value) => Boolean(value && value.trim()) || '请填写驳回原因'
    })
    remark = result.value.trim()
  } catch {
    return
  }
  actingId.value = item.id
  try {
    await adminApi.reviewPost(item.id, { approved: false, auditRemark: remark })
    ElMessage.success('已驳回信息并通知发布者')
    await reloadAll()
  } catch {
    await reloadAll()
  } finally {
    actingId.value = null
  }
}

onMounted(reloadAll)
</script>

<style scoped>
.section-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
}

.section-head h2 {
  font-size: 17px;
  font-weight: 700;
  color: var(--ink-900);
}

.section-head p {
  margin-top: 3px;
  font-size: 12.5px;
  color: var(--ink-500);
}

.review-card {
  padding: 20px 22px 16px;
  border-radius: 18px;
}

.count-tag {
  padding: 4px 11px;
  border-radius: 999px;
  background: var(--surface-soft);
  color: var(--ink-500);
  font-size: 12px;
  font-weight: 600;
}

.count-tag--active {
  background: var(--accent-soft);
  color: #a25c00;
}

.pending-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 16px;
}

.pending-item {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 14px;
  border: 1px solid var(--line);
  border-radius: 14px;
  background: #fff;
}

.pending-item__cover {
  flex-shrink: 0;
  width: 92px;
  height: 72px;
  display: grid;
  place-items: center;
  overflow: hidden;
  border-radius: 11px;
  background: #edf5f4;
  color: #8aa3b8;
}

.pending-item__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.pending-item__main {
  flex: 1;
  min-width: 0;
}

.pending-item__title-line {
  display: flex;
  align-items: center;
  gap: 7px;
  flex-wrap: wrap;
}

.pending-item__title-line strong {
  font-size: 14.5px;
  color: var(--ink-900);
}

.pending-item__desc {
  margin-top: 6px;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--ink-600);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.pending-item__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 14px;
  margin-top: 7px;
  font-size: 12px;
  color: var(--ink-400);
}

.pending-item__actions {
  display: flex;
  flex-shrink: 0;
  gap: 8px;
}

.pending-skeleton {
  padding: 16px 0;
}

.empty-line {
  margin-top: 14px;
  padding: 26px 16px;
  border: 1px dashed var(--line);
  border-radius: 14px;
  text-align: center;
  font-size: 13px;
  color: var(--ink-400);
  background: var(--surface-soft);
}

.review-card__foot {
  margin-top: 10px;
  display: flex;
  justify-content: flex-end;
}

.hall-section {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.hall-link {
  font-size: 13px;
  font-weight: 600;
  color: var(--primary);
}

.hall-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.hall-skeleton {
  padding: 18px;
  min-height: 240px;
}

@media (max-width: 1180px) {
  .hall-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 860px) {
  .pending-item {
    flex-wrap: wrap;
  }

  .pending-item__actions {
    width: 100%;
    justify-content: flex-end;
  }

  .hall-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .pending-item__cover {
    width: 72px;
    height: 58px;
  }

  .hall-grid {
    grid-template-columns: 1fr;
  }
}
</style>
