<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminRecommendationApi } from '../../api'
import type { EmbeddingStatus } from '../../api/types'

const loading = ref(false)
const rebuilding = ref(false)
const status = ref<EmbeddingStatus>()
let pollTimer: number | undefined

const ready = computed(() =>
  Boolean(status.value?.aiConfigured && status.value?.qdrantConfigured)
)

const progress = computed(() => {
  if (!status.value?.rebuildTotal) return 0
  return Math.round(status.value.processed * 100 / status.value.rebuildTotal)
})

async function load() {
  loading.value = true
  try {
    status.value = await adminRecommendationApi.status()
    if (status.value.rebuilding) schedulePoll()
  } finally {
    loading.value = false
  }
}

async function rebuild() {
  await ElMessageBox.confirm(
    '将重新生成所有已发布资源的 Embeddings，并写入 Qdrant。模型或维度变化时会重建 Collection，确定继续吗？',
    '重建推荐向量',
    { type: 'warning', confirmButtonText: '开始重建', cancelButtonText: '取消' }
  )
  rebuilding.value = true
  try {
    const result = await adminRecommendationApi.rebuild()
    if (result.started) {
      ElMessage.success(result.message)
      await load()
    } else {
      ElMessage.warning(result.message)
    }
  } finally {
    rebuilding.value = false
  }
}

function schedulePoll() {
  if (pollTimer !== undefined) return
  pollTimer = window.setInterval(async () => {
    try {
      status.value = await adminRecommendationApi.status()
      if (!status.value.rebuilding) {
        stopPoll()
        ElMessage.success('推荐向量重建完成')
      }
    } catch {
      stopPoll()
    }
  }, 2000)
}

function stopPoll() {
  if (pollTimer !== undefined) {
    window.clearInterval(pollTimer)
    pollTimer = undefined
  }
}

function dateText(value?: string) {
  return value ? new Date(value).toLocaleString('zh-CN') : '尚未执行'
}

onMounted(load)
onBeforeUnmount(stopPoll)
</script>

<template>
  <div v-loading="loading" class="admin-page">
    <div class="page-toolbar">
      <div>
        <h2>推荐向量索引</h2>
      </div>
      <el-button
        type="primary"
        :disabled="!ready || status?.rebuilding"
        :loading="rebuilding"
        @click="rebuild"
      >
        重建全部向量
      </el-button>
    </div>

    <div v-if="status && !ready" class="surface-card setup-warning">
      <el-alert
        type="warning"
        :closable="false"
        title="AI Embeddings 或 Qdrant 尚未配置，推荐页会自动使用分类、热度和评分回退。"
      />
      <p>请在后端配置 `ai.base-url`、`ai.embedding-model`、`ai.embedding-dimensions` 和 `qdrant.url`。</p>
    </div>

    <div v-if="status" class="status-grid">
      <article class="surface-card status-card">
        <span>已发布资源</span>
        <strong>{{ status.totalPublished }}</strong>
        <small>MySQL 业务事实来源</small>
      </article>
      <article class="surface-card status-card">
        <span>已同步向量</span>
        <strong>{{ status.syncedCount }}</strong>
        <small>内容哈希、模型和维度一致</small>
      </article>
      <article class="surface-card status-card">
        <span>待处理</span>
        <strong>{{ status.pendingCount }}</strong>
        <small>位于异步同步队列或处理中</small>
      </article>
      <article class="surface-card status-card failed">
        <span>同步失败</span>
        <strong>{{ status.failedCount }}</strong>
        <small>可使用重建入口重新生成</small>
      </article>
    </div>

    <div v-if="status" class="surface-card detail-card">
      <div class="detail-row">
        <span>Embeddings 模型</span>
        <strong>{{ status.embeddingModel || '未配置' }}</strong>
      </div>
      <div class="detail-row">
        <span>向量维度</span>
        <strong>{{ status.dimensions || '未配置' }}</strong>
      </div>
      <div class="detail-row">
        <span>Qdrant Collection</span>
        <strong>{{ status.collection }}</strong>
      </div>
      <div class="detail-row">
        <span>最近启动</span>
        <strong>{{ dateText(status.lastStartedAt) }}</strong>
      </div>
      <div class="detail-row">
        <span>最近完成</span>
        <strong>{{ dateText(status.lastCompletedAt) }}</strong>
      </div>
    </div>

    <div v-if="status?.rebuilding" class="surface-card rebuild-panel">
      <div>
        <strong>正在重建向量索引</strong>
        <span>已处理 {{ status.processed }} / {{ status.rebuildTotal }}，失败 {{ status.rebuildFailed }}</span>
      </div>
      <el-progress :percentage="progress" :stroke-width="10" />
    </div>
  </div>
</template>

<style scoped>
.page-toolbar {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 22px;
}

.page-toolbar h2 {
  margin: 0 0 6px;
  font-size: 26px;
}

.page-toolbar p,
.setup-warning p {
  margin: 0;
  color: var(--cs-muted);
}

.setup-warning {
  display: grid;
  gap: 12px;
  margin-bottom: 18px;
  padding: 18px;
}

.setup-warning p {
  font-size: 12px;
}

.status-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.status-card {
  display: flex;
  min-height: 145px;
  flex-direction: column;
  padding: 21px;
}

.status-card span,
.status-card small {
  color: var(--cs-muted);
}

.status-card span {
  font-size: 13px;
}

.status-card strong {
  margin: 14px 0 auto;
  font-size: 34px;
}

.status-card small {
  margin-top: 10px;
  font-size: 11px;
}

.status-card.failed strong {
  color: var(--cs-danger);
}

.detail-card {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 28px;
  margin-top: 18px;
  padding: 10px 22px;
}

.detail-row {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 0;
  border-bottom: 1px solid #f1f5f9;
  font-size: 13px;
}

.detail-row span {
  color: var(--cs-muted);
}

.rebuild-panel {
  display: grid;
  gap: 14px;
  margin-top: 18px;
  padding: 20px;
}

.rebuild-panel div {
  display: flex;
  justify-content: space-between;
  gap: 16px;
}

.rebuild-panel span {
  color: var(--cs-muted);
  font-size: 12px;
}

@media (max-width: 900px) {
  .status-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 620px) {
  .page-toolbar,
  .rebuild-panel div {
    align-items: flex-start;
    flex-direction: column;
  }

  .status-grid,
  .detail-card {
    grid-template-columns: 1fr;
  }
}
</style>
