<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { favoriteApi, learningApi, planApi } from '../api'
import type {
  LearningPlan,
  LearningPlanDetail,
  LearningResource,
  LearningStatus,
  LearningSummary,
  PlanStatus,
  ResourceListItem
} from '../api/types'
import ResourceCard from '../components/ResourceCard.vue'
import MarkdownContent from '../components/MarkdownContent.vue'
import { useAuthStore } from '../stores/auth'
import { useHistoryStore } from '../stores/history'

type Tab = 'overview' | 'resources' | 'plans' | 'favorites' | 'history'

interface PlanResourceOption {
  id: number
  title: string
  available: boolean
}

const tabs: Array<{ key: Tab; label: string }> = [
  { key: 'overview', label: '概览' },
  { key: 'resources', label: '学习资源' },
  { key: 'plans', label: '学习计划' },
  { key: 'favorites', label: '收藏' },
  { key: 'history', label: '本机历史' }
]

const auth = useAuthStore()
const history = useHistoryStore()
const route = useRoute()
const router = useRouter()

function tabFromQuery(value: unknown): Tab {
  return tabs.some(tab => tab.key === value) ? value as Tab : 'overview'
}

const activeTab = ref<Tab>(tabFromQuery(route.query.tab))
const summary = ref<LearningSummary>({
  totalLearningSeconds: 0,
  wishCount: 0,
  inProgressCount: 0,
  completedCount: 0,
  activePlanCount: 0
})

const learningResources = ref<LearningResource[]>([])
const allLearningResources = ref<LearningResource[]>([])
const learningTotal = ref(0)
const learningPages = ref(0)
const learningPage = ref(1)
const learningStatus = ref<LearningStatus | undefined>()
const learningLoading = ref(false)
const learningSize = 9

const plans = ref<LearningPlan[]>([])
const planFilter = ref<PlanStatus | undefined>(1)
const plansLoading = ref(false)

const favorites = ref<ResourceListItem[]>([])
const favoriteTotal = ref(0)
const favoritePages = ref(0)
const favoritePage = ref(1)
const favoritesLoading = ref(false)
const favoriteSize = 9

const learningDialog = ref(false)
const learningSaving = ref(false)
const learningForm = reactive({
  resourceId: 0,
  title: '',
  status: 2 as LearningStatus,
  minutes: 0,
  note: '',
  version: 0,
  available: true
})

const planDialog = ref(false)
const planSaving = ref(false)
const editingPlan = ref<LearningPlanDetail>()
const planForm = reactive({
  name: '',
  targetDate: '',
  status: 1 as PlanStatus,
  version: 0
})
const selectedResourceIds = ref<number[]>([])
const originalResourceIds = ref('[]')
const planEncouragement = ref('')
const noteSaveText = ref('笔记自动保存')
let noteSaveTimer: number | undefined
let noteSavePromise: Promise<void> | undefined

const historyResources = computed(() => history.items.map(item => item.resource))
const recentLearning = computed(() => allLearningResources.value.slice(0, 3))
const activePlans = computed(() => plans.value.filter(plan => plan.status === 1).slice(0, 3))
const needsAccount = computed(() => activeTab.value !== 'history' && !auth.isAuthenticated)
const planResourceOptions = computed<PlanResourceOption[]>(() => {
  const options = new Map<number, PlanResourceOption>()
  allLearningResources.value.forEach(resource => {
    options.set(resource.id, {
      id: resource.id,
      title: resource.title,
      available: resource.resourceAvailable
    })
  })
  editingPlan.value?.items.forEach(item => {
    if (!options.has(item.resourceId)) {
      options.set(item.resourceId, {
        id: item.resourceId,
        title: item.title,
        available: item.resourceAvailable
      })
    }
  })
  return Array.from(options.values())
})
const selectedPlanResources = computed(() => {
  const options = new Map(planResourceOptions.value.map(item => [item.id, item]))
  return selectedResourceIds.value
    .map((id, index) => {
      const option = options.get(id)
      return option ? { ...option, position: index + 1 } : undefined
    })
    .filter((item): item is PlanResourceOption & { position: number } => Boolean(item))
})

function statusLabel(status: number): string {
  return status === 1 ? '想学习' : status === 2 ? '在学习' : '已完成'
}

function statusTagType(status: number): 'success' | 'warning' | 'info' {
  return status === 3 ? 'success' : status === 2 ? 'warning' : 'info'
}

function planStatusLabel(status: number): string {
  return status === 1 ? '进行中' : status === 2 ? '已完成' : '已归档'
}

function formatDuration(seconds: number): string {
  if (!seconds) return '0 分钟'
  if (seconds < 3600) return `${Math.max(1, Math.round(seconds / 60))} 分钟`
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.round((seconds % 3600) / 60)
  return minutes ? `${hours} 小时 ${minutes} 分钟` : `${hours} 小时`
}

function formatDate(value?: string): string {
  if (!value) return '未设置'
  if (/^\d{4}-\d{2}-\d{2}$/.test(value)) return value.replaceAll('-', '.')
  return new Date(value).toLocaleDateString('zh-CN')
}

async function switchTab(tab: Tab) {
  await router.replace({ name: 'my-learning', query: { tab } })
}

async function loadSummary() {
  if (!auth.isAuthenticated) return
  try {
    summary.value = await learningApi.summary()
  } catch {
    summary.value = {
      totalLearningSeconds: 0,
      wishCount: 0,
      inProgressCount: 0,
      completedCount: 0,
      activePlanCount: 0
    }
  }
}

async function loadLearningResources(nextPage = learningPage.value) {
  if (!auth.isAuthenticated) {
    learningResources.value = []
    learningTotal.value = 0
    learningPages.value = 0
    return
  }
  learningPage.value = nextPage
  learningLoading.value = true
  try {
    const result = await learningApi.resources({
      status: learningStatus.value,
      page: nextPage,
      size: learningSize
    })
    learningResources.value = result.records
    learningTotal.value = result.total
    learningPages.value = result.pages
  } catch {
    learningResources.value = []
  } finally {
    learningLoading.value = false
  }
}

async function loadAllLearningResources() {
  if (!auth.isAuthenticated) {
    allLearningResources.value = []
    return
  }
  try {
    const result = await learningApi.resources({ page: 1, size: 100 })
    allLearningResources.value = result.records
  } catch {
    allLearningResources.value = []
  }
}

async function loadPlans() {
  if (!auth.isAuthenticated) {
    plans.value = []
    return
  }
  plansLoading.value = true
  try {
    const result = await planApi.page({ status: planFilter.value, page: 1, size: 100 })
    plans.value = result.records
  } catch {
    plans.value = []
  } finally {
    plansLoading.value = false
  }
}

async function loadFavorites(nextPage = favoritePage.value) {
  if (!auth.isAuthenticated) {
    favorites.value = []
    favoriteTotal.value = 0
    favoritePages.value = 0
    return
  }
  favoritePage.value = nextPage
  favoritesLoading.value = true
  try {
    const result = await favoriteApi.page({ page: nextPage, size: favoriteSize })
    favorites.value = result.records
    favoriteTotal.value = result.total
    favoritePages.value = result.pages
  } catch {
    favorites.value = []
  } finally {
    favoritesLoading.value = false
  }
}

async function loadAccountData() {
  if (!auth.isAuthenticated) return
  await Promise.all([
    loadSummary(),
    loadPlans(),
    loadLearningResources(1),
    loadAllLearningResources(),
    loadFavorites(1)
  ])
}

async function filterLearning(status?: LearningStatus) {
  learningStatus.value = status
  await loadLearningResources(1)
}

async function filterPlans(status?: PlanStatus) {
  planFilter.value = status
  await loadPlans()
}

async function openLearningEditor(resource: LearningResource) {
  if (noteSaveTimer !== undefined) {
    window.clearTimeout(noteSaveTimer)
    noteSaveTimer = undefined
  }
  if (noteSavePromise) await noteSavePromise
  let full = resource
  try {
    full = await learningApi.detail(resource.id)
  } catch {
    // The list row remains usable if a detail refresh fails.
  }
  learningForm.resourceId = full.id
  learningForm.title = full.title
  learningForm.status = full.learningStatus
  learningForm.minutes = Math.round(full.learningSeconds / 60)
  learningForm.note = full.note ?? ''
  learningForm.version = full.learningVersion
  learningForm.available = full.resourceAvailable
  noteSaveText.value = '笔记自动保存'
  learningDialog.value = true
}

async function autoSaveNote() {
  if (!learningDialog.value || !learningForm.resourceId) return
  noteSaveText.value = '正在保存…'
  try {
    const saved = await learningApi.update(learningForm.resourceId, {
      note: learningForm.note,
      version: learningForm.version
    })
    learningForm.version = saved.learningVersion
    noteSaveText.value = '笔记已自动保存'
  } catch {
    noteSaveText.value = '自动保存失败'
  }
}

function scheduleNoteSave() {
  noteSaveText.value = '等待自动保存…'
  if (noteSaveTimer !== undefined) window.clearTimeout(noteSaveTimer)
  noteSaveTimer = window.setTimeout(() => {
    noteSaveTimer = undefined
    noteSavePromise = autoSaveNote().finally(() => {
      noteSavePromise = undefined
    })
  }, 1000)
}

async function saveLearning() {
  if (noteSaveTimer !== undefined) {
    window.clearTimeout(noteSaveTimer)
    noteSaveTimer = undefined
  }
  if (noteSavePromise) await noteSavePromise
  learningSaving.value = true
  try {
    await learningApi.update(learningForm.resourceId, {
      status: learningForm.status,
      learningSeconds: Math.max(0, Math.round(learningForm.minutes * 60)),
      note: learningForm.note,
      version: learningForm.version
    })
    learningDialog.value = false
    ElMessage.success('学习记录已保存')
    await Promise.all([
      loadSummary(),
      loadLearningResources(),
      loadAllLearningResources(),
      loadPlans()
    ])
  } finally {
    learningSaving.value = false
  }
}

async function removeLearning(resource: LearningResource) {
  await ElMessageBox.confirm(
    `清除“${resource.title}”的学习时长和笔记？计划中的记录不会被一并删除。`,
    '清除学习记录',
    { type: 'warning', confirmButtonText: '清除', cancelButtonText: '取消' }
  )
  await learningApi.remove(resource.id)
  ElMessage.success('学习记录已清除')
  await Promise.all([loadSummary(), loadLearningResources(), loadAllLearningResources()])
}

function resetPlanDialog() {
  editingPlan.value = undefined
  planForm.name = ''
  planForm.targetDate = ''
  planForm.status = 1
  planForm.version = 0
  selectedResourceIds.value = []
  originalResourceIds.value = '[]'
  planEncouragement.value = ''
}

async function openCreatePlan() {
  resetPlanDialog()
  await loadAllLearningResources()
  planDialog.value = true
}

async function openPlan(plan: LearningPlan) {
  const detail = await planApi.detail(plan.id)
  editingPlan.value = detail
  planForm.name = detail.name
  planForm.targetDate = detail.targetDate ?? ''
  planForm.status = detail.status
  planForm.version = detail.version
  selectedResourceIds.value = detail.items.map(item => item.resourceId)
  originalResourceIds.value = JSON.stringify(selectedResourceIds.value)
  planEncouragement.value = ''
  await loadAllLearningResources()
  planDialog.value = true
}

function togglePlanResource(resourceId: number, checked: boolean) {
  if (checked && !selectedResourceIds.value.includes(resourceId)) {
    selectedResourceIds.value.push(resourceId)
  }
  if (!checked) {
    selectedResourceIds.value = selectedResourceIds.value.filter(id => id !== resourceId)
  }
}

function movePlanResource(index: number, offset: number) {
  const target = index + offset
  if (target < 0 || target >= selectedResourceIds.value.length) return
  const next = [...selectedResourceIds.value]
  ;[next[index], next[target]] = [next[target], next[index]]
  selectedResourceIds.value = next
}

async function togglePlanItem(resourceId: number, completed: boolean) {
  if (!editingPlan.value) return
  const updated = await planApi.updateItem(
    editingPlan.value.id,
    resourceId,
    completed,
    editingPlan.value.version
  )
  editingPlan.value = updated
  planForm.version = updated.version
  planForm.status = updated.status
  await Promise.all([loadPlans(), loadSummary(), loadLearningResources(), loadAllLearningResources()])
}

async function savePlan() {
  if (!planForm.name.trim()) {
    ElMessage.warning('请填写计划名称')
    return
  }
  planSaving.value = true
  const selected = [...selectedResourceIds.value]
  try {
    if (!editingPlan.value) {
      const created = await planApi.create({
        name: planForm.name.trim(),
        targetDate: planForm.targetDate || undefined
      })
      if (selected.length) {
        await planApi.replaceItems(created.id, selected, created.version)
      }
      ElMessage.success('学习计划已创建')
    } else {
      let currentVersion = editingPlan.value.version
      const metadataChanged =
        planForm.name.trim() !== editingPlan.value.name
        || planForm.targetDate !== (editingPlan.value.targetDate ?? '')
        || planForm.status !== editingPlan.value.status
      const itemsChanged = JSON.stringify(selected) !== originalResourceIds.value
      if (planForm.status === 3 && itemsChanged) {
        ElMessage.warning('请先保存资源调整，再单独归档计划')
        return
      }
      if (!metadataChanged && !itemsChanged) {
        ElMessage.info('计划没有需要保存的修改')
        return
      }
      if (metadataChanged) {
        const updated = await planApi.update(editingPlan.value.id, {
          name: planForm.name.trim(),
          targetDate: planForm.targetDate || undefined,
          status: planForm.status,
          version: editingPlan.value.version
        })
        currentVersion = updated.version
      }
      if (itemsChanged) {
        await planApi.replaceItems(editingPlan.value.id, selected, currentVersion)
      }
      ElMessage.success('学习计划已保存')
    }
    planDialog.value = false
    await Promise.all([
      loadPlans(),
      loadSummary(),
      loadLearningResources(),
      loadAllLearningResources()
    ])
  } finally {
    planSaving.value = false
  }
}

async function archivePlan() {
  if (!editingPlan.value) return
  await ElMessageBox.confirm(
    `归档“${editingPlan.value.name}”？归档后资源与历史仍会保留。`,
    '归档计划',
    { type: 'warning', confirmButtonText: '归档', cancelButtonText: '取消' }
  )
  await planApi.archive(editingPlan.value.id)
  planDialog.value = false
  ElMessage.success('计划已归档')
  await Promise.all([loadPlans(), loadSummary()])
}

async function requestEncouragement() {
  if (!editingPlan.value) return
  const result = await planApi.encouragement(editingPlan.value.id)
  planEncouragement.value = result.message
}

async function favoriteChanged(resourceId: number, favorited: boolean) {
  if (activeTab.value === 'favorites' && !favorited) {
    favorites.value = favorites.value.filter(item => item.id !== resourceId)
    favoriteTotal.value = Math.max(0, favoriteTotal.value - 1)
  }
}

async function clearHistory() {
  await ElMessageBox.confirm('清空后无法恢复本机浏览历史，确定继续吗？', '清空浏览历史', {
    type: 'warning',
    confirmButtonText: '清空',
    cancelButtonText: '取消'
  })
  history.clear()
  ElMessage.success('浏览历史已清空')
}

async function login() {
  await router.push({ name: 'login', query: { redirect: `/my-learning?tab=${activeTab.value}` } })
}

watch(activeTab, tab => {
  if (tab === 'favorites') loadFavorites(1)
  if (tab === 'resources') loadLearningResources(1)
  if (tab === 'plans') loadPlans()
  if (tab === 'overview') loadSummary()
})

watch(() => route.query.tab, value => {
  activeTab.value = tabFromQuery(value)
})

watch(() => auth.isAuthenticated, authenticated => {
  if (authenticated) loadAccountData()
  else {
    plans.value = []
    learningResources.value = []
    allLearningResources.value = []
    favorites.value = []
  }
})

onMounted(async () => {
  await auth.load()
  await loadAccountData()
})
</script>

<template>
  <section class="page-section learning-page">
    <div class="page-container">
      <div class="learning-heading">
        <div>
          <span class="eyebrow">LEARNING DESK</span>
          <h1>我的学习</h1>
        </div>
        <el-button v-if="auth.isAuthenticated" type="primary" plain @click="openCreatePlan">
          新建计划
        </el-button>
      </div>

      <nav class="learning-tabs" aria-label="我的学习分区">
        <button
          v-for="tab in tabs"
          :key="tab.key"
          :class="{ active: activeTab === tab.key }"
          @click="switchTab(tab.key)"
        >
          {{ tab.label }}
          <span v-if="tab.key === 'favorites' && auth.isAuthenticated">{{ favoriteTotal }}</span>
          <span v-else-if="tab.key === 'history'">{{ historyResources.length }}</span>
        </button>
      </nav>

      <div v-if="needsAccount" class="empty-block login-block">
        <el-empty description="登录后查看学习记录、计划与跨设备收藏">
          <el-button type="primary" @click="login">登录查看我的学习</el-button>
        </el-empty>
      </div>

      <template v-else-if="activeTab === 'overview'">
        <div class="summary-grid">
          <article class="summary-card total-card">
            <span>累计学习时长</span>
            <strong>{{ formatDuration(summary.totalLearningSeconds) }}</strong>
            <small>由资源详情页的有效停留时间累计</small>
          </article>
          <article class="summary-card">
            <span>正在学习</span>
            <strong>{{ summary.inProgressCount }}</strong>
            <small>继续最近打开的资源</small>
          </article>
          <article class="summary-card">
            <span>已经完成</span>
            <strong>{{ summary.completedCount }}</strong>
            <small>完成状态会同步到进行中计划</small>
          </article>
          <article class="summary-card">
            <span>进行中计划</span>
            <strong>{{ summary.activePlanCount }}</strong>
            <small>全部计划项完成后自动结束</small>
          </article>
        </div>

        <div class="overview-columns">
          <section class="overview-panel">
            <div class="panel-heading">
              <div>
                <span class="eyebrow">CURRENT PLANS</span>
                <h2>正在推进</h2>
              </div>
              <el-button text @click="switchTab('plans')">查看全部</el-button>
            </div>
            <div v-if="activePlans.length" class="compact-plan-list">
              <button
                v-for="plan in activePlans"
                :key="plan.id"
                class="compact-plan pressable"
                @click="openPlan(plan)"
              >
                <span>
                  <strong>{{ plan.name }}</strong>
                  <small>
                    {{ plan.completedCount }}/{{ plan.itemCount }} 项
                    · 截止 {{ formatDate(plan.targetDate) }}
                  </small>
                </span>
                <el-progress
                  :percentage="plan.progress"
                  :stroke-width="6"
                  :show-text="false"
                  :status="plan.overdue ? 'exception' : undefined"
                />
              </button>
            </div>
            <el-empty v-else :image-size="72" description="还没有进行中的计划">
              <el-button type="primary" plain @click="openCreatePlan">创建第一个计划</el-button>
            </el-empty>
          </section>

          <section class="overview-panel">
            <div class="panel-heading">
              <div>
                <span class="eyebrow">RECENT LEARNING</span>
                <h2>最近学习</h2>
              </div>
              <el-button text @click="switchTab('resources')">全部资源</el-button>
            </div>
            <div v-if="recentLearning.length" class="recent-list">
              <router-link
                v-for="resource in recentLearning"
                :key="resource.id"
                class="recent-item"
                :to="`/resources/${resource.id}`"
              >
                <span class="recent-main">
                  <strong>{{ resource.title }}</strong>
                  <small>
                    {{ resource.categoryName }} · {{ formatDuration(resource.learningSeconds) }}
                  </small>
                </span>
                <el-tag :type="statusTagType(resource.learningStatus)" effect="plain">
                  {{ statusLabel(resource.learningStatus) }}
                </el-tag>
              </router-link>
            </div>
            <el-empty v-else :image-size="72" description="打开资源详情页后会开始记录学习时长" />
          </section>
        </div>
      </template>

      <template v-else-if="activeTab === 'resources'">
        <div class="section-toolbar">
          <div class="filter-pills">
            <button :class="{ active: !learningStatus }" @click="filterLearning()">全部</button>
            <button :class="{ active: learningStatus === 1 }" @click="filterLearning(1)">想学习</button>
            <button :class="{ active: learningStatus === 2 }" @click="filterLearning(2)">在学习</button>
            <button :class="{ active: learningStatus === 3 }" @click="filterLearning(3)">已完成</button>
          </div>
          <span>{{ learningTotal }} 份资源</span>
        </div>

        <div v-loading="learningLoading" class="learning-grid">
          <article v-for="resource in learningResources" :key="resource.id" class="learning-card">
            <div class="learning-card-head">
              <el-tag :type="statusTagType(resource.learningStatus)" effect="plain">
                {{ statusLabel(resource.learningStatus) }}
              </el-tag>
              <el-tag v-if="!resource.resourceAvailable" type="danger" effect="plain">已下架</el-tag>
              <span>{{ formatDuration(resource.learningSeconds) }}</span>
            </div>
            <router-link :to="`/resources/${resource.id}`" class="learning-card-title">
              {{ resource.title }}
            </router-link>
            <p>{{ resource.note || resource.summary || '还没有添加笔记。' }}</p>
            <div class="learning-card-meta">
              <span>{{ resource.categoryName }}</span>
              <span>{{ formatDate(resource.lastStudiedAt || resource.updatedAt) }}</span>
            </div>
            <div class="learning-card-actions">
              <el-button size="small" plain @click="openLearningEditor(resource)">编辑记录</el-button>
              <el-button size="small" text type="danger" @click="removeLearning(resource)">清除</el-button>
            </div>
          </article>
        </div>
        <div v-if="!learningLoading && !learningResources.length" class="empty-block">
          <el-empty description="这个分类下还没有学习资源">
            <el-button type="primary" @click="router.push('/resources')">浏览资源库</el-button>
          </el-empty>
        </div>
        <el-pagination
          v-if="learningPages > 1"
          class="pagination"
          background
          layout="prev, pager, next"
          :current-page="learningPage"
          :page-size="learningSize"
          :total="learningTotal"
          @current-change="loadLearningResources"
        />
      </template>

      <template v-else-if="activeTab === 'plans'">
        <div class="section-toolbar">
          <div class="filter-pills">
            <button :class="{ active: planFilter === 1 }" @click="filterPlans(1)">进行中</button>
            <button :class="{ active: planFilter === 2 }" @click="filterPlans(2)">已完成</button>
            <button :class="{ active: planFilter === 3 }" @click="filterPlans(3)">已归档</button>
            <button :class="{ active: planFilter === undefined }" @click="filterPlans()">全部</button>
          </div>
          <el-button type="primary" @click="openCreatePlan">新建计划</el-button>
        </div>

        <div v-loading="plansLoading" class="plan-grid">
          <button
            v-for="plan in plans"
            :key="plan.id"
            class="plan-card surface-card pressable"
            @click="openPlan(plan)"
          >
            <div class="plan-card-head">
              <el-tag :type="plan.status === 1 ? 'warning' : plan.status === 2 ? 'success' : 'info'" effect="plain">
                {{ planStatusLabel(plan.status) }}
              </el-tag>
              <span :class="{ overdue: plan.overdue }">
                {{ plan.overdue ? '已逾期' : `截止 ${formatDate(plan.targetDate)}` }}
              </span>
            </div>
            <h3>{{ plan.name }}</h3>
            <div class="plan-progress-line">
              <span>{{ plan.completedCount }}/{{ plan.itemCount }} 项已完成</span>
              <strong>{{ plan.progress }}%</strong>
            </div>
            <el-progress
              :percentage="plan.progress"
              :stroke-width="8"
              :show-text="false"
              :status="plan.overdue ? 'exception' : plan.status === 2 ? 'success' : undefined"
            />
            <small>更新于 {{ formatDate(plan.updatedAt) }}</small>
          </button>
        </div>
        <div v-if="!plansLoading && !plans.length" class="empty-block">
          <el-empty description="这个状态下还没有学习计划">
            <el-button type="primary" @click="openCreatePlan">创建学习计划</el-button>
          </el-empty>
        </div>
      </template>

      <template v-else-if="activeTab === 'favorites'">
        <div v-loading="favoritesLoading" class="resource-grid">
          <ResourceCard
            v-for="resource in favorites"
            :key="resource.id"
            :resource="resource"
            @favorite-change="favoriteChanged"
          />
        </div>
        <div v-if="!favoritesLoading && !favorites.length" class="empty-block">
          <el-empty description="还没有收藏资源，去资源库看看吧">
            <el-button type="primary" @click="router.push('/resources')">浏览资源库</el-button>
          </el-empty>
        </div>
        <el-pagination
          v-if="favoritePages > 1"
          class="pagination"
          background
          layout="prev, pager, next"
          :current-page="favoritePage"
          :page-size="favoriteSize"
          :total="favoriteTotal"
          @current-change="loadFavorites"
        />
      </template>

      <template v-else>
        <el-alert
          v-if="history.storageError"
          class="history-alert"
          type="warning"
          :closable="false"
          title="浏览记录数据无法读取或写入，当前内容可能不完整。"
        />
        <div class="history-toolbar">
          <p>同一浏览器下的账号共用浏览记录，最多保留最近 100 项。</p>
          <el-button v-if="historyResources.length" plain @click="clearHistory">清空历史</el-button>
        </div>
        <div class="resource-grid history-grid">
          <div v-for="entry in history.items" :key="entry.resource.id" class="history-card">
            <ResourceCard :resource="entry.resource" @favorite-change="favoriteChanged" />
            <el-button class="history-remove" text type="danger" @click="history.remove(entry.resource.id)">
              移除记录
            </el-button>
          </div>
        </div>
        <div v-if="!historyResources.length" class="empty-block">
          <el-empty description="还没有浏览记录，打开一份资源后会自动记录" />
        </div>
      </template>
    </div>
  </section>

  <el-dialog v-model="learningDialog" title="编辑学习记录" width="min(760px, 94vw)">
    <div class="dialog-resource-title">{{ learningForm.title }}</div>
    <el-alert
      v-if="!learningForm.available"
      class="dialog-alert"
      type="warning"
      :closable="false"
      title="资源已下架，只能保留笔记或下调已有学习时长。"
    />
    <el-form label-position="top">
      <el-form-item label="学习状态">
        <el-radio-group v-model="learningForm.status">
          <el-radio-button :value="1">想学习</el-radio-button>
          <el-radio-button :value="2">在学习</el-radio-button>
          <el-radio-button :value="3">已完成</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="累计学习时长（分钟）">
        <el-input-number v-model="learningForm.minutes" :min="0" :precision="0" :step="5" />
      </el-form-item>
      <el-form-item label="私有 Markdown 笔记">
        <div class="note-editor">
          <el-tabs>
            <el-tab-pane label="编辑">
              <el-input
                v-model="learningForm.note"
                type="textarea"
                :rows="9"
                maxlength="20000"
                show-word-limit
                placeholder="记录理解、疑问或复习重点，只有你能看到。"
                @input="scheduleNoteSave"
              />
            </el-tab-pane>
            <el-tab-pane label="预览">
              <div class="note-preview">
                <MarkdownContent
                  v-if="learningForm.note"
                  :content="learningForm.note"
                />
                <span v-else>暂无可预览内容</span>
              </div>
            </el-tab-pane>
          </el-tabs>
          <small>{{ noteSaveText }}</small>
        </div>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="learningDialog = false">取消</el-button>
      <el-button type="primary" :loading="learningSaving" @click="saveLearning">保存记录</el-button>
    </template>
  </el-dialog>

  <el-dialog
    v-model="planDialog"
    :title="editingPlan ? '编辑学习计划' : '新建学习计划'"
    width="min(780px, 94vw)"
  >
    <el-form label-position="top" class="plan-form">
      <div class="plan-form-row">
        <el-form-item label="计划名称">
          <el-input v-model="planForm.name" maxlength="100" placeholder="例如：一周掌握 Spring MVC" />
        </el-form-item>
        <el-form-item label="目标日期">
          <el-date-picker
            v-model="planForm.targetDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="可选"
          />
        </el-form-item>
        <el-form-item v-if="editingPlan" label="计划状态">
          <el-select v-model="planForm.status">
            <el-option :value="1" label="进行中" />
            <el-option :value="2" label="已完成" />
            <el-option :value="3" label="已归档" />
          </el-select>
        </el-form-item>
      </div>
    </el-form>

    <div class="plan-editor-grid">
      <section>
        <h4>从学习资源中选择</h4>
        <div class="resource-option-list">
          <label v-for="option in planResourceOptions" :key="option.id" class="resource-option">
            <el-checkbox
              :model-value="selectedResourceIds.includes(option.id)"
              @change="(value: boolean | string | number) => togglePlanResource(option.id, Boolean(value))"
            />
            <span>
              <strong>{{ option.title }}</strong>
              <small v-if="!option.available">已下架，仅保留原计划项</small>
            </span>
          </label>
          <el-empty
            v-if="!planResourceOptions.length"
            :image-size="56"
            description="先浏览资源并标记为想学习"
          />
        </div>
      </section>
      <section>
        <h4>计划顺序与完成状态</h4>
        <div v-if="selectedPlanResources.length" class="selected-resource-list">
          <div v-for="(resource, index) in selectedPlanResources" :key="resource.id" class="selected-resource">
            <el-checkbox
              v-if="editingPlan"
              :model-value="Boolean(editingPlan.items.find(item => item.resourceId === resource.id)?.completed)"
              :disabled="!resource.available"
              @change="(value: boolean | string | number) => togglePlanItem(resource.id, Boolean(value))"
            />
            <span>{{ resource.position }}. {{ resource.title }}</span>
            <div>
              <el-button text :disabled="index === 0" @click="movePlanResource(index, -1)">↑</el-button>
              <el-button
                text
                :disabled="index === selectedPlanResources.length - 1"
                @click="movePlanResource(index, 1)"
              >
                ↓
              </el-button>
            </div>
          </div>
        </div>
        <el-empty v-else :image-size="56" description="尚未选择资源" />
      </section>
    </div>

    <div v-if="editingPlan" class="encouragement-row">
      <el-button plain @click="requestEncouragement">给我一句鼓励</el-button>
      <span>{{ planEncouragement || '当前使用本地回退文案，不依赖 AI 服务。' }}</span>
    </div>

    <template #footer>
      <el-button v-if="editingPlan && editingPlan.status !== 3" type="danger" plain @click="archivePlan">
        归档
      </el-button>
      <span class="dialog-spacer" />
      <el-button @click="planDialog = false">取消</el-button>
      <el-button type="primary" :loading="planSaving" @click="savePlan">保存计划</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.learning-page {
  min-height: 70vh;
}

.learning-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 28px;
}

.eyebrow {
  color: var(--cs-primary);
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.14em;
}

.learning-heading h1 {
  margin: 10px 0 8px;
  font-size: clamp(34px, 5vw, 52px);
  letter-spacing: -0.05em;
}

.learning-heading p,
.history-toolbar p {
  margin: 0;
  color: var(--cs-muted);
}

.learning-tabs {
  display: flex;
  gap: 6px;
  margin-bottom: 30px;
  padding: 6px;
  border: 1px solid var(--cs-border);
  border-radius: 14px;
  background: white;
}

.learning-tabs button,
.filter-pills button {
  border: 0;
  background: transparent;
  color: var(--cs-muted);
  cursor: pointer;
}

.learning-tabs button {
  flex: 1;
  padding: 11px 14px;
  border-radius: 9px;
}

.learning-tabs button.active,
.filter-pills button.active {
  background: #eff6ff;
  color: var(--cs-primary);
  font-weight: 700;
}

.learning-tabs span {
  margin-left: 5px;
  font-size: 12px;
}

.summary-grid {
  display: grid;
  grid-template-columns: 1.4fr repeat(3, 1fr);
  gap: 16px;
  margin-bottom: 26px;
}

.summary-card {
  display: flex;
  min-height: 150px;
  flex-direction: column;
  padding: 23px;
  border: 1px solid var(--cs-border);
  border-radius: 16px;
  background: white;
}

.summary-card span,
.summary-card small {
  color: var(--cs-muted);
}

.summary-card span {
  font-size: 13px;
}

.summary-card strong {
  margin: 16px 0 auto;
  font-size: clamp(26px, 3vw, 38px);
  letter-spacing: -0.05em;
}

.summary-card small {
  margin-top: 12px;
  font-size: 11px;
  line-height: 1.5;
}

.total-card {
  color: white;
  border: 0;
  background:
    radial-gradient(circle at 85% 10%, rgba(255, 255, 255, 0.2), transparent 35%),
    linear-gradient(135deg, #1d4ed8, #0f766e);
}

.total-card span,
.total-card small {
  color: rgba(255, 255, 255, 0.8);
}

.overview-columns {
  display: grid;
  grid-template-columns: 1.15fr 1fr;
  gap: 20px;
}

.overview-panel {
  padding: 24px;
  border: 1px solid var(--cs-border);
  border-radius: 16px;
  background: white;
}

.panel-heading,
.section-toolbar,
.learning-card-head,
.plan-card-head,
.plan-progress-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.panel-heading h2 {
  margin: 7px 0 0;
  font-size: 23px;
  letter-spacing: -0.03em;
}

.compact-plan-list,
.recent-list {
  display: grid;
  gap: 10px;
  margin-top: 20px;
}

.compact-plan {
  display: grid;
  gap: 11px;
  width: 100%;
  padding: 14px;
  border: 1px solid #eef2f7;
  border-radius: 11px;
  background: #fbfcfe;
  color: var(--cs-text);
  text-align: left;
  cursor: pointer;
}

.compact-plan span {
  display: grid;
  gap: 4px;
}

.compact-plan small,
.recent-item small,
.plan-card small {
  color: var(--cs-muted);
}

.recent-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 13px 0;
  border-bottom: 1px solid #eef2f7;
}

.recent-item:last-child {
  border-bottom: 0;
}

.recent-main {
  display: grid;
  min-width: 0;
  gap: 5px;
  margin-right: auto;
}

.recent-main strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.section-toolbar {
  margin-bottom: 22px;
  color: var(--cs-muted);
  font-size: 13px;
}

.filter-pills {
  display: flex;
  gap: 4px;
  padding: 4px;
  border: 1px solid var(--cs-border);
  border-radius: 10px;
  background: white;
}

.filter-pills button {
  padding: 8px 14px;
  border-radius: 7px;
}

.learning-grid,
.plan-grid,
.resource-grid {
  display: grid;
  gap: 18px;
}

.learning-grid,
.resource-grid {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.plan-grid {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.learning-grid {
  min-height: 220px;
}

.learning-card {
  display: flex;
  min-height: 260px;
  flex-direction: column;
  padding: 21px;
  border: 1px solid var(--cs-border);
  border-radius: 14px;
  background: white;
}

.learning-card-head {
  justify-content: flex-start;
  flex-wrap: wrap;
  font-size: 12px;
}

.learning-card-head > span:last-child {
  margin-left: auto;
  color: var(--cs-muted);
}

.learning-card-title {
  margin: 17px 0 10px;
  color: var(--cs-text);
  font-size: 19px;
  font-weight: 750;
  line-height: 1.42;
}

.learning-card p {
  display: -webkit-box;
  overflow: hidden;
  margin: 0;
  color: var(--cs-muted);
  font-size: 13px;
  line-height: 1.7;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 3;
}

.learning-card-meta {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  margin-top: auto;
  padding-top: 18px;
  color: var(--cs-muted);
  font-size: 11px;
}

.learning-card-actions {
  display: flex;
  justify-content: space-between;
  margin-top: 13px;
  padding-top: 12px;
  border-top: 1px solid #f1f5f9;
}

.plan-card {
  display: grid;
  gap: 15px;
  padding: 22px;
  color: var(--cs-text);
  text-align: left;
}

.plan-card-head {
  color: var(--cs-muted);
  font-size: 12px;
}

.plan-card h3 {
  margin: 0;
  font-size: 22px;
  letter-spacing: -0.03em;
}

.plan-progress-line {
  margin-top: 8px;
  color: var(--cs-muted);
  font-size: 12px;
}

.plan-progress-line strong {
  color: var(--cs-primary);
}

.overdue {
  color: #dc2626;
}

.empty-block,
.login-block {
  padding: 50px 24px;
  text-align: center;
}

.pagination {
  justify-content: center;
  margin-top: 28px;
}

.history-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 20px;
}

.history-alert {
  margin-bottom: 16px;
}

.history-card {
  display: grid;
}

.history-remove {
  justify-self: end;
  margin-top: 6px;
}

.dialog-resource-title {
  margin: -4px 0 18px;
  color: var(--cs-muted);
  font-weight: 700;
}

.dialog-alert {
  margin-bottom: 18px;
}

.note-editor {
  width: 100%;
}

.note-editor small {
  display: block;
  margin-top: 8px;
  color: var(--cs-muted);
  text-align: right;
}

.note-preview {
  min-height: 210px;
  max-height: 360px;
  overflow-y: auto;
  padding: 14px;
  border: 1px solid var(--cs-border);
  border-radius: 8px;
  background: #fbfcfe;
}

.plan-form-row {
  display: grid;
  grid-template-columns: minmax(0, 1.5fr) minmax(180px, 0.7fr) minmax(140px, 0.5fr);
  gap: 14px;
}

.plan-editor-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px;
}

.plan-editor-grid h4 {
  margin: 0 0 10px;
}

.resource-option-list,
.selected-resource-list {
  display: grid;
  max-height: 300px;
  gap: 8px;
  overflow-y: auto;
  padding: 9px;
  border: 1px solid var(--cs-border);
  border-radius: 10px;
  background: #fbfcfe;
}

.resource-option,
.selected-resource {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 8px;
  border-radius: 7px;
  background: white;
}

.resource-option {
  cursor: pointer;
}

.resource-option span {
  display: grid;
  min-width: 0;
  gap: 3px;
}

.resource-option strong {
  overflow: hidden;
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.resource-option small {
  color: #dc2626;
  font-size: 11px;
}

.selected-resource > span {
  min-width: 0;
  margin-right: auto;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.selected-resource > div {
  display: flex;
}

.selected-resource :deep(.el-button) {
  padding: 2px 6px;
}

.encouragement-row {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 18px;
  padding: 14px;
  border-radius: 10px;
  background: #f8fafc;
  color: var(--cs-muted);
  font-size: 13px;
}

.dialog-spacer {
  flex: 1;
}

@media (max-width: 1050px) {
  .summary-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .learning-grid,
  .plan-grid,
  .resource-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .learning-heading,
  .section-toolbar,
  .history-toolbar {
    align-items: flex-start;
    flex-direction: column;
  }

  .learning-tabs {
    overflow-x: auto;
  }

  .learning-tabs button {
    flex: none;
    white-space: nowrap;
  }

  .summary-grid,
  .overview-columns,
  .learning-grid,
  .plan-grid,
  .resource-grid,
  .plan-form-row,
  .plan-editor-grid {
    grid-template-columns: 1fr;
  }
}
</style>
