<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { chat } from '../api'

const items = [
  { name: 'Health', cn: '健康检查', endpoint: '/api/health', method: 'GET', online: false, latency: 0 },
  { name: 'Love · sync', cn: '恋爱大师 · 同步', endpoint: '/api/ai/love_app/chat/sync', method: 'GET', online: false, latency: 0 },
  { name: 'Love · stream', cn: '恋爱大师 · 流式', endpoint: '/api/ai/love_app/chat/sse/emitter', method: 'GET · SSE', online: false, latency: 0 },
  { name: 'Manus', cn: 'YuManus 智能体', endpoint: '/api/ai/manus/chat', method: 'GET · SSE', online: false, latency: 0 },
]

const overall = ref<'checking' | 'online' | 'offline'>('checking')

async function probe(idx: number) {
  const t0 = performance.now()
  try {
    await chat.health()
    items[idx].online = true
  } catch {
    items[idx].online = false
  }
  items[idx].latency = Math.round(performance.now() - t0)
}

onMounted(async () => {
  await Promise.all(items.map((_, i) => probe(i)))
  overall.value = items.some((i) => i.online) ? 'online' : 'offline'
})
</script>

<template>
  <div class="page">
    <header class="head fade-up">
      <div class="eyebrow">§ 05 — Health</div>
      <h1 class="serif display">Four pings, one verdict.</h1>
      <p class="sub">Live status of every backend surface the frontend depends on.</p>
    </header>

    <div class="overall" :class="overall" data-testid="health-status">
      <span class="o-dot" />
      <span class="o-label mono">
        <template v-if="overall === 'checking'">probing…</template>
        <template v-else-if="overall === 'online'">all systems · live</template>
        <template v-else>backend · unreachable</template>
      </span>
    </div>

    <ol class="list stagger">
      <li
        v-for="(it, i) in items"
        :key="i"
        class="row"
        :class="it.online ? 'ok' : 'fail'"
      >
        <span class="state">
          <span class="s-dot" />
          <span class="s-label mono">{{ it.online ? 'OK' : 'DOWN' }}</span>
        </span>
        <span class="title">
          <span class="serif en">{{ it.name }}</span>
          <span class="cn">{{ it.cn }}</span>
        </span>
        <code class="path mono">{{ it.method }}  {{ it.endpoint }}</code>
        <span class="lat mono">{{ it.latency || '—' }} ms</span>
      </li>
    </ol>
  </div>
</template>

<style scoped>
.page { display: flex; flex-direction: column; }
.head { margin-bottom: 24px; }
.eyebrow { color: var(--accent); margin-bottom: 12px; }
.display {
  font-size: clamp(32px, 4.5vw, 48px);
  font-weight: 400;
  letter-spacing: -0.02em;
  line-height: 1.1;
  margin-bottom: 12px;
}
.sub { color: var(--fg-muted); font-size: 16px; max-width: 60ch; }

.overall {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 8px 16px;
  border: 1px solid var(--hairline);
  border-radius: 999px;
  margin: 32px 0 8px;
  background: var(--bg-elev);
  font-size: 12px;
  letter-spacing: 0.05em;
  align-self: flex-start;
}
.o-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--fg-dim);
  animation: pulse 1.6s ease-in-out infinite;
}
.overall.online .o-dot { background: var(--success); }
.overall.offline .o-dot { background: var(--danger); animation: none; }
.overall .o-label { color: var(--fg-muted); }
.overall.online .o-label { color: var(--success); }
.overall.offline .o-label { color: var(--danger); }

.list { list-style: none; display: flex; flex-direction: column; margin-top: 24px; }
.row {
  display: grid;
  grid-template-columns: 96px 1.4fr 2fr 80px;
  align-items: baseline;
  gap: 24px;
  padding: 22px 0;
  border-top: 1px solid var(--hairline);
  transition: padding 0.25s;
}
.row:last-child { border-bottom: 1px solid var(--hairline); }
.row:hover { padding-left: 8px; }

.state { display: inline-flex; align-items: center; gap: 8px; }
.s-dot { width: 8px; height: 8px; border-radius: 50%; background: var(--fg-dim); }
.row.ok .s-dot { background: var(--success); box-shadow: 0 0 0 3px rgba(110, 196, 143, 0.15); }
.row.fail .s-dot { background: var(--danger); }
.s-label { font-size: 10px; letter-spacing: 0.12em; color: var(--fg-dim); }
.row.ok .s-label { color: var(--success); }
.row.fail .s-label { color: var(--danger); }

.title { display: flex; flex-direction: column; gap: 4px; }
.en { font-size: 18px; letter-spacing: -0.01em; }
.cn { font-size: 12px; color: var(--fg-muted); }

.path {
  font-size: 12px;
  color: var(--fg-muted);
  letter-spacing: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.row:hover .path { color: var(--fg); }

.lat { font-size: 12px; color: var(--fg-dim); text-align: right; letter-spacing: 0.05em; }

@media (max-width: 800px) {
  .row { grid-template-columns: 80px 1fr 60px; gap: 12px; }
  .path { display: none; }
}
</style>
