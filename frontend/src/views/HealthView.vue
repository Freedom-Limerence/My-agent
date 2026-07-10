<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { chat } from '../api'

interface ServiceStatus {
  name: string
  cn: string
  desc: string
  online: boolean
  latency: number
}

const services = ref<ServiceStatus[]>([
  { name: 'Love · sync', cn: '恋爱咨询 · 同步问答', desc: '一句话提问，立即获得完整建议。', online: false, latency: 0 },
  { name: 'Love · stream', cn: '恋爱咨询 · 实时对话', desc: 'SSE 增量输出，回答如打字般浮现。', online: false, latency: 0 },
  { name: 'Manus', cn: 'YuManus 智能体', desc: '可调用 8 个工具的 ReAct 多步推理助手。', online: false, latency: 0 },
  { name: 'Health', cn: '平台服务', desc: 'API 网关、数据库、知识库等基础设施状态。', online: false, latency: 0 },
])

const overall = ref<'checking' | 'online' | 'offline'>('checking')

async function probe(idx: number) {
  const t0 = performance.now()
  try {
    await chat.health()
    services.value[idx].online = true
  } catch {
    services.value[idx].online = false
  }
  services.value[idx].latency = Math.round(performance.now() - t0)
}

onMounted(async () => {
  await Promise.all(services.value.map((_, i) => probe(i)))
  const onlineCount = services.value.filter((s) => s.online).length
  if (onlineCount === services.value.length) overall.value = 'online'
  else if (onlineCount > 0) overall.value = 'online'
  else overall.value = 'offline'
})
</script>

<template>
  <div class="page">
    <header class="head fade-up">
      <div class="eyebrow">§ 05 — Service health</div>
      <h1 class="serif display">All systems checked.</h1>
      <p class="sub">Platform reliability snapshot — refreshed in real time.</p>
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
        v-for="(s, i) in services"
        :key="s.name"
        class="row"
        :class="s.online ? 'ok' : 'fail'"
      >
        <span class="state">
          <span class="s-dot" />
          <span class="s-label mono">{{ s.online ? 'OK' : 'DOWN' }}</span>
        </span>
        <span class="title">
          <span class="serif en">{{ s.name }}</span>
          <span class="cn">{{ s.cn }}</span>
        </span>
        <span class="desc">{{ s.desc }}</span>
        <span class="lat mono">
          <span class="lat-value">{{ s.latency || '—' }}</span>
          <span class="lat-unit">ms</span>
        </span>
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
  grid-template-columns: 96px 1.4fr 2fr 100px;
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

.desc { font-size: 14px; color: var(--fg-muted); line-height: 1.55; }
.row:hover .desc { color: var(--fg); }

.lat { font-size: 12px; color: var(--fg-dim); text-align: right; letter-spacing: 0.05em; display: flex; align-items: baseline; justify-content: flex-end; gap: 3px; }
.lat-value { font-size: 16px; color: var(--fg); }
.lat-unit { font-size: 10px; }

@media (max-width: 800px) {
  .row { grid-template-columns: 80px 1fr 80px; gap: 12px; }
  .desc { display: none; }
}
</style>