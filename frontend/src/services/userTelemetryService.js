const TELEMETRY_ENDPOINT = '/api/analytics/events/batch'
const QUEUE_FLUSH_SIZE = 8

const getOrCreateSessionId = () => {
  const key = 'telemetry_session_id'
  const existing = sessionStorage.getItem(key)
  if (existing) {
    return existing
  }
  const next = `${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
  sessionStorage.setItem(key, next)
  return next
}

const getCurrentUserId = () => {
  try {
    const raw = localStorage.getItem('user')
    const user = raw ? JSON.parse(raw) : null
    const id = Number(user?.id)
    return Number.isFinite(id) && id > 0 ? id : null
  } catch {
    return null
  }
}

const telemetryQueue = []

const serializeEvents = () => ({
  userId: getCurrentUserId(),
  events: [...telemetryQueue],
})

const clearQueue = () => {
  telemetryQueue.length = 0
}

const sendWithFetch = async (payload) => {
  await fetch(TELEMETRY_ENDPOINT, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(payload),
    keepalive: true,
  })
}

const sendWithBeacon = (payload) => {
  if (!navigator.sendBeacon) {
    return false
  }
  const blob = new Blob([JSON.stringify(payload)], { type: 'application/json' })
  return navigator.sendBeacon(TELEMETRY_ENDPOINT, blob)
}

export const flushTelemetryQueue = async (useBeacon = false) => {
  if (!telemetryQueue.length) {
    return
  }

  const payload = serializeEvents()
  if (!payload.userId) {
    clearQueue()
    return
  }

  if (useBeacon && sendWithBeacon(payload)) {
    clearQueue()
    return
  }

  try {
    await sendWithFetch(payload)
    clearQueue()
  } catch {
    // Keep queued events and retry on next flush.
  }
}

export const trackEvent = (eventName, props = {}) => {
  const userId = getCurrentUserId()
  if (!userId || !eventName) {
    return
  }

  telemetryQueue.push({
    eventName,
    sessionId: getOrCreateSessionId(),
    pagePath: window.location.pathname,
    durationSeconds: Number(props.durationSeconds) || 0,
    eventTime: new Date().toISOString(),
    props,
  })

  if (telemetryQueue.length >= QUEUE_FLUSH_SIZE) {
    flushTelemetryQueue()
  }
}

export const setupTelemetry = (router) => {
  let enterAt = Date.now()
  let currentPath = window.location.pathname

  router.afterEach((to, from) => {
    const staySeconds = Math.max(0, Math.round((Date.now() - enterAt) / 1000))
    if (from && from.path) {
      trackEvent('page_stay', {
        fromPath: from.path,
        toPath: to.path,
        durationSeconds: staySeconds,
      })
    }

    trackEvent('page_view', {
      toPath: to.path,
    })

    currentPath = to.path
    enterAt = Date.now()
    flushTelemetryQueue()
  })

  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'hidden') {
      const staySeconds = Math.max(0, Math.round((Date.now() - enterAt) / 1000))
      trackEvent('page_stay', {
        fromPath: currentPath,
        toPath: currentPath,
        durationSeconds: staySeconds,
        reason: 'visibility_hidden',
      })
      flushTelemetryQueue(true)
      return
    }
    enterAt = Date.now()
  })

  window.addEventListener('beforeunload', () => {
    const staySeconds = Math.max(0, Math.round((Date.now() - enterAt) / 1000))
    trackEvent('page_stay', {
      fromPath: currentPath,
      toPath: currentPath,
      durationSeconds: staySeconds,
      reason: 'before_unload',
    })
    flushTelemetryQueue(true)
  })
}

