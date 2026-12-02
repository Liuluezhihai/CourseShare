<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { aiChatApi, learningApi, resourceApi } from '../api'
import type {
  AiChatTurn,
  LearningResource,
  LearningStatus,
  ResourceDetail,
  ResourceListItem
} from '../api/types'
import MarkdownContent from '../components/MarkdownContent.vue'
import ResourceCard from '../components/ResourceCard.vue'
import FavoriteButton from '../components/FavoriteButton.vue'
import ReviewSection from '../components/ReviewSection.vue'
import { useAuthStore } from '../stores/auth'
import { useHistoryStore } from '../stores/history'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const history = useHistoryStore()
const resource = ref<ResourceDetail>()
const related = ref<ResourceListItem[]>([])
const loading = ref(true)
const notFound = ref(false)
const learning = ref<LearningResource>()
const heartbeatBusy = ref(false)
const aiOpen = ref(false)
const aiLoading = ref(false)
const aiInput = ref('')
const aiSuggestions = ref<string[]>([])
const aiMessages = ref<Array<{ role: 'user' | 'assistant'; content: string }>>([])
const aiMessageList = ref<HTMLElement>()
let heartbeatTimer: number | undefined

const fileSize = computed(() => {
  const size = resource.value?.attachmentSize
  if (!size) return ''
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
})

const learningStatusLabel = computed(() => {
  if (!learning.value) return '尚未开始'
  return learning.value.learningStatus === 1
    ? '想学习'
    : learning.value.learningStatus === 2
      ? '在学习'
      : '已完成'
})

const learningStatusType = computed<'success' | 'warning' | 'info'>(() => {
  if (learning.value?.learningStatus === 3) return 'success'
  if (learning.value?.learningStatus === 2) return 'warning'
  return 'info'
})

const learningTime = computed(() => {
  const seconds = learning.value?.learningSeconds ?? 0
  if (!seconds) return '0 分钟'
  if (seconds < 3600) return `${Math.max(1, Math.round(seconds / 60))} 分钟`
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.round((seconds % 3600) / 60)
  return minutes ? `${hours} 小时 ${minutes} 分钟` : `${hours} 小时`
})

async function load() {
  loading.value = true
  notFound.value = false
  related.value = []
  learning.value = undefined
  aiOpen.value = false
  aiMessages.value = []
  aiSuggestions.value = []
  aiInput.value = ''
  stopHeartbeat()
  try {
    resource.value = await resourceApi.detail(Number(route.params.id))
    history.record(resource.value)
  } catch {
    notFound.value = true
    loading.value = false
    return
  }
  try {
    const data = await resourceApi.page({
      categoryId: resource.value.categoryId,
      page: 1,
      size: 4
    })
    related.value = data.records.filter(item => item.id !== resource.value?.id).slice(0, 3)
  } catch {
    related.value = []
  }
  loading.value = false
  await loadLearning()
  startHeartbeat()
}

async function loadLearning() {
  if (!auth.isAuthenticated || !resource.value) {
    learning.value = undefined
    return
  }
  try {
    learning.value = await learningApi.optionalDetail(resource.value.id)
  } catch {
    learning.value = undefined
  }
}

async function sendHeartbeat() {
  if (
    !auth.isAuthenticated
    || !resource.value
    || document.visibilityState !== 'visible'
    || heartbeatBusy.value
  ) {
    return
  }
  heartbeatBusy.value = true
  try {
    learning.value = await learningApi.heartbeat(resource.value.id, 30)
  } catch {
    // A later heartbeat can recover; avoid interrupting reading with repeated errors.
  } finally {
    heartbeatBusy.value = false
  }
}

function startHeartbeat() {
  stopHeartbeat()
  if (!auth.isAuthenticated || !resource.value) return
  heartbeatTimer = window.setInterval(sendHeartbeat, 30_000)
}

function stopHeartbeat() {
  if (heartbeatTimer !== undefined) {
    window.clearInterval(heartbeatTimer)
    heartbeatTimer = undefined
  }
}

async function setLearningStatus(status: LearningStatus) {
  if (!auth.isAuthenticated) {
    await router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  if (!resource.value) return
  learning.value = await learningApi.update(resource.value.id, {
    status,
    version: learning.value?.learningVersion ?? 0
  })
}

async function toggleCompleted() {
  await setLearningStatus(
    learning.value?.learningStatus === 3 ? 2 : 3
  )
}

function openAiChat() {
  if (!auth.isAuthenticated) {
    router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  if (!resource.value) return
  if (!aiMessages.value.length) {
    aiMessages.value = [{
      role: 'assistant',
      content: `我已经读取《${resource.value.title}》。你可以询问文章内容、概念或学习顺序。`
    }]
    aiInput.value = `请概括《${resource.value.title}》的核心内容`
  }
  aiOpen.value = true
  scrollAiMessages()
}

async function sendAiMessage(prompt?: string) {
  if (!resource.value || aiLoading.value) return
  const message = (prompt ?? aiInput.value).trim()
  if (!message) return
  const history: AiChatTurn[] = aiMessages.value
    .slice(-8)
    .map(item => ({ role: item.role, content: item.content }))
  aiMessages.value.push({ role: 'user', content: message })
  aiInput.value = ''
  aiLoading.value = true
  await scrollAiMessages()
  try {
    const response = await aiChatApi.chat(resource.value.id, { message, history })
    aiMessages.value.push({ role: 'assistant', content: response.answer })
    aiSuggestions.value = response.suggestedPrompts
  } catch {
    aiMessages.value.push({
      role: 'assistant',
      content: 'AI 学习助手暂时无法回答，请稍后再试。'
    })
  } finally {
    aiLoading.value = false
    await scrollAiMessages()
  }
}

async function scrollAiMessages() {
  await nextTick()
  if (aiMessageList.value) {
    aiMessageList.value.scrollTop = aiMessageList.value.scrollHeight
  }
}

async function download() {
  if (!auth.isAuthenticated) {
    ElMessage.warning('登录后即可下载资源')
    router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  if (!resource.value?.attachmentName) {
    ElMessage.info('该资源没有附件')
    return
  }
  await resourceApi.download(resource.value.id, resource.value.attachmentName)
  resource.value.downloadCount += 1
}

watch(() => route.params.id, load)
watch(() => auth.isAuthenticated, async authenticated => {
  if (authenticated) {
    await loadLearning()
    startHeartbeat()
  } else {
    learning.value = undefined
    stopHeartbeat()
  }
})

onMounted(load)
onBeforeUnmount(stopHeartbeat)
</script>

<template>
  <section v-loading="loading" class="detail-shell">
    <div v-if="notFound" class="page-container page-section">
      <div class="empty-block">
        <el-empty description="资源不存在、未发布或已下架">
          <el-button type="primary" @click="router.push('/resources')">返回资源库</el-button>
        </el-empty>
      </div>
    </div>

    <template v-else-if="resource">
      <header class="detail-hero">
        <div class="page-container">
          <div class="breadcrumb">
            <router-link to="/resources">资源库</router-link>
            <span>/</span>
            <router-link :to="{ name: 'resources', query: { categoryId: resource.categoryId } }">
              {{ resource.categoryName }}
            </router-link>
          </div>
          <div class="detail-grid">
            <div>
              <span class="resource-type">{{ resource.attachmentExt?.toUpperCase() || 'MARKDOWN' }}</span>
              <h1>{{ resource.title }}</h1>
              <p>{{ resource.summary }}</p>
              <div class="detail-meta">
                <span>作者 {{ resource.authorName }}</span>
                <span>{{ resource.viewCount }} 浏览</span>
                <span>{{ resource.downloadCount }} 下载</span>
                <span v-if="resource.publishedAt">
                  {{ new Date(resource.publishedAt).toLocaleDateString('zh-CN') }} 发布
                </span>
              </div>
            </div>
            <aside class="download-card surface-card">
              <span class="download-label">资源附件</span>
              <strong>{{ resource.attachmentName || '无附件' }}</strong>
              <small>{{ fileSize || '正文资源' }}</small>
              <el-button type="primary" size="large" :disabled="!resource.attachmentName" @click="download">
                {{ auth.isAuthenticated ? '下载附件' : '登录后下载' }}
              </el-button>
              <FavoriteButton :resource-id="resource.id" label />
              <div v-if="auth.isAuthenticated" class="study-panel">
                <div class="study-panel-head">
                  <span>学习记录</span>
                  <el-tag :type="learningStatusType" effect="plain">{{ learningStatusLabel }}</el-tag>
                </div>
                <div class="study-duration">{{ learningTime }}</div>
                <div class="study-actions">
                  <el-button size="small" plain @click="setLearningStatus(1)">想学习</el-button>
                  <el-button size="small" plain @click="setLearningStatus(2)">在学习</el-button>
                  <el-button
                    size="small"
                    :type="learning?.learningStatus === 3 ? 'default' : 'success'"
                    @click="toggleCompleted"
                  >
                    {{ learning?.learningStatus === 3 ? '取消完成' : '标记完成' }}
                  </el-button>
                </div>
                <router-link
                  class="study-note-link"
                  :to="{ name: 'my-learning', query: { tab: 'resources' } }"
                >
                  编辑私有笔记与学习时长
                </router-link>
              </div>
              <p>请尊重作者版权，仅用于课程学习。</p>
            </aside>
          </div>
        </div>
      </header>

      <div class="page-container detail-body">
        <MarkdownContent :content="resource.content" />
        <ReviewSection
          class="detail-reviews"
          :resource-id="resource.id"
          :author-id="resource.authorId"
        />
      </div>

      <section v-if="related.length" class="page-section related-section">
        <div class="page-container">
          <div class="section-heading">
            <div><h2>同分类资源</h2><p>继续浏览 {{ resource.categoryName }} 下的内容。</p></div>
          </div>
          <div class="related-grid">
            <ResourceCard v-for="item in related" :key="item.id" :resource="item" />
          </div>
        </div>
      </section>
    </template>
  </section>

  <button
    v-if="resource && !notFound && auth.isAuthenticated"
    class="ai-floating-button"
    type="button"
    aria-label="打开 AI 学习助手"
    @click="openAiChat"
  >
    AI
  </button>

  <el-drawer
    v-model="aiOpen"
    title="AI 学习助手"
    size="min(560px, 94vw)"
  >
    <div class="ai-chat">
      <div ref="aiMessageList" class="ai-message-list">
        <div
          v-for="(message, index) in aiMessages"
          :key="index"
          class="ai-message"
          :class="message.role"
        >
          <span class="ai-role">{{ message.role === 'user' ? '我' : 'AI' }}</span>
          <div v-if="message.role === 'assistant'" class="ai-markdown">
            <MarkdownContent :content="message.content" />
          </div>
          <div v-else class="ai-plain">{{ message.content }}</div>
        </div>
        <div v-if="aiLoading" class="ai-message assistant">
          <span class="ai-role">AI</span>
          <div class="ai-typing">正在阅读文章并整理回答…</div>
        </div>
      </div>

      <div v-if="aiSuggestions.length" class="ai-suggestions">
        <button
          v-for="prompt in aiSuggestions"
          :key="prompt"
          type="button"
          @click="sendAiMessage(prompt)"
        >
          {{ prompt }}
        </button>
      </div>

      <div class="ai-compose">
        <el-input
          v-model="aiInput"
          type="textarea"
          :rows="3"
          maxlength="2000"
          show-word-limit
          placeholder="询问当前文章的内容、概念或学习建议…"
          @keydown.enter.exact.prevent="sendAiMessage()"
        />
        <el-button
          type="primary"
          :loading="aiLoading"
          :disabled="!aiInput.trim()"
          @click="sendAiMessage()"
        >
          发送
        </el-button>
      </div>
    </div>
  </el-drawer>
</template>

<style scoped>
.detail-shell {
  min-height: 60vh;
}

.detail-hero {
  padding: 36px 0 48px;
  background:
    radial-gradient(circle at 88% 8%, rgba(37, 99, 235, 0.13), transparent 26%),
    linear-gradient(135deg, #f8fbff, #eef4ff 64%, #f4fbf9);
  border-bottom: 1px solid var(--cs-border);
}

.breadcrumb {
  display: flex;
  gap: 10px;
  color: var(--cs-muted);
  font-size: 13px;
}

.breadcrumb a:hover {
  color: var(--cs-primary);
}

.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 54px;
  align-items: end;
  margin-top: 45px;
}

.resource-type {
  color: var(--cs-primary);
  font-family: "JetBrains Mono", Consolas, monospace;
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0.08em;
}

.detail-grid h1 {
  max-width: 850px;
  margin: 18px 0;
  font-size: clamp(36px, 4.5vw, 58px);
  line-height: 1.12;
  letter-spacing: -0.05em;
}

.detail-grid > div > p {
  max-width: 760px;
  margin: 0;
  color: var(--cs-muted);
  font-size: 17px;
  line-height: 1.8;
}

.detail-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 18px;
  margin-top: 26px;
  color: var(--cs-muted);
  font-size: 13px;
}

.download-card {
  display: flex;
  flex-direction: column;
  padding: 24px;
}

.download-label {
  color: var(--cs-primary);
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.1em;
}

.download-card strong {
  margin: 16px 0 6px;
  overflow-wrap: anywhere;
}

.download-card small {
  color: var(--cs-muted);
}

.download-card .el-button {
  margin-top: 22px;
}

.download-card p {
  margin: 13px 0 0;
  color: var(--cs-muted);
  font-size: 11px;
  text-align: center;
}

.study-panel {
  margin-top: 18px;
  padding-top: 18px;
  border-top: 1px solid var(--cs-border);
}

.study-panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  font-size: 12px;
  font-weight: 700;
}

.study-duration {
  margin: 13px 0;
  font-size: 24px;
  font-weight: 800;
  letter-spacing: -0.04em;
}

.study-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.study-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}

.study-note-link {
  display: inline-block;
  margin-top: 14px;
  color: var(--cs-primary);
  font-size: 12px;
}

.ai-floating-button {
  position: fixed;
  right: 30px;
  bottom: 30px;
  z-index: 45;
  width: 58px;
  height: 58px;
  border: 0;
  border-radius: 18px;
  background: linear-gradient(135deg, #2563eb, #0f766e);
  box-shadow: 0 16px 34px rgba(37, 99, 235, 0.28);
  color: white;
  font-size: 16px;
  font-weight: 800;
  cursor: pointer;
  transition: transform 180ms ease, box-shadow 180ms ease;
}

.ai-floating-button:hover {
  transform: translateY(-3px);
  box-shadow: 0 20px 42px rgba(37, 99, 235, 0.34);
}

.ai-chat {
  height: calc(100vh - 112px);
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.ai-message-list {
  flex: 1;
  overflow-y: auto;
  padding-right: 6px;
}

.ai-message {
  display: flex;
  align-items: flex-start;
  gap: 9px;
  margin-bottom: 16px;
}

.ai-message.user {
  flex-direction: row-reverse;
}

.ai-role {
  flex: none;
  width: 28px;
  height: 28px;
  display: grid;
  place-items: center;
  border-radius: 9px;
  background: #eff6ff;
  color: var(--cs-primary);
  font-size: 10px;
  font-weight: 800;
}

.ai-message.user .ai-role {
  background: #ecfdf5;
  color: #0f766e;
}

.ai-markdown,
.ai-plain,
.ai-typing {
  max-width: calc(100% - 42px);
  padding: 12px 14px;
  border-radius: 12px;
  background: #f8fafc;
}

.ai-message.user .ai-plain {
  background: #eff6ff;
  white-space: pre-wrap;
}

.ai-markdown :deep(.markdown-body) {
  font-size: 14px;
  line-height: 1.7;
}

.ai-markdown :deep(.markdown-body h1) {
  font-size: 21px;
}

.ai-markdown :deep(.markdown-body h2) {
  margin-top: 18px;
  font-size: 18px;
}

.ai-typing {
  color: var(--cs-muted);
  font-size: 13px;
}

.ai-suggestions {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
}

.ai-suggestions button {
  padding: 7px 10px;
  border: 1px solid #dbeafe;
  border-radius: 999px;
  background: #f8fbff;
  color: var(--cs-primary);
  font-size: 11px;
  cursor: pointer;
}

.ai-compose {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  padding-top: 12px;
  border-top: 1px solid var(--cs-border);
}

.ai-compose .el-button {
  margin-bottom: 24px;
}

.detail-body {
  display: grid;
  gap: 28px;
  padding-top: 54px;
  padding-bottom: 64px;
}

.detail-reviews {
  max-width: 920px;
}

.related-section {
  background: white;
  border-top: 1px solid var(--cs-border);
}

.related-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

@media (max-width: 900px) {
  .detail-grid {
    grid-template-columns: 1fr;
    align-items: start;
    gap: 28px;
  }

  .download-card {
    max-width: 420px;
  }
}

@media (max-width: 700px) {
  .related-grid {
    grid-template-columns: 1fr;
  }

  .ai-floating-button {
    right: 18px;
    bottom: 18px;
  }
}
</style>

