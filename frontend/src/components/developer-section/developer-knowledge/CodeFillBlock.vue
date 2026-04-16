<template>
  <div class="space-y-3">
    <pre
      class="overflow-auto rounded-lg border p-3 text-xs text-slate-100 transition-all duration-300"
      :class="codeFrameClass"
    ><code class="hljs !bg-transparent !p-0 font-mono leading-6"><template v-for="(part, index) in codeParts" :key="`seg-${index}`"><span v-html="highlightSegment(part)" /><input
            v-if="index < codeParts.length - 1"
            :value="inputValues[index]"
            type="text"
            class="mx-1 w-40 rounded border bg-[#252526] px-2 py-0.5 font-mono text-xs text-cyan-200 outline-none transition-all duration-200"
            :class="inputClass"
            placeholder="填写代码"
            :disabled="!isActive || loading"
            @input="updateInput(index, $event.target.value)"
          /></template></code></pre>

    <div v-if="showCheck" class="flex items-center gap-2">
      <button
          type="button"
          class="rounded-lg bg-gradient-to-r from-violet-500 to-cyan-500 px-3 py-2 text-xs font-semibold text-white transition hover:-translate-y-0.5 disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="!isActive || loading"
          @click="handleCheck"
      >
        {{ loading ? '检测中...' : '检查' }}
      </button>
    </div>

    <p
        v-if="showCheck && resultState === 'success'"
        class="rounded-md border border-emerald-300 bg-emerald-50 px-2 py-1 text-xs text-emerald-700 dark:border-emerald-400/30 dark:bg-emerald-500/10 dark:text-emerald-300"
    >
      填写正确
    </p>

    <p
        v-if="showCheck && resultState === 'error'"
        class="rounded-md border border-rose-300 bg-rose-50 px-2 py-1 text-xs text-rose-700 dark:border-rose-400/30 dark:bg-rose-500/10 dark:text-rose-300"
    >
      答案不正确，请重试
    </p>

  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import hljs from 'highlight.js/lib/core'
import javascript from 'highlight.js/lib/languages/javascript'
import json from 'highlight.js/lib/languages/json'
import python from 'highlight.js/lib/languages/python'
import xml from 'highlight.js/lib/languages/xml'

hljs.registerLanguage('javascript', javascript)
hljs.registerLanguage('js', javascript)
hljs.registerLanguage('json', json)
hljs.registerLanguage('python', python)
hljs.registerLanguage('py', python)
hljs.registerLanguage('xml', xml)
hljs.registerLanguage('html', xml)

const props = defineProps({
  code: {
    type: String,
    required: true,
  },
  language: {
    type: String,
    default: 'plaintext',
  },
  answer: {
    type: String,
    default: '',
  },
  modelValue: {
    type: [String, Array],
    default: '',
  },
  isActive: {
    type: Boolean,
    default: false,
  },
  loading: {
    type: Boolean,
    default: false,
  },
  showCheck: {
    type: Boolean,
    default: true,
  },
})

const emit = defineEmits(['update:modelValue', 'checked'])

const resultState = ref('idle')

const codeParts = computed(() => props.code.split('___'))
const blankCount = computed(() => Math.max(0, codeParts.value.length - 1))

const inputValues = computed(() => {
  const count = blankCount.value
  if (count <= 0) {
    return []
  }

  if (Array.isArray(props.modelValue)) {
    return Array.from({ length: count }, (_, index) => String(props.modelValue[index] || ''))
  }

  const single = String(props.modelValue || '')
  if (count === 1) {
    return [single]
  }

  return Array.from({ length: count }, (_, index) => (index === 0 ? single : ''))
})

const normalizeLanguage = (language) => String(language || '').trim().toLowerCase()

const highlightSegment = (segment) => {
  const source = String(segment || '')
  const lang = normalizeLanguage(props.language)
  if (lang && hljs.getLanguage(lang)) {
    return hljs.highlight(source, { language: lang, ignoreIllegals: true }).value
  }
  return hljs.highlightAuto(source).value
}

const inputClass = computed(() => {
  if (resultState.value === 'success') {
    return 'border-emerald-400 ring-2 ring-emerald-400/40 animate-[success-flash_500ms_ease-out]'
  }
  if (resultState.value === 'error') {
    return 'border-rose-400 ring-2 ring-rose-400/40 animate-[shake_300ms_ease-in-out]'
  }
  return 'border-cyan-500/60 focus:border-cyan-300 focus:ring-2 focus:ring-cyan-400/30'
})

const codeFrameClass = computed(() => {
  if (resultState.value === 'success') {
    return 'border-emerald-500/60 bg-[#1e1e1e] shadow-[0_0_20px_rgba(16,185,129,0.25)]'
  }
  if (resultState.value === 'error') {
    return 'border-rose-500/60 bg-[#1e1e1e]'
  }
  return 'border-slate-700 bg-[#1e1e1e]'
})

const handleCheck = () => {
  if (!props.isActive || props.loading) {
    return
  }

  const joinedInput = Array.isArray(props.modelValue)
    ? props.modelValue.map((item) => String(item || '').trim()).join(' | ')
    : String(props.modelValue || '').trim()
  const isCorrect = joinedInput === String(props.answer || '').trim()
  resultState.value = isCorrect ? 'success' : 'error'
  emit('checked', isCorrect)
}

const updateInput = (index, value) => {
  const current = [...inputValues.value]
  current[index] = value
  if (blankCount.value <= 1) {
    emit('update:modelValue', current[0] || '')
    return
  }
  emit('update:modelValue', current)
}
</script>

<style scoped>
.hljs {
  color: inherit;
}

@keyframes shake {
  0%,
  100% {
    transform: translateX(0);
  }
  25% {
    transform: translateX(-2px);
  }
  75% {
    transform: translateX(2px);
  }
}

@keyframes success-flash {
  0% {
    box-shadow: 0 0 0 rgba(16, 185, 129, 0);
  }
  50% {
    box-shadow: 0 0 18px rgba(16, 185, 129, 0.45);
  }
  100% {
    box-shadow: 0 0 0 rgba(16, 185, 129, 0);
  }
}
</style>


