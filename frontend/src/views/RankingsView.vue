<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { rankingApi } from '../api'
import type { RankedResource, RankingDimension, RankingWindow } from '../api/types'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const records = ref<RankedResource[]>([])
const total = ref(0)
const pages = ref(0)
const page = ref(1)
const size = 12

const dimensions: Array<{ key: RankingDimension; label: string; description?: string }> = [
  { key: 'popular', label: '综合热度', description: '浏览、下载、收藏、评分与评价获赞的综合排序' },
  { key: 'downloads', label: '下载最多' },
  { key: 'favorites', label: '收藏最多' },
  { key: 'rating', label: '评分最高' }
]
const windows: Array<{ key: RankingWindow; label: string }> = [
  { key: '7d', label: '近 7 天' },
  { key: '30d', label: '近 30 天' },
  { key: 'all', label: '全部时间' }
]

function normalizeDimension(value: unknown): RankingDimension {
  return dimensions.some(item => item.key === value)
    ? value as RankingDimension
    : 'popular'
}

function normalizeWindow(value: unknown): RankingWindow {
  return windows.some(item => item.key === value)
    ? value as RankingWindow
    : '30d'
}

const dimension = computed(() => normalizeDimension(route.query.dimension))
const window = computed(() => normalizeWindow(route.query.window))
const selectedDimension = computed(() =>
  dimensions.find(item => item.key === dimension.value) || dimensions[0]
)

async function load() {
  loading.value = true
  page.value = Math.max(1, Number(route.query.page) || 1)
  try {
    const result = await rankingApi.page({
      dimension: dimension.value,
      window: window.value,
      page: page.value,
      size
    })
    records.value = result.records
    total.value = result.total
    pages.value = result.pages
  } catch {
    records.value = []
    total.value = 0
    pages.value = 0
  } finally {
    loading.value = false
  }
}

async function changeDimension(next: RankingDimension) {
  await router.replace({
    name: 'rankings',
    query: { dimension: next, window: window.value, page: 1 }
  })
}

async function changeWindow(next: RankingWindow) {
  await router.replace({
    name: 'rankings',
    query: { dimension: dimension.value, window: next, page: 1 }
  })
}

async function changePage(next: number) {
  await router.replace({
    name: 'rankings',
    query: { dimension: dimension.value, window: window.value, page: next }
  })
}

function scoreText(resource: RankedResource): string {
  if (dimension.value === 'downloads') return `${resource.periodDownloadCount} 次下载`
  if (dimension.value === 'favorites') return `${resource.periodFavoriteCount} 次收藏`
  if (dimension.value === 'rating') {
    return `${Number(resource.periodAverageRating || 0).toFixed(1)} 分 · ${resource.periodRatingCount} 人`
  }
  return `${Number(resource.rankingScore || 0).toFixed(0)} 热度`
}

watch(() => [route.query.dimension, route.query.window, route.query.page], load, {
  immediate: true
})
</script>

<template>
  <section class="ranking-hero">
    <div class="page-container">
      <span class="eyebrow">COURSESHARE RANKINGS</span>
      <h1>找到正在被认真学习的资源</h1>
      <p>从综合热度、下载、收藏和评分四个维度观察资源表现，并按 7 天、30 天或全部时间切换。</p>
    </div>
  </section>

  <section class="page-section">
    <div class="page-container">
      <div class="ranking-controls surface-card">
        <div class="control-group">
          <span>榜单维度</span>
          <div class="control-pills">
            <button
              v-for="item in dimensions"
              :key="item.key"
              :class="{ active: dimension === item.key }"
              @click="changeDimension(item.key)"
            >
              {{ item.label }}
            </button>
          </div>
        </div>
        <div class="control-group window-group">
          <span>时间窗口</span>
          <div class="control-pills">
            <button
              v-for="item in windows"
              :key="item.key"
              :class="{ active: window === item.key }"
              @click="changeWindow(item.key)"
            >
              {{ item.label }}
            </button>
          </div>
        </div>
      </div>

      <div class="ranking-heading">
        <div>
          <h2>{{ selectedDimension.label }}</h2>
          <p v-if="selectedDimension.description">{{ selectedDimension.description }}</p>
        </div>
        <span>{{ total }} 份资源</span>
      </div>

      <div v-loading="loading" class="ranking-list">
        <router-link
          v-for="resource in records"
          :key="resource.id"
          :to="`/resources/${resource.id}`"
          class="ranking-item surface-card pressable"
        >
          <span class="rank-number" :class="{ top: resource.rank <= 3 }">
            {{ String(resource.rank).padStart(2, '0') }}
          </span>
          <div class="ranking-main">
            <div class="ranking-meta">
              <span>{{ resource.categoryName }}</span>
              <span>{{ resource.authorName }}</span>
              <span v-if="resource.averageRating">
                {{ resource.averageRating.toFixed(1) }} 分 / {{ resource.ratingCount }} 人
              </span>
            </div>
            <h3>{{ resource.title }}</h3>
            <p>{{ resource.summary }}</p>
            <small>{{ resource.rankingReason }}</small>
          </div>
          <div class="ranking-score">
            <strong>{{ scoreText(resource) }}</strong>
            <span>{{ resource.viewCount }} 浏览 · {{ resource.downloadCount }} 下载</span>
          </div>
        </router-link>
      </div>

      <div v-if="!loading && !records.length" class="empty-block">
        <el-empty :description="dimension === 'rating' ? '当前时间窗口还没有公开评分' : '当前榜单暂无资源'" />
      </div>
      <el-pagination
        v-if="pages > 1"
        background
        layout="prev, pager, next"
        :current-page="page"
        :page-size="size"
        :total="total"
        @current-change="changePage"
      />
    </div>
  </section>
</template>

<style scoped>
.ranking-hero {
  padding: 64px 0 54px;
  border-bottom: 1px solid var(--cs-border);
  background:
    radial-gradient(circle at 84% 16%, rgba(15, 118, 110, 0.15), transparent 27%),
    linear-gradient(135deg, #f8fbff, #eef4ff 58%, #f4fbf9);
}

.eyebrow {
  color: var(--cs-primary);
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.14em;
}

.ranking-hero h1 {
  max-width: 850px;
  margin: 15px 0;
  font-size: clamp(37px, 5vw, 58px);
  line-height: 1.12;
  letter-spacing: -0.05em;
}

.ranking-hero p {
  max-width: 720px;
  margin: 0;
  color: var(--cs-muted);
  font-size: 16px;
  line-height: 1.8;
}

.ranking-controls {
  display: grid;
  grid-template-columns: 1.5fr 0.8fr;
  gap: 20px;
  padding: 18px;
}

.control-group {
  display: grid;
  gap: 8px;
}

.control-group > span {
  color: var(--cs-muted);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.05em;
}

.control-pills {
  display: flex;
  gap: 5px;
  flex-wrap: wrap;
}

.control-pills button {
  flex: 1;
  padding: 9px 12px;
  border: 0;
  border-radius: 8px;
  background: #f8fafc;
  color: var(--cs-muted);
  cursor: pointer;
  white-space: nowrap;
}

.control-pills button.active {
  background: #eff6ff;
  color: var(--cs-primary);
  font-weight: 700;
}

.ranking-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  margin: 30px 0 18px;
}

.ranking-heading h2 {
  margin: 0 0 6px;
  font-size: 28px;
}

.ranking-heading p,
.ranking-heading > span {
  margin: 0;
  color: var(--cs-muted);
}

.ranking-list {
  display: grid;
  gap: 12px;
  min-height: 240px;
}

.ranking-item {
  display: grid;
  grid-template-columns: 70px minmax(0, 1fr) 210px;
  align-items: center;
  gap: 20px;
  padding: 20px 22px;
}

.rank-number {
  color: #94a3b8;
  font-family: "JetBrains Mono", Consolas, monospace;
  font-size: 26px;
  font-weight: 800;
}

.rank-number.top {
  color: var(--cs-primary);
}

.ranking-main {
  min-width: 0;
}

.ranking-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  color: var(--cs-muted);
  font-size: 11px;
}

.ranking-main h3 {
  margin: 8px 0 7px;
  font-size: 19px;
}

.ranking-main p {
  display: -webkit-box;
  overflow: hidden;
  margin: 0 0 7px;
  color: var(--cs-muted);
  font-size: 13px;
  line-height: 1.65;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.ranking-main small {
  color: var(--cs-primary);
}

.ranking-score {
  display: grid;
  justify-items: end;
  gap: 7px;
  text-align: right;
}

.ranking-score strong {
  color: var(--cs-text);
  font-size: 19px;
}

.ranking-score span {
  color: var(--cs-muted);
  font-size: 11px;
}

@media (max-width: 800px) {
  .ranking-controls {
    grid-template-columns: 1fr;
  }

  .ranking-item {
    grid-template-columns: 44px minmax(0, 1fr);
    gap: 12px;
  }

  .ranking-score {
    grid-column: 2;
    justify-items: start;
    text-align: left;
  }

  .ranking-heading {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
