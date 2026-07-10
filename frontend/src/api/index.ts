import axios from 'axios'

// 游客 ID：未登录时用于追踪体验次数
function getGuestId(): string {
  let id = localStorage.getItem('guestId')
  if (!id) {
    id = crypto.randomUUID?.() ?? Math.random().toString(36).slice(2) + Date.now().toString(36)
    localStorage.setItem('guestId', id)
  }
  return id
}

const api = axios.create({
  baseURL: '/api',
  timeout: 180000,
  headers: { 'Content-Type': 'application/json' },
})

// 请求拦截器：自动附加 token + 游客 ID
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  } else {
    config.headers['X-Guest-Id'] = getGuestId()
  }
  return config
})

api.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const status = error?.response?.status
    const data = error?.response?.data

    // 游客次数用完 → 通知前端显示登录提示
    if (status === 403 && data?.requireLogin) {
      window.dispatchEvent(new CustomEvent('guest:requireLogin', { detail: data.message }))
      return Promise.reject(error)
    }

    if (status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('username')
      if (window.location.pathname !== '/login' && window.location.pathname !== '/register') {
        window.location.href = '/login'
      }
    }
    console.error('[API Error]', status, error?.config?.url, error?.message)
    return Promise.reject(error)
  },
)

export const auth = {
  register(username: string, password: string): Promise<{ username: string; token: string }> {
    return api.post('/user/register', { username, password })
  },
  login(username: string, password: string): Promise<{ username: string; token: string }> {
    return api.post('/user/login', { username, password })
  },
}

export const chat = {
  /** 恋爱大师同步对话：返回完整字符串 */
  loveSync(message: string, chatId: string): Promise<string> {
    return api.get('/ai/love_app/chat/sync', { params: { message, chatId } })
  },
  /** 恋爱大师流式（SSE Emitter）：通过 fetch+ReadableStream 消费 */
  async loveSse(
    message: string,
    chatId: string,
    onChunk: (text: string) => void,
    signal?: AbortSignal,
  ): Promise<void> {
    const headers: Record<string, string> = {}
    const token = localStorage.getItem('token')
    if (token) {
      headers['Authorization'] = `Bearer ${token}`
    } else {
      headers['X-Guest-Id'] = getGuestId()
    }
    const res = await fetch(`/api/ai/love_app/chat/sse/emitter?message=${encodeURIComponent(message)}&chatId=${encodeURIComponent(chatId)}`, {
      signal,
      headers,
    })
    if (res.status === 403) {
      const data = await res.json().catch(() => ({}))
      if (data.requireLogin) {
        window.dispatchEvent(new CustomEvent('guest:requireLogin', { detail: data.message }))
      }
      throw new Error(data.message || '请登录后使用')
    }
    if (!res.ok || !res.body) throw new Error(`SSE 请求失败：HTTP ${res.status}`)
    const reader = res.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      const parts = buffer.split('\n\n')
      buffer = parts.pop() ?? ''
      for (const part of parts) {
        const line = part.split('\n').find((l) => l.startsWith('data:'))
        if (line) onChunk(line.slice(5).trimStart())
      }
    }
  },
  /** Manus 智能体流式 */
  async manus(
    message: string,
    onChunk: (text: string) => void,
    signal?: AbortSignal,
  ): Promise<void> {
    const headers: Record<string, string> = {}
    const token = localStorage.getItem('token')
    if (token) {
      headers['Authorization'] = `Bearer ${token}`
    } else {
      headers['X-Guest-Id'] = getGuestId()
    }
    const res = await fetch(`/api/ai/manus/chat?message=${encodeURIComponent(message)}`, { signal, headers })
    if (res.status === 403) {
      const data = await res.json().catch(() => ({}))
      if (data.requireLogin) {
        window.dispatchEvent(new CustomEvent('guest:requireLogin', { detail: data.message }))
      }
      throw new Error(data.message || '请登录后使用')
    }
    if (!res.ok || !res.body) throw new Error(`Manus SSE 请求失败：HTTP ${res.status}`)
    const reader = res.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      const parts = buffer.split('\n\n')
      buffer = parts.pop() ?? ''
      for (const part of parts) {
        const line = part.split('\n').find((l) => l.startsWith('data:'))
        if (line) onChunk(line.slice(5).trimStart())
      }
    }
  },
  /** 健康检查 */
  health(): Promise<string> {
    return api.get('/health')
  },
}

export default api
