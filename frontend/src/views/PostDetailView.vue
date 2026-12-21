<template>
  <div class="detail-page">
    <div class="container detail-container page-shell">
      <div class="breadcrumb">
        <router-link :to="{ name: 'posts' }">信息大厅</router-link>
        <el-icon><ArrowRight /></el-icon>
        <span>信息详情</span>
      </div>

      <div v-if="loading" class="card detail-skeleton"><el-skeleton :rows="9" animated /></div>

      <div v-else-if="error || !post" class="card empty-state">
        <div class="empty-state__icon"><el-icon><Warning /></el-icon></div>
        <h3>信息不存在或已下架</h3>
        <p>{{ error || '该信息可能尚未通过审核、已被下架或已删除，请返回信息大厅浏览其他内容。' }}</p>
        <el-button type="primary" @click="router.push({ name: 'posts' })">返回信息大厅</el-button>
      </div>

      <template v-else>
        <div class="detail-head">
          <div class="detail-badges">
            <span class="type-badge detail-type" :class="post.postType === 'LOST' ? 'type-badge--lost' : 'type-badge--found'">
              {{ post.postTypeLabel }}
            </span>
            <StatusBadge :status="post.status" />
          </div>
          <h1>{{ post.title }}</h1>
          <div class="detail-head__meta">
            <span><el-icon><Clock /></el-icon>发布于 {{ formatDateTime(post.createdAt) }}</span>
            <span><el-icon><View /></el-icon>{{ post.viewCount || 0 }} 次浏览</span>
            <span><el-icon><ChatDotRound /></el-icon>{{ post.claimCount || 0 }} 条认领申请</span>
          </div>
        </div>

        <div class="detail-layout">
          <div class="detail-main">
            <!-- 图片与描述 -->
            <section class="card gallery-card">
              <div class="gallery">
                <div class="gallery__main">
                  <img v-if="activeImage" :src="activeImage" :alt="post.title" @error="onImageError" />
                  <div v-else class="gallery__placeholder">
                    <el-icon><Picture /></el-icon>
                    <strong>发布者暂未上传图片</strong>
                    <span>可提醒发布者在“我的发布”中编辑并补充真实图片</span>
                  </div>
                  <span class="gallery__type">{{ post.postType === 'LOST' ? '寻物启事' : '失物招领' }}</span>
                </div>
                <div v-if="imageList.length > 1" class="gallery__thumbs">
                  <button
                    v-for="(img, index) in imageList"
                    :key="img.id || index"
                    type="button"
                    class="gallery__thumb"
                    :class="{ active: index === activeIndex }"
                    @click="activeIndex = index"
                  >
                    <img :src="img.imageUrl" :alt="`${post.title} 图片 ${index + 1}`" />
                  </button>
                </div>
              </div>

              <div class="desc-block">
                <h2>{{ post.postType === 'LOST' ? '丢失经过与物品描述' : '拾获经过与物品描述' }}</h2>
                <p class="desc-block__text">{{ post.description }}</p>
              </div>

              <div class="fact-grid">
                <div class="fact-item">
                  <span class="fact-item__icon"><el-icon><Collection /></el-icon></span>
                  <div><small>物品分类</small><strong>{{ post.categoryName }}</strong></div>
                </div>
                <div class="fact-item">
                  <span class="fact-item__icon"><el-icon><Location /></el-icon></span>
                  <div><small>校园地点</small><strong>{{ post.locationName }}<em v-if="post.locationArea"> · {{ post.locationArea }}</em></strong></div>
                </div>
                <div class="fact-item">
                  <span class="fact-item__icon fact-item__icon--amber"><el-icon><Clock /></el-icon></span>
                  <div><small>{{ post.postType === 'LOST' ? '丢失时间' : '拾获时间' }}</small><strong>{{ formatDateTime(post.eventTime) }}</strong></div>
                </div>
                <div class="fact-item">
                  <span class="fact-item__icon fact-item__icon--green"><el-icon><CircleCheck /></el-icon></span>
                  <div><small>当前状态</small><strong>{{ post.statusLabel }}</strong></div>
                </div>
              </div>

              <div v-if="post.placeDetail" class="place-detail">
                <el-icon><Location /></el-icon>
                <div>
                  <small>具体位置补充</small>
                  <strong>{{ post.placeDetail }}</strong>
                </div>
              </div>

              <div v-if="statusNotice" class="status-notice" :class="`status-notice--${post.status.toLowerCase()}`">
                <el-icon><InfoFilled /></el-icon>
                <span>{{ statusNotice }}</span>
              </div>
            </section>
          </div>

          <!-- 侧边操作 -->
          <aside class="detail-aside">
            <section class="card action-card">
              <div class="action-card__label">{{ post.postType === 'LOST' ? '我捡到了这件物品' : '这是我丢失的物品' }}</div>
              <template v-if="isOwner">
                <div class="owner-box">
                  <span class="owner-box__avatar">{{ publisherInitial }}</span>
                  <div>
                    <strong>这是你发布的信息</strong>
                    <small>当前状态：{{ post.statusLabel }}</small>
                  </div>
                </div>
                <p class="action-card__tip">
                  {{ post.status === 'PUBLISHED' ? '你可以在“我的发布”中下架信息，或在“认领中心 - 我收到的”中审核认领申请。' : '你可以在“我的发布”中查看或管理这条信息。' }}
                </p>
                <router-link :to="{ name: 'myPosts' }">
                  <el-button type="primary" size="large" style="width: 100%">前往我的发布</el-button>
                </router-link>
                <router-link v-if="post.claimCount > 0" :to="{ name: 'claims', query: { partyRole: 'PUBLISHER', postId: String(post.id) } }">
                  <el-button size="large" style="width: 100%; margin: 10px 0 0">查看认领申请（{{ post.claimCount }}）</el-button>
                </router-link>
              </template>
              <template v-else>
                <p class="action-card__tip">
                  请先核对物品特征是否与你遗失/拾获的物品一致，再提交认领申请并填写归属证明。
                </p>
                <el-button
                  type="primary"
                  size="large"
                  style="width: 100%"
                  :disabled="post.status !== 'PUBLISHED'"
                  @click="openClaimDialog"
                >
                  <el-icon style="margin-right: 5px"><EditPen /></el-icon>
                  {{ post.status === 'PUBLISHED' ? '提交认领申请' : post.status === 'RESERVED' ? '物品交接中' : post.status === 'COMPLETED' ? '已完成认领' : '暂不可认领' }}
                </el-button>
                <p class="action-card__secure"><el-icon><Lock /></el-icon> 认领证明仅发布者与管理员可见</p>
              </template>
            </section>

            <section class="card publisher-card">
              <span class="publisher-card__title">{{ post.postType === 'LOST' ? '失主' : '拾获者' }}</span>
              <div class="publisher-card__user">
                <span class="publisher-card__avatar">{{ publisherInitial }}</span>
                <div>
                  <strong>{{ post.publisherRealName || post.publisherUsername }}</strong>
                  <small>@{{ post.publisherUsername }}</small>
                </div>
              </div>
              <div class="publisher-card__line"><span>发布地点</span><b>{{ post.locationName }}</b></div>
              <div class="publisher-card__line"><span>发布时间</span><b>{{ formatDateTime(post.createdAt) }}</b></div>
              <div class="publisher-card__line"><span>联系方式</span><b>提交认领后由发布者联系</b></div>
            </section>

            <section class="card tips-card">
              <h3><el-icon><InfoFilled /></el-icon> 安全交接提示</h3>
              <ul>
                <li>建议在图书馆、食堂、教学楼值班室等公共场所交接物品。</li>
                <li>认领通过后请及时通过申请中填写的联系电话与对方约定交接时间。</li>
                <li>交接完成后由发布者点击“确认已归还”，流程即正式完成。</li>
              </ul>
            </section>
          </aside>
        </div>
      </template>
    </div>

    <!-- 认领申请对话框 -->
    <el-dialog v-model="claimVisible" title="提交认领申请" width="540px" :close-on-click-modal="false" destroy-on-close>
      <div class="claim-post">
        <span class="type-badge" :class="post?.postType === 'LOST' ? 'type-badge--lost' : 'type-badge--found'">{{ post?.postTypeLabel }}</span>
        <strong>{{ post?.title }}</strong>
      </div>
      <el-form ref="claimFormRef" :model="claimForm" :rules="claimRules" label-position="top" class="claim-form" @submit.prevent="submitClaim">
        <el-form-item label="物品归属证明 / 特征描述" prop="proofDescription">
          <el-input
            v-model="claimForm.proofDescription"
            type="textarea"
            :rows="5"
            maxlength="1000"
            show-word-limit
            placeholder="请详细描述只有物主才知道的细节，例如物品颜色、磨损、内部物品、丢失/拾获经过等，至少 10 个字符"
          />
        </el-form-item>
        <el-form-item label="联系电话" prop="contactPhone">
          <el-input v-model="claimForm.contactPhone" size="large" maxlength="11" placeholder="用于发布者审核通过后与你联系" :prefix-icon="Phone" />
        </el-form-item>
        <div class="dialog-tip">
          <el-icon><Lock /></el-icon>
          <span>归属证明仅对该信息的发布者与管理员可见。请如实填写，发布者将据此审核你的认领申请。</span>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="claimVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitClaim">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowRight,
  ChatDotRound,
  CircleCheck,
  Clock,
  Collection,
  EditPen,
  InfoFilled,
  Location,
  Lock,
  Phone,
  Picture,
  View,
  Warning
} from '@element-plus/icons-vue'
import { claimApi, postApi } from '@/api'
import StatusBadge from '@/components/StatusBadge.vue'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const loading = ref(true)
const error = ref('')
const post = ref(null)
const activeIndex = ref(0)
const imageFailed = ref(false)

const claimVisible = ref(false)
const submitting = ref(false)
const claimFormRef = ref()
const claimForm = reactive({ proofDescription: '', contactPhone: auth.user?.phone || '' })

const claimRules = {
  proofDescription: [
    { required: true, message: '请填写物品归属证明', trigger: 'blur' },
    { min: 10, max: 1000, message: '归属证明需为 10-1000 个字符', trigger: 'blur' }
  ],
  contactPhone: [
    { required: true, message: '请填写联系电话', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ]
}

const isOwner = computed(() => Boolean(auth.user && post.value && auth.user.id === post.value.publisherId))
const publisherInitial = computed(() => (post.value?.publisherRealName || post.value?.publisherUsername || '同').slice(0, 1))

const imageList = computed(() => {
  if (!post.value) return []
  if (post.value.images && post.value.images.length) return post.value.images
  return post.value.coverImage ? [{ id: 'cover', imageUrl: post.value.coverImage }] : []
})

const activeImage = computed(() => {
  if (imageFailed.value) return ''
  if (imageList.value.length === 0) return ''
  return imageList.value[activeIndex.value]?.imageUrl || imageList.value[0].imageUrl || ''
})

const statusNotice = computed(() => {
  if (!post.value) return ''
  if (post.value.status === 'PUBLISHED') return ''
  if (post.value.status === 'RESERVED') return '该物品已有同学认领通过，目前正在交接中，暂不接受新的认领申请。'
  if (post.value.status === 'COMPLETED') return '该物品已完成认领归还，感谢每一位参与传递善意的同学。'
  return ''
})

function onImageError() {
  imageFailed.value = true
}

async function loadPost() {
  loading.value = true
  error.value = ''
  imageFailed.value = false
  activeIndex.value = 0
  try {
    post.value = await postApi.detail(route.params.postId)
  } catch (e) {
    post.value = null
    error.value = e.message || '信息加载失败'
  } finally {
    loading.value = false
  }
}

function openClaimDialog() {
  if (!auth.isLoggedIn) {
    ElMessage.info('请先登录后再提交认领申请')
    router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  if (isOwner.value || post.value?.status !== 'PUBLISHED') return
  claimForm.proofDescription = ''
  claimForm.contactPhone = auth.user?.phone || ''
  claimVisible.value = true
}

async function submitClaim() {
  if (submitting.value) return
  try {
    await claimFormRef.value.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    await claimApi.create({
      postId: post.value.id,
      proofDescription: claimForm.proofDescription.trim(),
      contactPhone: claimForm.contactPhone.trim()
    })
    ElMessage.success('认领申请已提交，请等待发布者审核')
    claimVisible.value = false
    router.push({ name: 'claims', query: { partyRole: 'CLAIMANT' } })
  } catch {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

onMounted(loadPost)
</script>

<style scoped>
.detail-page {
  min-height: 70vh;
  background:
    radial-gradient(600px 280px at 90% 0%, rgba(16, 149, 127, 0.06), transparent 65%),
    var(--bg);
}

.detail-container {
  max-width: 1120px;
}

.breadcrumb {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 16px;
  font-size: 13px;
  color: var(--ink-400);
}

.breadcrumb a {
  color: var(--ink-600);
  font-weight: 500;
}

.breadcrumb a:hover {
  color: var(--primary);
}

.breadcrumb span {
  color: var(--ink-800);
  font-weight: 600;
}

.detail-skeleton {
  padding: 28px;
}

.detail-head {
  margin-bottom: 18px;
}

.detail-badges {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.detail-type {
  height: 26px;
  padding: 0 11px;
  display: inline-flex;
  align-items: center;
  font-size: 12px;
  font-weight: 700;
  border-radius: 999px;
}

.detail-head h1 {
  font-size: 29px;
  line-height: 1.35;
  letter-spacing: -0.02em;
  color: var(--ink-900);
}

.detail-head__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 18px;
  margin-top: 10px;
  font-size: 12.5px;
  color: var(--ink-500);
}

.detail-head__meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.detail-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 330px;
  gap: 18px;
  align-items: start;
}

.detail-main {
  min-width: 0;
}

.gallery-card {
  padding: 22px 24px 24px;
  border-radius: 20px;
}

.gallery__main {
  position: relative;
  height: 360px;
  overflow: hidden;
  border-radius: 16px;
  background: linear-gradient(140deg, #e8f6f3, #eef4ff);
}

.gallery__main img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.gallery__placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #7f99ae;
  background:
    radial-gradient(360px 180px at 82% 12%, rgba(43, 195, 154, 0.2), transparent 70%),
    linear-gradient(140deg, #e8f3f2 0%, #edf2fa 100%);
}

.gallery__placeholder .el-icon {
  font-size: 52px;
  opacity: 0.75;
}

.gallery__placeholder strong {
  font-size: 15px;
  color: #5a7488;
}

.gallery__placeholder span {
  font-size: 12.5px;
  color: #8aa0b3;
}

.gallery__type {
  position: absolute;
  top: 14px;
  left: 14px;
  padding: 5px 12px;
  border-radius: 999px;
  background: rgba(9, 32, 38, 0.72);
  color: #fff;
  font-size: 12px;
  font-weight: 600;
  backdrop-filter: blur(4px);
}

.gallery__thumbs {
  display: flex;
  gap: 9px;
  margin-top: 12px;
  overflow-x: auto;
  padding-bottom: 2px;
}

.gallery__thumb {
  flex-shrink: 0;
  width: 76px;
  height: 56px;
  padding: 0;
  overflow: hidden;
  border: 2px solid transparent;
  border-radius: 10px;
  background: #f1f5fa;
  cursor: pointer;
  opacity: 0.72;
  transition: all 0.16s ease;
}

.gallery__thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.gallery__thumb.active,
.gallery__thumb:hover {
  border-color: #12937f;
  opacity: 1;
}

.desc-block {
  margin-top: 22px;
}

.desc-block h2 {
  font-size: 17px;
  font-weight: 700;
  color: var(--ink-900);
}

.desc-block__text {
  margin-top: 10px;
  font-size: 14.5px;
  line-height: 2;
  color: var(--ink-700);
  white-space: pre-wrap;
  word-break: break-word;
}

.fact-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin-top: 22px;
}

.fact-item {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 13px 14px;
  border-radius: 14px;
  background: var(--surface-soft);
  border: 1px solid var(--line);
}

.fact-item__icon {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: 11px;
  background: var(--primary-soft);
  color: var(--primary);
  font-size: 17px;
}

.fact-item__icon--amber {
  background: var(--accent-soft);
  color: #c47a08;
}

.fact-item__icon--green {
  background: #e8f7f3;
  color: #0f8f7a;
}

.fact-item div {
  display: flex;
  flex-direction: column;
  line-height: 1.45;
  min-width: 0;
}

.fact-item small {
  font-size: 11.5px;
  color: var(--ink-400);
}

.fact-item strong {
  font-size: 13px;
  font-weight: 700;
  color: var(--ink-800);
  overflow: hidden;
  text-overflow: ellipsis;
}

.fact-item strong em {
  font-style: normal;
  font-weight: 500;
  color: var(--ink-500);
}

.place-detail {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 12px;
  padding: 13px 15px;
  border-radius: 14px;
  background: #f7fbfa;
  border: 1px dashed #bfe2da;
  color: #0e7d72;
}

.place-detail > .el-icon {
  font-size: 19px;
}

.place-detail div {
  display: flex;
  flex-direction: column;
  line-height: 1.5;
}

.place-detail small {
  font-size: 11.5px;
  color: var(--ink-500);
}

.place-detail strong {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--ink-800);
}

.status-notice {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-top: 14px;
  padding: 11px 13px;
  border-radius: 12px;
  background: var(--accent-soft);
  color: #925507;
  font-size: 13px;
  font-weight: 500;
}

.status-notice--completed {
  background: #e8f7f3;
  color: #0b6f65;
}

/* 侧边 */
.detail-aside {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.action-card {
  padding: 20px 20px 18px;
  border-radius: 18px;
}

.action-card__label {
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.04em;
  color: #0e7d72;
}

.owner-box {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 12px 0 10px;
  padding: 11px 12px;
  border-radius: 12px;
  background: var(--surface-soft);
}

.owner-box__avatar {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: linear-gradient(145deg, #35c7a2, #108f7d);
  color: #fff;
  font-weight: 700;
}

.owner-box div {
  display: flex;
  flex-direction: column;
  line-height: 1.45;
}

.owner-box strong {
  font-size: 13.5px;
  color: var(--ink-900);
}

.owner-box small {
  font-size: 12px;
  color: var(--ink-500);
}

.action-card__tip {
  margin: 10px 0 14px;
  font-size: 12.5px;
  line-height: 1.8;
  color: var(--ink-500);
}

.action-card__secure {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  margin-top: 10px;
  font-size: 11px;
  color: var(--ink-400);
}

.publisher-card {
  padding: 18px 20px;
  border-radius: 18px;
}

.publisher-card__title {
  font-size: 12px;
  font-weight: 700;
  color: var(--ink-500);
}

.publisher-card__user {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 11px 0 14px;
}

.publisher-card__avatar {
  display: grid;
  place-items: center;
  width: 42px;
  height: 42px;
  border-radius: 14px;
  background: linear-gradient(145deg, #35c7a2, #108f7d);
  color: #fff;
  font-size: 16px;
  font-weight: 700;
}

.publisher-card__user div {
  display: flex;
  flex-direction: column;
  line-height: 1.4;
}

.publisher-card__user strong {
  font-size: 14.5px;
  color: var(--ink-900);
}

.publisher-card__user small {
  font-size: 12px;
  color: var(--ink-400);
}

.publisher-card__line {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 7px 0;
  border-top: 1px dashed var(--line);
  font-size: 12px;
}

.publisher-card__line span {
  color: var(--ink-400);
  white-space: nowrap;
}

.publisher-card__line b {
  font-weight: 500;
  color: var(--ink-700);
  text-align: right;
}

.tips-card {
  padding: 18px 20px;
  background: linear-gradient(160deg, #fffaf0 0%, #fff 100%);
  border-color: #f5e7cb;
  box-shadow: none;
}

.tips-card h3 {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 10px;
  font-size: 13.5px;
  font-weight: 700;
  color: #9a5b05;
}

.tips-card ul {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.tips-card li {
  position: relative;
  padding-left: 13px;
  font-size: 12px;
  line-height: 1.75;
  color: var(--ink-600);
}

.tips-card li::before {
  content: '';
  position: absolute;
  left: 0;
  top: 8px;
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: #e3a63a;
}

/* 对话框 */
.claim-post {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 14px;
  margin-bottom: 16px;
  border-radius: 12px;
  background: var(--surface-soft);
  border: 1px solid var(--line);
  font-size: 14px;
  color: var(--ink-900);
}

.claim-post .type-badge {
  flex-shrink: 0;
}

.claim-form :deep(.el-form-item) {
  margin-bottom: 16px;
}

@media (max-width: 940px) {
  .detail-layout {
    grid-template-columns: 1fr;
  }

  .detail-aside {
    display: grid;
    grid-template-columns: 1fr 1fr;
    align-items: start;
  }

  .action-card {
    grid-column: 1 / 3;
  }
}

@media (max-width: 640px) {
  .detail-head h1 {
    font-size: 23px;
  }

  .gallery-card {
    padding: 16px;
  }

  .gallery__main {
    height: 250px;
  }

  .fact-grid {
    grid-template-columns: 1fr;
  }

  .detail-aside {
    grid-template-columns: 1fr;
  }

  .action-card {
    grid-column: auto;
  }
}
</style>
