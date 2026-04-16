<template>
  <section class="rounded-2xl border border-slate-200/80 bg-white/90 p-4 shadow-[0_14px_30px_rgba(30,41,59,0.08)] dark:border-slate-700/80 dark:bg-slate-900/80">
    <div class="mb-3 flex items-center justify-between gap-3">
      <h3 class="text-sm font-semibold text-slate-800 dark:text-slate-100">Agent Animator Graph</h3>
      <span class="rounded-full border px-2 py-0.5 text-[11px]" :class="phaseClass">{{ phaseLabel }}</span>
    </div>

    <p class="mb-3 rounded-lg border border-violet-300/40 bg-violet-50/70 px-3 py-2 text-xs text-violet-700 dark:border-violet-400/30 dark:bg-violet-500/10 dark:text-violet-200">
      状态说明：{{ stateHint }}
    </p>

    <div class="animator-board relative h-[30rem] overflow-hidden rounded-xl border border-slate-200/80 dark:border-slate-700">
      <div class="camera-stage" :style="cameraStyle">
        <svg class="pointer-events-none absolute inset-0 h-full w-full" viewBox="0 0 100 100" preserveAspectRatio="none">
          <path
            v-for="edge in machineEdges"
            :key="edge.id"
            class="edge"
            :d="edge.path"
            :class="edgeClass(edge)"
          />
        </svg>

        <article
          v-for="node in machineNodes"
          :key="node.id"
          class="anim-node absolute -translate-x-1/2 -translate-y-1/2"
          :class="nodeClass(node)"
          :style="{ left: `${node.x}%`, top: `${node.y}%` }"
        >
          <p class="text-[10px] uppercase tracking-[0.16em] text-slate-500 dark:text-slate-400">{{ node.tag }}</p>
          <p class="mt-0.5 text-[11px] font-semibold">{{ node.label }}</p>
        </article>
      </div>
    </div>

    <div class="mt-3 h-1.5 rounded-full bg-slate-200 dark:bg-slate-700">
      <div class="h-full rounded-full bg-gradient-to-r from-violet-500 via-cyan-500 to-emerald-400 transition-all duration-700" :style="{ width: `${progress}%` }" />
    </div>

    <pre class="mt-3 overflow-auto rounded-xl border border-slate-800 bg-slate-950 p-3 font-mono text-xs">
      <code class="agent-code block">
        <span
          v-for="(line, index) in codeLines"
          :key="line.id"
          class="code-line block px-1"
          :class="index === activeLineIndex ? 'code-line-active' : ''"
          v-html="line.html"
        />
      </code>
    </pre>
  </section>
</template>

<script setup>
import { computed, onUnmounted, ref, watch } from 'vue'

const props = defineProps({
  state: {
    type: Object,
    required: true,
  },
  focus: {
    type: Array,
    default: () => [],
  },
  currentStep: {
    type: Object,
    default: null,
  },
  allCompleted: {
    type: Boolean,
    default: false,
  },
})

const overviewTick = ref(0)
let overviewTimer = null

const progress = computed(() => {
  const checkpoints = [props.state.taskParsed, props.state.toolSelected, props.state.executed, props.state.resultGenerated]
  return Math.round((checkpoints.filter(Boolean).length / checkpoints.length) * 100)
})

const phaseLabel = computed(() => {
  if (props.state.resultGenerated) return 'Result Ready'
  if (props.state.executed) return 'Executing'
  if (props.state.toolSelected) return 'Tool Routed'
  if (props.state.taskParsed) return 'Task Parsed'
  return 'Idle'
})

const phaseClass = computed(() =>
  props.state.resultGenerated
    ? 'border-emerald-300/70 bg-emerald-100/70 text-emerald-700 dark:border-emerald-400/40 dark:bg-emerald-500/10 dark:text-emerald-200'
    : 'border-cyan-300/70 bg-cyan-100/70 text-cyan-700 dark:border-cyan-400/40 dark:bg-cyan-500/10 dark:text-cyan-200',
)

const stateHint = computed(() => {
  if (overviewMode.value) {
    return '已进入总览镜头：正在自动巡览 Agent 状态流转。'
  }
  if (props.currentStep?.state_note) {
    return props.currentStep.state_note
  }
  if (props.currentStep?.expected_outcome) {
    return props.currentStep.expected_outcome
  }
  if (props.state.resultGenerated) {
    return 'Agent 已完成结果生成，链路执行结束。'
  }
  return '观察任务解析、工具路由、执行与结果生成的状态机流转。'
})

const machineNodes = computed(() => [
  { id: 'parse', x: 16, y: 24, label: 'Task Parse', tag: 'planner', active: props.state.taskParsed },
  { id: 'policy', x: 34, y: 24, label: 'Policy', tag: 'reason', active: props.state.taskParsed },
  { id: 'tool', x: 54, y: 18, label: 'Tool Select', tag: 'router', active: props.state.toolSelected },
  { id: 'execute', x: 70, y: 44, label: 'Tool Execute', tag: 'runtime', active: props.state.executed },
  { id: 'result', x: 86, y: 64, label: 'Result', tag: 'output', active: props.state.resultGenerated },
  { id: 'memory', x: 46, y: 64, label: 'Memory', tag: 'context', active: props.state.executed || props.state.resultGenerated },
])

const nodeMap = computed(() =>
  machineNodes.value.reduce((acc, node) => {
    acc[node.id] = node
    return acc
  }, {}),
)

const machineEdges = computed(() => [
  { id: 'e1', path: 'M16 24 C22 24,28 24,34 24', active: props.state.taskParsed, kind: 'forward' },
  { id: 'e2', path: 'M34 24 C42 22,48 20,54 18', active: props.state.toolSelected, kind: 'forward' },
  { id: 'e3', path: 'M54 20 C60 26,66 34,70 44', active: props.state.executed, kind: 'forward' },
  { id: 'e4', path: 'M70 46 C76 52,82 58,86 64', active: props.state.resultGenerated, kind: 'forward' },
  { id: 'e5', path: 'M70 44 C60 50,54 56,46 64', active: props.state.executed, kind: 'branch' },
  { id: 'e6', path: 'M46 64 C52 44,46 26,34 24', active: props.state.resultGenerated, kind: 'loop' },
])

const focusedNodeSet = computed(() => new Set(props.focus || []))

const overviewMode = computed(() => props.allCompleted || focusedNodeSet.value.has('__overview__'))
const overviewSequence = ['parse', 'policy', 'tool', 'execute', 'memory', 'result']

watch(
  overviewMode,
  (enabled) => {
    if (overviewTimer) {
      clearInterval(overviewTimer)
      overviewTimer = null
    }
    if (enabled) {
      overviewTick.value = 0
      overviewTimer = setInterval(() => {
        overviewTick.value = (overviewTick.value + 1) % overviewSequence.length
      }, 1500)
    }
  },
  { immediate: true },
)

onUnmounted(() => {
  if (overviewTimer) {
    clearInterval(overviewTimer)
  }
})

const cameraTargetId = computed(() => {
  if (overviewMode.value) {
    return overviewSequence[overviewTick.value]
  }
  const firstFocus = (props.focus || []).find((id) => id && id !== '__overview__')
  if (firstFocus) {
    return firstFocus
  }
  return props.state.resultGenerated ? 'result' : 'parse'
})

const cameraStyle = computed(() => {
  const node = nodeMap.value[cameraTargetId.value]
  if (!node) {
    return {
      transform: 'translate(0%, 0%) scale(1.15)',
    }
  }
  const offsetX = (50 - node.x) * 0.72
  const offsetY = (44 - node.y) * 0.72
  const scale = overviewMode.value ? 1.07 : 1.18
  return {
    transform: `translate(${offsetX}%, ${offsetY}%) scale(${scale})`,
  }
})

const nodeClass = (node) => {
  const classes = []
  classes.push(node.active ? 'anim-node-active' : 'anim-node-pending')
  if (focusedNodeSet.value.has(node.id)) {
    classes.push('anim-node-focus')
  }
  if (overviewMode.value && cameraTargetId.value === node.id) {
    classes.push('anim-node-tour')
  }
  return classes
}

const focusedEdgeSet = computed(() => {
  const focus = focusedNodeSet.value
  const map = new Set()
  if (focus.has('parse')) map.add('e1')
  if (focus.has('tool')) map.add('e2')
  if (focus.has('execute')) {
    map.add('e3')
    map.add('e5')
  }
  if (focus.has('result')) {
    map.add('e4')
    map.add('e6')
  }
  return map
})

const edgeClass = (edge) => [
  `edge-${edge.kind}`,
  {
    'edge-active': edge.active,
    'edge-pending': !edge.active,
  },
  focusedEdgeSet.value.has(edge.id) ? 'edge-focus' : '',
]

const highlighted = (line) =>
  line
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replace(/\b(const|await|return)\b/g, '<span class="token-keyword">$1</span>')
    .replace(/\b(parseTask|routeTool|execute|summarize)\b/g, '<span class="token-fn">$1</span>')
    .replace(/\b(plan|tool|raw|final|task|memory)\b/g, '<span class="token-var">$1</span>')

const codeLines = computed(() => {
  const rows = [
    'const plan = parseTask(task)',
    'const tool = routeTool(plan)',
    'const raw = await execute(tool, plan)',
    'const final = summarize(raw, memory)',
    'return final',
  ]
  return rows.map((line, index) => ({ id: `agent-${index}`, html: highlighted(line) }))
})

const activeLineIndex = computed(() => {
  const focus = focusedNodeSet.value
  if (focus.has('parse')) return 0
  if (focus.has('tool')) return 1
  if (focus.has('execute')) return 2
  if (focus.has('result')) return 3
  return 4
})
</script>

<style scoped>
.animator-board {
  background: radial-gradient(circle at 20% 0%, rgba(45, 212, 191, 0.13), transparent 30%),
    linear-gradient(180deg, rgba(2, 6, 23, 0.98) 0%, rgba(15, 23, 42, 0.95) 100%);
}

.camera-stage {
  position: absolute;
  inset: 0;
  transform-origin: center;
  transition: transform 680ms cubic-bezier(0.22, 1, 0.36, 1);
}

.anim-node {
  min-width: 78px;
  border-radius: 0.55rem;
  border: 1px solid;
  padding: 0.38rem 0.46rem;
  text-align: left;
  transition: all 0.3s ease;
}

.anim-node-active {
  border-color: rgba(45, 212, 191, 0.72);
  background: rgba(34, 211, 238, 0.16);
  color: #e2e8f0;
  box-shadow: 0 0 20px rgba(34, 211, 238, 0.34);
}

.anim-node-pending {
  border-color: rgba(148, 163, 184, 0.4);
  background: rgba(15, 23, 42, 0.75);
  color: #94a3b8;
}

.anim-node-focus {
  box-shadow: 0 0 0 2px rgba(250, 204, 21, 0.75), 0 0 24px rgba(250, 204, 21, 0.3);
  animation: node-pulse 1s ease-in-out infinite;
}

.anim-node-tour {
  box-shadow: 0 0 0 2px rgba(34, 211, 238, 0.85), 0 0 30px rgba(34, 211, 238, 0.45);
  transform: scale(1.14);
}

.edge {
  fill: none;
  stroke-width: 1.9;
  vector-effect: non-scaling-stroke;
  stroke-linecap: round;
}

.edge-pending {
  stroke: rgba(148, 163, 184, 0.26);
}

.edge-active {
  stroke-dasharray: 5;
  animation: edge-flow 0.9s linear infinite;
}

.edge-focus {
  filter: drop-shadow(0 0 4px rgba(250, 204, 21, 0.65));
}

.edge-forward.edge-active {
  stroke: rgba(34, 211, 238, 0.9);
}

.edge-branch.edge-active {
  stroke: rgba(251, 191, 36, 0.92);
}

.edge-loop.edge-active {
  stroke: rgba(74, 222, 128, 0.9);
}

@keyframes edge-flow {
  to {
    stroke-dashoffset: -10;
  }
}

@keyframes node-pulse {
  0%,
  100% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.06);
  }
}

.code-line {
  transition: background-color 240ms ease, transform 240ms ease, box-shadow 240ms ease;
}

.code-line-active {
  background: rgba(30, 41, 59, 0.75);
  box-shadow: inset 2px 0 0 rgba(34, 211, 238, 0.9);
  transform: translateX(2px);
}

:deep(.agent-code) {
  color: #e2e8f0;
}

:deep(.token-keyword) {
  color: #c084fc;
}

:deep(.token-fn) {
  color: #7dd3fc;
}

:deep(.token-var) {
  color: #86efac;
}
</style>

