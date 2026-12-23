<template>
  <div class="admin-page">
    <div class="admin-page__head">
      <div>
        <h1>信息管理</h1>
        <p>审核用户发布的寻物启事与失物招领信息，处理违规内容；待审核信息通过后才会在信息大厅公示。</p>
      </div>
    </div>

    <div v-if="pendingCount > 0" class="pending-banner">
      <el-icon><InfoFilled /></el-icon>
      <span>当前有 <b>{{ pendingCount }}</b> 条信息待审核，请优先处理。</span>
      <el-button type="primary" size="small" @click="showPending">只看待审核</el-button>
    </div>

    <div class="filter-card">
      <div class="filter-item">
        <label>关键词</label>
        <el-input v-model="query.keyword" placeholder="标题 / 描述 / 发布者" clearable :prefix-icon="Search" @keyup.enter="search" style="width: 200px" />
      </div>
      <div class="filter-item">
        <label>状态</label>
        <el-select v-model="query.status" placeholder="全部状态" clearable>
          <el-option v-for="(item, key) in POST_STATUS" :key="key" :label="item.label" :value="key" />
        </el-select>
      </div>
      <div class="filter-item">
        <label>信息类型</label>
        <el-select v-model="query.postType" placeholder="全部类型" clearable>
          <el-option v-for="t in POST_TYPES" :key="t.value" :label="t.label" :value="t.value" />
        </el-select>
      </div>
      <div class="filter-item">
        <label>物品分类</label>
        <el-select v-model="query.categoryId" placeholder="全部分类" clearable>
          <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
      </div>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="resetQuery">重置</el-button>
    </div>

    <div class="table-card">
      <el-table v-loading="loading" :data="list" row-key="id" empty-text="暂无信息数据">
        <el-table-column label="信息内容" min-width="252">
          <template #default="{ row }">
            <div class="post-cell">
              <div class="post-cell__cover" @click="openDetail(row)">
                <img v-if="row.coverImage && !brokenImages.has(row.coverImage)" :src="row.coverImage" :alt="row.title" @error="markBroken(row.coverImage)" />
                <div v-else class="post-cell__noimg"><el-icon><Picture /></el-icon></div>
              </div>
              <div class="cell-stack post-cell__info">
                <div class="post-cell__title-line">
                  <span class="cell-title post-cell__title" @click="openDetail(row)">{{ row.title }}</span>
                  <span class="type-badge" :class="row.postType === 'LOST' ? 'type-badge--lost' : 'type-badge--found'">{{ row.postTypeLabel }}</span>
                </div>
                <span class="cell-sub">发布者：{{ row.publisherRealName }}（@{{ row.publisherUsername }}）</span>
                <span class="cell-sub">认领申请 {{ row.claimCount || 0 }} 条 · 浏览 {{ row.viewCount || 0 }} 次</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="分类 / 地点 / 发生时间" min-width="178">
          <template #default="{ row }">
            <div class="cell-stack">
              <span class="cell-title">{{ row.categoryName }} · {{ row.locationName }}</span>
              <span class="cell-sub cell-ellipsis">{{ row.placeDetail || '未填写详细位置' }}</span>
              <span class="cell-sub">发生：{{ formatDateTime(row.eventTime) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态 / 备注" width="112">
          <template #default="{ row }">
            <div class="cell-stack">
              <StatusBadge :status="row.status" />
              <span v-if="row.auditRemark" class="cell-sub audit-remark" :title="row.auditRemark">{{ row.auditRemark }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="184" fixed="right">
          <template #default="{ row }">
            <div class="post-actions">
              <button type="button" class="action-link" @click="openDetail(row)">查看</button>
              <template v-if="row.status === 'PENDING_REVIEW'">
                <button type="button" class="action-link" @click="approvePost(row)">通过</button>
                <button type="button" class="action-link action-link--danger" @click="openReject(row)">驳回</button>
              </template>
              <button
                v-if="['PUBLISHED', 'RESERVED'].includes(row.status)"
                type="button"
                class="action-link action-link--danger"
                @click="openOffShelf(row)"
              >
                违规下架
              </button>
              <button
                v-if="(row.claimCount || 0) === 0"
                type="button"
                class="action-link action-link--muted"
                @click="deletePost(row)"
              >
                删除
              </button>
            </div>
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

    <!-- 详情 -->
    <el-dialog v-model="detailVisible" title="信息详情" width="720px" destroy-on-close>
      <div v-if="detailPost" class="detail-dialog">
        <div class="detail-dialog__top">
          <div class="detail-dialog__cover">
            <img v-if="detailPost.coverImage && !brokenImages.has(detailPost.coverImage)" :src="detailPost.coverImage" :alt="detailPost.title" @error="markBroken(detailPost.coverImage)" />
            <div v-else class="detail-dialog__noimg"><el-icon :size="38"><Picture /></el-icon><span>发布者暂未上传图片</span></div>
          </div>
          <div class="detail-dialog__info">
            <div class="detail-dialog__badges">
              <span class="type-badge" :class="detailPost.postType === 'LOST' ? 'type-badge--lost' : 'type-badge--found'">{{ detailPost.postTypeLabel }}</span>
              <StatusBadge :status="detailPost.status" />
            </div>
            <h3>{{ detailPost.title }}</h3>
            <div class="detail-dialog__rows">
              <div><span>发布者</span><b>{{ detailPost.publisherRealName }}（@{{ detailPost.publisherUsername }}）</b></div>
              <div><span>物品分类</span><b>{{ detailPost.categoryName }}</b></div>
              <div><span>校园地点</span><b>{{ detailPost.locationName }} {{ detailPost.placeDetail ? '· ' + detailPost.placeDetail : '' }}</b></div>
              <div><span>发生时间</span><b>{{ formatDateTime(detailPost.eventTime) }}</b></div>
              <div><span>发布时间</span><b>{{ formatDateTime(detailPost.createdAt) }}</b></div>
              <div><span>认领情况</span><b>{{ detailPost.claimCount || 0 }} 条申请（待审核 {{ detailPost.pendingClaimCount || 0 }}）</b></div>
            </div>
          </div>
        </div>
        <div class="detail-dialog__desc">
          <h4>物品描述与经过</h4>
          <p>{{ detailPost.description }}</p>
        </div>
        <div v-if="detailPost.auditRemark" class="detail-dialog__remark">
          <strong>审核 / 下架备注</strong>
          <p>{{ detailPost.auditRemark }}</p>
        </div>
        <div v-if="detailImages.length" class="detail-dialog__images">
          <img v-for="img in detailImages" :key="img.id" :src="img.imageUrl" :alt="detailPost.title" @error="markBroken(img.imageUrl)" />
        </div>
      </div>
    </el-dialog>

    <!-- 驳回 -->
    <el-dialog v-model="rejectVisible" title="驳回信息" width="500px" :close-on-click-modal="false" destroy-on-close>
      <div v-if="actionTarget" class="action-target">
        <span class="type-badge" :class="actionTarget.postType === 'LOST' ? 'type-badge--lost' : 'type-badge--found'">{{ actionTarget.postTypeLabel }}</span>
        <strong>{{ actionTarget.title }}</strong>
      </div>
      <div class="dialog-tip">
        <el-icon><InfoFilled /></el-icon>
        <span>驳回后发布者会收到站内通知，可修改信息后重新提交审核。</span>
      </div>
      <el-form label-position="top" class="dialog-form" @submit.prevent="submitReject">
        <el-form-item label="驳回原因（必填，将通知发布者）">
          <el-input v-model="rejectRemark" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="例如：信息描述过于简略，请补充物品特征、时间与具体地点后重新提交" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="acting" @click="submitReject">确认驳回</el-button>
      </template>
    </el-dialog>

    <!-- 违规下架 -->
    <el-dialog v-model="offShelfVisible" title="违规下架信息" width="500px" :close-on-click-modal="false" destroy-on-close>
      <div v-if="actionTarget" class="action-target">
        <span class="type-badge" :class="actionTarget.postType === 'LOST' ? 'type-badge--lost' : 'type-badge--found'">{{ actionTarget.postTypeLabel }}</span>
        <strong>{{ actionTarget.title }}</strong>
      </div>
      <div class="dialog-tip dialog-tip--warn">
        <el-icon><Warning /></el-icon>
        <span>
          下架后信息将不再公示并通知发布者。若信息处于“交接中”，已通过的认领申请会同步取消并通知申请人；待审核的认领申请自动关闭。
        </span>
      </div>
      <el-form label-position="top" class="dialog-form" @submit.prevent="submitOffShelf">
        <el-form-item label="下架原因（选填，默认“违反平台信息发布规范”）">
          <el-input v-model="offShelfRemark" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="例如：包含不实信息或涉及违规内容" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="offShelfVisible = false">取消</el-button>
        <el-button type="danger" :loading="acting" @click="submitOffShelf">确认下架</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { InfoFilled, Picture, Search, Warning } from '@element-plus/icons-vue'
import { adminApi, categoryApi } from '@/api'
import StatusBadge from '@/components/StatusBadge.vue'
import { POST_STATUS, POST_TYPES } from '@/constants'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const pendingCount = ref(0)
const categories = ref([])
const query = reactive({ keyword: '', status: '', postType: '', categoryId: null, page: 1, size: 10 })

const detailVisible = ref(false)
const detailPost = ref(null)

const rejectVisible = ref(false)
const offShelfVisible = ref(false)
const rejectRemark = ref('')
const offShelfRemark = ref('')
const actionTarget = ref(null)
const acting = ref(false)
const brokenImages = reactive(new Set())

const detailImages = computed(() =>
  (detailPost.value?.images || []).filter((img) => img.imageUrl && !brokenImages.has(img.imageUrl))
)

function markBroken(url) {
  if (url) brokenImages.add(url)
}

async function loadCategories() {
  try {
    const data = await adminApi.categories({ page: 1, size: 100 })
    categories.value = data.records || []
  } catch {
    categories.value = []
  }
}

async function loadList() {
  loading.value = true
  try {
    const data = await adminApi.posts({
      keyword: query.keyword.trim() || undefined,
      status: query.status || undefined,
      postType: query.postType || undefined,
      categoryId: query.categoryId || undefined,
      page: query.page,
      size: query.size
    })
    list.value = data.records || []
    total.value = data.total || 0
    if (query.page > 1 && list.value.length === 0 && total.value > 0) {
      query.page = Math.max(1, Math.ceil(total.value / query.size))
      await loadList()
    }
    loadPendingCount()
  } catch {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

async function loadPendingCount() {
  try {
    const data = await adminApi.posts({ status: 'PENDING_REVIEW', page: 1, size: 1 })
    pendingCount.value = data.total || 0
  } catch {
    pendingCount.value = 0
  }
}

function showPending() {
  query.keyword = ''
  query.status = 'PENDING_REVIEW'
  query.postType = ''
  query.categoryId = null
  query.page = 1
  loadList()
}

function search() {
  query.page = 1
  loadList()
}

function resetQuery() {
  query.keyword = ''
  query.status = ''
  query.postType = ''
  query.categoryId = null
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

function openDetail(row) {
  detailPost.value = row
  detailVisible.value = true
}

function openReject(row) {
  actionTarget.value = row
  rejectRemark.value = ''
  rejectVisible.value = true
}

function openOffShelf(row) {
  actionTarget.value = row
  offShelfRemark.value = ''
  offShelfVisible.value = true
}

async function approvePost(row) {
  try {
    await ElMessageBox.confirm(`通过审核后，《${row.title}》将立即在信息大厅公示。确认信息内容合规并审核通过吗？`, '审核通过', {
      confirmButtonText: '确认通过',
      cancelButtonText: '再看看',
      type: 'info'
    })
  } catch {
    return
  }
  try {
    await adminApi.reviewPost(row.id, { approved: true })
    ElMessage.success('审核通过，信息已公示，并已通知发布者')
    await loadList()
  } catch {
    await loadList()
  }
}

async function submitReject() {
  if (acting.value || !actionTarget.value) return
  const remark = rejectRemark.value.trim()
  if (!remark) {
    ElMessage.warning('驳回信息时请填写驳回原因')
    return
  }
  acting.value = true
  try {
    await adminApi.reviewPost(actionTarget.value.id, { approved: false, auditRemark: remark })
    ElMessage.success('已驳回信息并通知发布者')
    rejectVisible.value = false
    await loadList()
  } catch {
    // 拦截器已提示
  } finally {
    acting.value = false
  }
}

async function submitOffShelf() {
  if (acting.value || !actionTarget.value) return
  acting.value = true
  try {
    await adminApi.offShelfPost(actionTarget.value.id, { auditRemark: offShelfRemark.value.trim() || undefined })
    ElMessage.success('信息已违规下架，相关认领申请与发布者已收到通知')
    offShelfVisible.value = false
    await loadList()
  } catch {
    await loadList()
  } finally {
    acting.value = false
  }
}

async function deletePost(row) {
  try {
    await ElMessageBox.confirm(`确定删除《${row.title}》吗？该信息暂无认领申请，删除后不可恢复。`, '删除信息', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await adminApi.deletePost(row.id)
    ElMessage.success('信息已删除')
    await loadList()
  } catch {
    await loadList()
  }
}

onMounted(() => {
  loadCategories()
  loadList()
})
</script>

<style scoped>
.pending-banner {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 11px 15px;
  border: 1px solid #f0d7a8;
  border-radius: 13px;
  background: #fff8eb;
  color: #8f5607;
  font-size: 13px;
}

.pending-banner .el-button {
  margin-left: auto;
}

.post-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.post-cell__cover {
  flex-shrink: 0;
  width: 62px;
  height: 46px;
  overflow: hidden;
  border-radius: 9px;
  background: #e8f5f2;
  cursor: pointer;
}

.post-cell__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.post-cell__noimg {
  width: 100%;
  height: 100%;
  display: grid;
  place-items: center;
  color: #8aa3b8;
  font-size: 22px;
  background: linear-gradient(140deg, #e8f3f2 0%, #edf2fa 100%);
}

.post-cell__info {
  flex: 1;
  min-width: 0;
}

.post-cell__title-line {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  flex-wrap: wrap;
}

.post-cell__title-line .type-badge {
  flex-shrink: 0;
  margin-top: 1px;
}

.cell-ellipsis {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.post-cell__title {
  cursor: pointer;
}

.post-cell__title:hover {
  color: var(--primary);
}

.audit-remark {
  max-width: 96px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #b4404a;
}

.post-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px 10px;
}

.detail-dialog__top {
  display: flex;
  gap: 16px;
}

.detail-dialog__cover {
  flex-shrink: 0;
  width: 220px;
  height: 168px;
  overflow: hidden;
  border-radius: 14px;
  background: #e8f5f2;
}

.detail-dialog__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.detail-dialog__noimg {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #7f99ae;
  font-size: 12.5px;
  background: linear-gradient(140deg, #e8f3f2 0%, #edf2fa 100%);
}

.detail-dialog__info {
  min-width: 0;
  flex: 1;
}

.detail-dialog__badges {
  display: flex;
  gap: 6px;
  align-items: center;
  flex-wrap: wrap;
  margin-bottom: 6px;
}

.detail-dialog__info h3 {
  font-size: 17px;
  line-height: 1.45;
  color: var(--ink-900);
  margin-bottom: 9px;
}

.detail-dialog__rows {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 5px 14px;
}

.detail-dialog__rows div {
  display: flex;
  flex-direction: column;
  line-height: 1.5;
}

.detail-dialog__rows span {
  font-size: 11px;
  color: var(--ink-400);
}

.detail-dialog__rows b {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink-800);
}

.detail-dialog__desc {
  margin-top: 16px;
  padding: 13px 15px;
  border-radius: 13px;
  background: var(--surface-soft);
  border: 1px solid var(--line);
}

.detail-dialog__desc h4 {
  margin-bottom: 6px;
  font-size: 12.5px;
  font-weight: 700;
  color: var(--ink-600);
}

.detail-dialog__desc p {
  font-size: 13.5px;
  line-height: 1.85;
  color: var(--ink-700);
  white-space: pre-wrap;
}

.detail-dialog__remark {
  margin-top: 12px;
  padding: 11px 14px;
  border-radius: 11px;
  background: #fff6f6;
  border-left: 3px solid #e37780;
}

.detail-dialog__remark strong {
  display: block;
  font-size: 12px;
  color: #a52a35;
  margin-bottom: 3px;
}

.detail-dialog__remark p {
  font-size: 12.5px;
  color: var(--ink-700);
  line-height: 1.7;
}

.detail-dialog__images {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.detail-dialog__images img {
  width: 86px;
  height: 64px;
  object-fit: cover;
  border-radius: 9px;
  border: 1px solid var(--line);
}

.action-target {
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 11px 13px;
  margin-bottom: 12px;
  border-radius: 11px;
  background: var(--surface-soft);
  border: 1px solid var(--line);
  font-size: 13.5px;
  color: var(--ink-900);
}

.dialog-tip--warn {
  background: #fff6f6;
  color: #9a2b35;
}

@media (max-width: 640px) {
  .detail-dialog__top {
    flex-direction: column;
  }

  .detail-dialog__cover {
    width: 100%;
    height: 180px;
  }

  .detail-dialog__rows {
    grid-template-columns: 1fr;
  }
}
</style>
