<template>
  <section class="rounded-2xl border border-slate-200/80 bg-white/90 p-4 shadow-[0_14px_30px_rgba(30,41,59,0.08)] dark:border-slate-700/80 dark:bg-slate-900/80">
    <div class="mb-3 flex items-center justify-between">
      <h3 class="text-sm font-semibold text-slate-800 dark:text-slate-100">Chat Demo</h3>
      <span class="text-xs text-slate-500 dark:text-slate-400">{{ messages.length }} 条消息</span>
    </div>

    <div class="max-h-72 space-y-2 overflow-auto rounded-xl border border-slate-200 bg-slate-50/70 p-3 dark:border-slate-700 dark:bg-slate-950/70">
      <transition-group name="bubble" tag="div" class="space-y-2">
        <div
          v-for="message in messages"
          :key="message.id"
          class="flex"
          :class="message.role === 'user' ? 'justify-end' : 'justify-start'"
        >
          <p
            class="max-w-[85%] rounded-2xl px-3 py-2 text-sm"
            :class="message.role === 'user'
              ? 'bg-violet-500 text-white'
              : 'border border-cyan-200 bg-cyan-50 text-cyan-800 dark:border-cyan-400/30 dark:bg-cyan-500/10 dark:text-cyan-200'"
          >
            {{ message.content }}
          </p>
        </div>
      </transition-group>

      <p v-if="!messages.length" class="text-center text-sm text-slate-500 dark:text-slate-400">
        先输入一句话，看看 AI 怎么回答。
      </p>
    </div>

    <div class="mt-3 grid gap-2 md:grid-cols-[1fr_auto]">
      <input
        :value="draft"
        type="text"
        class="w-full rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm text-slate-700 shadow-inner outline-none transition focus:border-violet-300 focus:ring-2 focus:ring-violet-200/60 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100"
        placeholder="输入消息，例如：你好，帮我介绍一下这个项目"
        @input="$emit('update:draft', $event.target.value)"
        @keyup.enter="handleSend"
      />
      <button
        type="button"
        class="rounded-xl bg-gradient-to-r from-violet-500 to-cyan-500 px-4 py-2 text-sm font-semibold text-white transition hover:-translate-y-0.5 hover:shadow-[0_12px_24px_rgba(6,182,212,0.35)] disabled:cursor-not-allowed disabled:opacity-40"
        :disabled="disabled || !draft.trim()"
        @click="handleSend"
      >
        发送
      </button>
    </div>
  </section>
</template>

<script setup>
const props = defineProps({
  messages: {
    type: Array,
    default: () => [],
  },
  draft: {
    type: String,
    default: '',
  },
  disabled: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['update:draft', 'send-message'])

function fakeAIResponse(input) {
  return `AI：${input}`
}

const handleSend = () => {
  const text = props.draft.trim()
  if (!text || props.disabled) {
    return
  }

  emit('send-message', {
    user: text,
    ai: fakeAIResponse(text),
  })
}
</script>

<style scoped>
.bubble-enter-active,
.bubble-leave-active {
  transition: all 0.28s ease;
}

.bubble-enter-from,
.bubble-leave-to {
  opacity: 0;
  transform: translateY(8px);
}
</style>

