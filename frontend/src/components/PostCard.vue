<template>
  <article class="post-card card">
    <div class="post-card__media" :class="{ 'is-clickable': linkToDetail }" @click="openDetail">
      <img v-if="imageSrc" :src="imageSrc" :alt="post.title" loading="lazy" @error="onImageError" />
      <div v-else class="post-card__noimg">
        <el-icon><Picture /></el-icon>
        <span>发布者暂未上传图片</span>
      </div>
      <span class="type-badge post-card__type" :class="post.postType === 'LOST' ? 'type-badge--lost' : 'type-badge--found'">
        {{ post.postTypeLabel || POST_TYPE_MAP[post.postType]?.label }}
      </span>
      <StatusBadge v-if="showStatus" :status="post.status" class="post-card__status" />
    </div>
    <div class="post-card__body">
      <div class="post-card__meta">
        <span>{{ post.categoryName }}</span>
        <i></i>
        <span>{{ post.locationName }}</span>
      </div>
      <h3 :class="{ 'is-clickable': linkToDetail }" @click="openDetail">{{ post.title }}</h3>
      <p class="post-card__desc">{{ post.description }}</p>
      <div class="post-card__event">
        <el-icon><Clock /></el-icon>
        {{ post.postType === 'LOST' ? '丢失时间' : '拾获时间' }}：{{ formatDateTime(post.eventTime) }}
        <span v-if="post.placeDetail" class="post-card__place">· {{ post.placeDetail }}</span>
      </div>
      <div class="post-card__foot">
        <span class="post-card__publisher">
          <span class="post-card__avatar">{{ publisherInitial }}</span>
          {{ post.publisherRealName || post.publisherUsername }}
        </span>
        <span class="post-card__stats">
          <span><el-icon><View /></el-icon>{{ post.viewCount || 0 }}</span>
          <span>{{ timeAgo(post.createdAt) }}</span>
        </span>
      </div>
      <div v-if="$slots.actions" class="post-card__actions">
        <slot name="actions" />
      </div>
    </div>
  </article>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Clock, Picture, View } from '@element-plus/icons-vue'
import StatusBadge from '@/components/StatusBadge.vue'
import { POST_TYPE_MAP } from '@/constants'
import { formatDateTime } from '@/utils/format'
import { timeAgo } from '@/utils/time'

const props = defineProps({
  post: { type: Object, required: true },
  showStatus: { type: Boolean, default: false },
  linkToDetail: { type: Boolean, default: true }
})

const router = useRouter()
const failed = ref(false)

const imageSrc = computed(() => {
  if (failed.value) return ''
  return props.post.coverImage || ''
})

const publisherInitial = computed(() =>
  (props.post.publisherRealName || props.post.publisherUsername || '同').slice(0, 1)
)

function onImageError() {
  failed.value = true
}

function openDetail() {
  if (!props.linkToDetail) return
  router.push({ name: 'postDetail', params: { postId: props.post.id } })
}
</script>

<style scoped>
.post-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border-radius: 18px;
  transition: transform 0.22s ease, box-shadow 0.22s ease, border-color 0.22s ease;
}

.post-card:hover {
  transform: translateY(-4px);
  border-color: #bfd9ee;
  box-shadow: var(--shadow-md);
}

.post-card__media {
  position: relative;
  height: 178px;
  overflow: hidden;
  background: linear-gradient(140deg, #e9f6f4, #eff5ff);
}

.post-card__media.is-clickable {
  cursor: pointer;
}

.post-card__noimg {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 7px;
  color: #8aa3b8;
  font-size: 12px;
  background:
    radial-gradient(240px 120px at 80% 10%, rgba(43, 195, 154, 0.2), transparent 70%),
    linear-gradient(140deg, #e8f3f2 0%, #edf2fa 100%);
}

.post-card__noimg .el-icon {
  font-size: 34px;
  opacity: 0.75;
}

.post-card__media img {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
  transition: transform 0.35s ease;
}

.post-card:hover .post-card__media img {
  transform: scale(1.035);
}

.post-card__type {
  position: absolute;
  top: 12px;
  left: 12px;
  height: 24px;
  padding: 0 10px;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  border-radius: 999px;
  font-size: 11.5px;
  font-weight: 700;
  box-shadow: 0 4px 10px rgba(14, 30, 56, 0.12);
}

.post-card__status {
  position: absolute;
  top: 12px;
  right: 12px;
  box-shadow: 0 4px 10px rgba(14, 30, 56, 0.1);
}

.post-card__body {
  display: flex;
  flex-direction: column;
  flex: 1;
  padding: 16px 17px 15px;
}

.post-card__meta {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 11.5px;
  font-weight: 600;
  color: var(--primary-dark);
}

.post-card__meta i {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: var(--ink-300, #b8c4d4);
}

.post-card__meta span:last-child {
  color: var(--ink-500);
  font-weight: 500;
}

.post-card h3 {
  margin-top: 7px;
  font-size: 15.5px;
  line-height: 1.5;
  font-weight: 700;
  color: var(--ink-900);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.post-card h3.is-clickable {
  cursor: pointer;
}

.post-card h3.is-clickable:hover {
  color: var(--primary);
}

.post-card__desc {
  margin-top: 6px;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--ink-500);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.post-card__event {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-top: 10px;
  font-size: 11.5px;
  color: var(--ink-500);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.post-card__event .el-icon {
  flex-shrink: 0;
  color: var(--ink-400);
}

.post-card__place {
  overflow: hidden;
  text-overflow: ellipsis;
}

.post-card__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: auto;
  padding-top: 13px;
  border-top: 1px dashed var(--line);
  font-size: 11.5px;
  color: var(--ink-500);
}

.post-card__publisher {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-weight: 600;
  color: var(--ink-700);
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.post-card__avatar {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: linear-gradient(145deg, #35c7a2, #108f7d);
  color: #fff;
  font-size: 10.5px;
  font-weight: 700;
}

.post-card__stats {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  flex-shrink: 0;
  color: var(--ink-400);
}

.post-card__stats span {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}

.post-card__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  margin-top: 13px;
  padding-top: 12px;
  border-top: 1px solid var(--line);
}

.post-card__actions :deep(.el-button + .el-button) {
  margin-left: 0;
}
</style>
