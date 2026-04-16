import { developerDashboardMock } from '../mock/developerDashboard.mock'
import { syncDashboardUser } from './developerAbilityService'

const cloneData = (data) => {
  if (typeof structuredClone === 'function') {
    return structuredClone(data)
  }
  return JSON.parse(JSON.stringify(data))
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

const deriveDashboardFromMock = () => {
  const base = cloneData(developerDashboardMock)

  base.user = syncDashboardUser(base.user)

  const profile = Object.entries(base.user?.skills || {}).reduce((acc, [key, value]) => {
    acc[String(key).toLowerCase()] = Number(value) || 0
    return acc
  }, {})

  const nodeMap = base.skillNodes.reduce((acc, node) => {
    acc[node.id] = node
    return acc
  }, {})

  const derivedNodeStatus = {}
  base.skillNodes.forEach((node) => {
    if (node.status === 'completed') {
      derivedNodeStatus[node.id] = 'completed'
      return
    }

    const condition = node.unlock_condition || {}
    const meetsAbility = Object.entries(condition).every(([ability, min]) => {
      const value = profile[String(ability).toLowerCase()] || 0
      return value >= Number(min)
    })
    const deps = node.dependsOn || []
    const meetsDeps = deps.every((depId) => {
      const depStatus = derivedNodeStatus[depId] || nodeMap[depId]?.status
      return depStatus === 'completed'
    })
    derivedNodeStatus[node.id] = meetsAbility && meetsDeps ? 'unlocked' : 'locked'
  })

  base.projects = base.skillNodes.map((node) => {
    const nodeStatus = derivedNodeStatus[node.id] || 'locked'
    return {
      id: node.id,
      name: `${node.name} 知识训练副本`,
      difficulty: Math.max(1, Math.min(5, Number(node.level || 1))),
      tags: [node.name, 'Knowledge', 'Training'],
      status: nodeStatus === 'locked' ? 'locked' : 'not_started',
      locked: nodeStatus === 'locked',
    }
  })

  return base
}

export const getDeveloperDashboardData = async () => {
  const userId = getCurrentUserId()
  if (!userId) {
    return deriveDashboardFromMock()
  }

  try {
    const response = await fetch(`/api/developer/dashboard?userId=${userId}`)
    if (!response.ok) {
      return null
    }
    return response.json()
  } catch {
    return null
  }
}
