import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 180000,
  headers: { 'Content-Type': 'application/json' },
})

api.interceptors.response.use(
  (response) => response.data,
  (error) => {
    console.error('[API Error]', error?.response?.status, error?.config?.url, error?.message)
    return Promise.reject(error)
  },
)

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
    const res = await fetch(`/api/ai/love_app/chat/sse/emitter?message=${encodeURIComponent(message)}&chatId=${encodeURIComponent(chatId)}`, {
      signal,
    })
    if (!res.ok || !res.body) throw new Error(`SSE 请求失败：HTTP ${res.status}`)
    const reader = res.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      // SSE 事件以 \n\n 分隔，单条消息可能多行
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
    const res = await fetch(`/api/ai/manus/chat?message=${encodeURIComponent(message)}`, { signal })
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
