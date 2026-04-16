<template>
  <article class="rounded-2xl border border-slate-200/85 bg-white/85 p-4 dark:border-slate-700/80 dark:bg-slate-900/80">
    <div class="mb-3 flex items-center justify-between gap-3">
      <div>
        <p class="text-xs uppercase tracking-wider" :class="statusClass">Question {{ question.id }} · {{ question.type }}</p>
        <h3 class="markdown-rich mt-1 text-lg font-semibold text-slate-900 dark:text-slate-100" v-html="renderMarkdownText(question.title)" />
      </div>
      <div class="flex items-center gap-2">
        <button
          v-if="hasReferences"
          type="button"
          class="rounded-full border border-violet-300/70 bg-violet-50 px-2 py-0.5 text-xs text-violet-700 transition hover:bg-violet-100 dark:border-violet-300/40 dark:bg-violet-500/10 dark:text-violet-300"
          @click="showReferences = !showReferences"
        >
          {{ showReferences ? '隐藏溯源' : '查看溯源' }}
        </button>
        <span v-if="question.status === 'completed'" class="rounded-full border border-emerald-300/70 bg-emerald-100 px-2 py-0.5 text-xs text-emerald-700 dark:border-emerald-300/40 dark:bg-emerald-500/10 dark:text-emerald-300">✔</span>
      </div>
    </div>

    <p class="markdown-rich mb-3 text-sm text-slate-600 dark:text-slate-300" v-html="renderMarkdownText(question.description)" />

    <Transition name="reference-collapse">
      <section
        v-if="showReferences && hasReferences"
        class="mb-3 space-y-2 rounded-lg border border-violet-200 bg-violet-50/70 p-3 text-xs dark:border-violet-300/30 dark:bg-violet-500/10"
      >
        <p class="font-semibold text-violet-700 dark:text-violet-200">题目溯源</p>
        <article
          v-for="(reference, index) in question.references"
          :key="`${question.id}-ref-${index}`"
          class="rounded-md border border-violet-200/80 bg-white/90 p-2 text-slate-700 dark:border-violet-400/20 dark:bg-slate-900/70 dark:text-slate-200"
        >
          <p class="font-medium">{{ reference.title || reference.file || `Reference ${index + 1}` }}</p>
          <p class="mt-1 flex items-center gap-1 text-[11px] text-slate-500 dark:text-slate-400">
            <span>{{ reference.file || 'Unknown file' }}</span>
            <span v-if="reference.anchor"> · {{ reference.anchor }}</span>
            <span v-if="reference.lineStart"> · Line {{ reference.lineStart }}</span>
            <span v-if="reference.lineEnd && reference.lineEnd !== reference.lineStart">-{{ reference.lineEnd }}</span>
          </p>
          <div
            v-if="reference.snippet"
            class="markdown-snippet mt-1 rounded bg-slate-900/90 px-2 py-1 text-[11px] text-slate-100"
            v-html="renderReferenceSnippet(reference)"
          />
        </article>
      </section>
    </Transition>

    <div v-if="question.type === 'choice'" class="space-y-2">
      <button
        v-for="option in question.options"
        :key="option"
        type="button"
        class="w-full rounded-lg border px-3 py-2 text-left text-sm transition"
        :class="choiceClass(option)"
        :disabled="!isActive || loading"
        @click="selectChoice(option)"
      >
        <span class="markdown-rich" v-html="renderMarkdownText(option)" />
      </button>
      <p v-if="submitted && review" class="rounded-lg border border-cyan-200 bg-cyan-50/70 px-3 py-2 text-xs text-cyan-700 dark:border-cyan-400/30 dark:bg-cyan-500/10 dark:text-cyan-200">
        正确答案：{{ question.correct || '-' }}
      </p>
    </div>

    <div v-else-if="question.type === 'ordering'" class="space-y-2">
      <p class="text-xs text-slate-500 dark:text-slate-400">拖动条目调整顺序，提交后统一评估。</p>
      <ul class="space-y-2">
        <li
          v-for="(item, index) in orderItems"
          :key="item"
          class="rounded-lg border px-3 py-2 text-sm"
          :class="orderingItemClass(item, index)"
          :draggable="isActive && !submitted && !loading"
          @dragstart="onDragStart(index)"
          @dragover.prevent
          @drop="onDrop(index)"
        >
          {{ index + 1 }}. {{ item }}
        </li>
      </ul>
      <div v-if="submitted" class="space-y-1 rounded-lg border border-slate-200/80 bg-slate-50/80 px-3 py-2 text-xs text-slate-600 dark:border-slate-700 dark:bg-slate-800/70 dark:text-slate-300">
        <p class="font-medium text-slate-700 dark:text-slate-200">正确顺序</p>
        <p v-for="(item, index) in correctOrder" :key="`correct-${index}-${item}`">{{ index + 1 }}. {{ item }}</p>
      </div>
    </div>

    <div v-else-if="question.type === 'code_fill'">
      <CodeFillBlock
        :code="question.code"
        :language="question.language"
        :answer="question.answer"
        :model-value="codeInput"
        :show-check="false"
        :is-active="isActive"
        :loading="loading"
        @update:model-value="updateCode"
      />
      <div v-if="submitted" class="mt-2 space-y-2 rounded-lg border border-slate-200/80 bg-slate-50/80 px-3 py-2 text-xs text-slate-600 dark:border-slate-700 dark:bg-slate-800/70 dark:text-slate-300">
        <p class="font-medium text-slate-700 dark:text-slate-200">代码填空评估</p>
        <p v-for="(result, index) in codeFillReviewRows" :key="`fill-${index}`" class="flex items-center justify-between gap-2">
          <span>空{{ index + 1 }}：{{ result.user || '(空)' }}</span>
          <span :class="result.ok ? 'text-emerald-600 dark:text-emerald-300' : 'text-rose-600 dark:text-rose-300'">
            {{ result.ok ? '✔' : '✘' }} 正确：{{ result.expected || '(空)' }}
          </span>
        </p>
      </div>
    </div>

    <div v-else-if="question.type === 'subjective'" class="space-y-2">
      <p class="text-xs text-slate-500 dark:text-slate-400">AI 将根据评分标准进行语义评估，并返回改进建议。</p>
      <textarea
        :value="subjectiveAnswer"
        class="min-h-[120px] w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 outline-none transition focus:border-cyan-400 focus:ring-2 focus:ring-cyan-300/40 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200"
        placeholder="请输入你的思路或答案..."
        :disabled="!isActive || loading"
        @input="updateSubjective($event.target.value)"
      />
      <p class="text-[11px] text-slate-500 dark:text-slate-400">{{ question.rubricHint || '提示：尽量给出完整步骤与关键术语，便于 AI 精准评估。' }}</p>
      <div v-if="submitted && review" class="space-y-1 rounded-lg border border-violet-200 bg-violet-50/70 px-3 py-2 text-xs text-violet-800 dark:border-violet-400/30 dark:bg-violet-500/10 dark:text-violet-200">
        <p class="font-semibold">AI 评估建议</p>
        <p>Score: {{ Math.round(Number(review.score || 0) * 100) }} / 100</p>
        <p>{{ review.feedback || '暂无反馈。' }}</p>
        <p v-if="Array.isArray(review.suggestions) && review.suggestions.length">建议：{{ review.suggestions.join('；') }}</p>
      </div>
    </div>

  </article>
</template>

<script setup>
import { computed, ref } from 'vue'
import { marked } from 'marked'
import CodeFillBlock from './CodeFillBlock.vue'

marked.setOptions({
  breaks: true,
  gfm: true,
})

const props = defineProps({
  question: {
    type: Object,
    required: true,
  },
  value: {
    type: Object,
    default: () => ({}),
  },
  isActive: {
    type: Boolean,
    default: false,
  },
  loading: {
    type: Boolean,
    default: false,
  },
  submitted: {
    type: Boolean,
    default: false,
  },
  review: {
    type: Object,
    default: null,
  },
})

const emit = defineEmits(['update-value'])

const dragIndex = ref(null)
const showReferences = ref(false)

const selectedChoice = computed(() => props.value?.selected || '')
const orderItems = computed(() => {
  if (Array.isArray(props.value?.order) && props.value.order.length) {
    return props.value.order
  }
  return props.question.items || []
})
const codeInput = computed(() => props.value?.input || '')
const subjectiveAnswer = computed(() => props.value?.subjectiveAnswer || '')
const hasReferences = computed(() => Array.isArray(props.question?.references) && props.question.references.length > 0)
const correctOrder = computed(() => (Array.isArray(props.question?.correctOrder) ? props.question.correctOrder : []))
const expectedCodeAnswers = computed(() => {
  if (Array.isArray(props.question?.answers) && props.question.answers.length) {
    return props.question.answers.map((item) => String(item || ''))
  }
  const single = String(props.question?.answer || '')
  return single ? [single] : []
})

const userCodeAnswers = computed(() => {
  if (Array.isArray(codeInput.value)) {
    return codeInput.value.map((item) => String(item || ''))
  }
  return [String(codeInput.value || '')]
})

const codeFillReviewRows = computed(() => {
  const maxLength = Math.max(userCodeAnswers.value.length, expectedCodeAnswers.value.length)
  return Array.from({ length: maxLength }, (_, index) => {
    const user = String(userCodeAnswers.value[index] || '').trim()
    const expected = String(expectedCodeAnswers.value[index] || '').trim()
    return {
      user,
      expected,
      ok: user === expected,
    }
  })
})

const statusClass = computed(() => {
  if (props.question.status === 'completed') {
    return 'text-emerald-700 dark:text-emerald-300'
  }
  if (props.question.status === 'active') {
    return 'text-cyan-700 dark:text-cyan-300'
  }
  if (props.question.status === 'failed') {
    return 'text-rose-700 dark:text-rose-300'
  }
  return 'text-slate-500 dark:text-slate-400'
})

const choiceClass = (option) => {
  if (props.submitted) {
    const correct = String(props.question?.correct || '')
    const selected = String(selectedChoice.value || '')
    if (option === correct) {
      return 'border-emerald-400 bg-emerald-50 text-emerald-700 dark:border-emerald-300/60 dark:bg-emerald-500/10 dark:text-emerald-200'
    }
    if (option === selected && selected && selected !== correct) {
      return 'border-rose-400 bg-rose-50 text-rose-700 dark:border-rose-300/60 dark:bg-rose-500/10 dark:text-rose-200'
    }
    return 'border-slate-300 bg-white text-slate-500 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-400'
  }

  if (selectedChoice.value === option) {
    return 'border-cyan-400 bg-cyan-50 text-cyan-700 dark:border-cyan-300/60 dark:bg-cyan-500/10 dark:text-cyan-200'
  }
  return 'border-slate-300 bg-white text-slate-700 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200'
}

const selectChoice = (option) => {
  emit('update-value', { selected: option })
}

const onDragStart = (index) => {
  if (props.submitted || !props.isActive || props.loading) {
    return
  }
  dragIndex.value = index
}

const onDrop = (dropIndex) => {
  if (props.submitted || !props.isActive || props.loading) {
    return
  }
  if (dragIndex.value === null || dragIndex.value === dropIndex) {
    return
  }
  const next = [...orderItems.value]
  const [moved] = next.splice(dragIndex.value, 1)
  next.splice(dropIndex, 0, moved)
  dragIndex.value = null
  emit('update-value', { order: next })
}

const updateCode = (value) => {
  emit('update-value', { input: value })
}

const orderingItemClass = (item, index) => {
  if (!props.submitted) {
    return 'cursor-move border-slate-200 bg-white dark:border-slate-700 dark:bg-slate-900'
  }
  const expected = String(correctOrder.value[index] || '')
  return expected === String(item || '')
    ? 'border-emerald-300 bg-emerald-50/80 text-emerald-700 dark:border-emerald-400/30 dark:bg-emerald-500/10 dark:text-emerald-300'
    : 'border-rose-300 bg-rose-50/80 text-rose-700 dark:border-rose-400/30 dark:bg-rose-500/10 dark:text-rose-300'
}

const updateSubjective = (value) => {
  emit('update-value', { subjectiveAnswer: value })
}


const isMarkdownReference = (reference) => {
  const file = String(reference?.file || '').toLowerCase()
  if (file.endsWith('.md') || file.endsWith('.markdown')) {
    return true
  }
  const snippet = String(reference?.snippet || '')
  return /(^|\n)#{1,6}\s|```|\*\*|\[[^\]]+\]\([^)]+\)|(^|\n)-\s/.test(snippet)
}

const escapeHtml = (raw) => String(raw || '')
  .replace(/&/g, '&amp;')
  .replace(/</g, '&lt;')
  .replace(/>/g, '&gt;')
  .replace(/"/g, '&quot;')
  .replace(/'/g, '&#39;')

const renderReferenceSnippet = (reference) => {
  const snippet = String(reference?.snippet || '')
  if (!snippet) {
    return ''
  }
  if (isMarkdownReference(reference)) {
    return marked.parse(snippet)
  }
  return escapeHtml(snippet).replace(/\n/g, '<br>')
}

const renderMarkdownText = (value) => {
  const text = String(value || '')
  if (!text) {
    return ''
  }
  return marked.parse(text)
}

</script>

<style scoped>
.reference-collapse-enter-active,
.reference-collapse-leave-active {
  overflow: hidden;
  transition: max-height 0.35s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.25s ease, transform 0.3s ease;
}

.reference-collapse-enter-from,
.reference-collapse-leave-to {
  max-height: 0;
  opacity: 0;
  transform: translateY(-8px);
}

.reference-collapse-enter-to,
.reference-collapse-leave-from {
  max-height: 480px;
  opacity: 1;
  transform: translateY(0);
}

:deep(.markdown-snippet) {
  line-height: 1.55;
  white-space: normal;
}

:deep(.markdown-snippet p) {
  margin: 0.35rem 0;
}

:deep(.markdown-snippet pre) {
  margin: 0.35rem 0;
  padding: 0.35rem 0.45rem;
  border-radius: 0.35rem;
  background: rgba(15, 23, 42, 0.7);
  overflow-x: auto;
}

:deep(.markdown-snippet code) {
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, 'Liberation Mono', 'Courier New', monospace;
}

:deep(.markdown-snippet ul),
:deep(.markdown-snippet ol) {
  margin: 0.35rem 0;
  padding-left: 1rem;
}

:deep(.markdown-rich p) {
  margin: 0;
}

:deep(.markdown-rich br) {
  line-height: 1.6;
}
</style>

