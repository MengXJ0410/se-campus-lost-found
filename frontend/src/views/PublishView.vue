<template>
  <div class="publish-page">
    <div class="container publish-container page-shell">
      <div class="breadcrumb">
        <router-link :to="{ name: 'myPosts' }">我的发布</router-link>
        <el-icon><ArrowRight /></el-icon>
        <span>{{ isEdit ? '编辑信息' : '发布信息' }}</span>
      </div>

      <div v-if="loading" class="card publish-skeleton"><el-skeleton :rows="9" animated /></div>

      <div v-else-if="notEditable" class="card empty-state">
        <div class="empty-state__icon"><el-icon><Warning /></el-icon></div>
        <h3>当前状态不可编辑</h3>
        <p>{{ notEditable }}</p>
        <el-button type="primary" @click="router.push({ name: 'myPosts' })">返回我的发布</el-button>
      </div>

      <template v-else>
        <div class="publish-head">
          <div>
            <span class="section-heading__eyebrow">{{ isEdit ? 'EDIT POST' : 'PUBLISH' }}</span>
            <h1>{{ isEdit ? '编辑寻物 / 招领信息' : '发布寻物启事 / 失物招领' }}</h1>
            <p>{{ isEdit ? (isEditingPublished ? '该信息正在公示中，修改保存后立即生效，无需重新审核；你可以随时替换为真实物品图片。' : '修改后将重新提交管理员审核，审核通过后再次公示。') : '请尽量完整地填写物品特征、时间与地点，信息提交后需经管理员审核才会公示。' }}</p>
          </div>
        </div>

        <div v-if="isEdit && form.auditRemark" class="audit-banner">
          <el-icon><WarningFilled /></el-icon>
          <div>
            <strong>上次审核未通过 / 被下架原因</strong>
            <p>{{ form.auditRemark }}</p>
          </div>
        </div>

        <div class="publish-layout">
          <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="card publish-form" @submit.prevent="submitForm">
            <!-- 类型 -->
            <section class="form-section">
              <div class="section-title"><span>01</span><div><h2>选择信息类型</h2><p>你丢失了物品请选择“寻物启事”，你捡到了物品请选择“失物招领”。</p></div></div>
              <el-form-item prop="postType" class="type-form-item">
                <div class="type-selector">
                  <button
                    v-for="t in POST_TYPES"
                    :key="t.value"
                    type="button"
                    class="type-option"
                    :class="[t.tone, { active: form.postType === t.value }]"
                    @click="form.postType = t.value"
                  >
                    <span class="type-option__icon"><el-icon><Search v-if="t.value === 'LOST'" /><CircleCheck v-else /></el-icon></span>
                    <span class="type-option__info">
                      <strong>{{ t.label }}</strong>
                      <small>{{ t.value === 'LOST' ? '我丢失了物品，希望好心人提供线索或归还' : '我捡到了物品，希望尽快找到失主' }}</small>
                    </span>
                    <span class="type-option__check"><el-icon><Check /></el-icon></span>
                  </button>
                </div>
              </el-form-item>
            </section>

            <!-- 基本信息 -->
            <section class="form-section">
              <div class="section-title"><span>02</span><div><h2>物品与地点信息</h2><p>准确的时间、地点与分类能帮助同学更快检索到你的信息。</p></div></div>
              <el-form-item label="标题" prop="title">
                <el-input v-model="form.title" size="large" maxlength="100" show-word-limit placeholder="例如：捡到一把黑色雨伞，伞柄有校徽挂件 / 丢失学生卡一张，姓名王浩然" />
              </el-form-item>

              <div class="form-grid">
                <el-form-item label="物品分类" prop="categoryId">
                  <el-select v-model="form.categoryId" size="large" placeholder="请选择物品分类" style="width: 100%">
                    <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
                  </el-select>
                </el-form-item>
                <el-form-item label="校园地点" prop="locationId">
                  <el-select v-model="form.locationId" size="large" placeholder="请选择校园地点" filterable style="width: 100%">
                    <el-option v-for="l in locations" :key="l.id" :label="`${l.name}（${l.area}）`" :value="l.id" />
                  </el-select>
                </el-form-item>
                <el-form-item label="详细位置（选填）">
                  <el-input v-model="form.placeDetail" size="large" maxlength="100" placeholder="例如：图书馆三楼东侧自习区 / 第一教学楼 305 教室" :prefix-icon="Location" />
                </el-form-item>
                <el-form-item :label="form.postType === 'LOST' ? '丢失时间' : '拾获时间'" prop="eventTime">
                  <el-date-picker
                    v-model="form.eventTime"
                    type="datetime"
                    size="large"
                    placeholder="请选择日期与时间"
                    format="YYYY-MM-DD HH:mm"
                    value-format="YYYY-MM-DDTHH:mm:ss"
                    :disabled-date="disabledDate"
                    :clearable="false"
                    style="width: 100%"
                  />
                </el-form-item>
              </div>

              <el-form-item label="物品描述与经过" prop="description">
                <el-input
                  v-model="form.description"
                  type="textarea"
                  :rows="6"
                  maxlength="3000"
                  show-word-limit
                  placeholder="请描述物品的颜色、品牌、外观特征、有无磨损或贴纸，以及丢失/拾获的经过。避免填写过于隐私的信息（如完整证件号码），认领时可通过归属证明核对。"
                />
              </el-form-item>
            </section>

            <!-- 图片 -->
            <section class="form-section form-section--last">
              <div class="section-title">
                <span>03</span>
                <div>
                  <h2>上传物品图片（选填，最多 5 张）</h2>
                  <p>清晰的图片能显著提高匹配与认领成功率，支持 JPG / PNG / GIF / WEBP，单张不超过 5MB。</p>
                </div>
              </div>
              <div class="image-uploader">
                <div v-for="(url, index) in form.imageUrls" :key="url" class="image-item">
                  <img :src="url" :alt="`物品图片 ${index + 1}`" />
                  <span v-if="index === 0" class="image-item__cover">封面</span>
                  <button type="button" class="image-item__remove" title="移除图片" @click="removeImage(index)">
                    <el-icon><Close /></el-icon>
                  </button>
                </div>
                <button
                  v-if="form.imageUrls.length < 5"
                  type="button"
                  class="image-add"
                  :disabled="uploading"
                  @click="chooseFiles"
                >
                  <el-icon :size="22"><Camera /></el-icon>
                  <span>{{ uploading ? '上传中…' : '添加图片' }}</span>
                  <small>{{ form.imageUrls.length }} / 5</small>
                </button>
                <input ref="fileInputRef" type="file" accept="image/jpeg,image/png,image/gif,image/webp" multiple class="hidden-input" @change="handleFiles" />
              </div>
            </section>

            <div class="form-footer">
              <el-button size="large" @click="router.push({ name: 'myPosts' })">取消</el-button>
              <el-button type="primary" size="large" :loading="submitting" native-type="submit">
                {{ isEdit ? (isEditingPublished ? '保存修改（立即生效）' : '保存并重新提交审核') : '提交审核' }}
              </el-button>
            </div>
          </el-form>

          <aside class="publish-aside">
            <section class="card guide-card">
              <h3><el-icon><InfoFilled /></el-icon> 发布小贴士</h3>
              <ul>
                <li><strong>标题具体</strong>：写清物品名称与显著特征，比“捡到一个东西”更容易被找到。</li>
                <li><strong>描述克制</strong>：保留一两个只有物主知道的细节，用于认领时核对，防止冒领。</li>
                <li><strong>保护隐私</strong>：不要在公开描述中填写完整学号、身份证号、银行卡号等敏感信息。</li>
                <li><strong>审核流程</strong>：提交后信息进入“待审核”，管理员审核通过后才会在信息大厅公示。</li>
              </ul>
            </section>
            <section class="card flow-card">
              <h4>发布后的流程</h4>
              <div class="flow-step"><span>1</span><p>管理员审核信息内容</p></div>
              <div class="flow-step"><span>2</span><p>审核通过后信息公示，同学可提交认领申请</p></div>
              <div class="flow-step"><span>3</span><p>你审核认领申请，通过后信息进入交接中</p></div>
              <div class="flow-step"><span>4</span><p>线下交接并确认归还，流程完成</p></div>
            </section>
          </aside>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowRight,
  Camera,
  Check,
  CircleCheck,
  Close,
  InfoFilled,
  Location,
  Search,
  Warning,
  WarningFilled
} from '@element-plus/icons-vue'
import { categoryApi, locationApi, postApi } from '@/api'
import { POST_TYPES } from '@/constants'

const route = useRoute()
const router = useRouter()

const loading = ref(true)
const notEditable = ref('')
const originalStatus = ref('')
const submitting = ref(false)
const uploading = ref(false)
const categories = ref([])
const locations = ref([])
const formRef = ref()
const fileInputRef = ref()

const isEdit = computed(() => Boolean(route.params.postId))
const isEditingPublished = computed(() => isEdit.value && originalStatus.value === 'PUBLISHED')

function toInputDateTime(date) {
  const d = new Date(date)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

const form = reactive({
  postType: 'LOST',
  title: '',
  categoryId: null,
  locationId: null,
  placeDetail: '',
  eventTime: toInputDateTime(Date.now() - 5 * 60 * 1000),
  description: '',
  imageUrls: [],
  auditRemark: ''
})

const rules = {
  postType: [{ required: true, message: '请选择信息类型', trigger: 'change' }],
  title: [
    { required: true, message: '请输入标题', trigger: 'blur' },
    { max: 100, message: '标题不能超过 100 个字符', trigger: 'blur' }
  ],
  categoryId: [{ required: true, message: '请选择物品分类', trigger: 'change' }],
  locationId: [{ required: true, message: '请选择校园地点', trigger: 'change' }],
  eventTime: [{ required: true, message: '请选择丢失/拾获时间', trigger: 'change' }],
  description: [
    { required: true, message: '请填写物品描述与经过', trigger: 'blur' },
    { min: 10, max: 3000, message: '物品描述需为 10-3000 个字符', trigger: 'blur' }
  ]
}

function disabledDate(date) {
  const d = new Date(date)
  d.setHours(23, 59, 59, 999)
  return d.getTime() > Date.now()
}

function chooseFiles() {
  fileInputRef.value?.click()
}

async function handleFiles(event) {
  const files = Array.from(event.target.files || [])
  event.target.value = ''
  if (!files.length) return
  const remaining = 5 - form.imageUrls.length
  if (files.length > remaining) {
    ElMessage.warning(`最多上传 5 张图片，本次仅上传前 ${remaining} 张`)
  }
  uploading.value = true
  try {
    for (const file of files.slice(0, remaining)) {
      if (!['image/jpeg', 'image/png', 'image/gif', 'image/webp'].includes(file.type)) {
        ElMessage.warning(`${file.name} 格式不支持，已跳过`)
        continue
      }
      if (file.size > 5 * 1024 * 1024) {
        ElMessage.warning(`${file.name} 超过 5MB，已跳过`)
        continue
      }
      const data = new FormData()
      data.append('file', file)
      const uploaded = await postApi.uploadImage(data)
      if (uploaded?.url) form.imageUrls.push(uploaded.url)
    }
  } catch {
    // 拦截器已提示
  } finally {
    uploading.value = false
  }
}

function removeImage(index) {
  form.imageUrls.splice(index, 1)
}

async function submitForm() {
  if (submitting.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  const eventTime = new Date(form.eventTime)
  if (Number.isNaN(eventTime.getTime())) {
    ElMessage.warning('请选择正确的丢失/拾获时间')
    return
  }
  if (eventTime.getTime() > Date.now() + 5 * 60 * 1000) {
    ElMessage.warning('丢失/拾获时间不能晚于当前时间')
    return
  }
  submitting.value = true
  try {
    const payload = {
      postType: form.postType,
      title: form.title.trim(),
      categoryId: form.categoryId,
      locationId: form.locationId,
      placeDetail: form.placeDetail.trim() || undefined,
      eventTime: form.eventTime,
      description: form.description.trim(),
      imageUrls: form.imageUrls
    }
    if (isEdit.value) {
      await postApi.update(route.params.postId, payload)
      ElMessage.success(isEditingPublished.value ? '信息已更新，修改已立即生效' : '信息已更新并重新提交审核')
    } else {
      await postApi.create(payload)
      ElMessage.success('信息已提交审核，请等待管理员审核')
    }
    router.push({ name: 'myPosts' })
  } catch {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

async function loadMeta() {
  try {
    const [cats, locs] = await Promise.all([categoryApi.listEnabled(), locationApi.listEnabled()])
    categories.value = cats || []
    locations.value = locs || []
  } catch {
    categories.value = []
    locations.value = []
  }
}

async function loadPost() {
  try {
    const post = await postApi.mineDetail(route.params.postId)
    originalStatus.value = post.status
    if (['RESERVED', 'COMPLETED'].includes(post.status)) {
      notEditable.value = `该信息当前状态为“${post.statusLabel}”，交接中或已完成的信息不能编辑。`
      return
    }
    form.postType = post.postType
    form.title = post.title
    form.categoryId = post.categoryId
    form.locationId = post.locationId
    form.placeDetail = post.placeDetail || ''
    form.eventTime = String(post.eventTime).slice(0, 19)
    form.description = post.description
    form.imageUrls = (post.images || []).map((img) => img.imageUrl)
    form.auditRemark = post.auditRemark || ''
    nextTick(() => formRef.value?.clearValidate())
  } catch (e) {
    notEditable.value = e.message || '信息不存在或无权编辑'
  }
}

onMounted(async () => {
  loading.value = true
  await loadMeta()
  if (isEdit.value) await loadPost()
  loading.value = false
})
</script>

<style scoped>
.publish-page {
  min-height: 70vh;
  background:
    radial-gradient(600px 280px at 90% 0%, rgba(16, 149, 127, 0.06), transparent 65%),
    var(--bg);
}

.publish-container {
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

.publish-skeleton {
  padding: 28px;
}

.publish-head {
  margin-bottom: 18px;
}

.publish-head h1 {
  font-size: 28px;
  line-height: 1.3;
  letter-spacing: -0.02em;
  color: var(--ink-900);
}

.publish-head p {
  margin-top: 6px;
  font-size: 13.5px;
  color: var(--ink-500);
}

.audit-banner {
  display: flex;
  gap: 10px;
  padding: 13px 16px;
  margin-bottom: 16px;
  border: 1px solid #f4c7cc;
  border-radius: 14px;
  background: #fff5f6;
  color: #a52a35;
}

.audit-banner > .el-icon {
  flex-shrink: 0;
  margin-top: 2px;
  font-size: 18px;
}

.audit-banner strong {
  display: block;
  font-size: 13px;
}

.audit-banner p {
  margin-top: 2px;
  font-size: 13px;
  line-height: 1.7;
}

.publish-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 292px;
  gap: 18px;
  align-items: start;
}

.publish-form {
  padding: 24px 26px 22px;
  border-radius: 20px;
}

.form-section {
  padding-bottom: 20px;
  margin-bottom: 22px;
  border-bottom: 1px solid var(--line);
}

.form-section--last {
  padding-bottom: 0;
  margin-bottom: 18px;
  border-bottom: none;
}

.section-title {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 16px;
}

.section-title > span {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  margin-top: 1px;
  border-radius: 9px;
  background: #e8f7f3;
  color: #0e7d72;
  font-family: var(--font-num);
  font-size: 11.5px;
  font-weight: 700;
}

.section-title h2 {
  font-size: 16px;
  font-weight: 700;
  color: var(--ink-900);
}

.section-title p {
  margin-top: 2px;
  font-size: 12.5px;
  color: var(--ink-500);
}

.publish-form :deep(.el-form-item__label) {
  padding-bottom: 5px;
  font-size: 12.5px;
  font-weight: 600;
  line-height: 1.4;
}

.publish-form :deep(.el-form-item) {
  margin-bottom: 17px;
}

.publish-form :deep(.el-input__wrapper),
.publish-form :deep(.el-select__wrapper) {
  border-radius: 11px;
}

.type-form-item {
  margin-bottom: 0 !important;
}

.type-selector {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  width: 100%;
}

.type-option {
  position: relative;
  display: flex;
  align-items: flex-start;
  gap: 11px;
  padding: 15px 14px;
  border: 1.5px solid var(--line);
  border-radius: 15px;
  background: #fff;
  text-align: left;
  cursor: pointer;
  transition: all 0.18s ease;
}

.type-option:hover {
  border-color: #a9d8cf;
}

.type-option.lost.active {
  border-color: #2f7be6;
  background: #f2f7ff;
  box-shadow: 0 8px 18px rgba(47, 123, 230, 0.1);
}

.type-option.found.active {
  border-color: #12937f;
  background: #eefaf7;
  box-shadow: 0 8px 18px rgba(18, 147, 127, 0.12);
}

.type-option__icon {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: 11px;
  font-size: 18px;
}

.type-option.lost .type-option__icon {
  background: #e8f1ff;
  color: #1c64d6;
}

.type-option.found .type-option__icon {
  background: #e4f7f2;
  color: #0f8f7a;
}

.type-option__info {
  display: flex;
  flex-direction: column;
  line-height: 1.45;
  padding-right: 14px;
}

.type-option__info strong {
  font-size: 14.5px;
  font-weight: 700;
  color: var(--ink-900);
}

.type-option__info small {
  margin-top: 3px;
  font-size: 11.5px;
  line-height: 1.6;
  color: var(--ink-500);
}

.type-option__check {
  position: absolute;
  top: 9px;
  right: 9px;
  display: grid;
  place-items: center;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  background: #12937f;
  color: #fff;
  font-size: 10px;
  opacity: 0;
  transform: scale(0.6);
  transition: all 0.18s ease;
}

.type-option.lost .type-option__check {
  background: #2f7be6;
}

.type-option.active .type-option__check {
  opacity: 1;
  transform: scale(1);
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 16px;
}

/* 图片上传 */
.image-uploader {
  display: flex;
  flex-wrap: wrap;
  gap: 11px;
}

.image-item {
  position: relative;
  width: 112px;
  height: 92px;
  overflow: hidden;
  border-radius: 13px;
  border: 1px solid var(--line);
  background: #f1f5fa;
}

.image-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.image-item__cover {
  position: absolute;
  left: 6px;
  bottom: 6px;
  padding: 2px 7px;
  border-radius: 6px;
  background: rgba(9, 32, 38, 0.72);
  color: #fff;
  font-size: 10px;
  font-weight: 600;
}

.image-item__remove {
  position: absolute;
  top: 5px;
  right: 5px;
  display: grid;
  place-items: center;
  width: 22px;
  height: 22px;
  border: none;
  border-radius: 50%;
  background: rgba(9, 32, 38, 0.66);
  color: #fff;
  font-size: 12px;
  cursor: pointer;
}

.image-item__remove:hover {
  background: var(--danger);
}

.image-add {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 3px;
  width: 112px;
  height: 92px;
  border: 1.5px dashed #a9cfc9;
  border-radius: 13px;
  background: #f7fbfa;
  color: #0e7d72;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.18s ease;
}

.image-add:hover:not(:disabled) {
  border-color: #12937f;
  background: #edf9f6;
}

.image-add small {
  font-size: 10.5px;
  font-weight: 500;
  color: var(--ink-400);
}

.image-add:disabled {
  opacity: 0.65;
  cursor: wait;
}

.hidden-input {
  display: none;
}

.form-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 6px;
}

/* 侧栏 */
.publish-aside {
  position: sticky;
  top: 90px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.guide-card {
  padding: 20px 19px 18px;
  background: linear-gradient(160deg, #fffaf0 0%, #fff 100%);
  border-color: #f5e7cb;
  box-shadow: none;
}

.guide-card h3 {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 11px;
  font-size: 14px;
  font-weight: 700;
  color: #9a5b05;
}

.guide-card ul {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.guide-card li {
  font-size: 12px;
  line-height: 1.75;
  color: var(--ink-600);
}

.guide-card li strong {
  color: var(--ink-800);
}

.flow-card {
  padding: 19px 19px 17px;
  box-shadow: none;
}

.flow-card h4 {
  margin-bottom: 12px;
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink-900);
}

.flow-step {
  display: flex;
  align-items: flex-start;
  gap: 9px;
  padding: 6px 0;
}

.flow-step span {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 21px;
  height: 21px;
  border-radius: 7px;
  background: #e8f7f3;
  color: #0e7d72;
  font-size: 11px;
  font-weight: 700;
}

.flow-step p {
  font-size: 12px;
  line-height: 1.65;
  color: var(--ink-600);
}

@media (max-width: 960px) {
  .publish-layout {
    grid-template-columns: 1fr;
  }

  .publish-aside {
    position: static;
    display: grid;
    grid-template-columns: 1fr 1fr;
    align-items: start;
  }
}

@media (max-width: 640px) {
  .publish-head h1 {
    font-size: 23px;
  }

  .publish-form {
    padding: 18px 16px;
  }

  .type-selector,
  .form-grid,
  .publish-aside {
    grid-template-columns: 1fr;
  }

  .form-footer {
    flex-direction: column-reverse;
  }

  .form-footer .el-button {
    width: 100%;
    margin-left: 0;
  }
}
</style>
