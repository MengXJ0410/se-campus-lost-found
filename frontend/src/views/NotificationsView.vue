<template>
  <div class="notes-page">
    <div class="container notes-container page-shell">
      <div class="page-head">
        <div>
          <span class="section-heading__eyebrow">NOTIFICATIONS</span>
          <h1>消息通知</h1>
          <p>认领申请、审核结果、撤销与物品交接进度都会在这里通知你，未读消息会显示在导航栏角标上。</p>
        </div>
        <el-button :disabled="notificationStore.unreadCount === 0" @click="markAllRead">
          <el-icon style="margin-right: 5px"><Check /></el-icon>全部标为已读
        </el-button>
      </div>

      <div class="notes-toolbar card">
        <div class="notes-tabs">
          <button type="button" class="notes-tab" :class="{ active: unreadOnly === false || unreadOnly === null }" @click="changeFilter(false)">全部通知</button>
          <button type="button" class="notes-tab" :class="{ active: unreadOnly === true }" @click="changeFilter(true)">
            未读通知<span v-if="notificationStore.unreadCount > 0" class="notes-tab__badge">{{ notificationStore.unreadCount }}</span>
          </button>
        </div>
        <span class="notes-count">共 <b class="num">{{ total }}</b> 条{{ unreadOnly ? '未读' : '' }}通知</span>
      </div>

      <div v-if="loading" class="notes-list">
        <div v-for="n in 3" :key="n" class="card note-skeleton"><el-skeleton :rows="2" animated /></div>
      </div>

      <div v-else-if="notes.length === 0" class="card empty-state">
        <div class="empty-state__icon"><el-icon><Bell /></el-icon></div>
        <h3>{{ unreadOnly ? '没有未读通知' : '暂时没有通知' }}</h3>
        <p>当你提交认领申请、收到审核结果或完成物品交接时，系统会在这里生成站内通知。</p>
        <router-link to="/posts"><el-button type="primary">去信息大厅看看</el-button></router-link>
      </div>

      <template v-else>
        <div class="notes-list">
          <article
            v-for="note in notes"
            :key="note.id"
            class="note-card card"
            :class="{ 'is-unread': note.isRead === 0 }"
            @click="readNote(note)"
          >
            <span class="note-card__dot" v-if="note.isRead === 0"></span>
            <span class="note-card__icon" :class="`is-${tone(note.type)}`">
              <el-icon><component :is="iconOf(note.type)" /></el-icon>
            </span>
            <div class="note-card__main">
              <div class="note-card__head">
                <div class="note-card__title">
                  <span class="badge" :class="`badge--${tone(note.type)}`">{{ NOTIFICATION_TYPE_MAP[note.type]?.label || note.typeLabel }}</span>
                  <h3>{{ note.title }}</h3>
                </div>
                <span class="note-card__time">{{ formatDateTime(note.createdAt) }}</span>
              </div>
              <p>{{ note.content }}</p>
              <div class="note-card__foot">
                <span>{{ timeAgo(note.createdAt) }}</span>
                <button v-if="note.isRead === 0" type="button" @click.stop="readNote(note)">标为已读</button>
                <span v-else class="is-read">已读</span>
              </div>
            </div>
          </article>
        </div>

        <div class="notes-pager">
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
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Bell, Check, CircleCheck, Close, DocumentChecked, InfoFilled, Tickets, Warning } from '@element-plus/icons-vue'
import { notificationApi } from '@/api'
import { NOTIFICATION_TYPE_MAP } from '@/constants'
import { useNotificationStore } from '@/stores/notification'
import { formatDateTime } from '@/utils/format'
import { timeAgo } from '@/utils/time'

const notificationStore = useNotificationStore()

const loading = ref(true)
const notes = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(8)
const unreadOnly = ref(false)

const iconMap = {
  CLAIM_SUBMITTED: Tickets,
  CLAIM_APPROVED: CircleCheck,
  CLAIM_REJECTED: Close,
  CLAIM_CANCELLED: Warning,
  HANDOVER_COMPLETED: CircleCheck,
  POST_APPROVED: DocumentChecked,
  POST_REJECTED: Close,
  POST_OFF_SHELF: Warning,
  POST_CLOSED: InfoFilled
}

function tone(type) {
  return NOTIFICATION_TYPE_MAP[type]?.tone || 'info'
}

function iconOf(type) {
  return iconMap[type] || Bell
}

async function loadNotes() {
  loading.value = true
  try {
    const data = await notificationApi.list({
      unreadOnly: unreadOnly.value ? true : undefined,
      page: page.value,
      size: size.value
    })
    notes.value = data.records || []
    total.value = data.total || 0
    notificationStore.refresh()
    if (page.value > 1 && notes.value.length === 0 && total.value > 0) {
      page.value = Math.max(1, Math.ceil(total.value / size.value))
      await loadNotes()
    }
  } catch {
    notes.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function changeFilter(value) {
  if (unreadOnly.value === value) return
  unreadOnly.value = value
  page.value = 1
  loadNotes()
}

function changePage(next) {
  page.value = next
  loadNotes()
}

async function readNote(note) {
  if (note.isRead === 0) {
    try {
      await notificationApi.markRead(note.id)
      note.isRead = 1
      notificationStore.refresh()
    } catch {
      return
    }
  }
}

async function markAllRead() {
  try {
    await notificationApi.markAllRead()
    ElMessage.success('全部通知已标记为已读')
    await loadNotes()
  } catch {
    // 拦截器已提示
  }
}

onMounted(() => {
  loadNotes()
})
</script>

<style scoped>
.notes-page {
  min-height: 70vh;
  background:
    radial-gradient(600px 280px at 92% 0%, rgba(16, 149, 127, 0.06), transparent 65%),
    var(--bg);
}

.notes-container {
  max-width: 980px;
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

.notes-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 10px 14px;
  margin-bottom: 14px;
  border-radius: 15px;
  box-shadow: var(--shadow-xs);
}

.notes-tabs {
  display: flex;
  gap: 4px;
}

.notes-tab {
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
  transition: all 0.16s ease;
}

.notes-tab.active {
  color: #0e7d72;
  background: #e8f7f3;
}

.notes-tab__badge {
  display: inline-grid;
  place-items: center;
  min-width: 19px;
  height: 19px;
  padding: 0 5px;
  border-radius: 999px;
  background: var(--danger);
  color: #fff;
  font-size: 10.5px;
  font-weight: 700;
}

.notes-count {
  font-size: 12.5px;
  color: var(--ink-500);
}

.notes-count b {
  color: #0e7d72;
  font-size: 16px;
}

.notes-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.note-skeleton {
  padding: 20px;
}

.note-card {
  position: relative;
  display: flex;
  gap: 13px;
  padding: 17px 20px 15px;
  border-radius: 16px;
  cursor: pointer;
  transition: box-shadow 0.18s ease, border-color 0.18s ease, transform 0.18s ease;
}

.note-card:hover {
  transform: translateY(-2px);
  border-color: #bfdcd7;
  box-shadow: var(--shadow-md);
}

.note-card.is-unread {
  background: linear-gradient(120deg, #f7fdfc 0%, #ffffff 55%);
  border-color: #bfe6de;
}

.note-card__dot {
  position: absolute;
  top: 16px;
  left: 8px;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--danger);
  box-shadow: 0 0 0 3px rgba(223, 65, 76, 0.12);
}

.note-card__icon {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 42px;
  height: 42px;
  border-radius: 13px;
  font-size: 20px;
  background: var(--primary-soft);
  color: var(--primary);
}

.note-card__icon.is-success,
.note-card__icon.is-completed {
  background: #e8f7f3;
  color: #0f8f7a;
}

.note-card__icon.is-rejected {
  background: var(--danger-soft);
  color: var(--danger);
}

.note-card__icon.is-muted {
  background: #eef2f7;
  color: var(--ink-500);
}

.note-card__main {
  flex: 1;
  min-width: 0;
}

.note-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
}

.note-card__title {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.note-card__title h3 {
  font-size: 14.5px;
  font-weight: 700;
  color: var(--ink-900);
}

.note-card__time {
  font-size: 11.5px;
  color: var(--ink-400);
  white-space: nowrap;
}

.note-card__main p {
  margin-top: 7px;
  font-size: 13px;
  line-height: 1.8;
  color: var(--ink-600);
}

.note-card__foot {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 8px;
  font-size: 11.5px;
  color: var(--ink-400);
}

.note-card__foot button {
  padding: 0;
  border: none;
  background: transparent;
  color: var(--primary);
  font-size: 11.5px;
  font-weight: 600;
  cursor: pointer;
}

.note-card__foot .is-read {
  color: var(--ink-400);
}

.notes-pager {
  display: flex;
  justify-content: center;
  padding-top: 20px;
}

@media (max-width: 640px) {
  .page-head h1 {
    font-size: 24px;
  }

  .note-card {
    padding: 15px 14px 13px 18px;
  }
}
</style>
