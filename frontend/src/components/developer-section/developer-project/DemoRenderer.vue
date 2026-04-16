<template>
  <section class="rounded-2xl bg-white/80 p-5 shadow-[0_14px_30px_rgba(30,41,59,0.08)] dark:bg-slate-900/80">
    <div class="mb-4 flex items-center justify-between">
      <h2 class="text-lg font-semibold">Demo 区</h2>
      <span class="rounded-full border border-cyan-300/50 bg-cyan-100/70 px-3 py-1 text-xs text-cyan-700 dark:border-cyan-400/40 dark:bg-cyan-500/10 dark:text-cyan-200">
        {{ demoType }}
      </span>
    </div>

    <div v-if="demoType === 'none'" class="rounded-xl border border-dashed border-slate-300/80 bg-slate-50/70 p-6 text-sm text-slate-600 dark:border-slate-600 dark:bg-slate-900/60 dark:text-slate-300">
      Python 主线暂无运行 Demo，本副本通过题目交互完成学习闭环。
    </div>

    <ApiDemo
      v-else-if="demoType === 'fastapi'"
      :state="fastapiState"
      :response="apiResult"
      :focus="fastapiFocus"
      :current-step="currentStep"
      :all-completed="allCompleted"
    />

    <RAGDemo
      v-else-if="demoType === 'rag'"
      :state="ragState"
      :focus="ragFocus"
      :current-step="currentStep"
      :all-completed="allCompleted"
    />

    <AgentDemo
      v-else-if="demoType === 'agent'"
      :state="agentState"
      :focus="agentFocus"
      :current-step="currentStep"
      :all-completed="allCompleted"
    />

    <ChatDemo
      v-else-if="demoType === 'chat'"
      :messages="chatMessages"
      :draft="chatDraft"
      :disabled="false"
      @update:draft="$emit('update:chat-draft', $event)"
      @send-message="$emit('send-chat', $event)"
    />

    <ApiDemo
      v-else-if="demoType === 'api'"
      :state="{
        serverStarted: apiCalled,
        endpointDefined: apiCalled,
        responseReady: Boolean(apiResult),
      }"
      :response="apiResult"
    />

    <div v-else class="rounded-xl border border-dashed border-slate-300/80 bg-slate-50/70 p-4 text-sm text-slate-600 dark:border-slate-600 dark:bg-slate-900/60 dark:text-slate-300">
      当前 demoType 为 {{ demoType }}，请接入对应演示组件。
    </div>
  </section>
</template>

<script setup>
import AgentDemo from './AgentDemo.vue'
import ApiDemo from './ApiDemo.vue'
import ChatDemo from './ChatDemo.vue'
import RAGDemo from './RAGDemo.vue'

defineProps({
  demoType: {
    type: String,
    default: 'chat',
  },
  chatMessages: {
    type: Array,
    default: () => [],
  },
  chatDraft: {
    type: String,
    default: '',
  },
  apiResult: {
    type: Object,
    default: null,
  },
  apiLoading: {
    type: Boolean,
    default: false,
  },
  apiCalled: {
    type: Boolean,
    default: false,
  },
  fastapiState: {
    type: Object,
    default: () => ({
      serverStarted: false,
      routeMounted: false,
      schemaValidated: false,
      requestReceived: false,
      authChecked: false,
      businessProcessed: false,
      endpointDefined: false,
      responseReady: false,
      failureDetected: false,
      recovered: false,
      activeState: {
        serverBoot: false,
        routeReady: false,
        execute: false,
        response: false,
        error: false,
        recover: false,
      },
    }),
  },
  ragState: {
    type: Object,
    default: () => ({ docLoaded: false, chunked: false, embedded: false, retrieved: false, answered: false }),
  },
  agentState: {
    type: Object,
    default: () => ({ taskParsed: false, toolSelected: false, executed: false, resultGenerated: false }),
  },
  fastapiFocus: {
    type: Array,
    default: () => [],
  },
  ragFocus: {
    type: Array,
    default: () => [],
  },
  agentFocus: {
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

defineEmits(['update:chat-draft', 'send-chat', 'run-api-check'])
</script>


