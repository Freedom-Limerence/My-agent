<script setup lang="ts">
import { ref, computed, nextTick, watch } from 'vue'
import { marked } from 'marked'

interface Msg { role: 'user' | 'assistant'; content: string }

const props = defineProps<{
  title: string
  subtitle?: string
  placeholder: string
  testId: string
}>()

const messages = ref<Msg[]>([])
const input = ref('')
const sending = ref(false)
const error = ref('')
let abortCtl: AbortController | null = null
const messagesEl = ref<HTMLElement | null>(null)

const reply = computed(() => messages.value.filter((m) => m.role === 'assistant').slice(-1)[0]?.content ?? '')

// 预处理 AI 原始输出，让 Markdown 解析器能拿到结构化文本
// 解决：① 中文长文没有 \n\n；② **...** 里夹中文引号导致 marked 解析失败；
// ③ 1. 2. 3. 列表缺少换行；④ 中文章节标题没换行
function preprocess(raw: string): string {
  if (!raw) return ''
  let s = raw

  // 0) **第一步先把"标题"模式标记好**，否则下面的引号清理会把 ** 吞掉
  //    检测：**xxx**  /  **xxx：**  /  **xxx**xxx  /  短行 + 顿号、冒号  /  数字标号
  //    把行首/换行后的"标题候选"前置一个占位符 "###SEC###"，后续替换为有序列表序号
  s = s.replace(/(^|\n)(#{1,6}\s+[^\n]+)/g, '$1###SEC### $2')           // Markdown 标题
  s = s.replace(/(^|\n)(\*\*[^*]{2,80}\*\*)/g, '$1###SEC### $2')        // **任意**
  // 短文本 + 冒号（中文 2-30 字 + ：或:），且不在句末标点后
  s = s.replace(/(^|\n)([一-鿿A-Za-z0-9 ·•·—\-]{3,30}[：:])(?=\s|$)/g, '$1###SEC###$2')
  // 数字标号 "1." "2." "1、" "1)" —— AI 已经写了序号，避免重复编号
  s = s.replace(/(^|\n)(\d{1,2}[.、)]\s+)/g, '$1###NUM###$2')

  // 1) 修复 **...** 内部的中文/英文引号
  s = s.replace(/\*\*([^*]+?)\*\*/g, (_m, inner) => {
    const cleaned = inner
      .replace(/["""]/g, '')
      .replace(/[''']/g, '')
      .replace(/["']/g, '')
      .trim()
    return `**${cleaned}**`
  })

  // 2) 把 "1. xxx 2. xxx 3. xxx" 这种粘在一起的有序列表拆成多行
  s = s.replace(/(\S)\s+(\d{1,2}[.、)]\s*)/g, '$1\n$2')
  s = s.replace(/(\S)\s+([•·\-—]\s{1,3}[^\s])/g, '$1\n$2')

  // 3) 中文章节标题：第X章 / 步骤X / 【XXX】 等后面强制换行
  s = s.replace(/(【[^】]+】)(\S)/g, '$1\n$2')
  s = s.replace(/(第[一二三四五六七八九十百\d]+[章节部分] [^。\n]{0,40})([，。\s])/g, '$1\n$2')
  s = s.replace(/(步骤\s*\d+[：:.\s][^。\n]{0,40})([，。\s])/g, '$1\n$2')

  // 4) 把超长无换行段落按中英文句号切分
  s = s.split('\n').map((line) => {
    // 跳过列表项、标题、占位行
    if (line.length < 90 || /^###(SEC|NUM)###/.test(line.trim()) || /^\d{1,2}[.、)]\s/.test(line.trim())) return line
    const chunks: string[] = []
    let buf = ''
    for (const ch of line) {
      buf += ch
      if (/[。！？.!?]/.test(ch) && buf.length >= 30) {
        chunks.push(buf.trim())
        buf = ''
      }
      else if (/[；;]/.test(ch) && buf.length >= 60) {
        chunks.push(buf.trim())
        buf = ''
      }
    }
    if (buf.trim()) chunks.push(buf.trim())
    return chunks.join('\n\n')
  }).join('\n')

  // 5) 双空格 → 换行（AI 经常用 "  " 隔开并列项）
  s = s.replace(/(?<![。：])\s{2,}(?=[一-鿿])/g, '\n\n')

  // 6) "优势：" "Tips：" 这类小标题前换行
  s = s.replace(/([。，！？])\s*((?:优势|缺点|推荐|建议|Tips?|小贴士|注意)[：:])/g, '$1\n\n$2')

  // 6.5) **兜底**：把"短独立行 + 描述段"识别为列表项
  //    模式：一行 4-25 字，紧跟空行，再跟一段长描述 → 视为 1. 短行
  //    （处理 AI 写 "十里河生态公园\n\n 沿河步道..." 这种无 ** 标题的情况）
  s = s.split('\n').map((line, idx, arr) => {
    const t = line.trim()
    const next = arr[idx + 1]?.trim() ?? ''
    const nextNext = arr[idx + 2]?.trim() ?? ''
    // 当前是空行 / 已被占位 / 是列表项 → 跳过
    if (!t) return line
    if (/^###(SEC|NUM)###/.test(t)) return line
    if (/^\d{1,2}[.、)]\s/.test(t)) return line
    // 长度 3-25 字（短标题），下一行是空行，再下一行是 ≥ 20 字的描述
    if (
      t.length >= 3 && t.length <= 25 &&
      next === '' && nextNext.length >= 20 &&
      !/[。！？]/.test(t) &&     // 短行里不应有句末标点（标题不是句子）
      !/^[\d.、)\-*]/.test(t)     // 不以列表符开头
    ) {
      return `###SEC###${t}`
    }
    return line
  }).join('\n')

  // 7) 把"标题占位符"还原为有序列表序号
  //    - ###SEC### → 1. / 2. / 3. ...（**序号自动递增**）
  //    - ###NUM### → 保留 AI 写的 1./2.，并把后续的 1./2. 改为 1./2.（已是序号）
  let counter = 0
  s = s.split('\n').map((line) => {
    const t = line.trim()
    if (/^###SEC###/.test(t)) {
      counter++
      // 把 "###SEC### **xxx** 描述" 变成 "1. **xxx** 描述"（去掉 ###SEC### 前缀）
      return t.replace(/^###SEC###\s*/, `${counter}. `)
    }
    if (/^###NUM###/.test(t)) {
      counter++
      // AI 已经写了 1. xxx，去掉占位符但保持原序号
      return t.replace(/^###NUM###\s*/, '')
    }
    return line
  }).join('\n')

  // 8) 把标题之间的空行去掉，marked 才能渲染成连续的 <ol>
  //    一个标题行：上一行也是标题 / 上一行是空行但上一个非空是标题 → 它们是连续列表项
  {
    const arr = s.split('\n')
    const out: string[] = []
    for (let i = 0; i < arr.length; i++) {
      const cur = arr[i].trim()
      const prev = out.length ? out[out.length - 1].trim() : ''
      const isListItem = /^\d{1,2}[.、)]\s/.test(cur)
      const isPrevListItem = /^\d{1,2}[.、)]\s/.test(prev)
      // 标题项之间 / 标题项后的空行 → 去掉
      if (cur === '' && (isPrevListItem || (out.length && /^###SEC###\s*\d/.test(prev)))) {
        // 当前项是空行，且上一个是列表项 → 跳过空行
        continue
      }
      out.push(arr[i])
    }
    s = out.join('\n')
  }

  // 9) 收尾：去掉 3+ 连续空行
  s = s.replace(/\n{3,}/g, '\n\n')

  return s.trim()
}

// 渲染 AI 消息为 Markdown HTML；用户消息保持纯文本（防止 XSS 与误格式化）
function renderAssistant(content: string): string {
  if (!content) return ''
  const prepared = preprocess(content)
  return marked.parse(prepared, { async: false, gfm: true, breaks: true }) as string
}

const emit = defineEmits<{
  (e: 'send', message: string, onChunk: (chunk: string) => void, signal: AbortSignal): Promise<void>
}>()

async function send() {
  const text = input.value.trim()
  if (!text || sending.value) return
  messages.value.push({ role: 'user', content: text })
  input.value = ''
  sending.value = true
  error.value = ''
  messages.value.push({ role: 'assistant', content: '' })
  const assistantIdx = messages.value.length - 1
  abortCtl = new AbortController()
  try {
    await emit('send', text, (chunk) => {
      messages.value[assistantIdx].content += chunk
    }, abortCtl.signal)
  } catch (e: any) {
    if (e?.name !== 'AbortError') error.value = e?.message ?? '请求失败'
  } finally {
    sending.value = false
    abortCtl = null
  }
}

function stop() { abortCtl?.abort() }
function clear() { messages.value = []; error.value = '' }

watch(messages, async () => {
  await nextTick()
  if (messagesEl.value) messagesEl.value.scrollTop = messagesEl.value.scrollHeight
}, { deep: true })
</script>

<template>
  <div class="chat">
    <header class="head fade-up">
      <div class="head-meta eyebrow">{{ testId }} · live channel</div>
      <h1 class="serif display">{{ title }}</h1>
      <p v-if="subtitle" class="sub">{{ subtitle }}</p>
    </header>

    <div class="thread" ref="messagesEl" data-testid="messages">
      <div v-if="messages.length === 0" class="empty">
        <span class="empty-mark">·</span>
        <span class="empty-text">Send a message to begin.</span>
      </div>

      <article
        v-for="(m, i) in messages"
        :key="i"
        class="msg"
        :class="m.role"
        :data-testid="m.role === 'assistant' ? 'reply' : undefined"
      >
        <div class="meta mono">
          {{ m.role === 'user' ? 'YOU' : 'AGENT' }}
          <span class="dot">·</span>
          <span class="time">{{ String(i + 1).padStart(2, '0') }}</span>
        </div>
        <!-- 用户消息：纯文本（防 XSS 与误格式化） -->
        <div v-if="m.role === 'user'" class="content">{{ m.content }}</div>
        <!-- AI 消息：Markdown 渲染 -->
        <div
          v-else
          class="content markdown"
          v-html="renderAssistant(m.content) || (sending && i === messages.length - 1 ? '<span class=&quot;caret&quot;>…</span>' : '')"
        />
      </article>
    </div>

    <div v-if="error" class="error mono">⚠ {{ error }}</div>

    <form class="composer" @submit.prevent="send">
      <textarea
        v-model="input"
        :placeholder="placeholder"
        :disabled="sending"
        rows="2"
        @keydown.enter.exact.prevent="send"
      />
      <div class="actions">
        <button v-if="messages.length" type="button" class="link" @click="clear">clear</button>
        <button v-if="sending" type="button" class="link" @click="stop">stop</button>
        <button type="submit" class="send" :disabled="sending || !input.trim()">
          <span>Send</span>
          <span class="mono">↵</span>
        </button>
      </div>
    </form>
  </div>
</template>

<style scoped>
.chat {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 180px);
  min-height: 560px;
}

/* ── Head ── */
.head { margin-bottom: 24px; }
.head-meta { color: var(--accent); margin-bottom: 12px; }
.display {
  font-size: clamp(32px, 4.5vw, 48px);
  font-weight: 400;
  letter-spacing: -0.02em;
  line-height: 1.1;
  margin-bottom: 8px;
}
.sub {
  color: var(--fg-muted);
  font-size: 15px;
  max-width: 60ch;
}

/* ── Thread ── */
.thread {
  flex: 1;
  overflow-y: auto;
  padding: 24px 0;
  display: flex;
  flex-direction: column;
  gap: 28px;
  border-top: 1px solid var(--hairline);
  border-bottom: 1px solid var(--hairline);
}
.empty {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 32px 0;
  color: var(--fg-dim);
}
.empty-mark {
  font-family: var(--font-display);
  font-size: 32px;
  color: var(--accent);
}
.empty-text { font-family: var(--font-display); font-style: italic; font-size: 20px; }

.msg { max-width: 78ch; }
.msg .meta {
  font-size: 10px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--fg-dim);
  margin-bottom: 8px;
  display: flex;
  align-items: center;
  gap: 6px;
}
.msg.user .meta { color: var(--fg-muted); }
.msg.user {
  align-self: flex-end;
  text-align: right;
}
.msg .content {
  font-size: 15px;
  line-height: 1.65;
  white-space: pre-wrap;
  word-break: break-word;
  color: var(--fg);
}
.msg.assistant .content {
  font-family: var(--font-display);
  font-size: 17px;
  line-height: 1.6;
  letter-spacing: -0.005em;
}

/* Markdown 渲染样式 */
.markdown :deep(p) {
  margin: 0 0 16px 0;
  line-height: 1.7;
}
.markdown :deep(p:last-child) { margin-bottom: 0; }
.markdown :deep(p + p) { margin-top: 4px; }

.markdown :deep(strong) {
  font-weight: 600;
  color: var(--fg);
  font-style: italic;
  background: linear-gradient(transparent 60%, var(--accent-faint) 60%);
  padding: 0 2px;
}
.markdown :deep(em) { color: var(--accent-soft); font-style: italic; }

.markdown :deep(h1),
.markdown :deep(h2),
.markdown :deep(h3),
.markdown :deep(h4) {
  font-family: var(--font-display);
  font-weight: 500;
  letter-spacing: -0.01em;
  color: var(--fg);
  margin: 28px 0 12px 0;
  line-height: 1.25;
  padding-bottom: 6px;
  border-bottom: 1px solid var(--hairline);
}
.markdown :deep(h2:first-child),
.markdown :deep(h3:first-child) { margin-top: 4px; }
.markdown :deep(h1) { font-size: 26px; }
.markdown :deep(h2) {
  font-size: 21px;
  color: var(--accent);
  border-bottom: none;
  margin-top: 32px;
  display: flex;
  align-items: baseline;
  gap: 10px;
}
.markdown :deep(h2)::before {
  content: '§';
  color: var(--accent);
  font-style: italic;
  font-size: 22px;
}
.markdown :deep(h3) {
  font-size: 18px;
  color: var(--fg);
  border-bottom: none;
  margin-top: 24px;
}
.markdown :deep(h4) { font-size: 16px; }

.markdown :deep(ul),
.markdown :deep(ol) {
  margin: 8px 0 20px 0;
  padding-left: 0;
  list-style: none;
  counter-reset: md-counter;
}
.markdown :deep(ol) { counter-reset: ol-counter; }
.markdown :deep(ul li),
.markdown :deep(ol li) {
  position: relative;
  padding: 10px 0 10px 48px;
  margin-bottom: 8px;
  line-height: 1.65;
  border-bottom: 1px dashed var(--hairline);
}
.markdown :deep(ul li:last-child),
.markdown :deep(ol li:last-child) { border-bottom: 0; }
.markdown :deep(ul li)::before {
  content: '→';
  position: absolute;
  left: 8px;
  top: 12px;
  color: var(--accent);
  font-size: 14px;
  font-family: var(--font-mono);
}
.markdown :deep(ol li) { counter-increment: ol-counter; }
.markdown :deep(ol li)::before {
  content: counter(ol-counter, decimal-leading-zero);
  position: absolute;
  left: 0;
  top: 10px;
  width: 36px;
  height: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--bg);
  background: var(--accent);
  font-size: 11px;
  font-family: var(--font-mono);
  letter-spacing: 0.05em;
  font-weight: 600;
  border-radius: 3px;
  box-shadow: 0 1px 0 rgba(255, 107, 74, 0.3);
}

.markdown :deep(blockquote) {
  border-left: 2px solid var(--accent);
  margin: 18px 0;
  padding: 10px 0 10px 18px;
  color: var(--fg-muted);
  font-style: italic;
  background: linear-gradient(to right, var(--accent-faint), transparent 40%);
  border-radius: 0 4px 4px 0;
}

.markdown :deep(code) {
  font-family: var(--font-mono);
  font-size: 0.88em;
  background: var(--bg-soft);
  border: 1px solid var(--border);
  padding: 1px 6px;
  border-radius: 3px;
  color: var(--accent-soft);
}
.markdown :deep(pre) {
  background: var(--bg-elev);
  border: 1px solid var(--border);
  border-left: 2px solid var(--accent);
  border-radius: 4px;
  padding: 14px 16px;
  overflow-x: auto;
  margin: 16px 0;
}
.markdown :deep(pre code) {
  background: none;
  border: 0;
  padding: 0;
  color: var(--fg);
  font-size: 13px;
  line-height: 1.5;
}

.markdown :deep(hr) {
  border: 0;
  height: 1px;
  background: var(--hairline);
  margin: 24px 0;
  position: relative;
}
.markdown :deep(hr)::after {
  content: '· · ·';
  position: absolute;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
  background: var(--bg);
  padding: 0 12px;
  color: var(--accent);
  font-size: 12px;
  letter-spacing: 6px;
}

.markdown :deep(a) {
  color: var(--accent);
  border-bottom: 1px solid var(--accent-faint);
  transition: border-color 0.2s;
}
.markdown :deep(a:hover) { border-bottom-color: var(--accent); }

.markdown :deep(.caret) {
  display: inline-block;
  color: var(--accent);
  animation: blink 1s steps(1) infinite;
}

/* ── Error ── */
.error {
  color: var(--danger);
  font-size: 12px;
  padding: 8px 0;
}

/* ── Composer ── */
.composer {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.composer textarea {
  width: 100%;
  background: var(--bg-elev);
  border: 1px solid var(--border);
  border-radius: var(--radius);
  padding: 14px 16px;
  font-size: 15px;
  color: var(--fg);
  resize: vertical;
  outline: none;
  transition: border-color 0.2s;
}
.composer textarea::placeholder { color: var(--fg-dim); }
.composer textarea:focus { border-color: var(--accent); }
.composer .actions { display: flex; align-items: center; gap: 16px; justify-content: flex-end; }
.link {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--fg-muted);
  text-transform: lowercase;
  letter-spacing: 0.05em;
  transition: color 0.2s;
  padding: 0;
}
.link:hover { color: var(--accent); }

.send {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  background: var(--fg);
  color: var(--bg);
  padding: 10px 18px;
  border-radius: var(--radius);
  font-size: 13px;
  font-weight: 500;
  letter-spacing: 0.01em;
  transition: background 0.2s, color 0.2s;
}
.send .mono { font-size: 14px; transition: transform 0.2s; }
.send:hover:not(:disabled) { background: var(--accent); }
.send:hover:not(:disabled) .mono { transform: translateX(2px); }
.send:disabled { opacity: 0.4; cursor: not-allowed; }

@media (max-width: 700px) {
  .chat { height: calc(100vh - 220px); }
  .msg.assistant .content { font-size: 16px; }
}
</style>
