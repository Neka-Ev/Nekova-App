const toFixedMinutes = (value) => Math.round(value * 60)

const dayUsage = [
  { label: '00:00', minutes: 10 },
  { label: '03:00', minutes: 4 },
  { label: '06:00', minutes: 0 },
  { label: '09:00', minutes: 35 },
  { label: '12:00', minutes: 48 },
  { label: '15:00', minutes: 42 },
  { label: '18:00', minutes: 58 },
  { label: '21:00', minutes: 46 },
]

const weekUsage = [
  { label: 'Mon', minutes: 85 },
  { label: 'Tue', minutes: 95 },
  { label: 'Wed', minutes: 102 },
  { label: 'Thu', minutes: 88 },
  { label: 'Fri', minutes: 127 },
  { label: 'Sat', minutes: 140 },
  { label: 'Sun', minutes: 118 },
]

const monthUsage = Array.from({ length: 30 }, (_, index) => {
  const day = index + 1
  const base = 60 + ((day * 17) % 80)
  const fluctuation = day % 3 === 0 ? 20 : 0
  return {
    label: `${day}`,
    minutes: base + fluctuation,
  }
})

const communityByRange = {
  day: {
    posts: 2,
    likes: 21,
    comments: 9,
  },
  week: {
    posts: 11,
    likes: 106,
    comments: 54,
  },
  month: {
    posts: 46,
    likes: 430,
    comments: 233,
  },
}

const createEntry = (data) => ({
  ...data,
  activityScore: data.comments * 2 + data.likes * 3 + data.posts * 5,
})

const leaderboardByRange = {
  day: [
    createEntry({ userId: 2, nickname: 'Neka', role: 'DEVELOPER', loginDays: 1, onlineMinutes: 158, posts: 1, likes: 7, comments: 3, isFollowedByCurrentUser: false }),
    createEntry({ userId: 4, nickname: 'CICO', role: 'LEARNER', loginDays: 1, onlineMinutes: 133, posts: 0, likes: 8, comments: 4, isFollowedByCurrentUser: false }),
    createEntry({ userId: 3, nickname: 'SpuerNova', role: 'RESEARCHER', loginDays: 1, onlineMinutes: 119, posts: 1, likes: 3, comments: 2, isFollowedByCurrentUser: false }),
    createEntry({ userId: 6, nickname: 'Ada', role: 'DEVELOPER', loginDays: 1, onlineMinutes: 96, posts: 0, likes: 5, comments: 3, isFollowedByCurrentUser: false }),
    createEntry({ userId: 7, nickname: 'Lin', role: 'LEARNER', loginDays: 1, onlineMinutes: 84, posts: 0, likes: 2, comments: 2, isFollowedByCurrentUser: false }),
  ],
  week: [
    createEntry({ userId: 2, nickname: 'Neka', role: 'DEVELOPER', loginDays: 6, onlineMinutes: 739, posts: 4, likes: 35, comments: 13, isFollowedByCurrentUser: false }),
    createEntry({ userId: 4, nickname: 'CICO', role: 'LEARNER', loginDays: 7, onlineMinutes: 681, posts: 2, likes: 37, comments: 18, isFollowedByCurrentUser: false }),
    createEntry({ userId: 3, nickname: 'SpuerNova', role: 'RESEARCHER', loginDays: 5, onlineMinutes: 532, posts: 3, likes: 21, comments: 11, isFollowedByCurrentUser: false }),
    createEntry({ userId: 6, nickname: 'Ada', role: 'DEVELOPER', loginDays: 5, onlineMinutes: 486, posts: 1, likes: 18, comments: 9, isFollowedByCurrentUser: false }),
    createEntry({ userId: 7, nickname: 'Lin', role: 'LEARNER', loginDays: 4, onlineMinutes: 424, posts: 1, likes: 14, comments: 8, isFollowedByCurrentUser: false }),
  ],
  month: [
    createEntry({ userId: 2, nickname: 'Neka', role: 'DEVELOPER', loginDays: 26, onlineMinutes: 3280, posts: 19, likes: 138, comments: 57, isFollowedByCurrentUser: false }),
    createEntry({ userId: 4, nickname: 'CICO', role: 'LEARNER', loginDays: 29, onlineMinutes: 3154, posts: 16, likes: 141, comments: 71, isFollowedByCurrentUser: false }),
    createEntry({ userId: 3, nickname: 'SpuerNova', role: 'RESEARCHER', loginDays: 24, onlineMinutes: 2812, posts: 15, likes: 102, comments: 49, isFollowedByCurrentUser: false }),
    createEntry({ userId: 6, nickname: 'Ada', role: 'DEVELOPER', loginDays: 23, onlineMinutes: 2542, posts: 11, likes: 88, comments: 41, isFollowedByCurrentUser: false }),
    createEntry({ userId: 7, nickname: 'Lin', role: 'LEARNER', loginDays: 20, onlineMinutes: 2197, posts: 10, likes: 77, comments: 36, isFollowedByCurrentUser: false }),
  ],
}

export const studyCenterMock = {
  profile: {
    activeDays: 128,
    totalOnlineMinutes: toFixedMinutes(342.6),
    currentStreakDays: 9,
  },
  usageByRange: {
    day: dayUsage,
    week: weekUsage,
    month: monthUsage,
  },
  communityByRange,
  leaderboardByRange,
}
