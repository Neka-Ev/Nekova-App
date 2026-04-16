import { studyCenterMock } from '../mock/studyCenter.mock'

const cloneData = (data) => {
  if (typeof structuredClone === 'function') {
    return structuredClone(data)
  }
  return JSON.parse(JSON.stringify(data))
}

const normalizeRange = (range) => {
  if (range === 'day' || range === 'week' || range === 'month') {
    return range
  }
  return 'week'
}

const normalizeAnchorDate = (anchorDate) => {
  if (typeof anchorDate !== 'string') {
    return new Date().toISOString().slice(0, 10)
  }
  const matched = /^\d{4}-\d{2}-\d{2}$/.test(anchorDate)
  return matched ? anchorDate : new Date().toISOString().slice(0, 10)
}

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

export const getStudyCenterCurrentUserId = () => getCurrentUserId()

const buildMockResponse = (range, anchorDate) => {
  const safeRange = normalizeRange(range)
  const safeAnchorDate = normalizeAnchorDate(anchorDate)
  const data = cloneData(studyCenterMock)

  // Keep mock behavior deterministic while still reflecting period jumps in the UI.
  const anchorSeed = safeAnchorDate.split('-').map((item) => Number(item)).reduce((sum, value) => sum + value, 0)
  const usageSeries = (data.usageByRange[safeRange] || []).map((item, index) => {
    const drift = ((anchorSeed + index * 3) % 7) - 3
    return {
      ...item,
      minutes: Math.max(0, (Number(item.minutes) || 0) + drift),
    }
  })

  return {
    range: safeRange,
    anchorDate: safeAnchorDate,
    profile: data.profile,
    usageSeries,
    communityStats: data.communityByRange[safeRange],
  }
}

const sortLeaderboard = (items, metric) => {
  const safeMetric = metric === 'loginDays' || metric === 'onlineMinutes' || metric === 'activityScore'
    ? metric
    : 'activityScore'

  return [...items]
    .sort((a, b) => (Number(b?.[safeMetric]) || 0) - (Number(a?.[safeMetric]) || 0))
    .slice(0, 5)
}

const resolveMyRank = (items, metric, currentUserId) => {
  if (!currentUserId) {
    return null
  }
  const ordered = sortLeaderboard(items, metric)
  const index = ordered.findIndex((item) => Number(item?.userId) === Number(currentUserId))
  return index >= 0 ? index + 1 : null
}

const buildMockLeaderboard = (range, metric, anchorDate, currentUserId = null) => {
  const safeRange = normalizeRange(range)
  const safeAnchorDate = normalizeAnchorDate(anchorDate)
  const data = cloneData(studyCenterMock)
  const list = data.leaderboardByRange?.[safeRange] || []

  const anchorSeed = safeAnchorDate.split('-').map((item) => Number(item)).reduce((sum, value) => sum + value, 0)
  const shifted = list.map((item, index) => {
    const delta = ((anchorSeed + index) % 4) - 1
    return {
      ...item,
      loginDays: Math.max(0, (Number(item.loginDays) || 0) + (safeRange === 'day' ? 0 : delta)),
      onlineMinutes: Math.max(0, (Number(item.onlineMinutes) || 0) + delta * 12),
      posts: Math.max(0, (Number(item.posts) || 0) + delta),
      likes: Math.max(0, (Number(item.likes) || 0) + delta * 2),
      comments: Math.max(0, (Number(item.comments) || 0) + delta),
    }
  }).map((entry) => ({
    ...entry,
    activityScore: entry.comments * 2 + entry.likes * 3 + entry.posts * 5,
  }))

  return {
    range: safeRange,
    anchorDate: safeAnchorDate,
    metric,
    rankings: sortLeaderboard(shifted, metric),
    myRank: resolveMyRank(shifted, metric, currentUserId),
  }
}

export const getStudyCenterStats = async (range = 'week', anchorDate = new Date().toISOString().slice(0, 10)) => {
  const safeRange = normalizeRange(range)
  const safeAnchorDate = normalizeAnchorDate(anchorDate)
  const userId = getCurrentUserId()

  if (!userId) {
    return buildMockResponse(safeRange, safeAnchorDate)
  }

  const response = await fetch(`/api/study-center/overview?range=${encodeURIComponent(safeRange)}&anchorDate=${encodeURIComponent(safeAnchorDate)}&userId=${userId}`)
  if (!response.ok) {
    throw new Error('Failed to load overview from backend')
  }
  return response.json()
}

export const getStudyCenterLeaderboard = async (range = 'week', metric = 'activityScore', anchorDate = new Date().toISOString().slice(0, 10)) => {
  const safeRange = normalizeRange(range)
  const safeAnchorDate = normalizeAnchorDate(anchorDate)
  const userId = getCurrentUserId()

  if (!userId) {
    return buildMockLeaderboard(safeRange, metric, safeAnchorDate, null)
  }

  const response = await fetch(`/api/study-center/leaderboard?range=${encodeURIComponent(safeRange)}&metric=${encodeURIComponent(metric)}&anchorDate=${encodeURIComponent(safeAnchorDate)}&userId=${userId}`)
  if (!response.ok) {
    throw new Error('Failed to load leaderboard from backend')
  }
  return response.json()
}

