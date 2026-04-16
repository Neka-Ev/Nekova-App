<template>
  <section class="relative rounded-2xl border border-cyan-200/70 bg-white/85 p-5 shadow-[0_16px_35px_rgba(15,23,42,0.08)] transition-colors dark:border-cyan-300/20 dark:bg-slate-900/80 dark:shadow-[0_0_30px_rgba(56,189,248,0.12)]">
    <div class="mb-4 flex items-center justify-between gap-3">
      <h3 class="text-lg font-semibold text-slate-900 dark:text-white">Skill Tree</h3>
      <span class="rounded-full border border-cyan-300/45 bg-cyan-100/80 px-3 py-1 text-xs text-cyan-700 dark:border-cyan-300/25 dark:bg-cyan-400/10 dark:text-cyan-200">
        点击节点查看详情与学习流程
      </span>
    </div>

    <div class="relative h-[540px] overflow-hidden rounded-2xl border border-slate-200/90 bg-white/70 transition-colors dark:border-slate-700/50 dark:bg-slate-950/70">
      <svg class="pointer-events-none absolute inset-0 h-full w-full" viewBox="0 0 100 100" preserveAspectRatio="none">
        <defs>
          <linearGradient
            v-for="edge in resolvedEdges"
            :id="gradientId(edge)"
            :key="`grad-${edge.from}-${edge.to}`"
            :x1="edge.fromNode.position.x"
            :y1="edge.fromNode.position.y"
            :x2="edge.toNode.position.x"
            :y2="edge.toNode.position.y"
            gradientUnits="userSpaceOnUse"
          >
            <stop offset="0%" :stop-color="abilityColor(edge.fromDominantAbility)" stop-opacity="0.9" />
            <stop offset="100%" :stop-color="abilityColor(edge.toDominantAbility)" stop-opacity="0.9" />
          </linearGradient>
        </defs>

        <line
          v-for="edge in resolvedEdges"
          :key="`${edge.from}-${edge.to}`"
          :x1="edge.fromNode.position.x"
          :y1="edge.fromNode.position.y"
          :x2="edge.toNode.position.x"
          :y2="edge.toNode.position.y"
          :stroke="`url(#${gradientId(edge)})`"
          :stroke-opacity="edge.toStatus === 'locked' ? 0.35 : 0.95"
          stroke-width="1"
        />
      </svg>

      <div class="absolute inset-0">
        <SkillNode
          v-for="node in derivedNodes"
          :key="node.id"
          :node="node"
          :status="node.computedStatus"
          :dominant-ability="node.dominantAbility"
          :ability-contribution="node.abilityContribution"
          :is-selected="selectedNodeId === node.id"
          @click="handleNodeClick"
        />
      </div>
    </div>

    <transition name="detail-fade">
      <div
        v-if="selectedDetailNode"
        class="absolute inset-0 z-20 flex items-end justify-center rounded-2xl bg-slate-900/25 p-4 backdrop-blur-sm dark:bg-slate-950/65 md:items-center"
      >
        <article class="w-full max-w-xl rounded-2xl border border-cyan-300/50 bg-white/95 p-5 shadow-[0_18px_40px_rgba(15,23,42,0.2)] dark:border-cyan-300/30 dark:bg-slate-900/95 dark:shadow-[0_0_40px_rgba(34,211,238,0.2)]">
          <div class="mb-4 flex items-start justify-between gap-3">
            <div>
              <p class="text-xs uppercase tracking-[0.2em] text-cyan-600 dark:text-cyan-300">Skill Node</p>
              <h4 class="mt-1 text-xl font-semibold text-slate-900 dark:text-white">{{ selectedDetailNode.name }}</h4>
              <p class="mt-2 text-sm text-slate-600 dark:text-slate-300">{{ selectedDetailNode.description }}</p>
            </div>
            <button
              type="button"
              class="rounded-md border border-slate-300 px-2 py-1 text-xs text-slate-600 transition hover:border-cyan-500 hover:text-cyan-700 dark:border-slate-600 dark:text-slate-300 dark:hover:border-cyan-300 dark:hover:text-cyan-200"
              @click="$emit('close-detail')"
            >
              关闭
            </button>
          </div>

          <div>
            <p class="text-xs uppercase tracking-wider text-slate-500 dark:text-slate-400">学习资源入口</p>
            <ul class="mt-2 space-y-2 text-sm text-slate-700 dark:text-slate-200">
              <li
                v-for="resource in normalizedResources(selectedDetailNode.resources)"
                :key="resource.label"
                class="rounded-lg border border-slate-200 bg-slate-50/90 px-3 py-2 dark:border-slate-700/70 dark:bg-slate-800/80"
              >
                <a
                  v-if="resource.url"
                  :href="resource.url"
                  target="_blank"
                  rel="noopener noreferrer"
                  class="text-cyan-700 underline-offset-2 hover:underline dark:text-cyan-300"
                >
                  {{ resource.label }}
                </a>
                <span v-else>{{ resource.label }}</span>
              </li>
            </ul>
          </div>

          <div
            v-if="challengeMeta"
            class="mt-4 rounded-xl border border-cyan-300/45 bg-cyan-50/70 p-3 dark:border-cyan-400/30 dark:bg-cyan-500/10"
          >
            <div class="flex items-center justify-between gap-2">
              <p class="text-xs font-semibold uppercase tracking-wider text-cyan-700 dark:text-cyan-200">学习项目流程</p>
              <span class="text-[11px]" :class="challengeStatusClass(selectedDetailNode.computedStatus)">
                {{ challengeStatusLabel(selectedDetailNode.computedStatus) }}
              </span>
            </div>

            <p class="mt-2 text-sm text-slate-700 dark:text-slate-200">
              共 {{ challengeMeta.stepCount }} 步，覆盖 {{ challengeMeta.stepTitles.slice(0, 3).join(' / ') }}
            </p>

            <div class="mt-3 rounded-lg border border-slate-200/80 bg-white/75 px-2.5 py-2 text-[11px] text-slate-700 dark:border-slate-700/70 dark:bg-slate-900/60 dark:text-slate-200">
              <p v-if="selectedDetailNode.computedStatus === 'locked'" class="font-medium text-amber-700 dark:text-amber-300">🔒 解锁节点还需要：</p>
              <p v-else class="font-medium text-emerald-700 dark:text-emerald-300">✓ 已解锁</p>
              <div class="mt-1.5 flex flex-wrap gap-1.5">
                <span
                  v-for="item in unlockRequirements(selectedDetailNode)"
                  :key="`${selectedDetailNode.id}-${item.ability}`"
                  class="rounded-full border px-2 py-0.5"
                  :class="item.remaining > 0
                    ? 'border-amber-300/70 bg-amber-100/70 text-amber-700 dark:border-amber-400/35 dark:bg-amber-500/10 dark:text-amber-200'
                    : 'border-emerald-300/70 bg-emerald-100/70 text-emerald-700 dark:border-emerald-400/35 dark:bg-emerald-500/10 dark:text-emerald-200'"
                >
                  {{ unlockRequirementLabel(item) }}
                </span>
                <span
                  v-if="!unlockRequirements(selectedDetailNode).length"
                  class="rounded-full border border-slate-300/70 bg-slate-100/80 px-2 py-0.5 text-slate-600 dark:border-slate-500/40 dark:bg-slate-700/40 dark:text-slate-200"
                >
                  无额外能力要求
                </span>
              </div>
            </div>

            <div class="mt-2 flex flex-wrap gap-2">
              <span
                v-if="selectedDetailNode.computedStatus === 'completed'"
                class="rounded-full border border-slate-300/70 bg-slate-100/80 px-2 py-0.5 text-[11px] text-slate-700 dark:border-slate-500/40 dark:bg-slate-700/40 dark:text-slate-200"
              >
                No Reward
              </span>
              <span
                v-for="reward in selectedDetailNode.computedStatus === 'completed' ? [] : challengeMeta.rewards"
                :key="`${selectedDetailNode.id}-${reward.ability}`"
                class="rounded-full border border-emerald-300/60 bg-emerald-100/75 px-2 py-0.5 text-[11px] text-emerald-700 dark:border-emerald-400/35 dark:bg-emerald-500/15 dark:text-emerald-200"
              >
                {{ rewardLabel(reward) }}
              </span>
            </div>

            <div class="mt-3 grid grid-cols-1 gap-1 rounded-lg border border-slate-200/80 bg-white/70 px-2.5 py-2 text-[11px] text-slate-600 dark:border-slate-700/70 dark:bg-slate-900/60 dark:text-slate-300">
              <p>解锁时间：{{ formatTime(selectedDetailNode.projectUnlockedAt) }}</p>
              <p>完成时间：{{ formatTime(selectedDetailNode.projectCompletedAt) }}</p>
              <p>上次挑战：{{ formatTime(selectedDetailNode.projectLastChallengeAt) }}</p>
            </div>

            <div class="mt-3 flex justify-end">
              <button
                type="button"
                class="rounded-lg bg-gradient-to-r from-violet-500 to-cyan-500 px-3 py-2 text-xs font-semibold text-white transition hover:-translate-y-0.5 disabled:cursor-not-allowed disabled:opacity-45"
                :disabled="selectedDetailNode.computedStatus === 'locked'"
                @click="startChallenge(selectedDetailNode)"
              >
                <span v-if="selectedDetailNode.computedStatus === 'locked'" class="mr-1" aria-hidden="true">🔒</span>
                {{ challengeButtonLabel(selectedDetailNode) }}
              </button>
            </div>
          </div>
        </article>
      </div>
    </transition>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import SkillNode from './SkillNode.vue'
import { projectPlaygroundConfigMock } from '../../../mock/projectPlaygroundConfig.mock'

const props = defineProps({
  nodes: {
    type: Array,
    required: true,
  },
  edges: {
    type: Array,
    required: true,
  },
  userProfile: {
    type: Object,
    required: true,
  },
  selectedNodeId: {
    type: String,
    default: '',
  },
  projects: {
    type: Array,
    default: () => [],
  },
})

const emit = defineEmits(['select-node', 'close-detail', 'open-project'])

const projectMap = computed(() =>
  (Array.isArray(props.projects) ? props.projects : []).reduce((acc, item) => {
    acc[String(item?.id || '')] = item
    return acc
  }, {}),
)

const normalizedProfile = computed(() => {
  return Object.entries(props.userProfile || {}).reduce((acc, [key, value]) => {
    acc[key.toLowerCase()] = Number(value) || 0
    return acc
  }, {})
})

const baseNodeMap = computed(() => {
  return props.nodes.reduce((map, node) => {
    map[node.id] = node
    return map
  }, {})
})

const meetsUnlockCondition = (node) => {
  const condition = node.unlockCondition || node.unlock_condition || {}
  return Object.entries(condition).every(([abilityKey, minValue]) => {
    const userValue = normalizedProfile.value[abilityKey.toLowerCase()] || 0
    return userValue >= Number(minValue)
  })
}

const dominantAbilityOf = (node) => {
  const weights = node.abilityWeight || node.ability_weight || {}
  const sorted = Object.entries(weights)
    .map(([key, value]) => ({ key: key.toLowerCase(), value: Number(value) || 0 }))
    .sort((a, b) => b.value - a.value)
  return sorted[0]?.key || 'coding'
}

const derivedStatusMap = computed(() => {
  const map = {}

  props.nodes.forEach((node) => {
    if (node.status === 'completed') {
      map[node.id] = 'completed'
      return
    }

    if (node.status === 'locked') {
      map[node.id] = 'locked'
      return
    }

    const dependencyIds = node.dependsOn || []
    const depsSatisfied = dependencyIds.every((depId) => map[depId] === 'completed' || baseNodeMap.value[depId]?.status === 'completed')
    const unlocked = depsSatisfied && meetsUnlockCondition(node)
    map[node.id] = unlocked ? 'unlocked' : 'locked'
  })

  return map
})

const centeredPositionMap = computed(() => {
  if (!props.nodes.length) {
    return {}
  }

  const xValues = props.nodes.map((item) => Number(item?.position?.x || 50))
  const yValues = props.nodes.map((item) => Number(item?.position?.y || 50))

  const minX = Math.min(...xValues)
  const maxX = Math.max(...xValues)
  const minY = Math.min(...yValues)
  const maxY = Math.max(...yValues)

  const centerX = (minX + maxX) / 2
  const centerY = (minY + maxY) / 2

  const safeRangeX = Math.max(1, maxX - minX)
  const safeRangeY = Math.max(1, maxY - minY)

  const maxOffsetX = safeRangeX / 2
  const maxOffsetY = safeRangeY / 2

  // Keep the full graph visually centered with margins.
  const targetHalfWidth = 30
  const targetHalfHeight = 24

  return props.nodes.reduce((acc, node) => {
    const rawX = Number(node?.position?.x || 50)
    const rawY = Number(node?.position?.y || 50)

    const normalizedOffsetX = ((rawX - centerX) / Math.max(1, maxOffsetX)) * targetHalfWidth
    const normalizedOffsetY = ((rawY - centerY) / Math.max(1, maxOffsetY)) * targetHalfHeight

    acc[node.id] = {
      x: Math.max(10, Math.min(90, 50 + normalizedOffsetX)),
      y: Math.max(12, Math.min(88, 50 + normalizedOffsetY)),
    }
    return acc
  }, {})
})

const abilityContributionMap = computed(() => {
  const abilityKeys = ['coding', 'ai', 'system', 'theory']
  const base = abilityKeys.reduce((acc, key) => {
    acc[key] = 0
    return acc
  }, {})

  return projectPlaygroundConfigMock.reduce((acc, config) => {
    const skillId = String(config?.skill || config?.id || '')
    if (!skillId) {
      return acc
    }

    const abilityTotals = { ...base }
    const steps = Array.isArray(config?.steps) ? config.steps : []

    steps.forEach((step) => {
      const ability = String(step?.reward?.ability || '').toLowerCase()
      const xp = Number(step?.reward?.xp || 0)
      if (!xp) {
        return
      }
      if (ability === 'system_design') {
        abilityTotals.system += xp
        return
      }
      if (Object.prototype.hasOwnProperty.call(abilityTotals, ability)) {
        abilityTotals[ability] += xp
      }
    })

    const total = Object.values(abilityTotals).reduce((sum, value) => sum + value, 0)
    const contribution = { ...base }
    if (total > 0) {
      abilityKeys.forEach((key) => {
        contribution[key] = Math.round((abilityTotals[key] / total) * 100)
      })
    }

    acc[skillId] = contribution
    return acc
  }, {})
})

const defaultAbilityContribution = {
  coding: 0,
  ai: 0,
  system: 0,
  theory: 0,
}

const derivedNodes = computed(() => {
  return props.nodes.map((node) => ({
    ...node,
    position: centeredPositionMap.value[node.id] || node.position,
    computedStatus: derivedStatusMap.value[node.id] || 'locked',
    dominantAbility: dominantAbilityOf(node),
    abilityContribution: abilityContributionMap.value[String(node.id)] || defaultAbilityContribution,
    projectStatus: String(projectMap.value[String(node.id)]?.status || 'not_started'),
    projectUnlockedAt: projectMap.value[String(node.id)]?.unlockedAt || null,
    projectCompletedAt: projectMap.value[String(node.id)]?.completedAt || null,
    projectLastChallengeAt: projectMap.value[String(node.id)]?.lastChallengeAt || null,
  }))
})

const derivedNodeMap = computed(() => {
  return derivedNodes.value.reduce((map, node) => {
    map[node.id] = node
    return map
  }, {})
})

const resolvedEdges = computed(() => {
  return props.edges
    .map((edge) => {
      const fromNode = derivedNodeMap.value[edge.from]
      const toNode = derivedNodeMap.value[edge.to]
      return {
        ...edge,
        fromNode,
        toNode,
        fromDominantAbility: fromNode?.dominantAbility || 'coding',
        toDominantAbility: toNode?.dominantAbility || 'coding',
        toStatus: toNode?.computedStatus || 'locked',
      }
    })
    .filter((edge) => edge.fromNode && edge.toNode)
})

const selectedDetailNode = computed(() => {
  return derivedNodeMap.value[props.selectedNodeId] || null
})

const challengeMetaMap = computed(() =>
  projectPlaygroundConfigMock.reduce((map, config) => {
    const stepList = Array.isArray(config.steps) ? config.steps : []
    const rewardMap = stepList.reduce((acc, step) => {
      const ability = String(step?.reward?.ability || '').toLowerCase()
      const xp = Number(step?.reward?.xp || 0)
      if (!ability || !xp) {
        return acc
      }
      acc[ability] = (acc[ability] || 0) + xp
      return acc
    }, {})
    map[String(config.skill || config.id)] = {
      stepCount: stepList.length,
      stepTitles: stepList.map((step) => step.title),
      rewards: Object.entries(rewardMap).map(([ability, value]) => ({ ability, value })),
    }
    return map
  }, {}),
)

const challengeMeta = computed(() => {
  const skillId = selectedDetailNode.value?.id
  if (!skillId) {
    return null
  }
  return challengeMetaMap.value[String(skillId)] || null
})

const handleNodeClick = (node) => {
  emit('select-node', node.id)
}

const startChallenge = (node) => {
  if (!node || node.computedStatus === 'locked') {
    return
  }
  emit('open-project', node.id)
}

const challengeStatusLabel = (status) => {
  if (status === 'completed') {
    return '已完成'
  }
  if (status === 'unlocked') {
    return '未完成'
  }
  return '未解锁'
}

const challengeButtonLabel = (node) => {
  if (String(node?.computedStatus || '') === 'locked') {
    return '开始挑战'
  }
  const projectStatus = String(node?.projectStatus || 'not_started')
  if (projectStatus === 'in_progress') {
    return '继续挑战'
  }
  return '开始挑战'
}

const formatTime = (value) => {
  const raw = String(value || '').trim()
  if (!raw) {
    return '--'
  }
  // Backend already returns yyyy-MM-dd HH:mm; keep fallback for ISO values.
  if (/^\d{4}-\d{2}-\d{2}\s\d{2}:\d{2}$/.test(raw)) {
    return raw
  }
  const parsed = new Date(raw)
  if (Number.isNaN(parsed.getTime())) {
    return raw
  }
  const pad = (num) => String(num).padStart(2, '0')
  return `${parsed.getFullYear()}-${pad(parsed.getMonth() + 1)}-${pad(parsed.getDate())} ${pad(parsed.getHours())}:${pad(parsed.getMinutes())}`
}

const challengeStatusClass = (status) => {
  if (status === 'completed') {
    return 'text-emerald-700 dark:text-emerald-300'
  }
  if (status === 'unlocked') {
    return 'text-cyan-700 dark:text-cyan-300'
  }
  return 'text-slate-500 dark:text-slate-400'
}

const normalizeAbilityKey = (ability) => {
  const key = String(ability || '').toLowerCase()
  if (key === 'system_design') {
    return 'system'
  }
  return key
}

const abilityLabelMap = {
  coding: 'Coding',
  ai: 'AI',
  system: 'System',
  theory: 'Theory',
}

const unlockRequirements = (node) => {
  if (!node) {
    return []
  }
  const condition = node.unlockCondition || node.unlock_condition || {}
  return Object.entries(condition).map(([abilityKey, minValue]) => {
    const normalizedKey = normalizeAbilityKey(abilityKey)
    const required = Math.max(0, Number(minValue) || 0)
    const current = Math.max(0, Number(normalizedProfile.value[normalizedKey] || 0))
    return {
      ability: normalizedKey,
      required,
      current,
      remaining: Math.max(0, required - current),
    }
  })
}

const unlockRequirementLabel = (item) => {
  const label = abilityLabelMap[item.ability] || item.ability
  return `${label} ${item.remaining}`
}

const rewardLabel = (reward) => {
  const abilityMap = {
    coding: 'Coding',
    ai: 'AI',
    system: 'System',
    theory: 'Theory',
  }
  const key = String(reward?.ability || '').toLowerCase()
  const value = Number(reward?.value || 0)
  return `${abilityMap[key] || key} +${value}`
}

const abilityColor = (ability) => {
  const key = String(ability || '').toLowerCase()
  if (key === 'coding') {
    return '#3b82f6'
  }
  if (key === 'ai') {
    return '#a855f7'
  }
  if (key === 'system') {
    return '#f97316'
  }
  return '#10b981'
}

const gradientId = (edge) => `edge-${edge.from}-${edge.to}`

const normalizedResources = (resources) =>
  (Array.isArray(resources) ? resources : []).map((item) => {
    if (typeof item === 'string') {
      return { label: item, url: '' }
    }
    return {
      label: item?.label || item?.title || '学习资源',
      url: item?.url || '',
    }
  })
</script>

<style scoped>
.detail-fade-enter-active,
.detail-fade-leave-active {
  transition: opacity 0.28s ease;
}

.detail-fade-enter-from,
.detail-fade-leave-to {
  opacity: 0;
}
</style>

