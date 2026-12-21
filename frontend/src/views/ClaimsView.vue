<template>
  <div class="claims-page">
    <div class="container page-shell">
      <div class="page-head">
        <div>
          <span class="section-heading__eyebrow">CLAIM CENTER</span>
          <h1>认领中心</h1>
          <p>在这里跟踪你发起的认领申请，或审核其他同学对你发布信息的认领申请，并确认物品归还。</p>
        </div>
        <router-link to="/posts">
          <el-button size="large"><el-icon style="margin-right: 5px"><Search /></el-icon>去信息大厅看看</el-button>
        </router-link>
      </div>

      <div class="claims-toolbar card">
        <div class="role-tabs">
          <button type="button" class="role-tab" :class="{ active: role === 'CLAIMANT' }" @click="switchRole('CLAIMANT')">
            <el-icon><User /></el-icon>我发起的认领
          </button>
          <button type="button" class="role-tab" :class="{ active: role === 'PUBLISHER' }" @click="switchRole('PUBLISHER')">
            <el-icon><Tickets /></el-icon>我收到的申请
          </button>
        </div>
        <div class="claims-search">
          <el-input
            v-model="keywordInput"
            placeholder="搜索申请编号 / 信息标题 / 姓名"
            clearable
            :prefix-icon="Search"
            @keyup.enter="searchClaims"
            @clear="searchClaims"
          />
          <el-button type="primary" plain @click="searchClaims">搜索</el-button>
        </div>
      </div>

      <div v-if="postId" class="post-filter card">
        <span><el-icon><InfoFilled /></el-icon>当前仅显示指定信息的认领申请（信息 ID：{{ postId }}）</span>
        <button type="button" @click="clearPostFilter">查看全部申请</button>
      </div>

      <div class="status-pills">
        <button
          v-for="tab in statusTabs"
          :key="tab.value"
          type="button"
          class="status-pill"
          :class="{ active: status === tab.value }"
          @click="changeStatus(tab.value)"
        >
          {{ tab.label }}
        </button>
      </div>

      <div v-if="loading" class="claims-list">
        <div v-for="n in 2" :key="n" class="card claim-skeleton"><el-skeleton :rows="6" animated /></div>
      </div>

      <div v-else-if="claims.length === 0" class="card empty-state">
        <div class="empty-state__icon"><el-icon><Tickets /></el-icon></div>
        <h3>{{ emptyTitle }}</h3>
        <p>{{ emptyDesc }}</p>
        <router-link v-if="role === 'CLAIMANT'" :to="{ name: 'posts' }"><el-button type="primary">去信息大厅寻找</el-button></router-link>
        <router-link v-else :to="{ name: 'myPosts' }"><el-button type="primary">查看我的发布</el-button></router-link>
      </div>

      <template v-else>
        <div class="claims-list">
          <article v-for="claim in claims" :key="claim.id" class="claim-card card">
            <header class="claim-card__head">
              <div class="claim-card__meta">
                <span>申请编号 <b class="mono">{{ claim.claimNo }}</b></span>
                <i></i>
                <span>申请时间 {{ formatDateTime(claim.createdAt) }}</span>
              </div>
              <StatusBadge :status="claim.status" kind="claim" />
            </header>

            <div class="claim-card__body">
              <div class="claim-post" :class="{ 'is-clickable': canViewPost(claim) }" @click="viewPost(claim)">
                <div class="claim-post__cover">
                  <img v-if="claim.postCoverImage && !brokenCovers.has(claim.postCoverImage)" :src="claim.postCoverImage" :alt="claim.postTitle" @error="markBroken(claim.postCoverImage)" />
                  <div v-else class="claim-post__noimg"><el-icon><Picture /></el-icon></div>
                </div>
                <div class="claim-post__info">
                  <div class="claim-post__badges">
                    <span class="type-badge" :class="claim.postType === 'LOST' ? 'type-badge--lost' : 'type-badge--found'">{{ claim.postTypeLabel }}</span>
                    <StatusBadge v-if="claim.postStatus" :status="claim.postStatus" />
                  </div>
                  <h3>{{ claim.postTitle }}</h3>
                  <p><el-icon><Location /></el-icon>{{ claim.categoryName }} · {{ claim.locationName }}<template v-if="claim.placeDetail"> · {{ claim.placeDetail }}</template></p>
                  <p><el-icon><Clock /></el-icon>发生时间：{{ formatDateTime(claim.eventTime) }}</p>
                </div>
              </div>

              <div class="claim-parties">
                <div class="party">
                  <span class="party__role">申请人</span>
                  <span class="party__avatar">{{ (claim.claimantRealName || '同').slice(0, 1) }}</span>
                  <div class="party__info">
                    <strong>{{ claim.claimantRealName }} <small>@{{ claim.claimantUsername }}</small></strong>
                    <span><el-icon><Phone /></el-icon>{{ claim.contactPhone }}</span>
                  </div>
                </div>
                <div class="party-arrow"><el-icon><Right /></el-icon></div>
                <div class="party">
                  <span class="party__role party__role--publisher">发布者</span>
                  <span class="party__avatar party__avatar--publisher">{{ (claim.publisherRealName || '同').slice(0, 1) }}</span>
                  <div class="party__info">
                    <strong>{{ claim.publisherRealName }} <small>@{{ claim.publisherUsername }}</small></strong>
                    <span>{{ claim.postType === 'LOST' ? '失主' : '拾获者' }}</span>
                  </div>
                </div>
              </div>

              <div class="proof-box">
                <div class="proof-box__title"><el-icon><Document /></el-icon>物品归属证明</div>
                <p>{{ claim.proofDescription }}</p>
              </div>

              <div v-if="claim.reviewRemark" class="remark-box" :class="{ 'is-reject': claim.status === 'REJECTED' || claim.status === 'CANCELLED', 'is-approve': claim.status === 'APPROVED' || claim.status === 'COMPLETED' }">
                <strong>{{ remarkTitle(claim) }}</strong>
                <p>{{ claim.reviewRemark }}</p>
              </div>

              <div v-if="claim.handoverRemark || claim.handoverTime" class="remark-box is-approve">
                <strong>交接完成信息</strong>
                <p v-if="claim.handoverRemark">{{ claim.handoverRemark }}</p>
                <span class="remark-box__time">确认归还时间：{{ formatDateTime(claim.handoverTime) }}</span>
              </div>
            </div>

            <footer class="claim-card__foot">
              <div class="claim-dates">
                <span v-if="claim.reviewedAt">审核于 {{ formatDateTime(claim.reviewedAt) }}</span>
                <span v-if="claim.cancelledAt">撤销于 {{ formatDateTime(claim.cancelledAt) }}</span>
                <span v-if="claim.status === 'APPROVED'">请双方联系并线下交接，完成后由发布者确认归还</span>
                <span v-if="claim.status === 'PENDING' && role === 'PUBLISHER'">请核对归属证明后选择通过或驳回</span>
                <span v-if="claim.status === 'PENDING' && role === 'CLAIMANT'">等待发布者审核，请保持电话畅通</span>
              </div>
              <div class="claim-actions">
                <el-button v-if="canViewPost(claim)" size="default" @click="viewPost(claim)">查看信息</el-button>
                <template v-if="role === 'PUBLISHER' && claim.status === 'PENDING'">
                  <el-button type="danger" plain @click="openAction(claim, 'reject')">驳回申请</el-button>
                  <el-button type="primary" @click="openAction(claim, 'approve')">通过申请</el-button>
                </template>
                <el-button v-if="role === 'PUBLISHER' && claim.status === 'APPROVED'" type="primary" @click="openAction(claim, 'complete')">
                  <el-icon style="margin-right: 4px"><CircleCheck /></el-icon>确认已归还
                </el-button>
                <el-button v-if="role === 'CLAIMANT' && ['PENDING', 'APPROVED'].includes(claim.status)" @click="cancelClaim(claim)">
                  撤销申请
                </el-button>
              </div>
            </footer>
          </article>
        </div>

        <div class="claims-pager">
          <el-pagination
            background
            layout="total, prev, pager, next"
            :total="total"
            :page-size="size"
            :current-page="page"
            @current-change="changePage"
          />
        </div>
      </template>
    </div>

    <!-- 审核 / 确认归还对话框 -->
    <el-dialog v-model="actionVisible" :title="actionTitle" width="520px" :close-on-click-modal="false" destroy-on-close>
      <div v-if="actionClaim" class="action-target">
        <span class="type-badge" :class="actionClaim.postType === 'LOST' ? 'type-badge--lost' : 'type-badge--found'">{{ actionClaim.postTypeLabel }}</span>
        <strong>{{ actionClaim.postTitle }}</strong>
      </div>
      <div class="action-note" :class="actionNoteTone">
        <el-icon><InfoFilled /></el-icon>
        <span>{{ actionNote }}</span>
      </div>
      <el-form label-position="top" class="action-form" @submit.prevent="submitAction">
        <el-form-item :label="actionRemarkLabel">
          <el-input
            v-model="actionRemark"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            :placeholder="actionPlaceholder"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="actionVisible = false">取消</el-button>
        <el-button :type="actionMode === 'reject' ? 'danger' : 'primary'" :loading="actionLoading" @click="submitAction">
          {{ actionConfirmText }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  CircleCheck,
  Clock,
  Document,
  InfoFilled,
  Location,
  Phone,
  Picture,
  Right,
  Search,
  Tickets,
  User
} from '@element-plus/icons-vue'
import { claimApi } from '@/api'
import StatusBadge from '@/components/StatusBadge.vue'
import { useNotificationStore } from '@/stores/notification'
import { formatDateTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const notificationStore = useNotificationStore()

const role = ref('CLAIMANT')
const postId = ref(null)
const loading = ref(true)
const claims = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(5)
const status = ref('')
const keyword = ref('')
const keywordInput = ref('')

const statusTabs = [
  { value: '', label: '全部状态' },
  { value: 'PENDING', label: '待审核' },
  { value: 'APPROVED', label: '待交接' },
  { value: 'COMPLETED', label: '已完成' },
  { value: 'REJECTED', label: '已驳回' },
  { value: 'CANCELLED', label: '已撤销' }
]

const actionVisible = ref(false)
const actionLoading = ref(false)
const actionMode = ref('approve')
const actionClaim = ref(null)
const actionRemark = ref('')

const emptyTitle = computed(() => {
  if (status.value || keyword.value) return '没有符合条件的认领申请'
  return role.value === 'CLAIMANT' ? '你还没有发起过认领申请' : '还没有收到认领申请'
})
const emptyDesc = computed(() => {
  if (status.value || keyword.value) return '可以尝试切换状态筛选或清空搜索关键词。'
  return role.value === 'CLAIMANT'
    ? '在信息大厅找到与你丢失或拾获物品相关的信息，进入详情页即可提交认领申请及归属证明。'
    : '当其他同学对你发布的信息提交认领申请后，会显示在这里等待你审核。'
})

const actionTitle = computed(() => ({ approve: '通过认领申请', reject: '驳回认领申请', complete: '确认物品归还' }[actionMode.value] || '处理认领申请'))
const actionRemarkLabel = computed(() => ({
  approve: '审核备注（选填，将展示给申请人）',
  reject: '驳回原因（必填，将通知申请人）',
  complete: '交接备注（选填，将展示给申请人）'
}[actionMode.value]))
const actionPlaceholder = computed(() => ({
  approve: '例如：信息核对一致，请今天下午到图书馆一楼服务台交接',
  reject: '请说明驳回原因，例如：物品特征描述与发布信息不一致，请补充后重新申请',
  complete: '例如：已当面交接并确认物品无误'
}[actionMode.value]))
const actionConfirmText = computed(() => ({ approve: '确认通过', reject: '确认驳回', complete: '确认已归还' }[actionMode.value]))
const actionNote = computed(() => ({
  approve: '通过后，该信息将进入“交接中”，其余待审核的认领申请会自动驳回并通知申请人。请在线下与申请人约定交接时间与地点。',
  reject: '驳回后申请人会收到站内通知，信息仍保持公示状态，其他同学可继续提交认领申请。',
  complete: '确认后，认领申请与对应信息将变为“已完成”，流程正式结束且不可撤销。请确保物品已当面归还给申请人。'
}[actionMode.value]))
const actionNoteTone = computed(() => ({ approve: '', reject: 'is-warn', complete: 'is-success' }[actionMode.value]))

function canViewPost(claim) {
  return ['PUBLISHED', 'RESERVED', 'COMPLETED'].includes(claim.postStatus)
}

const brokenCovers = reactive(new Set())

function markBroken(url) {
  if (url) brokenCovers.add(url)
}

function remarkTitle(claim) {
  if (claim.status === 'REJECTED') return '驳回原因'
  if (claim.status === 'CANCELLED') return '撤销说明'
  return '审核备注'
}

async function loadClaims() {
  loading.value = true
  try {
    const data = await claimApi.list({
      partyRole: role.value,
      postId: postId.value || undefined,
      status: status.value || undefined,
      keyword: keyword.value || undefined,
      page: page.value,
      size: size.value
    })
    claims.value = data.records || []
    total.value = data.total || 0
    if (page.value > 1 && claims.value.length === 0 && total.value > 0) {
      page.value = Math.max(1, Math.ceil(total.value / size.value))
      await loadClaims()
    }
  } catch {
    claims.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function switchRole(nextRole) {
  if (role.value === nextRole && !postId.value) return
  router.replace({ name: 'claims', query: { partyRole: nextRole } })
}

function clearPostFilter() {
  router.replace({ name: 'claims', query: { partyRole: role.value } })
}

function changeStatus(value) {
  if (status.value === value) return
  status.value = value
  page.value = 1
  loadClaims()
}

function searchClaims() {
  keyword.value = keywordInput.value.trim()
  page.value = 1
  loadClaims()
}

function changePage(next) {
  page.value = next
  loadClaims()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

function viewPost(claim) {
  if (!canViewPost(claim)) return
  router.push({ name: 'postDetail', params: { postId: claim.postId } })
}

function openAction(claim, mode) {
  actionClaim.value = claim
  actionMode.value = mode
  actionRemark.value = ''
  actionVisible.value = true
}

async function submitAction() {
  if (actionLoading.value || !actionClaim.value) return
  const remark = actionRemark.value.trim()
  if (actionMode.value === 'reject' && !remark) {
    ElMessage.warning('驳回认领申请时请填写驳回原因')
    return
  }
  actionLoading.value = true
  try {
    const claimId = actionClaim.value.id
    if (actionMode.value === 'approve') {
      await claimApi.approve(claimId, { approved: true, reviewRemark: remark || undefined })
      ElMessage.success('已通过认领申请，信息进入交接中，其余待审核申请已自动关闭')
    } else if (actionMode.value === 'reject') {
      await claimApi.reject(claimId, { approved: false, reviewRemark: remark })
      ElMessage.success('已驳回认领申请，并通知申请人')
    } else {
      await claimApi.complete(claimId, { handoverRemark: remark || undefined })
      ElMessage.success('已确认物品归还，认领完成')
    }
    actionVisible.value = false
    await loadClaims()
    notificationStore.refresh()
  } catch {
    await loadClaims()
  } finally {
    actionLoading.value = false
  }
}

async function cancelClaim(claim) {
  const approved = claim.status === 'APPROVED'
  const text = approved
    ? '你已通过审核、正在交接中。撤销后信息会重新回到公示状态，发布者会收到通知。确认撤销认领申请吗？'
    : '撤销后发布者会收到通知，如仍需认领可重新提交申请。确认撤销吗？'
  try {
    await ElMessageBox.confirm(text, '撤销认领申请', {
      confirmButtonText: '确认撤销',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await claimApi.cancel(claim.id, {})
    ElMessage.success('认领申请已撤销')
    await loadClaims()
    notificationStore.refresh()
  } catch {
    await loadClaims()
  }
}

watch(
  () => [route.query.partyRole, route.query.postId],
  ([rawRole, rawPostId]) => {
    const nextRole = rawRole === 'PUBLISHER' ? 'PUBLISHER' : 'CLAIMANT'
    const nextPostId = rawPostId ? Number(rawPostId) || null : null
    if (nextRole !== role.value || nextPostId !== postId.value) {
      role.value = nextRole
      postId.value = nextPostId
      status.value = ''
      keyword.value = ''
      keywordInput.value = ''
      page.value = 1
    }
    loadClaims()
  },
  { immediate: true }
)
</script>

<style scoped>
.claims-page {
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

.claims-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 11px 14px;
  margin-bottom: 12px;
  border-radius: 16px;
  box-shadow: var(--shadow-xs);
}

.role-tabs {
  display: flex;
  gap: 5px;
  padding: 4px;
  border-radius: 12px;
  background: #f1f5f9;
}

.role-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 15px;
  border: none;
  border-radius: 9px;
  background: transparent;
  color: var(--ink-500);
  font-size: 13.5px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.18s ease;
}

.role-tab.active {
  background: #fff;
  color: #0e7d72;
  box-shadow: 0 3px 8px rgba(14, 30, 56, 0.08);
}

.claims-search {
  display: flex;
  gap: 8px;
}

.claims-search .el-input {
  width: 250px;
}

.post-filter {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
  padding: 10px 14px;
  margin-bottom: 12px;
  border-radius: 12px;
  background: #fffaf0;
  border-color: #f5e7cb;
  box-shadow: none;
  font-size: 12.5px;
  color: #8a5a12;
}

.post-filter span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.post-filter button {
  padding: 0;
  border: none;
  background: transparent;
  color: var(--primary);
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
}

.status-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 14px;
}

.status-pill {
  height: 31px;
  padding: 0 14px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: #fff;
  color: var(--ink-600);
  font-size: 12.5px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.16s ease;
}

.status-pill:hover {
  border-color: #9ad8cb;
  color: #0e7d72;
}

.status-pill.active {
  border-color: #12937f;
  background: #e8f7f3;
  color: #0b6f65;
  font-weight: 700;
}

.claims-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.claim-skeleton {
  padding: 24px;
}

.claim-card {
  overflow: hidden;
  border-radius: 18px;
  transition: box-shadow 0.2s ease, border-color 0.2s ease;
}

.claim-card:hover {
  border-color: #c5dce7;
  box-shadow: var(--shadow-md);
}

.claim-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 20px;
  background: #fafcff;
  border-bottom: 1px solid var(--line);
}

.claim-card__meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  font-size: 12px;
  color: var(--ink-500);
}

.claim-card__meta b {
  font-weight: 600;
  color: var(--ink-700);
}

.claim-card__meta i {
  width: 1px;
  height: 11px;
  background: var(--line-strong);
}

.claim-card__body {
  padding: 18px 20px 16px;
}

.claim-post {
  display: flex;
  gap: 14px;
  padding: 12px;
  border-radius: 14px;
  background: var(--surface-soft);
  border: 1px solid var(--line);
}

.claim-post.is-clickable {
  cursor: pointer;
}

.claim-post.is-clickable:hover {
  border-color: #9ad8cb;
}

.claim-post__cover {
  flex-shrink: 0;
  width: 116px;
  height: 88px;
  overflow: hidden;
  border-radius: 11px;
  background: #e8f5f2;
}

.claim-post__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.claim-post__noimg {
  width: 100%;
  height: 100%;
  display: grid;
  place-items: center;
  color: #8aa3b8;
  font-size: 30px;
  background: linear-gradient(140deg, #e8f3f2 0%, #edf2fa 100%);
}

.claim-post__info {
  min-width: 0;
}

.claim-post__badges {
  display: flex;
  align-items: center;
  gap: 5px;
  flex-wrap: wrap;
}

.claim-post__info h3 {
  margin: 5px 0 5px;
  font-size: 15px;
  font-weight: 700;
  line-height: 1.45;
  color: var(--ink-900);
}

.claim-post__info p {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-top: 3px;
  font-size: 12px;
  color: var(--ink-500);
  line-height: 1.6;
}

.claim-parties {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 14px;
  padding: 12px 14px;
  border-radius: 13px;
  border: 1px dashed var(--line-strong);
}

.party {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 9px;
  min-width: 0;
}

.party__role {
  flex-shrink: 0;
  padding: 2px 7px;
  border-radius: 6px;
  background: #e9f3ff;
  color: #1b5fc4;
  font-size: 10.5px;
  font-weight: 700;
}

.party__role--publisher {
  background: #e8f7f3;
  color: #0b6f65;
}

.party__avatar {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: linear-gradient(145deg, #5b9af5, #2466d8);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
}

.party__avatar--publisher {
  background: linear-gradient(145deg, #35c7a2, #108f7d);
}

.party__info {
  display: flex;
  flex-direction: column;
  min-width: 0;
  line-height: 1.45;
}

.party__info strong {
  font-size: 13px;
  font-weight: 700;
  color: var(--ink-800);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.party__info strong small {
  font-size: 11px;
  font-weight: 500;
  color: var(--ink-400);
}

.party__info span {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-size: 11.5px;
  color: var(--ink-500);
}

.party-arrow {
  flex-shrink: 0;
  color: var(--ink-300, #b6c3d4);
}

.proof-box {
  margin-top: 12px;
  padding: 12px 14px;
  border-radius: 13px;
  background: #f7fbfa;
  border: 1px solid #e0f0ec;
}

.proof-box__title {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-bottom: 5px;
  font-size: 12px;
  font-weight: 700;
  color: #0e7d72;
}

.proof-box p {
  font-size: 13px;
  line-height: 1.85;
  color: var(--ink-700);
  white-space: pre-wrap;
  word-break: break-word;
}

.remark-box {
  margin-top: 10px;
  padding: 10px 13px;
  border-radius: 11px;
  background: var(--surface-soft);
  border-left: 3px solid var(--line-strong);
}

.remark-box strong {
  display: block;
  margin-bottom: 2px;
  font-size: 12px;
  font-weight: 700;
  color: var(--ink-600);
}

.remark-box p {
  font-size: 12.5px;
  line-height: 1.75;
  color: var(--ink-700);
}

.remark-box__time {
  display: block;
  margin-top: 4px;
  font-size: 11.5px;
  color: var(--ink-400);
}

.remark-box.is-reject {
  background: #fff6f6;
  border-left-color: #e37780;
}

.remark-box.is-reject strong {
  color: #a52a35;
}

.remark-box.is-approve {
  background: #f3fbf9;
  border-left-color: #34b79c;
}

.remark-box.is-approve strong {
  color: #0b6f65;
}

.claim-card__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 12px 20px;
  border-top: 1px solid var(--line);
}

.claim-dates {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 14px;
  font-size: 12px;
  color: var(--ink-500);
}

.claim-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.claim-actions .el-button + .el-button {
  margin-left: 0;
}

.claims-pager {
  display: flex;
  justify-content: center;
  padding-top: 20px;
}

/* dialog */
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

.action-note {
  display: flex;
  gap: 7px;
  padding: 10px 12px;
  margin-bottom: 14px;
  border-radius: 11px;
  background: var(--primary-soft);
  color: var(--ink-700);
  font-size: 12.5px;
  line-height: 1.7;
}

.action-note.is-warn {
  background: #fff5f6;
  color: #9a2b35;
}

.action-note.is-success {
  background: #eefaf7;
  color: #0b6f65;
}

.action-note .el-icon {
  flex-shrink: 0;
  margin-top: 3px;
}

.action-form :deep(.el-form-item) {
  margin-bottom: 0;
}

@media (max-width: 760px) {
  .claim-parties {
    flex-direction: column;
    align-items: stretch;
  }

  .party-arrow {
    display: none;
  }

  .claim-post {
    flex-direction: column;
  }

  .claim-post__cover {
    width: 100%;
    height: 160px;
  }

  .claim-card__foot {
    align-items: flex-start;
    flex-direction: column;
  }
}

@media (max-width: 640px) {
  .page-head h1 {
    font-size: 24px;
  }

  .claims-search {
    width: 100%;
  }

  .claims-search .el-input {
    flex: 1;
    width: auto;
  }

  .claim-card__head,
  .claim-card__body,
  .claim-card__foot {
    padding-left: 14px;
    padding-right: 14px;
  }
}
</style>
