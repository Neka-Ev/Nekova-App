import axios from 'axios'

const API_BASE = '/api'

export const toggleFollow = async (followerId, followingId) => {
  if (!followerId || !followingId) {
    throw new Error('followerId and followingId are required')
  }

  const res = await axios.post(`${API_BASE}/users/follow`, {
    followerId,
    followingId,
  })

  return res.data === true
}

export const fetchFollowingIdSet = async (userId) => {
  if (!userId) return new Set()

  const res = await axios.get(`${API_BASE}/users/${userId}/following`)
  const ids = (res.data || [])
    .map((item) => item.userId)
    .filter((id) => Number.isFinite(Number(id)))
    .map((id) => Number(id))

  return new Set(ids)
}

