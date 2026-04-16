const PROFILE_KEY = 'developer.ability.profile'
const COMPLETED_SKILLS_KEY = 'developer.completed.skills'
const STEP_REWARD_CLAIMS_KEY = 'developer.step.reward.claims'

const defaultProfile = {
  coding: 0,
  ai: 0,
  system: 0,
  theory: 0,
  xp: 0,
  totalXP: 0,
  level: 1,
}

const clampAbility = (value) => Math.max(0, Math.min(100, Number(value) || 0))


const clone = (data) => {
  if (typeof structuredClone === 'function') {
    return structuredClone(data)
  }
  return JSON.parse(JSON.stringify(data))
}

const normalizeProfile = (profile) => {
  const merged = {
    ...defaultProfile,
    ...(profile || {}),
  }

  const xp = Number(merged.totalXP || merged.xp || 0)
  return {
      coding: clampAbility(merged.coding),
      ai: clampAbility(merged.ai || merged.AI),
      system: clampAbility(merged.system),
      theory: clampAbility(merged.theory),
    xp,
    totalXP: xp,
    level: Math.floor(xp / 100) + 1,
  }
}

export const getAbilityProfile = () => {
  try {
    const raw = localStorage.getItem(PROFILE_KEY)
    const parsed = raw ? JSON.parse(raw) : null
    return normalizeProfile(parsed)
  } catch (error) {
    return clone(defaultProfile)
  }
}

export const saveAbilityProfile = (profile) => {
  const normalized = normalizeProfile(profile)
  localStorage.setItem(PROFILE_KEY, JSON.stringify(normalized))
  return normalized
}

export const applyStepReward = (reward) => {
  if (!reward || !reward.ability) {
    return getAbilityProfile()
  }

  const ability = String(reward.ability).toLowerCase()
  const xpGain = Number(reward.xp || 0)
  const profile = getAbilityProfile()

  if (!Object.prototype.hasOwnProperty.call(profile, ability)) {
    return profile
  }

    const before = clampAbility(profile[ability])
    const after = clampAbility(before + xpGain)
    const actualGain = after - before

    profile[ability] = after
    profile.totalXP += actualGain
    profile.xp = profile.totalXP
    profile.level = Math.floor(profile.totalXP / 100) + 1

  return saveAbilityProfile(profile)
}

const getStepRewardClaims = () => {
  try {
    const raw = localStorage.getItem(STEP_REWARD_CLAIMS_KEY)
    const parsed = raw ? JSON.parse(raw) : {}
    return parsed && typeof parsed === 'object' ? parsed : {}
  } catch (error) {
    return {}
  }
}

const saveStepRewardClaims = (claims) => {
  localStorage.setItem(STEP_REWARD_CLAIMS_KEY, JSON.stringify(claims || {}))
}

export const applyStepRewardOnce = ({ skillId, stepId, reward }) => {
  const normalizedSkill = String(skillId || '')
  const normalizedStep = String(stepId || '')

  if (!normalizedSkill || !normalizedStep || !reward?.ability) {
    return { profile: getAbilityProfile(), applied: false }
  }

  const claims = getStepRewardClaims()
  const claimedStepSet = new Set(Array.isArray(claims[normalizedSkill]) ? claims[normalizedSkill] : [])
  if (claimedStepSet.has(normalizedStep)) {
    return { profile: getAbilityProfile(), applied: false }
  }

  const profile = applyStepReward(reward)
  claimedStepSet.add(normalizedStep)
  claims[normalizedSkill] = [...claimedStepSet]
  saveStepRewardClaims(claims)

  return { profile, applied: true }
}

export const getCompletedSkills = () => {
  try {
    const raw = localStorage.getItem(COMPLETED_SKILLS_KEY)
    const parsed = raw ? JSON.parse(raw) : []
    return Array.isArray(parsed) ? parsed : []
  } catch (error) {
    return []
  }
}

export const markSkillCompleted = (skillId) => {
  const current = getCompletedSkills()
  if (current.includes(skillId)) {
    return current
  }
  const next = [...current, skillId]
  localStorage.setItem(COMPLETED_SKILLS_KEY, JSON.stringify(next))
  return next
}

export const syncDashboardUser = (user) => {
  const profile = getAbilityProfile()
  const nextLevelXp = profile.level * 100

  return {
    ...user,
    level: profile.level,
    xp: profile.totalXP,
    nextLevelXp,
    skills: {
      coding: profile.coding,
      ai: profile.ai,
      system: profile.system,
      theory: profile.theory,
    },
  }
}

export const resetDeveloperLocalProgress = () => {
    const keys = [
        'developer.ability.profile',
        'developer.completed.skills',
        'developer.step.reward.claims',
        'developer.generated.playground.configs',
    ]
    keys.forEach((key) => localStorage.removeItem(key))
}

const getCurrentUserId = () => {
  try {
    const raw = localStorage.getItem('user')
    const user = raw ? JSON.parse(raw) : null
    return Number(user?.id) || null
  } catch {
    return null
  }
}

export const submitStepRewardToApi = async (payload) => {
  const userId = Number(payload?.userId) || getCurrentUserId()
  if (!userId) {
    return { ok: true, payload }
  }

  try {
    const response = await fetch('/api/projects/step-reward', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        ...payload,
        userId,
      }),
    })

    if (!response.ok) {
      return { ok: false, payload }
    }

    const data = await response.json()
    return {
      ok: Boolean(data?.ok),
      payload: data,
    }
  } catch {
    return { ok: false, payload }
  }
 }
