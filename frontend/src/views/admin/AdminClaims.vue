<template>
  <div class="admin-page">
    <div class="admin-page__head">
      <div>
        <h1>认领记录</h1>
        <p>查看平台全部认领申请及审核、交接记录，便于跟进处理进度与处理纠纷。</p>
      </div>
    </div>

    <div class="filter-card">
      <div class="filter-item">
        <label>关键词</label>
        <el-input v-model="query.keyword" placeholder="申请编号 / 信息标题 / 姓名" clearable :prefix-icon="Search" @keyup.enter="search" style="width: 240px" />
      </div>
      <div class="filter-item">
        <label>认领状态</label>
        <el-select v-model="query.status" placeholder="全部状态" clearable>
          <el-option v-for="(item, key) in CLAIM_STATUS" :key="key" :label="item.label" :value="key" />
        </el-select>
      </div>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="resetQuery">重置</el-button>
    </div>

    <div class="table-card">
      <el-table v-loading="loading" :data="list" row-key="id" empty-text="暂无认领记录">
        <el-table-column label="申请编号 / 时间" min-width="190">
          <template #default="{ row }">
            <div class="cell-stack">
              <span class="cell-title mono">{{ row.claimNo }}</span>
              <span class="cell-sub">{{ formatDateTime(row.createdAt) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="认领信息" min-width="210">
          <template #default="{ row }">
            <div class="claim-post-cell">
              <span class="type-badge" :class="row.postType === 'LOST' ? 'type-badge--lost' : 'type-badge--found'">{{ row.postTypeLabel }}</span>
              <span class="cell-title claim-post-cell__title">{{ row.postTitle }}</span>
            </div>
            <div class="cell-sub">{{ row.categoryName }} · {{ row.locationName }}</div>
          </template>
        </el-table-column>
        <el-table-column label="申请人" min-width="118">
          <template #default="{ row }">
            <div class="cell-stack">
              <span class="cell-title">{{ row.claimantRealName }}</span>
              <span class="cell-sub">@{{ row.claimantUsername }} · {{ row.contactPhone }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="发布者" min-width="106">
          <template #default="{ row }">
            <div class="cell-stack">
              <span>{{ row.publisherRealName }}</span>
              <span class="cell-sub">@{{ row.publisherUsername }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="归属证明" min-width="190">
          <template #default="{ row }"><span class="proof-preview">{{ row.proofDescription }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="94">
          <template #default="{ row }"><StatusBadge :status="row.status" kind="claim" /></template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <button type="button" class="action-link" @click="openDetail(row.id)">查看详情</button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next"
          :total="total"
          :page-sizes="[10, 20, 50]"
          :page-size="query.size"
          :current-page="query.page"
          @size-change="handleSizeChange"
          @current-change="handlePageChange"
        />
      </div>
    </div>

    <el-drawer v-model="drawerVisible" title="认领记录详情" size="640px">
      <div v-loading="drawerLoading" class="claim-drawer">
        <template v-if="active">
          <div class="drawer-head">
            <div>
              <span class="drawer-head__no mono">{{ active.claimNo }}</span>
              <div class="drawer-head__sub">申请时间：{{ formatDateTime(active.createdAt) }}</div>
            </div>
            <StatusBadge :status="active.status" kind="claim" />
          </div>

          <section class="drawer-section drawer-post">
            <div class="drawer-post__cover">
              <img v-if="active.postCoverImage && !brokenImages.has(active.postCoverImage)" :src="active.postCoverImage" :alt="active.postTitle" @error="markBroken(active.postCoverImage)" />
              <div v-else class="drawer-post__noimg"><el-icon :size="28"><Picture /></el-icon></div>
            </div>
            <div class="drawer-post__info">
              <div class="drawer-post__badges">
                <span class="type-badge" :class="active.postType === 'LOST' ? 'type-badge--lost' : 'type-badge--found'">{{ active.postTypeLabel }}</span>
                <StatusBadge v-if="active.postStatus" :status="active.postStatus" />
              </div>
              <h3>{{ active.postTitle }}</h3>
              <p>{{ active.categoryName }} · {{ active.locationName }}<template v-if="active.placeDetail"> · {{ active.placeDetail }}</template></p>
              <p>发生时间：{{ formatDateTime(active.eventTime) }}</p>
            </div>
          </section>

          <section class="drawer-section">
            <h4>申请人与发布者</h4>
            <div class="party-grid">
              <div class="party-box">
                <span class="party-box__role">申请人</span>
                <strong>{{ active.claimantRealName }} <small>@{{ active.claimantUsername }}</small></strong>
                <span>联系电话：{{ active.contactPhone }}</span>
              </div>
              <div class="party-box">
                <span class="party-box__role party-box__role--publisher">发布者</span>
                <strong>{{ active.publisherRealName }} <small>@{{ active.publisherUsername }}</small></strong>
                <span>{{ active.postType === 'LOST' ? '失主' : '拾获者' }}</span>
              </div>
            </div>
          </section>

          <section class="drawer-section">
            <h4>物品归属证明</h4>
            <p class="drawer-proof">{{ active.proofDescription }}</p>
          </section>

          <section class="drawer-section">
            <h4>处理记录</h4>
            <div class="timeline">
              <div class="timeline__item">
                <span class="timeline__dot"></span>
                <div><strong>提交认领申请</strong><small>{{ formatDateTime(active.createdAt) }}</small></div>
              </div>
              <div v-if="active.reviewedAt" class="timeline__item">
                <span class="timeline__dot" :class="{ 'is-warn': active.status === 'REJECTED' }"></span>
                <div>
                  <strong>{{ active.status === 'REJECTED' ? '发布者驳回申请' : '发布者通过申请' }}</strong>
                  <small>{{ formatDateTime(active.reviewedAt) }}</small>
                  <p v-if="active.reviewRemark">{{ active.reviewRemark }}</p>
                </div>
              </div>
              <div v-if="active.cancelledAt" class="timeline__item">
                <span class="timeline__dot is-muted"></span>
                <div>
                  <strong>认领申请撤销</strong>
                  <small>{{ formatDateTime(active.cancelledAt) }}</small>
                  <p v-if="active.reviewRemark">{{ active.reviewRemark }}</p>
                </div>
              </div>
              <div v-if="active.handoverTime" class="timeline__item">
                <span class="timeline__dot is-success"></span>
                <div>
                  <strong>确认物品归还，认领完成</strong>
                  <small>{{ formatDateTime(active.handoverTime) }}</small>
                  <p v-if="active.handoverRemark">{{ active.handoverRemark }}</p>
                </div>
              </div>
            </div>
          </section>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Picture, Search } from '@element-plus/icons-vue'
import { adminApi } from '@/api'
import StatusBadge from '@/components/StatusBadge.vue'
import { CLAIM_STATUS } from '@/constants'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ keyword: '', status: '', page: 1, size: 10 })

const drawerVisible = ref(false)
const drawerLoading = ref(false)
const active = ref(null)
const brokenImages = reactive(new Set())

function markBroken(url) {
  if (url) brokenImages.add(url)
}

async function loadList() {
  loading.value = true
  try {
    const data = await adminApi.claims({
      keyword: query.keyword.trim() || undefined,
      status: query.status || undefined,
      page: query.page,
      size: query.size
    })
    list.value = data.records || []
    total.value = data.total || 0
    if (query.page > 1 && list.value.length === 0 && total.value > 0) {
      query.page = Math.max(1, Math.ceil(total.value / query.size))
      await loadList()
    }
  } catch {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  loadList()
}

function resetQuery() {
  query.keyword = ''
  query.status = ''
  query.page = 1
  loadList()
}

function handlePageChange(page) {
  query.page = page
  loadList()
}

function handleSizeChange(size) {
  query.size = size
  query.page = 1
  loadList()
}

async function openDetail(id) {
  drawerVisible.value = true
  drawerLoading.value = true
  try {
    active.value = await adminApi.claimDetail(id)
  } catch {
    drawerVisible.value = false
  } finally {
    drawerLoading.value = false
  }
}

onMounted(loadList)
</script>

<style scoped>
.claim-post-cell {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.claim-post-cell__title {
  line-height: 1.45;
}

.proof-preview {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  font-size: 12.5px;
  line-height: 1.65;
  color: var(--ink-600);
}

.claim-drawer {
  min-height: 240px;
}

.drawer-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--line);
}

.drawer-head__no {
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-900);
}

.drawer-head__sub {
  margin-top: 4px;
  font-size: 12px;
  color: var(--ink-500);
}

.drawer-section {
  margin-top: 14px;
  padding: 15px 16px;
  border: 1px solid var(--line);
  border-radius: 14px;
}

.drawer-section h4 {
  margin-bottom: 10px;
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink-900);
}

.drawer-post {
  display: flex;
  gap: 13px;
  background: linear-gradient(145deg, #f4fbf9 0%, #fcfefd 100%);
  border-color: #d6ece7;
}

.drawer-post__cover {
  flex-shrink: 0;
  width: 130px;
  height: 98px;
  overflow: hidden;
  border-radius: 11px;
  background: #e6f4f1;
}

.drawer-post__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.drawer-post__noimg {
  width: 100%;
  height: 100%;
  display: grid;
  place-items: center;
  color: #8aa3b8;
  background: linear-gradient(140deg, #e8f3f2 0%, #edf2fa 100%);
}

.drawer-post__info {
  min-width: 0;
}

.drawer-post__badges {
  display: flex;
  gap: 5px;
  flex-wrap: wrap;
  margin-bottom: 5px;
}

.drawer-post__info h3 {
  font-size: 14.5px;
  line-height: 1.5;
  color: var(--ink-900);
  margin-bottom: 5px;
}

.drawer-post__info p {
  font-size: 12px;
  line-height: 1.65;
  color: var(--ink-500);
}

.party-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.party-box {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 11px 12px;
  border-radius: 11px;
  background: var(--surface-soft);
}

.party-box__role {
  align-self: flex-start;
  padding: 1px 7px;
  border-radius: 5px;
  background: #e9f3ff;
  color: #1b5fc4;
  font-size: 10.5px;
  font-weight: 700;
}

.party-box__role--publisher {
  background: #e8f7f3;
  color: #0b6f65;
}

.party-box strong {
  font-size: 13px;
  color: var(--ink-800);
}

.party-box strong small {
  font-weight: 500;
  font-size: 11px;
  color: var(--ink-400);
}

.party-box > span:last-child {
  font-size: 11.5px;
  color: var(--ink-500);
}

.drawer-proof {
  font-size: 13px;
  line-height: 1.85;
  color: var(--ink-700);
  white-space: pre-wrap;
}

.timeline {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.timeline__item {
  display: flex;
  gap: 10px;
}

.timeline__dot {
  flex-shrink: 0;
  width: 10px;
  height: 10px;
  margin-top: 5px;
  border-radius: 50%;
  background: #3f8df0;
  box-shadow: 0 0 0 3px rgba(63, 141, 240, 0.15);
}

.timeline__dot.is-warn {
  background: var(--danger);
  box-shadow: 0 0 0 3px rgba(223, 65, 76, 0.15);
}

.timeline__dot.is-muted {
  background: #94a3b8;
  box-shadow: 0 0 0 3px rgba(148, 163, 184, 0.16);
}

.timeline__dot.is-success {
  background: var(--success);
  box-shadow: 0 0 0 3px rgba(10, 155, 108, 0.15);
}

.timeline__item strong {
  display: block;
  font-size: 12.5px;
  color: var(--ink-800);
}

.timeline__item small {
  font-size: 11.5px;
  color: var(--ink-400);
}

.timeline__item p {
  margin-top: 5px;
  padding: 8px 10px;
  border-radius: 9px;
  background: var(--surface-soft);
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--ink-600);
}

@media (max-width: 640px) {
  .party-grid {
    grid-template-columns: 1fr;
  }

  .drawer-post {
    flex-direction: column;
  }

  .drawer-post__cover {
    width: 100%;
    height: 160px;
  }
}
</style>
