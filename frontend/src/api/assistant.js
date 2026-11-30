import request, { TOKEN_KEY } from './request'

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/$/, '')

export function askAssistant(payload) {
  return request.post('/assistant/chat', payload, { timeout: 45000 })
}

export function getAssistantHealth() {
  return request.get('/assistant/health')
}

export async function streamAssistant(payload, handlers = {}, signal) {
  const token = localStorage.getItem(TOKEN_KEY)
  const response = await fetch(`${API_BASE_URL}/assistant/chat/stream`, {
    method: 'POST',
    credentials: 'same-origin',
    signal,
    headers: {
      Accept: 'text/event-stream',
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {})
    },
    body: JSON.stringify(payload)
  })

  if (!response.ok) {
    const contentType = response.headers.get('content-type') || ''
    const body = contentType.includes('application/json')
      ? await response.json()
      : null
    throw new Error(body?.message || `智能助手请求失败（HTTP ${response.status}）`)
  }
  if (!response.body) {
    throw new Error('当前浏览器不支持流式响应')
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  let completed = false

  const dispatch = block => {
    if (!block.trim()) return
    let event = 'message'
    const dataLines = []
    for (const line of block.split('\n')) {
      if (line.startsWith('event:')) {
        event = line.slice(6).trim()
      } else if (line.startsWith('data:')) {
        dataLines.push(line.slice(5).trimStart())
      }
    }
    const rawData = dataLines.join('\n')
    const data = rawData ? JSON.parse(rawData) : null

    if (event === 'delta') {
      handlers.onDelta?.(data?.content || '')
    } else if (event === 'done') {
      completed = true
      handlers.onDone?.(data)
    } else if (event === 'error') {
      throw new Error(data?.message || '智能助手暂时不可用')
    }
  }

  try {
    while (true) {
      const { value, done } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      buffer = buffer.replace(/\r\n/g, '\n')
      let boundary = buffer.indexOf('\n\n')
      while (boundary >= 0) {
        dispatch(buffer.slice(0, boundary))
        buffer = buffer.slice(boundary + 2)
        boundary = buffer.indexOf('\n\n')
      }
    }

    buffer += decoder.decode()
    if (buffer.trim()) dispatch(buffer)
  } catch (error) {
    await reader.cancel().catch(() => {})
    throw error
  }
  if (!completed) {
    throw new Error('智能助手连接已中断，请重试')
  }
}
