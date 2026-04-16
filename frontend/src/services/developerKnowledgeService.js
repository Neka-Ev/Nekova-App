import { knowledgePlaygroundConfigMock } from '../mock/knowledgePlaygroundConfig.mock'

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

const fetchJson = async (url, options = {}) => {
    const response = await fetch(url, {
        headers: {
            'Content-Type': 'application/json',
            ...(options.headers || {}),
        },
        ...options,
    })

    if (!response.ok) {
        throw new Error(`Request failed: ${response.status}`)
    }

    return response.json()
}

export const loadKnowledgeConfig = (knowledgeId) => {
    const id = String(knowledgeId || '')
    const matched = knowledgePlaygroundConfigMock.find((item) => String(item.id) === id)
    return cloneData(matched || null)
}

export const evaluateKnowledgeQuestion = (question, payload = {}) => {
    if (!question) {
        return false
    }

    if (question.type === 'choice') {
        return String(payload.selected || '') === String(question.correct || '')
    }

    if (question.type === 'ordering') {
        const actual = Array.isArray(payload.order) ? payload.order : []
        const expected = Array.isArray(question.correct_order) ? question.correct_order : []
        return JSON.stringify(actual) === JSON.stringify(expected)
    }

    if (question.type === 'code_fill') {
        return String(payload.input || '').trim() === String(question.answer || '').trim()
    }

    return false
}

const normalizeKnowledgePayload = (payload, fallbackId) => {
    if (!payload) {
        return null
    }

    const questions = Array.isArray(payload.questions)
        ? payload.questions.map((question) => ({
            ...question,
            correct_order: question.correct_order || question.correctOrder || question.correct_order,
        }))
        : []

    return {
        id: String(payload.id || fallbackId || ''),
        title: payload.title || '知识训练副本（占位）',
        description: payload.description || '',
        source: payload.source || {
            type: 'agent',
            files: [],
            documents: {},
        },
        questions,
    }
}

// Backend-ready interface placeholders.
export const loadKnowledgeConfigFromApi = async (knowledgeId) => {
    const userId = getCurrentUserId()
    if (!userId) {
        return loadKnowledgeConfig(knowledgeId)
    }

    try {
        const payload = await fetchJson(`/api/knowledge/${encodeURIComponent(String(knowledgeId || ''))}?userId=${userId}`)
        // For authenticated flow, always trust backend payload even if questions are empty.
        return normalizeKnowledgePayload(payload, knowledgeId)
    } catch {
        return null
    }
}

export const loadKnowledgeSessionDetailFromApi = async (knowledgeId) => {
    const userId = getCurrentUserId()
    if (!userId) {
        return null
    }

    try {
        const payload = await fetchJson(`/api/knowledge/${encodeURIComponent(String(knowledgeId || ''))}/session?userId=${userId}`)
        if (payload?.ok) {
            return payload
        }
        return null
    } catch {
        return null
    }
}

export const submitKnowledgeAnswerToApi = async (payload) => {
    const userId = Number(payload?.userId) || getCurrentUserId()
    if (!userId) {
        return { ok: false, payload: null, reason: 'missing_user_id' }
    }

    try {
        const response = await fetchJson('/api/knowledge/answer', {
            method: 'POST',
            body: JSON.stringify({
                ...payload,
                userId,
            }),
        })
        return { ok: Boolean(response?.ok), payload: response }
    } catch {
        return { ok: false, payload }
    }
}

export const submitKnowledgeSessionToApi = async (payload) => {
    const userId = Number(payload?.userId) || getCurrentUserId()
    if (!userId) {
        return { ok: false, payload: null, reason: 'missing_user_id' }
    }

    try {
        const response = await fetchJson('/api/knowledge/session-complete', {
            method: 'POST',
            body: JSON.stringify({
                ...payload,
                userId,
            }),
        })
        return { ok: Boolean(response?.ok), payload: response }
    } catch {
        return { ok: false, payload }
    }
}

export const evaluateSubjectiveAnswerToApi = async (payload) => {
    const userId = Number(payload?.userId) || getCurrentUserId()
    if (userId) {
        try {
            const response = await fetchJson('/api/knowledge/subjective-evaluate', {
                method: 'POST',
                body: JSON.stringify({
                    ...payload,
                    userId,
                }),
            })
            if (response?.ok && response?.result) {
                return response
            }
        } catch {
            // fallback below
        }
    }

    const answer = String(payload?.answer || '').trim()
    const passed = answer.length >= 20
    return {
        ok: true,
        result: {
            passed,
            score: passed ? 0.82 : 0.36,
            feedback: passed
                ? '回答覆盖了关键流程，建议补充异常处理细节。'
                : '答案过短，建议补充关键步骤、原理和示例。',
            suggestions: passed
                ? ['补充参数校验策略', '说明边界条件处理']
                : ['按步骤拆分思路', '加入核心术语与代码片段'],
            references: Array.isArray(payload?.references) ? payload.references : [],
        },
    }
}

export const generateKnowledgeCopyToApi = async (payload) => {
    const userId = Number(payload?.userId) || getCurrentUserId()
    if (!userId) {
        return { ok: false, payload: null }
    }

    try {
        const response = await fetchJson('/api/knowledge/copies/generate', {
            method: 'POST',
            body: JSON.stringify({
                ...payload,
                userId,
            }),
        })
        return { ok: Boolean(response?.ok), payload: response }
    } catch {
        return { ok: false, payload: null }
    }
}

export const startGenerateKnowledgeCopyTaskToApi = async (payload) => {
    const userId = Number(payload?.userId) || getCurrentUserId()
    if (!userId) {
        return { ok: false, payload: null }
    }

    try {
        const response = await fetchJson('/api/knowledge/copies/generate/start', {
            method: 'POST',
            body: JSON.stringify({
                ...payload,
                userId,
            }),
        })
        return { ok: Boolean(response?.ok), payload: response }
    } catch {
        return { ok: false, payload: null }
    }
}

export const getGenerateKnowledgeCopyTaskStatusFromApi = async (taskId, payload = {}) => {
    const userId = Number(payload?.userId) || getCurrentUserId()
    if (!userId || !taskId) {
        return { ok: false, payload: null }
    }

    try {
        const response = await fetchJson(`/api/knowledge/copies/generate/tasks/${encodeURIComponent(String(taskId))}?userId=${userId}`)
        return { ok: Boolean(response?.ok), payload: response }
    } catch {
        return { ok: false, payload: null }
    }
}

export const listKnowledgeCopiesFromApi = async (params = {}) => {
    const userId = Number(params?.userId) || getCurrentUserId()
    if (!userId) {
        return null
    }

    const query = new URLSearchParams()
    query.set('userId', String(userId))
    if (params?.skillId) {
        query.set('skillId', String(params.skillId))
    }
    if (params?.name) {
        query.set('name', String(params.name))
    }
    if (params?.status) {
        query.set('status', String(params.status))
    }
    if (params?.style) {
        query.set('style', String(params.style))
    }
    if (params?.createdDate) {
        query.set('createdDate', String(params.createdDate))
    }
    query.set('page', String(Number(params?.page) || 1))
    query.set('size', String(Number(params?.size) || 10))

    try {
        const response = await fetchJson(`/api/knowledge/copies?${query.toString()}`)
        return response?.ok ? response : null
    } catch {
        return null
    }
}

export const deleteKnowledgeCopyFromApi = async (copyId, payload = {}) => {
    const userId = Number(payload?.userId) || getCurrentUserId()
    if (!userId || !copyId) {
        return { ok: false, payload: null }
    }

    try {
        const response = await fetchJson(`/api/knowledge/copies/${encodeURIComponent(String(copyId))}?userId=${userId}`, {
            method: 'DELETE',
        })
        return { ok: Boolean(response?.ok), payload: response }
    } catch {
        return { ok: false, payload: null }
    }
}

export const deleteKnowledgeCopiesBatchFromApi = async (copyIds = [], payload = {}) => {
    const userId = Number(payload?.userId) || getCurrentUserId()
    const ids = Array.isArray(copyIds) ? copyIds.filter(Boolean).map((item) => String(item)) : []
    if (!userId || !ids.length) {
        return { ok: false, payload: null }
    }

    // Placeholder for real batch-delete persistence endpoint.
    try {
        const response = await fetchJson('/api/knowledge/copies/batch-delete', {
            method: 'POST',
            body: JSON.stringify({
                userId,
                copyIds: ids,
            }),
        })
        return { ok: Boolean(response?.ok), payload: response }
    } catch {
        const results = await Promise.all(ids.map((copyId) => deleteKnowledgeCopyFromApi(copyId, { userId })))
        const failed = results.filter((item) => !item?.ok).length
        return {
            ok: failed === 0,
            payload: {
                ok: failed === 0,
                deletedCount: ids.length - failed,
                failedCount: failed,
            },
        }
    }
}

export const renameKnowledgeCopyToApi = async (copyId, payload = {}) => {
    const userId = Number(payload?.userId) || getCurrentUserId()
    const name = String(payload?.name || '').trim()
    if (!userId || !copyId || !name) {
        return { ok: false, payload: null }
    }

    // Placeholder for real rename persistence endpoint.
    try {
        const response = await fetchJson(`/api/knowledge/copies/${encodeURIComponent(String(copyId))}/rename`, {
            method: 'POST',
            body: JSON.stringify({
                userId,
                name,
            }),
        })
        return { ok: Boolean(response?.ok), payload: response }
    } catch {
        return { ok: false, payload: null }
    }
}

export const toggleKnowledgeCopyReferenceToApi = async (copyId, payload = {}) => {
    const userId = Number(payload?.userId) || getCurrentUserId()
    if (!userId || !copyId) {
        return { ok: false, payload: null }
    }

    try {
        const response = await fetchJson(`/api/knowledge/copies/${encodeURIComponent(String(copyId))}/reference`, {
            method: 'POST',
            body: JSON.stringify({
                userId,
                note: payload?.note || '',
                referenced: Boolean(payload?.referenced),
            }),
        })
        return { ok: Boolean(response?.ok), payload: response }
    } catch {
        return { ok: false, payload: null }
    }
}
