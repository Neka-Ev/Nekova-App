<template>
  <section class="panel">
    <header class="panel-header">
      <h3>数据排行榜</h3>
      <span class="panel-tag">{{ periodTag }}</span>
    </header>

    <div class="metric-tabs">
      <button
        v-for="item in metricOptions"
        :key="item.value"
        class="metric-tab"
        :class="{ 'is-active': metric === item.value }"
        @click="metric = item.value"
      >
        {{ item.label }}
      </button>
      <span class="my-rank-text">我的排名: {{ myRankText }}</span>
    </div>

    <div class="content-wrap">
      <div v-if="error" class="status is-error">{{ error }}</div>

      <template v-else>
        <div v-if="loading && rankings.length === 0" class="skeleton-list">
          <div v-for="n in 5" :key="n" class="skeleton-item"></div>
        </div>

        <transition-group v-else name="rank" tag="div" class="leaderboard-list">
          <article
            v-for="(item, index) in displayRankings"
            :key="item.rankKey"
            class="rank-item"
            :class="[rankClass(index), { 'is-placeholder': item.isPlaceholder, 'is-self': isCurrentUser(item) }]"
          >
            <div class="rank-no">
              <template v-if="!item.isPlaceholder">
                <span v-if="index === 0" class="medal medal-gold">🥇</span>
                <span v-else-if="index === 1" class="medal medal-silver">🥈</span>
                <span v-else-if="index === 2" class="medal medal-bronze">🥉</span>
                <span v-else>{{ index + 1 }}</span>
              </template>
            </div>

            <div
              class="avatar-wrap"
              @mouseenter="hoverRowKey = item.rankKey"
              @mouseleave="hoverRowKey = null"
            >
              <button class="avatar" :disabled="item.isPlaceholder" @click="openUserProfile(item.userId)">
                <img v-if="!item.isPlaceholder && resolveAvatarUrl(item.avatarUrl)" :src="resolveAvatarUrl(item.avatarUrl)" alt="avatar" class="avatar-img" />
                <span v-else>{{ item.isPlaceholder ? '' : avatarText(item.nickname) }}</span>
              </button>
              <div v-if="!item.isPlaceholder && hoverRowKey === item.rankKey" class="profile-popover">
                <UserHoverCard
                  :user-id="item.userId"
                  :visible="hoverRowKey === item.rankKey"
                  :fallback-nickname="item.nickname"
                  :fallback-avatar-url="item.avatarUrl"
                />
                <button
                  class="btn-follow"
                  :disabled="!canFollow(item) || followLoadingId === item.userId"
                  @click="toggleFollow(item)"
                >
                  {{ item.isFollowedByCurrentUser ? '已关注' : '+ 关注' }}
                </button>
              </div>
            </div>

            <div class="rank-main">
              <div class="name-line" :class="{ 'is-self-name': isCurrentUser(item) }">{{ item.isPlaceholder ? '' : item.nickname }}</div>
              <div class="value-line">{{ item.isPlaceholder ? '' : metricValueText(item) }}</div>
            </div>
          </article>
        </transition-group>

        <div v-if="loading && rankings.length > 0" class="loading-overlay">切换中...</div>
      </template>
    </div>
  </section>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { getStudyCenterLeaderboard } from '../../services/studyCenterService'
import UserHoverCard from '../common/UserHoverCard.vue'
import { resolveMediaUrl } from '../../services/mediaUrlService'

const router = useRouter()

const props = defineProps({
  range: {
    type: String,
    required: true,
  },
  anchorDate: {
    type: String,
    required: true,
  },
})

const metric = ref('activityScore')
const hoverRowKey = ref(null)
const loading = ref(false)
const error = ref('')
const followLoadingId = ref(null)
const rankings = ref([])
const myRank = ref(null)

const metricOptions = [
  { label: '登录天数', value: 'loginDays' },
  { label: '学习时长', value: 'onlineMinutes' },
  { label: '活跃度', value: 'activityScore' },
]

const rangeLabelMap = {
  day: '日排行',
  week: '周排行',
  month: '月排行',
}

const rangeLabel = computed(() => rangeLabelMap[props.range] || '排行榜')

const toDate = (isoDate) => {
  const date = new Date(`${isoDate}T00:00:00`)
  return Number.isNaN(date.getTime()) ? new Date() : date
}

const startOfWeek = (date) => {
  const copy = new Date(date)
  const day = copy.getDay()
  const offset = day === 0 ? -6 : 1 - day
  copy.setDate(copy.getDate() + offset)
  return copy
}

const periodTag = computed(() => {
  const base = toDate(props.anchorDate)
  if (props.range === 'day') {
    return `${rangeLabel.value} · ${base.getMonth() + 1}/${base.getDate()}`
  }
  if (props.range === 'month') {
    return `${rangeLabel.value} · ${base.getFullYear()}-${String(base.getMonth() + 1).padStart(2, '0')}`
  }
  const weekStart = startOfWeek(base)
  const weekEnd = new Date(weekStart)
  weekEnd.setDate(weekStart.getDate() + 6)
  return `${rangeLabel.value} · ${weekStart.getMonth() + 1}/${weekStart.getDate()}-${weekEnd.getMonth() + 1}/${weekEnd.getDate()}`
})

const displayRankings = computed(() => {
  const list = rankings.value.map((item) => ({
    ...item,
    rankKey: `user-${item.userId}`,
    isPlaceholder: false,
  }))

  const remain = Math.max(0, 5 - list.length)
  for (let i = 0; i < remain; i += 1) {
    list.push({
      rankKey: `placeholder-${i}`,
      userId: null,
      nickname: '',
      role: '',
      loginDays: 0,
      onlineMinutes: 0,
      activityScore: 0,
      isFollowedByCurrentUser: false,
      isPlaceholder: true,
    })
  }

  return list
})

const getCurrentUserId = () => {
  try {
    const raw = localStorage.getItem('user')
    const user = raw ? JSON.parse(raw) : null
    const id = Number(user?.id)
    return Number.isFinite(id) && id > 0 ? id : null
  } catch {
    return null
  }
}

const fetchRanking = async () => {
  loading.value = true
  error.value = ''
  try {
    const data = await getStudyCenterLeaderboard(props.range, metric.value, props.anchorDate)
    rankings.value = data.rankings || []
    myRank.value = Number.isFinite(Number(data.myRank)) ? Number(data.myRank) : null
  } catch {
    error.value = '排行加载失败，请稍后重试。'
    myRank.value = null
  } finally {
    loading.value = false
  }
}

const myRankText = computed(() => (myRank.value ? `${myRank.value}` : '--'))

const metricValueText = (item) => {
  if (metric.value === 'loginDays') {
    return `登录 ${item.loginDays} 天`
  }
  if (metric.value === 'onlineMinutes') {
    return `学习 ${item.onlineMinutes} 分钟`
  }
  return `活跃度 ${item.activityScore}`
}

const avatarText = (nickname) => (nickname?.trim()?.charAt(0) || '?').toUpperCase()

const resolveAvatarUrl = (url) => {
  return resolveMediaUrl(url)
}

const canFollow = (item) => {
  const currentUserId = getCurrentUserId()
  return !!currentUserId && currentUserId !== item.userId
}

const isCurrentUser = (item) => {
  const currentUserId = getCurrentUserId()
  return !!currentUserId && !!item?.userId && currentUserId === item.userId
}

const rankClass = (index) => {
  if (index === 0) return 'is-top1'
  if (index === 1) return 'is-top2'
  if (index === 2) return 'is-top3'
  return ''
}

const toggleFollow = async (item) => {
  const currentUserId = getCurrentUserId()
  if (!currentUserId || currentUserId === item.userId) {
    return
  }

  followLoadingId.value = item.userId
  try {
    const response = await fetch('/api/users/follow', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        followerId: currentUserId,
        followingId: item.userId,
      }),
    })

    if (!response.ok) {
      return
    }

    const isFollowed = await response.json()
    item.isFollowedByCurrentUser = !!isFollowed
  } catch {
    // Ignore UI-only follow failures here.
  } finally {
    followLoadingId.value = null
  }
}

const openUserProfile = (userId) => {
  const id = Number(userId)
  if (!Number.isFinite(id) || id <= 0) return
  router.push(`/user-center/${id}`)
}

watch(() => props.range, fetchRanking, { immediate: true })
watch(() => props.anchorDate, fetchRanking)
watch(metric, fetchRanking)
</script>

<style scoped>
.panel {
  position: relative;
  z-index: 30;
  background: #fff;
  border: 1px solid #e6edf7;
  border-radius: 16px;
  padding: 18px;
  box-shadow: 0 10px 24px rgba(26, 54, 93, 0.08);
  min-height: 340px;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.panel-header h3 {
  margin: 0;
  color: #142641;
}

.panel-tag {
  border-radius: 999px;
  padding: 4px 10px;
  font-size: 12px;
  color: #35527b;
  background: #eef4ff;
  font-weight: 600;
}

.metric-tabs {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 14px;
}

.my-rank-text {
  margin-left: auto;
  color: #36537a;
  font-size: 12px;
  font-weight: 700;
}

.metric-tab {
  border: 1px solid #d5e1f2;
  background: #fff;
  color: #4b6384;
  border-radius: 999px;
  padding: 6px 10px;
  cursor: pointer;
  font-size: 12px;
  font-weight: 600;
}

.metric-tab.is-active {
  background: #2563eb;
  color: #fff;
  border-color: #2563eb;
}

.content-wrap {
  position: relative;
  min-height: 250px;
}

.status {
  min-height: 220px;
  display: grid;
  place-items: center;
  color: #597293;
}

.status.is-error {
  color: #c0392b;
}

.skeleton-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.skeleton-item {
  height: 56px;
  border-radius: 10px;
  background: linear-gradient(90deg, #eef3fb 25%, #f8fbff 37%, #eef3fb 63%);
  background-size: 400% 100%;
  animation: shimmer 1.2s ease-in-out infinite;
}

.leaderboard-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: 250px;
}

.rank-item {
  display: grid;
  grid-template-columns: 34px 44px 1fr;
  align-items: center;
  gap: 10px;
  border: 1px solid #edf2fb;
  border-radius: 10px;
  padding: 8px;
  background: #fff;
  transition: transform 0.25s ease, box-shadow 0.25s ease;
  min-height: 56px;
  user-select: none;
  cursor: default;
  position: relative;
  overflow: visible;
  z-index: 1;
}

.rank-item.is-self {
  border-color: #6fa3ff;
  box-shadow: 0 0 0 1px rgba(37, 99, 235, 0.35), 0 8px 20px rgba(37, 99, 235, 0.16);
}

.rank-item.is-self::after {
  content: '';
  position: absolute;
  inset: 0;
  border-radius: inherit;
  background: linear-gradient(110deg, rgba(255, 255, 255, 0) 28%, rgba(153, 198, 255, 0.72) 50%, rgba(255, 255, 255, 0) 72%);
  background-size: 220% 100%;
  background-position: 180% 0;
  animation: self-row-shine 2.4s ease-in-out infinite;
  pointer-events: none;
}

.rank-item.is-placeholder {
  border-style: dashed;
  border-color: #edf2fb;
  background: linear-gradient(90deg, #fafcff 0%, #f5f9ff 100%);
  box-shadow: none;
}

.rank-item.is-placeholder .avatar,
.rank-item.is-placeholder .name-line,
.rank-item.is-placeholder .value-line,
.rank-item.is-placeholder .rank-no {
  color: transparent;
}

.rank-item:hover {
  transform: translateY(-1px);
  box-shadow: 0 6px 14px rgba(36, 77, 146, 0.12);
  z-index: 40;
}

.rank-no {
  font-weight: 700;
  color: #1e3559;
  text-align: center;
}

.medal {
  display: inline-block;
  font-size: 18px;
  position: relative;
  overflow: hidden;
  border-radius: 8px;
  line-height: 1;
}

.medal::after {
  content: '';
  position: absolute;
  top: -40%;
  left: -80%;
  width: 45%;
  height: 180%;
  transform: rotate(24deg);
  background: linear-gradient(90deg, rgba(255, 255, 255, 0) 0%, rgba(255, 255, 255, 0.72) 45%, rgba(255, 255, 255, 0) 100%);
  pointer-events: none;
}

.medal-gold::after,
.medal-silver::after,
.medal-bronze::after {
  animation: medal-shine 2.2s ease-in-out infinite;
}

.is-top1 {
  border-color: #f6d87a;
  box-shadow: 0 0 0 1px rgba(246, 216, 122, 0.35), 0 8px 20px rgba(246, 216, 122, 0.25);
  animation: pulse-gold 1.8s ease-in-out infinite;
}

.is-top2 {
  border-color: #cfd8e7;
}

.is-top3 {
  border-color: #e5bf8b;
}

.avatar-wrap {
  position: relative;
  z-index: 20;
}

.avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  border: none;
  background: linear-gradient(145deg, #eff5ff 0%, #dbe8ff 100%);
  color: #244d92;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  overflow: hidden;
  cursor: pointer;
  padding: 0;
}

.avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.profile-popover {
  position: absolute;
  left: 44px;
  top: -8px;
  z-index: 200;
}

.btn-follow {
  margin-top: 8px;
  border: none;
  border-radius: 8px;
  padding: 6px 10px;
  background: #2563eb;
  color: #fff;
  font-weight: 600;
  cursor: pointer;
}

.btn-follow:disabled {
  background: #b7c7e7;
  cursor: not-allowed;
}

.name-line {
  color: #1e3559;
  font-weight: 700;
}

.name-line.is-self-name {
  color: #2563eb;
}

.value-line {
  color: #5f7592;
  font-size: 13px;
}

.loading-overlay {
  position: absolute;
  inset: 0;
  border-radius: 10px;
  display: grid;
  place-items: center;
  background: rgba(255, 255, 255, 0.45);
  color: #35527b;
  font-size: 13px;
  backdrop-filter: blur(1px);
}

.rank-enter-active,
.rank-leave-active,
.rank-move {
  transition: all 0.28s ease;
}

.rank-enter-from,
.rank-leave-to {
  opacity: 0;
  transform: translateY(8px);
}

@keyframes shimmer {
  0% { background-position: 100% 0; }
  100% { background-position: 0 0; }
}

@keyframes pulse-gold {
  0%, 100% { box-shadow: 0 0 0 1px rgba(246, 216, 122, 0.35), 0 8px 20px rgba(246, 216, 122, 0.2); }
  50% { box-shadow: 0 0 0 1px rgba(246, 216, 122, 0.55), 0 10px 24px rgba(246, 216, 122, 0.35); }
}

@keyframes medal-shine {
  0% { left: -85%; opacity: 0; }
  12% { opacity: 1; }
  40% { left: 130%; opacity: 0; }
  100% { left: 130%; opacity: 0; }
}

@keyframes self-row-shine {
  0% { background-position: 180% 0; opacity: 0; }
  12% { opacity: 1; }
  48% { background-position: -120% 0; opacity: 0; }
  100% { background-position: -120% 0; opacity: 0; }
}
</style>
