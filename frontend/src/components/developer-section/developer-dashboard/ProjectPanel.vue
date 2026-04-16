<template>
  <section class="rounded-2xl border border-violet-200/70 bg-white/85 p-5 shadow-[0_16px_35px_rgba(15,23,42,0.08)] transition-colors dark:border-violet-300/20 dark:bg-slate-900/80 dark:shadow-[0_0_30px_rgba(139,92,246,0.16)]">
    <div class="mb-4 flex items-center justify-between">
      <h3 class="text-lg font-semibold text-slate-900 dark:text-white">Knowledge Training</h3>
      <span class="text-xs uppercase tracking-wider text-violet-600 dark:text-violet-300">节点知识训练副本</span>
    </div>

    <div class="space-y-4">
      <button
        v-for="project in projects"
        :key="project.id"
        type="button"
        class="group w-full rounded-2xl border border-slate-200 bg-white/90 p-4 text-left transition-all duration-300 hover:-translate-y-1 hover:scale-[1.02] dark:border-slate-700/70 dark:bg-slate-950/75"
        :class="statusGlowClass(project.status)"
        :disabled="project.locked"
        @click="openConfigPanel(project.id)"
      >
        <span class="flex items-start justify-between gap-3">
          <span>
            <span class="flex items-center gap-2">
              <span class="text-base font-semibold text-slate-900 dark:text-slate-100">{{ project.name }}</span>
              <span
                v-if="project.source === 'agent_generated'"
                class="rounded-full border border-fuchsia-300/60 bg-fuchsia-100/80 px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wider text-fuchsia-700 dark:border-fuchsia-400/35 dark:bg-fuchsia-500/10 dark:text-fuchsia-200"
              >
                Agent
              </span>
            </span>
            <span class="mt-2 block text-xs uppercase tracking-wider" :class="statusTextClass(project.status)">
              {{ projectNodeStatusLabel(project) }}
            </span>
          </span>
          <span class="flex items-center gap-2">
            <span class="flex gap-1">
              <span
                v-for="index in 5"
                :key="`${project.id}-${index}`"
                class="text-sm"
                :class="index <= project.difficulty ? 'text-amber-400 dark:text-amber-300' : 'text-slate-300 dark:text-slate-600'"
              >
                ★
              </span>
            </span>
          </span>
        </span>

        <span class="mt-4 flex flex-wrap gap-2">
          <span
            v-for="tag in project.tags"
            :key="`${project.id}-${tag}`"
            class="rounded-full border border-cyan-300/45 bg-cyan-100/80 px-2.5 py-1 text-xs text-cyan-700 dark:border-cyan-300/30 dark:bg-cyan-500/10 dark:text-cyan-200"
          >
            {{ tag }}
          </span>
        </span>
      </button>
    </div>

    <Teleport to="body">
      <Transition name="config-overlay">
        <div v-if="panelState.open" class="fixed inset-0 z-[90] flex items-center justify-center p-3">
          <div class="absolute inset-0 bg-slate-950/45 backdrop-blur-[1px]" @click="closeConfigPanel" />

          <section class="relative z-10 flex max-h-[88vh] w-full max-w-6xl flex-col overflow-hidden rounded-2xl border border-slate-200/85 bg-white/95 shadow-[0_30px_60px_rgba(15,23,42,0.25)] dark:border-slate-700/70 dark:bg-slate-900/95">
            <header class="flex items-center justify-between border-b border-slate-200/80 px-4 py-3 dark:border-slate-700/70">
              <div>
                <p class="text-[11px] uppercase tracking-wider text-violet-600 dark:text-violet-300">Agent Config Panel</p>
                <h3 class="text-base font-semibold text-slate-900 dark:text-slate-100">
                  {{ activeProject?.name || '训练副本' }} · 训练副本配置
                </h3>
              </div>
              <button
                type="button"
                class="inline-flex h-8 w-8 items-center justify-center rounded-full border border-slate-300 text-slate-500 transition hover:bg-slate-100 hover:text-slate-700 dark:border-slate-600 dark:text-slate-300 dark:hover:bg-slate-700/70"
                @click="closeConfigPanel"
              >
                <span aria-hidden="true">×</span>
              </button>
            </header>

            <div class="flex-1 overflow-auto p-4">
              <div class="grid gap-4 xl:grid-cols-[minmax(0,0.9fr)_minmax(0,2.1fr)]">
                <article class="space-y-3 rounded-xl border border-violet-200/80 bg-violet-50/60 p-3 dark:border-violet-300/25 dark:bg-violet-500/10">
                  <template v-if="panelState.generationStatus !== 'idle'">
                    <h4 class="text-sm font-semibold text-violet-800 dark:text-violet-200">副本生成进度</h4>

                    <div
                      class="rounded-xl border p-3"
                      :class="panelState.generationStatus === 'success'
                        ? 'border-emerald-300/70 bg-emerald-50/80 dark:border-emerald-400/40 dark:bg-emerald-500/10'
                        : panelState.generationStatus === 'error'
                          ? 'border-rose-300/70 bg-rose-50/80 dark:border-rose-400/35 dark:bg-rose-500/10'
                          : 'border-violet-200/70 bg-white/75 dark:border-violet-400/25 dark:bg-slate-900/45'"
                    >
                      <div class="flex items-center gap-2">
                        <span
                          v-if="panelState.generationStatus === 'running'"
                          class="inline-flex h-5 w-5 animate-spin rounded-full border-2 border-violet-300 border-t-violet-600 dark:border-violet-400/50 dark:border-t-violet-200"
                        />
                        <span
                          v-else-if="panelState.generationStatus === 'success'"
                          class="inline-flex h-5 w-5 items-center justify-center rounded-full bg-emerald-500 text-xs font-bold text-white"
                        >
                          ✓
                        </span>
                        <span
                          v-else
                          class="inline-flex h-5 w-5 items-center justify-center rounded-full bg-rose-500 text-xs font-bold text-white"
                        >
                          !
                        </span>

                        <p class="text-sm font-semibold text-slate-800 dark:text-slate-100">
                          {{ generationHeadline }}
                        </p>
                      </div>

                      <p v-if="panelState.generationStatus === 'running'" class="mt-2 text-xs text-violet-700 dark:text-violet-200">
                        {{ currentGenerationStepLabel }}
                      </p>

                      <div v-if="panelState.generationStatus === 'running'" class="mt-3 space-y-1.5">
                        <div
                          v-for="(step, index) in GENERATION_STEPS"
                          :key="step.key"
                          class="flex items-center gap-2 rounded-md px-2 py-1 text-xs"
                          :class="index === panelState.generationStepIndex
                            ? 'bg-violet-100 text-violet-700 dark:bg-violet-500/20 dark:text-violet-200'
                            : 'text-slate-500 dark:text-slate-400'"
                        >
                          <span
                            class="inline-block h-1.5 w-1.5 rounded-full"
                            :class="index === panelState.generationStepIndex ? 'bg-violet-500 animate-pulse' : 'bg-slate-300 dark:bg-slate-600'"
                          />
                          {{ step.label }}
                        </div>
                      </div>

                      <p v-if="panelState.generationStatus === 'error'" class="mt-2 text-xs text-rose-700 dark:text-rose-300">
                        生成失败，请调整配置后重试。
                      </p>
                    </div>

                    <div v-if="panelState.generationStatus === 'success'" class="flex flex-wrap gap-2">
                      <button
                        type="button"
                        class="rounded-lg bg-gradient-to-r from-emerald-500 to-cyan-500 px-3 py-1.5 text-xs font-semibold text-white transition hover:-translate-y-0.5"
                        :disabled="!panelState.lastGeneratedCopyId"
                        @click="openLatestGeneratedCopy"
                      >
                        进入新副本答题
                      </button>
                      <button
                        type="button"
                        class="rounded-lg border border-slate-300 px-3 py-1.5 text-xs text-slate-600 transition hover:bg-slate-100 dark:border-slate-600 dark:text-slate-200 dark:hover:bg-slate-700/60"
                        @click="resetGenerationState"
                      >
                        继续配置
                      </button>
                    </div>
                  </template>

                  <template v-else>
                    <div class="flex items-center justify-between">
                      <h4 class="text-sm font-semibold text-violet-800 dark:text-violet-200">生成参数</h4>
                      <button
                        type="button"
                        class="rounded-lg border border-slate-300 px-2.5 py-1 text-[11px] text-slate-600 transition hover:bg-slate-100 dark:border-slate-600 dark:text-slate-200 dark:hover:bg-slate-700/60"
                        @click="resetParameterConfig"
                      >
                        重置参数
                      </button>
                    </div>
                    <label class="block text-xs text-slate-600 dark:text-slate-300">
                      副本名称
                      <input
                        v-model.trim="panelState.copyName"
                        type="text"
                        class="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 outline-none transition focus:border-violet-400 focus:ring-2 focus:ring-violet-200/50 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200"
                        placeholder="请输入副本名称"
                        @input="panelState.copyNameTouched = true"
                      />
                    </label>
                    <div class="rounded-lg border border-violet-200/70 bg-white/70 p-2.5 dark:border-violet-400/25 dark:bg-slate-900/40">
                      <p class="text-xs font-semibold text-slate-700 dark:text-slate-200">题型配比配置（总题数最多 20）</p>
                      <div class="mt-2 grid gap-2 sm:grid-cols-2">
                        <label class="text-xs text-slate-600 dark:text-slate-300">
                          选择题（>=5）
                          <input
                            v-model.number="panelState.questionTypeCounts.choice"
                            type="number"
                            min="5"
                            class="mt-1 w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-700 outline-none transition focus:border-violet-400 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200"
                          />
                        </label>
                        <label class="text-xs text-slate-600 dark:text-slate-300">
                          排序题（>=5）
                          <input
                            v-model.number="panelState.questionTypeCounts.ordering"
                            type="number"
                            min="5"
                            class="mt-1 w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-700 outline-none transition focus:border-violet-400 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200"
                          />
                        </label>
                        <label class="text-xs text-slate-600 dark:text-slate-300">
                          代码补全（>=2）
                          <input
                            v-model.number="panelState.questionTypeCounts.code_fill"
                            type="number"
                            min="2"
                            class="mt-1 w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-700 outline-none transition focus:border-violet-400 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200"
                          />
                        </label>
                        <label class="text-xs text-slate-600 dark:text-slate-300">
                          主观题（>=2）
                          <input
                            v-model.number="panelState.questionTypeCounts.subjective"
                            type="number"
                            min="2"
                            class="mt-1 w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-700 outline-none transition focus:border-violet-400 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200"
                          />
                        </label>
                      </div>
                      <p class="mt-2 text-[11px]" :class="isDistributionValid ? 'text-emerald-700 dark:text-emerald-300' : 'text-rose-600 dark:text-rose-300'">
                        {{ distributionHint }}
                      </p>
                    </div>
                    <label class="block text-xs text-slate-600 dark:text-slate-300">
                      题目风格定制
                      <textarea
                        v-model="panelState.stylePrompt"
                        class="mt-1 min-h-[120px] w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 outline-none transition focus:border-violet-400 focus:ring-2 focus:ring-violet-200/50 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200"
                        placeholder="例如：偏实战、题目风趣幽默、注重考察算法能力等"
                      />
                    </label>
                    <div class="flex flex-wrap gap-2">
                      <button
                        type="button"
                        class="rounded-lg bg-gradient-to-r from-violet-500 to-cyan-500 px-3 py-1.5 text-xs font-semibold text-white transition hover:-translate-y-0.5"
                        :disabled="!isDistributionValid"
                        @click="generateCopyPlaceholder"
                      >
                        生成副本
                      </button>
                    </div>
                  </template>

                  <p v-if="panelState.infoMessage" class="rounded-lg border border-cyan-200 bg-cyan-50/80 px-2.5 py-2 text-xs text-cyan-700 dark:border-cyan-400/30 dark:bg-cyan-500/10 dark:text-cyan-200">
                    {{ panelState.infoMessage }}
                  </p>
                </article>

                <article class="min-w-0 rounded-xl border border-slate-200/80 bg-white/85 p-3 dark:border-slate-700/70 dark:bg-slate-900/70">
                  <div class="mb-3 grid gap-2 md:grid-cols-2 xl:grid-cols-4">
                    <label class="min-w-[180px] flex-1 text-xs text-slate-600 dark:text-slate-300">
                      名称搜索
                      <input
                        v-model.trim="panelState.searchName"
                        type="text"
                        class="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-700 outline-none transition focus:border-violet-400 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200"
                        placeholder="输入副本名称..."
                      />
                    </label>
                    <label class="w-[180px] text-xs text-slate-600 dark:text-slate-300">
                      状态筛选
                      <select
                        v-model="panelState.searchStatus"
                        class="mt-1 w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-700 outline-none transition focus:border-violet-400 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200"
                      >
                        <option value="">全部</option>
                        <option value="not_started">未开始</option>
                        <option value="in_progress">进行中</option>
                        <option value="completed">已完成</option>
                      </select>
                    </label>
                    <label class="text-xs text-slate-600 dark:text-slate-300">
                      风格搜索
                      <input
                        v-model.trim="panelState.searchStyle"
                        type="text"
                        class="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-700 outline-none transition focus:border-violet-400 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200"
                        placeholder="模糊匹配风格提示词..."
                      />
                    </label>
                    <label class="text-xs text-slate-600 dark:text-slate-300">
                      时间筛选
                      <input
                        v-model="panelState.searchDate"
                        type="date"
                        class="mt-1 w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-700 outline-none transition focus:border-violet-400 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200"
                      />
                    </label>
                  </div>

                  <div class="overflow-hidden rounded-lg border border-slate-200 dark:border-slate-700">
                    <table class="w-full table-fixed text-left text-xs">
                      <thead class="bg-slate-100/90 text-slate-600 dark:bg-slate-800/85 dark:text-slate-300">
                        <tr>
                          <th class="w-14 px-2 py-2 text-center">
                            <input
                              type="checkbox"
                              :checked="isAllOnCurrentPageSelected"
                              :disabled="!paginatedCopies.length"
                              @change="toggleAllOnCurrentPage($event.target.checked)"
                            />
                          </th>
                          <th class="w-[32%] px-2 py-2">名称</th>
                          <th class="w-[20%] px-2 py-2">题目比例</th>
                          <th class="w-[20%] px-2 py-2">风格</th>
                          <th class="w-[12%] px-2 py-2">创建时间</th>
                          <th class="w-20 px-2 py-2">状态</th>
                          <th class="w-28 px-2 py-2">操作</th>
                        </tr>
                      </thead>
                      <tbody>
                        <tr v-if="!paginatedCopies.length">
                          <td colspan="7" class="px-2 py-5 text-center text-slate-500 dark:text-slate-400">暂无匹配副本</td>
                        </tr>
                        <tr
                          v-for="copy in paginatedCopies"
                          :key="copy.copyId"
                          class="border-t border-slate-200/80 text-slate-700 dark:border-slate-700/80 dark:text-slate-200"
                        >
                          <td class="px-2 py-2 text-center">
                            <input
                              type="checkbox"
                              :checked="isSelected(copy.copyId)"
                              @change="toggleSingle(copy.copyId, $event.target.checked)"
                            />
                          </td>
                          <td class="px-2 py-2">
                            <div v-if="panelState.editingCopyId === copy.copyId" class="flex items-center gap-1">
                              <input
                                v-model.trim="panelState.editingCopyName"
                                type="text"
                                class="w-full rounded border border-violet-300 bg-white px-2 py-1 text-xs outline-none focus:border-violet-500 dark:border-violet-400/50 dark:bg-slate-900"
                                @keyup.enter="commitRenameCopy(copy)"
                                @keyup.esc="cancelRenameCopy"
                              />
                              <button
                                type="button"
                                class="rounded border border-emerald-300 px-1.5 py-0.5 text-[11px] text-emerald-700 dark:border-emerald-400/40 dark:text-emerald-200"
                                @click="commitRenameCopy(copy)"
                              >
                                保存
                              </button>
                              <button
                                type="button"
                                class="rounded border border-slate-300 px-1.5 py-0.5 text-[11px] text-slate-600 dark:border-slate-600 dark:text-slate-200"
                                @click="cancelRenameCopy"
                              >
                                取消
                              </button>
                            </div>
                            <button
                              v-else
                              type="button"
                              class="w-full truncate text-left transition hover:text-violet-700 dark:hover:text-violet-200"
                              :title="`${copy.name}（双击可编辑）`"
                              @dblclick="startRenameCopy(copy)"
                            >
                              {{ copy.name }}
                            </button>
                          </td>
                          <td class="px-2 py-2 text-[11px] text-slate-600 dark:text-slate-300">
                            {{ formatQuestionTypeRatio(copy.questionTypeCounts) }}
                          </td>
                          <td class="px-2 py-2">
                            <p class="line-clamp-2 break-all text-[11px] text-slate-600 dark:text-slate-300" :title="copy.stylePrompt || '-'">
                              {{ copy.stylePrompt || '-' }}
                            </p>
                          </td>
                          <td class="px-2 py-2 text-[11px] text-slate-600 dark:text-slate-300">
                            {{ formatCopyCreatedAt(copy.createdAt) }}
                          </td>
                          <td class="px-2 py-2">
                            <span class="rounded-full px-2 py-0.5" :class="statusBadgeClass(copy.status)">
                              {{ copySessionStatusLabel(copy.status) }}
                            </span>
                          </td>
                          <td class="px-2 py-2">
                            <div class="flex items-center gap-1">
                              <button
                                type="button"
                                class="rounded border border-rose-300 px-2 py-0.5 text-[11px] text-rose-600 transition hover:bg-rose-50 dark:border-rose-400/40 dark:text-rose-300 dark:hover:bg-rose-500/10"
                                @click="deleteCopy(copy.copyId)"
                              >
                                删除
                              </button>
                              <button
                                type="button"
                                class="rounded border px-2 py-0.5 text-[11px] transition"
                                :class="panelState.referencedCopyId === copy.copyId
                                  ? 'border-violet-400 bg-violet-100 text-violet-700 dark:border-violet-300/50 dark:bg-violet-500/20 dark:text-violet-200'
                                  : 'border-violet-300 text-violet-600 hover:bg-violet-50 dark:border-violet-400/40 dark:text-violet-300 dark:hover:bg-violet-500/10'"
                                @click="applyReferenceCopy(copy)"
                              >
                                引用
                              </button>
                            </div>
                          </td>
                        </tr>
                      </tbody>
                    </table>
                  </div>

                  <div class="mt-3 flex flex-wrap items-center justify-between gap-2 text-xs text-slate-600 dark:text-slate-300">
                    <p>共 {{ filteredCopies.length }} 条，页数 {{ panelState.currentPage }} / {{ totalPages }}</p>
                    <div class="flex items-center gap-2">
                      <button
                        type="button"
                        class="rounded border border-slate-300 px-2 py-1 transition hover:bg-slate-100 disabled:opacity-50 dark:border-slate-600 dark:hover:bg-slate-700/60"
                        :disabled="panelState.currentPage <= 1"
                        @click="panelState.currentPage -= 1"
                      >
                        上一页
                      </button>
                      <button
                        type="button"
                        class="rounded border border-slate-300 px-2 py-1 transition hover:bg-slate-100 disabled:opacity-50 dark:border-slate-600 dark:hover:bg-slate-700/60"
                        :disabled="panelState.currentPage >= totalPages"
                        @click="panelState.currentPage += 1"
                      >
                        下一页
                      </button>
                      <input
                        v-model.number="panelState.jumpPage"
                        type="number"
                        min="1"
                        :max="totalPages"
                        class="w-14 rounded border border-slate-300 bg-white px-2 py-1 outline-none dark:border-slate-600 dark:bg-slate-900"
                      />
                      <button
                        type="button"
                        class="rounded border border-slate-300 px-2 py-1 transition hover:bg-slate-100 dark:border-slate-600 dark:hover:bg-slate-700/60"
                        @click="jumpToPage"
                      >
                        跳转
                      </button>
                    </div>
                  </div>

                  <div class="mt-3 flex flex-wrap items-center justify-between gap-2 border-t border-slate-200/80 pt-3 text-xs dark:border-slate-700/80">
                    <button
                      type="button"
                      class="rounded-lg border border-rose-300 px-3 py-1.5 text-rose-600 transition hover:bg-rose-50 disabled:cursor-not-allowed disabled:opacity-50 dark:border-rose-400/40 dark:text-rose-300 dark:hover:bg-rose-500/10"
                      :disabled="!selectedCopyCount || panelState.loadingCopies"
                      @click="batchDeleteSelected"
                    >
                      批量删除（{{ selectedCopyCount }}）
                    </button>
                    <button
                      type="button"
                      class="rounded-lg bg-gradient-to-r from-violet-500 to-cyan-500 px-3 py-1.5 font-semibold text-white transition hover:-translate-y-0.5 disabled:cursor-not-allowed disabled:opacity-50"
                      :disabled="!canEnterKnowledgePlayground"
                      @click="openKnowledgePlayground"
                    >
                      进入答题
                    </button>
                  </div>
                </article>
              </div>
            </div>
          </section>
        </div>
      </Transition>
    </Teleport>
  </section>
</template>

<script setup>
import { computed, onBeforeUnmount, reactive, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  deleteKnowledgeCopiesBatchFromApi,
  deleteKnowledgeCopyFromApi,
  generateKnowledgeCopyToApi,
  getGenerateKnowledgeCopyTaskStatusFromApi,
  listKnowledgeCopiesFromApi,
  renameKnowledgeCopyToApi,
  startGenerateKnowledgeCopyTaskToApi,
  toggleKnowledgeCopyReferenceToApi,
} from '../../../services/developerKnowledgeService'

const PAGE_SIZE = 6
const MAX_QUESTION_COUNT = 20
const MIN_COUNTS = {
  choice: 5,
  ordering: 5,
  code_fill: 2,
  subjective: 2,
}
const MIN_TOTAL_QUESTION_COUNT = Object.values(MIN_COUNTS).reduce((sum, value) => sum + value, 0)
const DEFAULT_COUNTS = {
  choice: 5,
  ordering: 5,
  code_fill: 5,
  subjective: 5,
}

const props = defineProps({
  projects: {
    type: Array,
    required: true,
  },
})

const router = useRouter()

const panelState = reactive({
  open: false,
  activeProjectId: '',
  stylePrompt: '',
  copyName: '',
  copyNameTouched: false,
  questionTypeCounts: {
    ...DEFAULT_COUNTS,
  },
  searchName: '',
  searchStatus: '',
  searchStyle: '',
  searchDate: '',
  currentPage: 1,
  jumpPage: 1,
  selectedIds: [],
  referencedCopyId: '',
  infoMessage: '',
  loadingCopies: false,
  copies: [],
  copiesTotal: 0,
  editingCopyId: '',
  editingCopyName: '',
  generationStatus: 'idle',
  generationStepIndex: 0,
  lastGeneratedCopyId: '',
  generationTaskId: '',
})

const generationStateByProjectId = reactive({})

const GENERATION_STEPS = [
  { key: 'outline', label: '正在列出知识清单...' },
  { key: 'retrieve', label: '正在检索知识片段...' },
  { key: 'compose', label: '正在生成题目与参考...' },
  { key: 'validate', label: '正在校验配比与结构...' },
  { key: 'persist', label: '正在加载并保存副本...' },
]

const GENERATION_STAGE_TO_INDEX = {
  outline: 0,
  retrieve: 1,
  compose: 2,
  validate: 3,
  persist: 4,
  completed: 4,
}

let generationTimer = null

const activeProject = computed(() =>
  props.projects.find((item) => String(item.id) === String(panelState.activeProjectId)) || null,
)

const filteredCopies = computed(() => panelState.copies)

const distributionTotal = computed(() =>
  ['choice', 'ordering', 'code_fill', 'subjective']
    .map((key) => Number(panelState.questionTypeCounts[key]) || 0)
    .reduce((sum, value) => sum + value, 0),
)

const isDistributionValid = computed(() => {
  if (distributionTotal.value < MIN_TOTAL_QUESTION_COUNT || distributionTotal.value > MAX_QUESTION_COUNT) {
    return false
  }
  return Object.entries(MIN_COUNTS).every(([key, min]) => (Number(panelState.questionTypeCounts[key]) || 0) >= min)
})

const distributionHint = computed(() => {
  if (distributionTotal.value > MAX_QUESTION_COUNT) {
    return `当前总题数 ${distributionTotal.value}，不能超过 ${MAX_QUESTION_COUNT}。`
  }
  if (distributionTotal.value < MIN_TOTAL_QUESTION_COUNT) {
    return `当前总题数 ${distributionTotal.value}，至少需要 ${MIN_TOTAL_QUESTION_COUNT}。`
  }
  const failed = Object.entries(MIN_COUNTS).find(([key, min]) => (Number(panelState.questionTypeCounts[key]) || 0) < min)
  if (failed) {
    const labelMap = {
      choice: '选择题',
      ordering: '排序题',
      code_fill: '代码补全',
      subjective: '主观题',
    }
    return `${labelMap[failed[0]]} 最低需要 ${failed[1]} 道。`
  }
  return `配比有效：共 ${distributionTotal.value} 道（上限 ${MAX_QUESTION_COUNT}），可生成副本。`
})

const totalPages = computed(() => Math.max(1, Math.ceil((Number(panelState.copiesTotal) || 0) / PAGE_SIZE)))

const paginatedCopies = computed(() => panelState.copies)

const selectedCopyCount = computed(() => panelState.selectedIds.length)

const selectedCopyId = computed(() => {
  if (selectedCopyCount.value !== 1) {
    return ''
  }
  return String(panelState.selectedIds[0] || '')
})

const canEnterKnowledgePlayground = computed(() =>
  Boolean(activeProject.value) && selectedCopyCount.value === 1,
)

const isAllOnCurrentPageSelected = computed(() =>
  Boolean(paginatedCopies.value.length)
  && paginatedCopies.value.every((item) => panelState.selectedIds.includes(item.copyId)),
)

watch(
  () => [filteredCopies.value.length, totalPages.value],
  () => {
    if (panelState.currentPage > totalPages.value) {
      panelState.currentPage = totalPages.value
    }
    if (panelState.currentPage < 1) {
      panelState.currentPage = 1
    }
  },
)

watch(
  () => [panelState.searchName, panelState.searchStatus, panelState.searchStyle, panelState.searchDate, panelState.currentPage, panelState.activeProjectId, panelState.open],
  async () => {
    if (!panelState.open || !panelState.activeProjectId) {
      return
    }
    await fetchCopies()
  },
)

const projectNodeStatusLabel = (project) => (project?.locked ? '未解锁' : '已解锁')

const copySessionStatusLabel = (status) => {
  if (status === 'completed') {
    return '已完成'
  }
  if (status === 'in_progress') {
    return '进行中'
  }
  return '未开始'
}

const statusTextClass = (status) => {
  if (status === 'locked') {
    return 'text-slate-500 dark:text-slate-400'
  }
  return 'text-blue-600 dark:text-blue-300'
}

const statusGlowClass = (status) => {
  if (status === 'locked') {
    return 'cursor-not-allowed opacity-70 hover:translate-y-0 hover:scale-100 hover:border-slate-300 hover:shadow-none dark:hover:border-slate-700'
  }
  return 'hover:border-blue-500/60 hover:shadow-[0_0_24px_rgba(59,130,246,0.24)] dark:hover:border-blue-300/50 dark:hover:shadow-[0_0_24px_rgba(96,165,250,0.25)]'
}

const statusBadgeClass = (status) => {
  if (status === 'completed') {
    return 'bg-emerald-100 text-emerald-700 dark:bg-emerald-500/20 dark:text-emerald-200'
  }
  if (status === 'in_progress') {
    return 'bg-cyan-100 text-cyan-700 dark:bg-cyan-500/20 dark:text-cyan-200'
  }
  return status === 'locked'
    ? 'bg-slate-100 text-slate-600 dark:bg-slate-700/70 dark:text-slate-200'
    : 'bg-blue-100 text-blue-700 dark:bg-blue-500/20 dark:text-blue-200'
}

const openConfigPanel = (projectId) => {
  const target = props.projects.find((item) => item.id === projectId)
  if (!target || target.locked) {
    return
  }

  persistGenerationState(panelState.activeProjectId)

  panelState.open = true
  panelState.activeProjectId = String(projectId)
  panelState.stylePrompt = ''
  panelState.copyName = buildDefaultCopyName(1)
  panelState.copyNameTouched = false
  panelState.questionTypeCounts = { ...DEFAULT_COUNTS }
  panelState.searchName = ''
  panelState.searchStatus = ''
  panelState.searchStyle = ''
  panelState.searchDate = ''
  panelState.currentPage = 1
  panelState.jumpPage = 1
  panelState.selectedIds = []
  panelState.referencedCopyId = ''
  panelState.infoMessage = ''
  restoreGenerationState(projectId)
  fetchCopies()
}

const buildDefaultCopyName = (index = 1) => {
  const projectName = String(activeProject.value?.name || '项目名称').trim()
  const safeIndex = Math.max(1, Number(index) || 1)
  return `${projectName}副本 副本${safeIndex}`
}

const resetParameterConfig = () => {
  panelState.stylePrompt = ''
  panelState.questionTypeCounts = { ...DEFAULT_COUNTS }
  panelState.referencedCopyId = ''
  panelState.copyNameTouched = false
  panelState.copyName = buildDefaultCopyName((Number(panelState.copiesTotal) || 0) + 1)
  panelState.infoMessage = '参数已重置为默认值。'
}

const closeConfigPanel = () => {
  persistGenerationState(panelState.activeProjectId)
  panelState.open = false
  stopGenerationLoop()
}

const persistGenerationState = (projectIdRaw) => {
  const projectId = String(projectIdRaw || '').trim()
  if (!projectId) {
    return
  }
  generationStateByProjectId[projectId] = {
    generationStatus: panelState.generationStatus,
    generationStepIndex: panelState.generationStepIndex,
    lastGeneratedCopyId: panelState.lastGeneratedCopyId,
    generationTaskId: panelState.generationTaskId,
  }
}

const restoreGenerationState = (projectIdRaw) => {
  const projectId = String(projectIdRaw || '').trim()
  const snapshot = generationStateByProjectId[projectId]
  if (!snapshot) {
    resetGenerationState()
    return
  }

  panelState.generationStatus = String(snapshot.generationStatus || 'idle')
  panelState.generationStepIndex = Number(snapshot.generationStepIndex) || 0
  panelState.lastGeneratedCopyId = String(snapshot.lastGeneratedCopyId || '')
  panelState.generationTaskId = String(snapshot.generationTaskId || '')
}

const isSelected = (id) => panelState.selectedIds.includes(id)

const toggleSingle = (id, checked) => {
  if (checked) {
    if (!panelState.selectedIds.includes(id)) {
      panelState.selectedIds.push(id)
    }
    return
  }
  panelState.selectedIds = panelState.selectedIds.filter((item) => item !== id)
}

const toggleAllOnCurrentPage = (checked) => {
  const ids = paginatedCopies.value.map((item) => item.copyId)
  if (checked) {
    const merged = new Set([...panelState.selectedIds, ...ids])
    panelState.selectedIds = Array.from(merged)
    return
  }
  panelState.selectedIds = panelState.selectedIds.filter((id) => !ids.includes(id))
}

const startRenameCopy = (copy) => {
  if (!copy?.copyId) {
    return
  }
  panelState.editingCopyId = String(copy.copyId)
  panelState.editingCopyName = String(copy.name || '')
}

const cancelRenameCopy = () => {
  panelState.editingCopyId = ''
  panelState.editingCopyName = ''
}

const commitRenameCopy = (copy) => {
  if (!copy?.copyId || String(copy.copyId) !== panelState.editingCopyId) {
    return
  }

  const nextName = String(panelState.editingCopyName || '').trim()
  if (!nextName) {
    panelState.infoMessage = '名称不能为空。'
    return
  }
  if (nextName === String(copy.name || '').trim()) {
    cancelRenameCopy()
    return
  }

  const currentEditingId = panelState.editingCopyId
  renameKnowledgeCopyToApi(copy.copyId, { name: nextName }).then(async (result) => {
    if (String(panelState.editingCopyId) !== String(currentEditingId)) {
      return
    }
    if (!result?.ok) {
      panelState.infoMessage = '重命名保存失败，请稍后重试。'
      return
    }
    panelState.infoMessage = '副本名称已更新。'
    cancelRenameCopy()
    await fetchCopies()
  })
}

const normalizeQuestionTypeCounts = (raw) => {
  const fallback = { ...DEFAULT_COUNTS }
  if (!raw || typeof raw !== 'object') {
    return fallback
  }

  return {
    choice: Math.max(MIN_COUNTS.choice, Number(raw.choice) || fallback.choice),
    ordering: Math.max(MIN_COUNTS.ordering, Number(raw.ordering) || fallback.ordering),
    code_fill: Math.max(MIN_COUNTS.code_fill, Number(raw.code_fill) || fallback.code_fill),
    subjective: Math.max(MIN_COUNTS.subjective, Number(raw.subjective) || fallback.subjective),
  }
}

const applyReferenceCopy = (copy) => {
  const target = copy || null
  if (!target) {
    return
  }

  toggleKnowledgeCopyReferenceToApi(target.copyId, {
    note: 'panel-reference',
    referenced: true,
  }).then(async (result) => {
    if (!result?.ok) {
      panelState.infoMessage = '引用失败，请稍后重试。'
      return
    }

    panelState.referencedCopyId = target.copyId
    panelState.stylePrompt = String(target.stylePrompt || '')
    panelState.questionTypeCounts = normalizeQuestionTypeCounts(target.questionTypeCounts)
    panelState.infoMessage = `已引用 ${target.name} 的参数。`
    await fetchCopies()
  })
}

const batchDeleteSelected = async () => {
  const ids = [...panelState.selectedIds]
  if (!ids.length || panelState.loadingCopies) {
    return
  }

  const result = await deleteKnowledgeCopiesBatchFromApi(ids)
  if (!result?.ok) {
    panelState.infoMessage = '批量删除失败，请稍后重试。'
    return
  }

  if (panelState.referencedCopyId && ids.includes(panelState.referencedCopyId)) {
    panelState.referencedCopyId = ''
  }
  panelState.selectedIds = []
  panelState.infoMessage = `已删除 ${ids.length} 条副本记录。`
  await fetchCopies()
}

const jumpToPage = () => {
  const next = Number(panelState.jumpPage)
  if (!Number.isFinite(next)) {
    return
  }
  panelState.currentPage = Math.min(Math.max(Math.floor(next), 1), totalPages.value)
}

const stopGenerationLoop = () => {
  if (generationTimer) {
    clearInterval(generationTimer)
    generationTimer = null
  }
}

const startGenerationLoop = () => {
  stopGenerationLoop()
  panelState.generationStatus = 'running'
  panelState.generationStepIndex = 0
  generationTimer = setInterval(() => {
    panelState.generationStepIndex = (panelState.generationStepIndex + 1) % GENERATION_STEPS.length
  }, 1250)
}

const resetGenerationState = () => {
  stopGenerationLoop()
  panelState.generationStatus = 'idle'
  panelState.generationStepIndex = 0
  panelState.lastGeneratedCopyId = ''
  panelState.generationTaskId = ''
  persistGenerationState(panelState.activeProjectId)
}

const setGenerationError = () => {
  stopGenerationLoop()
  panelState.generationStatus = 'error'
  persistGenerationState(panelState.activeProjectId)
}

const setGenerationSuccess = (copyId) => {
  stopGenerationLoop()
  panelState.generationStatus = 'success'
  panelState.generationStepIndex = GENERATION_STEPS.length - 1
  panelState.lastGeneratedCopyId = copyId || ''
  persistGenerationState(panelState.activeProjectId)
}

const resolveGeneratedCopyId = (result) => {
  return String(
    result?.payload?.data?.copyId
    || result?.payload?.copyId
    || result?.payload?.data?.id
    || '',
  )
}

const openLatestGeneratedCopy = () => {
  if (!activeProject.value || !panelState.lastGeneratedCopyId) {
    return
  }

  const query = {
    copyId: panelState.lastGeneratedCopyId,
    generatedFromPanel: '1',
  }
  if (panelState.referencedCopyId) {
    query.referenceCopyId = panelState.referencedCopyId
  }

  router.push({
    name: 'KnowledgePlayground',
    params: { id: panelState.lastGeneratedCopyId },
    query,
  })
  closeConfigPanel()
}

const sleep = (ms) => new Promise((resolve) => {
  setTimeout(resolve, ms)
})

const resolveStageIndex = (stage) => {
  const key = String(stage || '').toLowerCase()
  return GENERATION_STAGE_TO_INDEX[key] ?? 0
}

const pollGenerationTask = async (taskId) => {
  for (let attempt = 0; attempt < 240; attempt += 1) {
    const response = await getGenerateKnowledgeCopyTaskStatusFromApi(taskId)
    const data = response?.payload?.data || {}

    if (response?.ok) {
      panelState.generationStepIndex = resolveStageIndex(data.stage)
      persistGenerationState(panelState.activeProjectId)
      if (data.status === 'success') {
        return {
          ok: true,
          result: data.result || {},
        }
      }
      if (data.status === 'failed') {
        return {
          ok: false,
          message: String(data.message || '生成失败'),
        }
      }
    }

    await sleep(1000)
  }

  return {
    ok: false,
    message: '生成任务超时，请稍后重试。',
  }
}

const generateCopyPlaceholder = async () => {
  if (!activeProject.value || panelState.loadingCopies) {
    return
  }
  if (!isDistributionValid.value) {
    panelState.infoMessage = distributionHint.value
    return
  }

  const payload = {
    skillId: String(activeProject.value.id),
    stylePrompt: panelState.stylePrompt,
    referenceCopyId: panelState.referencedCopyId || '',
    name: String(panelState.copyName || '').trim() || buildDefaultCopyName((Number(panelState.copiesTotal) || 0) + 1),
    questionTypeCounts: {
      choice: Number(panelState.questionTypeCounts.choice) || 0,
      ordering: Number(panelState.questionTypeCounts.ordering) || 0,
      code_fill: Number(panelState.questionTypeCounts.code_fill) || 0,
      subjective: Number(panelState.questionTypeCounts.subjective) || 0,
    },
  }

  panelState.infoMessage = ''
  startGenerationLoop()
  persistGenerationState(panelState.activeProjectId)

  const taskStart = await startGenerateKnowledgeCopyTaskToApi(payload)
  if (taskStart?.ok) {
    const taskId = String(taskStart?.payload?.data?.taskId || '')
    if (taskId) {
      // Switch to backend-authoritative stage updates.
      stopGenerationLoop()
      panelState.generationStatus = 'running'
      panelState.generationStepIndex = 0
      panelState.generationTaskId = taskId
      persistGenerationState(panelState.activeProjectId)
      const taskResult = await pollGenerationTask(taskId)
      if (!taskResult.ok) {
        setGenerationError()
        panelState.infoMessage = taskResult.message || '生成副本失败，请稍后重试。'
        return
      }

      panelState.infoMessage = '已生成副本记录，题型配比配置已提交后端。'
      panelState.currentPage = 1
      panelState.jumpPage = 1
      await fetchCopies()
      const generatedCopyId = resolveGeneratedCopyId({ payload: { data: taskResult.result } })
        || panelState.copies[0]?.copyId
        || ''
      setGenerationSuccess(generatedCopyId)
      return
    }
  }

  // Fallback path for environments without async task APIs.
  const result = await generateKnowledgeCopyToApi(payload)
  if (!result?.ok) {
    setGenerationError()
    panelState.infoMessage = '生成副本失败，请稍后重试。'
    return
  }

  panelState.infoMessage = '已生成副本记录，题型配比配置已提交后端。'
  panelState.currentPage = 1
  panelState.jumpPage = 1
  await fetchCopies()
  const generatedCopyId = resolveGeneratedCopyId(result)
    || panelState.copies[0]?.copyId
    || ''
  setGenerationSuccess(generatedCopyId)
}

const deleteCopy = (copyId) => {
  if (!copyId || panelState.loadingCopies) {
    return
  }
  deleteKnowledgeCopyFromApi(copyId).then(async (result) => {
    if (!result?.ok) {
      panelState.infoMessage = '删除失败，请稍后重试。'
      return
    }
    panelState.selectedIds = panelState.selectedIds.filter((id) => id !== copyId)
    if (panelState.referencedCopyId === copyId) {
      panelState.referencedCopyId = ''
    }
    panelState.infoMessage = '副本已删除。'
    await fetchCopies()
  })
}

const fetchCopies = async () => {
  if (!panelState.activeProjectId) {
    return
  }

  panelState.loadingCopies = true
  const payload = await listKnowledgeCopiesFromApi({
    skillId: panelState.activeProjectId,
    name: panelState.searchName,
    status: panelState.searchStatus,
    style: panelState.searchStyle,
    createdDate: panelState.searchDate,
    page: panelState.currentPage,
    size: PAGE_SIZE,
  })

  if (!payload) {
    panelState.loadingCopies = false
    panelState.copies = []
    panelState.copiesTotal = 0
    panelState.infoMessage = '副本列表加载失败，请稍后重试。'
    return
  }

  panelState.copies = Array.isArray(payload.items) ? payload.items : []
  panelState.copiesTotal = Number(payload.total) || 0
  const visibleCopyIdSet = new Set(panelState.copies.map((item) => item.copyId))
  panelState.selectedIds = panelState.selectedIds.filter((id) => visibleCopyIdSet.has(id))
  const referenced = panelState.copies.find((item) => item.referenced)
  panelState.referencedCopyId = referenced?.copyId || panelState.referencedCopyId
  if (!panelState.copyNameTouched || !String(panelState.copyName || '').trim()) {
    panelState.copyName = buildDefaultCopyName(panelState.copiesTotal + 1)
  }
  panelState.loadingCopies = false
}

const openKnowledgePlayground = () => {
  if (!activeProject.value) {
    return
  }
  if (!canEnterKnowledgePlayground.value) {
    panelState.infoMessage = '请仅勾选 1 条副本后再进入答题。'
    return
  }

  const query = { copyId: selectedCopyId.value }
  if (panelState.referencedCopyId) {
    query.referenceCopyId = panelState.referencedCopyId
  }
  if (panelState.stylePrompt) {
    query.stylePrompt = panelState.stylePrompt
  }

  router.push({
    name: 'KnowledgePlayground',
    params: { id: selectedCopyId.value },
    query,
  })
  closeConfigPanel()
}

const formatCopyCreatedAt = (value) => {
  const raw = String(value || '').trim()
  return raw || '-'
}

const formatQuestionTypeRatio = (counts) => {
  const data = normalizeQuestionTypeCounts(counts)
  return `选${data.choice} / 排${data.ordering} / 补${data.code_fill} / 主${data.subjective}`
}

const currentGenerationStepLabel = computed(() =>
  GENERATION_STEPS[panelState.generationStepIndex]?.label || '正在准备...',
)

const generationHeadline = computed(() => {
  if (panelState.generationStatus === 'success') {
    return '副本生成完毕'
  }
  if (panelState.generationStatus === 'error') {
    return '副本生成失败'
  }
  return '正在生成副本...'
})

onBeforeUnmount(() => {
  stopGenerationLoop()
})
</script>

<style scoped>
.config-overlay-enter-active,
.config-overlay-leave-active {
  transition: opacity 0.22s ease;
}

.config-overlay-enter-active section,
.config-overlay-leave-active section {
  transition: opacity 0.28s ease, transform 0.32s cubic-bezier(0.22, 1, 0.36, 1);
}

.config-overlay-enter-from,
.config-overlay-leave-to {
  opacity: 0;
}

.config-overlay-enter-from section,
.config-overlay-leave-to section {
  opacity: 0;
  transform: translateY(14px) scale(0.985);
}

.config-overlay-enter-to,
.config-overlay-leave-from {
  opacity: 1;
}

.config-overlay-enter-to section,
.config-overlay-leave-from section {
  opacity: 1;
  transform: translateY(0) scale(1);
}
</style>
