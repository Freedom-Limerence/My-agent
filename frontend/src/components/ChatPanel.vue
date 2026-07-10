<script setup lang="ts">
import { ref, computed, nextTick, watch, onMounted, onUnmounted } from 'vue'
import { RouterLink } from 'vue-router'
import { marked } from 'marked'

interface Msg { role: 'user' | 'assistant'; content: string }

const props = withDefaults(defineProps<{
  title: string
  subtitle?: string
  placeholder?: string
  testId: string
}>(), {
  placeholder: '说说你的烦恼…',
})

const messages = ref<Msg[]>([])
const input = ref('')
const sending = ref(false)
const error = ref('')
const loginRequired = ref(false)
const loginRequiredMsg = ref('')
let abortCtl: AbortController | null = null
const messagesEl = ref<HTMLElement | null>(null)

function onRequireLogin(e: Event) {
  loginRequired.value = true
  loginRequiredMsg.value = (e as CustomEvent).detail || '您已用完免费体验次数，请登录后继续使用'
}

onMounted(() => {
  window.addEventListener('guest:requireLogin', onRequireLogin)
})
onUnmounted(() => {
  window.removeEventListener('guest:requireLogin', onRequireLogin)
})

const reply = computed(() => messages.value.filter((m) => m.role === 'assistant').slice(-1)[0]?.content ?? '')

// 预处理 AI 原始输出，让 Markdown 解析器能拿到结构化文本
// 解决：① 中文长文没有 \n\n；② **...** 里夹中文引号导致 marked 解析失败；
// ③ 1. 2. 3. 列表缺少换行；④ 中文章节标题没换行
function preprocess(raw: string): string {
  if (!raw) return ''
  let s = raw

  // 1) 修复 **...** 内部的中文/英文引号
  s = s.replace(/\*\*([^*]+?)\*\*/g, (_m, inner) => {
    const cleaned = inner
      .replace(/["""]/g, '')
      .replace(/[''']/g, '')
      .replace(/["']/g, '')
      .trim()
    return `**${cleaned}**`
  })

  // 1.5) 清理不平衡的 ** 标记 —— AI 经常只写一个 **
  //    模式 A：xxx** → 把 ** 当作加粗结束符（前面若不是空白/标点，前面也补上 **）
  //    模式 B：**： → 去掉 **（让前面的"标题"被识别为标题）
  s = s.replace(/\*\*\s*([：:])/g, '$1')                   // **： → ：
  s = s.replace(/([一-鿿])\*\*(\s|$)/g, '$1$2')            // 汉字** → 汉字（去掉 **）
  s = s.replace(/^\*\*\s*/gm, '')                          // 行首的 ** → 删除
  s = s.replace(/\s*\*\*$/gm, '')                           // 行尾的 ** → 删除

  // 2) 把 "1. xxx 2. xxx 3. xxx" 这种粘在一起的有序列表拆成多行
  s = s.replace(/(\S)\s+(\d{1,2}[.、)]\s*)/g, '$1\n$2')
  s = s.replace(/(\S)\s+([•·\-—]\s{1,3}[^\s])/g, '$1\n$2')

  // 3) 中文章节标题：第X章 / 步骤X / 【XXX】 等后面强制换行
  s = s.replace(/(【[^】]+】)(\S)/g, '$1\n$2')
  s = s.replace(/(第[一二三四五六七八九十百\d]+[章节部分] [^。\n]{0,40})([，。\s])/g, '$1\n$2')
  s = s.replace(/(步骤\s*\d+[：:.\s][^。\n]{0,40})([，。\s])/g, '$1\n$2')

  // 4) **核心：把"标题：描述"切到独立行** —— 必须在按句号切分之前
  //    模式 A：**xxx**：yyy → 切出标题行 + 描述行
  //    模式 B：**xxx**：    （标题在行末）→ 切出标题行
  //    模式 C：xxx：yyy     （无加粗的中文标题）→ 切出标题行（仅在有 ** 的情况下）
  //    模式 D：**xxx**     （独立加粗短行）→ 切出标题行
  {
    // 模式 A
    s = s.replace(/(\*\*[^*]{2,60}\*\*)\s*([：:])\s*/g, '\n$1$2\n')
    // 模式 C：无加粗，但有 "xx：yy" 形式的标题（3-25 字 + 冒号），且不在句末标点之后
    s = s.replace(
      /([一-鿿A-Za-z0-9 ·•·—\-（）()]{2,30}[：:])\s*(?=[一-鿿A-Za-z])/g,
      '\n$1\n',
    )
  }

  // 5) 把超长无换行段落按中英文句号切分
  s = s.split('\n').map((line) => {
    if (line.length < 90 || /^\d{1,2}[.、)]\s/.test(line.trim())) return line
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

  // 6) 双空格 → 换行（AI 经常用 "  " 隔开并列项）
  s = s.replace(/(?<![。：])\s{2,}(?=[一-鿿])/g, '\n\n')

  // 7) "优势：" "Tips：" 这类小标题前换行
  s = s.replace(/([。，！？])\s*((?:优势|缺点|推荐|建议|Tips?|小贴士|注意)[：:])/g, '$1\n\n$2')

  // 8) **加序号 + 转为列表项**
  //    凡是看起来像"标题段"的行（有 ** 包裹的、或短文本 + 冒号结尾的），都加 "1. " 前缀
  //    已经写过序号的（AI 主动写了 "1. xxx"）保持原样
  //    短标题行（如 "xxx："）会自动加 ** 加粗，让前端能视觉强调
  {
    let counter = 0
    const lines = s.split('\n')
    const out: string[] = []
    for (let i = 0; i < lines.length; i++) {
      const line = lines[i]
      const t = line.trim()
      if (!t) { out.push(line); continue }

      // 已经有序号（AI 主动写的）→ 替换为递增序号
      if (/^\d{1,2}[.、)]\s/.test(t)) {
        counter++
        out.push(t.replace(/^\d{1,2}[.、)]\s+/, `${counter}. `))
        continue
      }

      // 标题段：包含 **...** 且短（≤ 80 字）
      if (/\*\*[^*]{2,60}\*\*/.test(t) && t.length <= 80) {
        counter++
        out.push(`${counter}. ${t}`)
        continue
      }

      // 标题段：短行（3-30 字）+ 中文冒号结尾（且没被加粗）
      if (t.length <= 30 && /[：:]\s*$/.test(t) && !/[。！？]/.test(t)) {
        counter++
        // 拆出标题和冒号
        const m = t.match(/^([一-鿿A-Za-z0-9 ·•·—\-（）()]+)([：:]\s*)$/)
        if (m) {
          out.push(`${counter}. **${m[1].trim()}**${m[2]}`)
        } else {
          out.push(`${counter}. ${t}`)
        }
        continue
      }

      out.push(line)
    }
    s = out.join('\n')
  }

  // 9) 列表项之间的空行去掉，marked 才能渲染成连续的 <ol>
  {
    const arr = s.split('\n')
    const out: string[] = []
    for (let i = 0; i < arr.length; i++) {
      const cur = arr[i].trim()
      const prev = out.length ? out[out.length - 1].trim() : ''
      const isListItem = /^\d{1,2}[.、)]\s/.test(cur)
      const isPrevListItem = /^\d{1,2}[.、)]\s/.test(prev)
      if (cur === '' && isPrevListItem) continue
      out.push(arr[i])
    }
    s = out.join('\n')
  }

  // 10) 收尾：去掉 3+ 连续空行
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

    <!-- 游客次数用完 → 登录提示 -->
    <div v-if="loginRequired" class="login-prompt">
      <div class="login-prompt-card">
        <p class="login-prompt-title">体验次数已用完</p>
        <p class="login-prompt-desc">{{ loginRequiredMsg }}</p>
        <div class="login-prompt-actions">
          <RouterLink to="/login" class="login-prompt-btn primary">登 录</RouterLink>
          <RouterLink to="/register" class="login-prompt-btn">注 册</RouterLink>
        </div>
      </div>
    </div>

    <form v-else class="composer" @submit.prevent="send">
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
/* 当 strong 出现在 ol/ul/独立段落里时，作为"小节标题" + 编号徽章 */
.markdown :deep(li > strong),
.markdown :deep(p > strong:first-child) {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-style: normal;
  font-weight: 600;
  color: var(--fg);
  background: none;
  padding: 0;
  font-size: 16px;
}
/* 编号徽章：用 CSS counter 自动累加，只在有序列表项的 strong 上显示 */
.markdown :deep(ol) { counter-reset: section; }
.markdown :deep(ol > li) { counter-increment: section; position: relative; }
.markdown :deep(ol > li::before) {
  content: counter(section, decimal-leading-zero);
  position: absolute;
  left: 0;
  top: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 24px;
  color: var(--bg);
  background: var(--accent);
  font-size: 11px;
  font-family: var(--font-mono);
  font-weight: 600;
  letter-spacing: 0.05em;
  border-radius: 3px;
  box-shadow: 0 1px 0 rgba(255, 107, 74, 0.3);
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

/* ── 登录提示 ── */
.login-prompt {
  margin-top: 16px;
}
.login-prompt-card {
  background: var(--bg-elev);
  border: 1px solid var(--border);
  border-radius: var(--radius);
  padding: 28px 32px;
  text-align: center;
}
.login-prompt-title {
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 500;
  color: var(--fg);
  margin: 0 0 8px;
  letter-spacing: -0.01em;
}
.login-prompt-desc {
  font-size: 13px;
  color: var(--fg-muted);
  margin: 0 0 24px;
  line-height: 1.5;
}
.login-prompt-actions {
  display: flex;
  gap: 12px;
  justify-content: center;
}
.login-prompt-btn {
  display: inline-flex;
  align-items: center;
  padding: 10px 28px;
  border-radius: var(--radius);
  font-size: 13px;
  font-weight: 500;
  text-decoration: none;
  letter-spacing: 0.04em;
  border: 1px solid var(--border);
  color: var(--fg-muted);
  transition: background 0.2s, color 0.2s, border-color 0.2s;
}
.login-prompt-btn:hover {
  color: var(--fg);
  border-color: var(--fg-dim);
  background: var(--bg-soft);
}
.login-prompt-btn.primary {
  background: var(--accent);
  color: #fff;
  border-color: var(--accent);
}
.login-prompt-btn.primary:hover {
  opacity: 0.9;
}

@media (max-width: 700px) {
  .chat { height: calc(100vh - 220px); }
  .msg.assistant .content { font-size: 16px; }
}
</style>
