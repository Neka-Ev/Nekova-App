<template>
  <section class="rounded-2xl border border-slate-200/80 bg-white/90 p-4 shadow-[0_14px_30px_rgba(30,41,59,0.08)] dark:border-slate-700/80 dark:bg-slate-900/80">
    <div class="mb-3 flex items-center justify-between gap-3">
      <h3 class="text-sm font-semibold text-slate-800 dark:text-slate-100">FastAPI Animator Graph</h3>
      <span class="rounded-full border px-2 py-0.5 text-[11px]" :class="phaseClass">
        {{ phaseLabel }}
      </span>
    </div>

    <p class="mb-2 text-sm text-slate-600 dark:text-slate-300">采用分支 + 回流状态图，展示请求主线、异常分支与恢复路径。</p>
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
      <transition name="code-pop" mode="out-in">
        <code :key="prettyResponse" class="json-code block" v-html="highlightedResponse" />
      </transition>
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
  response: {
    type: Object,
    default: null,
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
  const checkpoints = [
    props.state.serverStarted,
    props.state.routeMounted,
    props.state.schemaValidated,
    props.state.requestReceived,
    props.state.authChecked,
    props.state.businessProcessed,
    props.state.responseReady,
  ]
  const passed = checkpoints.filter(Boolean).length
  return Math.round((passed / checkpoints.length) * 100)
})

const phaseLabel = computed(() => {
  if (props.state.responseReady) return 'Response Ready'
  if (props.state.activeState?.error) return 'Error Branch'
  if (props.state.activeState?.recover) return 'Recovering'
  if (props.state.activeState?.execute) return 'Executing'
  if (props.state.activeState?.routeReady) return 'Route Ready'
  if (props.state.activeState?.serverBoot) return 'Booting'
  return 'Idle'
})

const phaseClass = computed(() => {
  if (props.state.responseReady) {
    return 'border-emerald-300/70 bg-emerald-100/70 text-emerald-700 dark:border-emerald-400/40 dark:bg-emerald-500/10 dark:text-emerald-200'
  }
  if (props.state.activeState?.error) {
    return 'border-rose-300/70 bg-rose-100/70 text-rose-700 dark:border-rose-400/40 dark:bg-rose-500/10 dark:text-rose-200'
  }
  return 'border-cyan-300/70 bg-cyan-100/70 text-cyan-700 dark:border-cyan-400/40 dark:bg-cyan-500/10 dark:text-cyan-200'
})

const stateHint = computed(() => {
  if (overviewMode.value) {
    return '已进入总览镜头：正在自动巡览 FastAPI 状态机全流程。'
  }
  if (props.currentStep?.state_note) {
    return props.currentStep.state_note
  }
  if (props.currentStep?.expected_outcome) {
    return props.currentStep.expected_outcome
  }
  if (props.state.activeState?.error) {
    return '当前在异常分支，请观察 Error 到 Recover 的回流。'
  }
  if (props.state.responseReady) {
    return '响应已完成，主线状态机收口。'
  }
  return '按步骤推进，观察节点与连线的状态变化。'
})

const machineNodes = computed(() => [
  { id: 'entry', x: 8, y: 18, label: 'Entry', tag: 'meta', active: true },
  { id: 'server', x: 23, y: 18, label: 'Server Boot', tag: 'state', active: props.state.serverStarted },
  { id: 'route', x: 40, y: 18, label: 'Route Match', tag: 'state', active: props.state.routeMounted },
  { id: 'schema', x: 57, y: 18, label: 'Schema Check', tag: 'state', active: props.state.schemaValidated },
  { id: 'request', x: 57, y: 42, label: 'Request In', tag: 'state', active: props.state.requestReceived },
  { id: 'auth', x: 72, y: 42, label: 'Auth Gate', tag: 'state', active: props.state.authChecked },
  { id: 'logic', x: 72, y: 66, label: 'Biz Logic', tag: 'state', active: props.state.businessProcessed },
  { id: 'response', x: 88, y: 66, label: 'Response', tag: 'state', active: props.state.responseReady },
  { id: 'error', x: 34, y: 68, label: 'Error', tag: 'branch', active: props.state.failureDetected },
  { id: 'recover', x: 34, y: 88, label: 'Recover', tag: 'branch', active: props.state.recovered },
])

const nodeMap = computed(() =>
  machineNodes.value.reduce((acc, node) => {
    acc[node.id] = node
    return acc
  }, {}),
)

const focusedNodeSet = computed(() => new Set(props.focus || []))

const overviewMode = computed(() => props.allCompleted || focusedNodeSet.value.has('__overview__'))

const overviewSequence = ['server', 'route', 'schema', 'error', 'recover', 'request', 'auth', 'logic', 'response']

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
  return props.state.responseReady ? 'response' : 'server'
})

const cameraStyle = computed(() => {
  const node = nodeMap.value[cameraTargetId.value]
  if (!node) {
    return {
      transform: 'translate(0%, 0%) scale(1.16)',
    }
  }
  const offsetX = (50 - node.x) * 0.72
  const offsetY = (44 - node.y) * 0.72
  const scale = overviewMode.value ? 1.08 : 1.2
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

const machineEdges = computed(() => [
  { id: 'e1', path: 'M8 18 C12 18,18 18,23 18', active: props.state.serverStarted, kind: 'forward' },
  { id: 'e2', path: 'M23 18 C28 18,34 18,40 18', active: props.state.routeMounted, kind: 'forward' },
  { id: 'e3', path: 'M40 18 C46 18,52 18,57 18', active: props.state.schemaValidated, kind: 'forward' },
  { id: 'e4', path: 'M57 20 C57 28,57 34,57 42', active: props.state.requestReceived, kind: 'forward' },
  { id: 'e5', path: 'M59 42 C64 42,68 42,72 42', active: props.state.authChecked, kind: 'forward' },
  { id: 'e6', path: 'M72 44 C72 50,72 58,72 66', active: props.state.businessProcessed, kind: 'forward' },
  { id: 'e7', path: 'M74 66 C79 66,84 66,88 66', active: props.state.responseReady, kind: 'forward' },
  { id: 'b1', path: 'M72 42 C60 50,48 58,34 68', active: props.state.failureDetected, kind: 'branch' },
  { id: 'b2', path: 'M34 70 C34 76,34 82,34 88', active: props.state.recovered, kind: 'branch' },
  { id: 'b3', path: 'M36 88 C42 78,46 64,40 20', active: props.state.recovered && props.state.routeMounted, kind: 'loop' },
  { id: 'b4', path: 'M8 8 C22 4,30 20,34 68', active: props.state.failureDetected, kind: 'any' },
])

const focusedEdgeSet = computed(() => {
  const focus = focusedNodeSet.value
  const map = new Set()
  if (focus.has('server')) map.add('e1')
  if (focus.has('route')) map.add('e2')
  if (focus.has('schema')) map.add('e3')
  if (focus.has('request')) map.add('e4')
  if (focus.has('auth')) map.add('e5')
  if (focus.has('logic')) map.add('e6')
  if (focus.has('response')) map.add('e7')
  if (focus.has('error')) {
    map.add('b1')
    map.add('b4')
  }
  if (focus.has('recover')) {
    map.add('b2')
    map.add('b3')
  }
  return map
})

const edgeClass = (edge) => {
  return [
    `edge-${edge.kind}`,
    {
      'edge-active': edge.active,
      'edge-pending': !edge.active,
    },
    focusedEdgeSet.value.has(edge.id) ? 'edge-focus' : '',
  ]
}

const prettyResponse = computed(() => {
  if (!props.response) {
    return '{\n  "message": "Waiting for response"\n}'
  }
  return JSON.stringify(props.response, null, 2)
})

const highlightedResponse = computed(() => {
  const source = prettyResponse.value
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')

  return source
    .replace(/"([^"\\]*(\\.[^"\\]*)*)"\s*:/g, '<span class="token-key">"$1"</span>:')
    .replace(/:\s*"([^"\\]*(\\.[^"\\]*)*)"/g, ': <span class="token-string">"$1"</span>')
    .replace(/:\s*(-?\d+(?:\.\d+)?)/g, ': <span class="token-number">$1</span>')
    .replace(/:\s*(true|false|null)/g, ': <span class="token-boolean">$1</span>')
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
  backdrop-filter: blur(2px);
}

.anim-node-active {
  border-color: rgba(45, 212, 191, 0.72);
  background: rgba(34, 211, 238, 0.16);
  color: #e2e8f0;
  box-shadow: 0 0 20px rgba(34, 211, 238, 0.34);
  transform: translate(-50%, -50%) scale(1.03);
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
  transform: translate(-50%, -50%) scale(1.14);
}

.edge {
  fill: none;
  stroke-width: 1.9;
  vector-effect: non-scaling-stroke;
  stroke-linecap: round;
  transition: stroke 0.3s ease;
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

.edge-branch.edge-active,
.edge-any.edge-active {
  stroke: rgba(251, 113, 133, 0.92);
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
    transform: translate(-50%, -50%) scale(1.03);
  }
  50% {
    transform: translate(-50%, -50%) scale(1.08);
  }
}

.code-pop-enter-active,
.code-pop-leave-active {
  transition: transform 220ms ease, opacity 220ms ease;
}

.code-pop-enter-from,
.code-pop-leave-to {
  opacity: 0;
  transform: scale(0.96);
}

:deep(.json-code) {
  color: #e2e8f0;
}

:deep(.token-key) {
  color: #93c5fd;
}

:deep(.token-string) {
  color: #86efac;
}

:deep(.token-number) {
  color: #f9a8d4;
}

:deep(.token-boolean) {
  color: #fcd34d;
}
</style>

