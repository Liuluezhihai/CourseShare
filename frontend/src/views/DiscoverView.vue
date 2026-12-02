<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { recommendationApi } from '../api'
import type { RecommendedResource } from '../api/types'
import ResourceCard from '../components/ResourceCard.vue'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const records = ref<RecommendedResource[]>([])
const total = ref(0)
const pages = ref(0)
const page = ref(1)
const size = 12

async function load() {
  loading.value = true
  page.value = Math.max(1, Number(route.query.page) || 1)
  try {
    const feed = await recommendationApi.feed({ page: page.value, size })
    records.value = feed.resources.records
    total.value = feed.resources.total
    pages.value = feed.resources.pages
  } catch {
    records.value = []
    total.value = 0
    pages.value = 0
  } finally {
    loading.value = false
  }
}

async function changePage(next: number) {
  await router.replace({ name: 'discover', query: { page: next } })
}

watch(() => route.query.page, load, { immediate: true })
</script>

<template>
  <section class="page-section discover-page">
    <div class="page-container">
      <div class="discover-heading">
        <h1>发现</h1>
      </div>

      <div v-loading="loading" class="resource-grid">
        <ResourceCard
          v-for="resource in records"
          :key="resource.id"
          :resource="resource"
        />
      </div>

      <div v-if="!loading && !records.length" class="empty-block">
        <el-empty description="暂时没有可推荐的资源" />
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
.discover-page {
  min-height: 70vh;
}

.discover-heading {
  margin-bottom: 26px;
}

.discover-heading h1 {
  margin: 0;
  font-size: clamp(36px, 5vw, 54px);
  letter-spacing: -0.05em;
}

.resource-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
  min-height: 240px;
}

@media (max-width: 960px) {
  .resource-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .resource-grid {
    grid-template-columns: 1fr;
  }
}
</style>
