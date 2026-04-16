<template>
  <section class="rounded-2xl border border-slate-200/80 bg-white/90 p-4 shadow-[0_14px_30px_rgba(30,41,59,0.08)] dark:border-slate-700/80 dark:bg-slate-900/80">
    <div class="mb-3 flex items-center justify-between gap-3">
      <h3 class="text-sm font-semibold text-slate-800 dark:text-slate-100">RAG Animator Graph</h3>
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
      <code class="py-code block">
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
  const checkpoints = [props.state.docLoaded, props.state.chunked, props.state.embedded, props.state.retrieved, props.state.answered]
  return Math.round((checkpoints.filter(Boolean).length / checkpoints.length) * 100)
})

const phaseLabel = computed(() => {
  if (props.state.answered) return 'Answer Ready'
  if (props.state.retrieved) return 'Retrieval'
  if (props.state.embedded) return 'Embedding'
  if (props.state.chunked) return 'Chunking'
  if (props.state.docLoaded) return 'Document Loaded'
  return 'Idle'
})

const phaseClass = computed(() =>
  props.state.answered
    ? 'border-emerald-300/70 bg-emerald-100/70 text-emerald-700 dark:border-emerald-400/40 dark:bg-emerald-500/10 dark:text-emerald-200'
    : 'border-cyan-300/70 bg-cyan-100/70 text-cyan-700 dark:border-cyan-400/40 dark:bg-cyan-500/10 dark:text-cyan-200',
)

const stateHint = computed(() => {
  if (overviewMode.value) {
    return '已进入总览镜头：正在自动巡览 RAG 全链路状态。'
  }
  if (props.currentStep?.state_note) {
    return props.currentStep.state_note
  }
  if (props.currentStep?.expected_outcome) {
    return props.currentStep.expected_outcome
  }
  if (props.state.answered) {
    return 'RAG 已完成回答生成，检索链路闭环。'
  }
  return '按步骤推进，观察从文档处理到检索生成的状态流转。'
})

const machineNodes = computed(() => [
  { id: 'doc', x: 16, y: 18, label: 'Load Docs', tag: 'ingest', active: props.state.docLoaded },
  { id: 'chunk', x: 36, y: 18, label: 'Chunk Text', tag: 'ingest', active: props.state.chunked },
  { id: 'embed', x: 56, y: 34, label: 'Embedding', tag: 'index', active: props.state.embedded },
  { id: 'retrieve', x: 76, y: 34, label: 'Retrieve', tag: 'query', active: props.state.retrieved },
  { id: 'answer', x: 86, y: 62, label: 'Answer', tag: 'llm', active: props.state.answered },
  { id: 'query', x: 44, y: 62, label: 'User Query', tag: 'input', active: props.state.retrieved || props.state.answered },
])

const nodeMap = computed(() =>
  machineNodes.value.reduce((acc, node) => {
    acc[node.id] = node
    return acc
  }, {}),
)

const machineEdges = computed(() => [
  { id: 'e1', path: 'M16 18 C22 18,28 18,36 18', active: props.state.chunked, kind: 'forward' },
  { id: 'e2', path: 'M36 18 C44 20,50 26,56 34', active: props.state.embedded, kind: 'forward' },
  { id: 'e3', path: 'M56 34 C62 34,68 34,76 34', active: props.state.retrieved, kind: 'forward' },
  { id: 'e4', path: 'M76 36 C80 44,82 54,86 62', active: props.state.answered, kind: 'forward' },
  { id: 'e5', path: 'M44 62 C56 56,66 46,76 34', active: props.state.retrieved, kind: 'branch' },
  { id: 'e6', path: 'M86 62 C74 70,62 72,44 62', active: props.state.answered, kind: 'loop' },
])

const focusedNodeSet = computed(() => new Set(props.focus || []))

const overviewMode = computed(() => props.allCompleted || focusedNodeSet.value.has('__overview__'))
const overviewSequence = ['doc', 'chunk', 'embed', 'retrieve', 'query', 'answer']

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
      }, 1450)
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
  return props.state.answered ? 'answer' : 'doc'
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
  if (focus.has('doc')) map.add('e1')
  if (focus.has('chunk')) map.add('e1')
  if (focus.has('embed')) map.add('e2')
  if (focus.has('retrieve')) {
    map.add('e3')
    map.add('e5')
  }
  if (focus.has('answer')) {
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
    .replace(/\b(def|return)\b/g, '<span class="token-keyword">$1</span>')
    .replace(/\b(rag_pipeline|split_docs|load_docs|embed|retrieve|llm_answer)\b/g, '<span class="token-fn">$1</span>')
    .replace(/\b(query|chunks|vectors|context)\b/g, '<span class="token-var">$1</span>')

const codeLines = computed(() => {
  const rows = [
    'def rag_pipeline(query):',
    '    chunks = split_docs(load_docs())',
    '    vectors = embed(chunks)',
    '    context = retrieve(query, vectors)',
    '    return llm_answer(query, context)',
  ]
  return rows.map((line, index) => ({
    id: `rag-${index}`,
    html: highlighted(line),
  }))
})

const activeLineIndex = computed(() => {
  const focus = focusedNodeSet.value
  if (focus.has('doc') || focus.has('chunk')) return 1
  if (focus.has('embed')) return 2
  if (focus.has('retrieve')) return 3
  if (focus.has('answer')) return 4
  return 0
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

:deep(.py-code) {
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

