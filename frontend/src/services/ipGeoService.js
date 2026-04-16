const GEO_API_URL = 'https://ipapi.co/json/'

const isDebugEnabled = () => {
  if (typeof window === 'undefined') return false
  try {
    const byStorage = window.localStorage.getItem('debug_ip_geo') === '1'
    const byQuery = new URLSearchParams(window.location.search).get('debugIpGeo') === '1'
    return byStorage || byQuery
  } catch {
    return false
  }
}

const debugLog = (...args) => {
  if (!isDebugEnabled()) return
  console.log('[ipGeoService]', ...args)
}

const isPrivateIpv4 = (ip) => {
  if (!ip || typeof ip !== 'string') return false
  return ip.startsWith('10.')
    || ip.startsWith('192.168.')
    || ip.startsWith('127.')
    || /^172\.(1[6-9]|2\d|3[0-1])\./.test(ip)
}

const fetchWithTimeout = async (url, timeoutMs = 4000) => {
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), timeoutMs)
  const start = Date.now()
  try {
    debugLog('request:start', { url, timeoutMs })
    const response = await fetch(url, { signal: controller.signal })
    debugLog('request:response', {
      ok: response.ok,
      status: response.status,
      statusText: response.statusText,
      elapsedMs: Date.now() - start,
    })
    if (!response.ok) {
      throw new Error(`HTTP ${response.status}`)
    }
    const data = await response.json()
    debugLog('request:payload', {
      ip: data?.ip,
      region: data?.region,
      city: data?.city,
      country_name: data?.country_name,
      country: data?.country,
    })
    return data
  } catch (error) {
    debugLog('request:error', {
      name: error?.name,
      message: error?.message,
      elapsedMs: Date.now() - start,
      aborted: error?.name === 'AbortError',
    })
    throw error
  } finally {
    clearTimeout(timer)
  }
}

export const resolveIpLocationLabel = async () => {
  try {
    debugLog('resolve:start')
    const data = await fetchWithTimeout(GEO_API_URL)
    const ip = data?.ip || ''

    if (isPrivateIpv4(ip)) {
      debugLog('resolve:private-ip', { ip })
      return '本地网络'
    }

    const candidates = [data?.region, data?.city, data?.country_name]
      .filter(Boolean)
      .map((item) => String(item).trim())

    debugLog('resolve:candidates', { candidates, ip })

    if (candidates.length === 0) {
      debugLog('resolve:result', { label: '未知', reason: 'empty-candidates' })
      return '未知'
    }

    const label = candidates.join(' / ')
    debugLog('resolve:result', { label })
    return label
  } catch (error) {
    debugLog('resolve:fallback-unknown', {
      name: error?.name,
      message: error?.message,
    })
    return '未知'
  }
}

