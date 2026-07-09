<script setup lang="ts">
import { RouterLink } from 'vue-router'

const features = [
  { num: '01', title: 'Love · Sync', cn: '恋爱大师 · 同步', desc: '一句话提问，得到一次性完整回答。', to: '/chat/love/sync' },
  { num: '02', title: 'Love · Stream', cn: '恋爱大师 · 流式', desc: 'SSE 增量推送，回答像打字一样逐字出现。', to: '/chat/love/sse' },
  { num: '03', title: 'Manus', cn: 'YuManus 智能体', desc: 'ReAct 多步推理，可调用文件 / 终端 / PDF / 搜索工具。', to: '/chat/manus' },
  { num: '04', title: 'Tools', cn: '工具面板', desc: '查看智能体可调用的全部工具与说明。', to: '/tools' },
  { num: '05', title: 'Health', cn: '系统健康', desc: '实时 ping 后端 4 个核心接口的可用性。', to: '/health' },
]

const endpoints = [
  { m: 'GET', p: '/api/health', d: '健康检查' },
  { m: 'GET', p: '/api/ai/love_app/chat/sync', d: '恋爱大师 · 同步' },
  { m: 'GET', p: '/api/ai/love_app/chat/sse/emitter', d: '恋爱大师 · SSE' },
  { m: 'GET', p: '/api/ai/manus/chat', d: 'Manus 智能体 · SSE' },
]
</script>

<template>
  <div class="home">
    <!-- ── HERO ────────────────────────────── -->
    <section class="hero">
      <div class="hero-meta fade-up">
        <span class="eyebrow">Issue 01 · A working lab notebook</span>
      </div>

      <h1 class="display fade-up" style="animation-delay: 0.08s">
        <span class="serif italic">Build</span>, test, and ship
        <br />
        <span class="display-accent serif">intelligent agents.</span>
      </h1>

      <p class="lede fade-up" style="animation-delay: 0.16s">
        A minimal console for talking to Spring AI, DashScope, and a ReAct agent
        that can reach for real tools. No frameworks, no fuss — just latency,
        logs, and words.
      </p>

      <div class="cta-row fade-up" style="animation-delay: 0.24s">
        <RouterLink to="/chat/love/sse" class="btn primary">
          <span>Open chat</span>
          <span class="mono">→</span>
        </RouterLink>
        <RouterLink to="/chat/manus" class="btn ghost">
          <span>Try Manus</span>
          <span class="mono">↗</span>
        </RouterLink>
      </div>
    </section>

    <hr class="rule" />

    <!-- ── SECTIONS · 编号索引 ────────────── -->
    <section class="index-section">
      <header class="section-head">
        <span class="eyebrow">§ 01 — Surfaces</span>
        <h2 class="serif">Five ways in.</h2>
      </header>

      <ol class="index-list stagger">
        <li v-for="f in features" :key="f.num" class="index-row">
          <RouterLink :to="f.to" class="index-link">
            <span class="index-num mono">{{ f.num }}</span>
            <span class="index-title">
              <span class="serif index-en">{{ f.title }}</span>
              <span class="index-cn">{{ f.cn }}</span>
            </span>
            <span class="index-desc">{{ f.desc }}</span>
            <span class="index-arrow mono">→</span>
          </RouterLink>
        </li>
      </ol>
    </section>

    <hr class="rule" />

    <!-- ── API 接口 · 表格式 ────────────── -->
    <section class="api-section">
      <header class="section-head">
        <span class="eyebrow">§ 02 — Endpoints</span>
        <h2 class="serif">Backend, exposed.</h2>
      </header>

      <div class="api-table">
        <div class="api-head mono">
          <span>METHOD</span>
          <span>PATH</span>
          <span>WHAT</span>
        </div>
        <RouterLink
          v-for="(ep, i) in endpoints"
          :key="i"
          :to="ep.d.includes('健康') ? '/health' : ep.d.includes('Manus') ? '/chat/manus' : '/chat/love/sse'"
          class="api-row"
        >
          <span class="api-m mono">{{ ep.m }}</span>
          <code class="api-p mono">{{ ep.p }}</code>
          <span class="api-d">{{ ep.d }}</span>
        </RouterLink>
      </div>
    </section>

    <hr class="rule" />

    <!-- ── 快速开始 · 步骤式 ────────────── -->
    <section class="start-section">
      <header class="section-head">
        <span class="eyebrow">§ 03 — Quick start</span>
        <h2 class="serif">Three commands.</h2>
      </header>
      <ol class="steps">
        <li class="step">
          <span class="step-num mono">01</span>
          <div class="step-body">
            <div class="step-title">Boot the backend</div>
            <div class="step-sub">Spring Boot · port <code class="mono">8123</code> · base <code class="mono">/api</code></div>
          </div>
        </li>
        <li class="step">
          <span class="step-num mono">02</span>
          <div class="step-body">
            <div class="step-title">Boot the frontend</div>
            <div class="step-sub">
              <code class="mono">cd frontend && npm run dev</code>
            </div>
          </div>
        </li>
        <li class="step">
          <span class="step-num mono">03</span>
          <div class="step-body">
            <div class="step-title">Open the page</div>
            <div class="step-sub">
              <a href="http://localhost:5173" target="_blank" class="step-link mono">http://localhost:5173 →</a>
            </div>
          </div>
        </li>
      </ol>
    </section>
  </div>
</template>

<style scoped>
.home { display: flex; flex-direction: column; gap: 88px; }

/* ── HERO ── */
.hero { padding-top: 24px; }
.hero-meta { margin-bottom: 32px; }
.display {
  font-size: clamp(40px, 6vw, 76px);
  line-height: 1.05;
  letter-spacing: -0.025em;
  font-weight: 400;
  color: var(--fg);
  margin-bottom: 28px;
  max-width: 14ch;
}
.display .italic { font-style: italic; font-weight: 300; }
.display-accent { color: var(--accent); font-style: italic; font-weight: 400; }

.lede {
  font-size: 17px;
  line-height: 1.6;
  color: var(--fg-muted);
  max-width: 56ch;
  margin-bottom: 36px;
}

.cta-row { display: flex; gap: 12px; flex-wrap: wrap; }
.btn {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 12px 20px;
  border-radius: var(--radius);
  font-size: 14px;
  font-weight: 500;
  letter-spacing: 0.01em;
  transition: all 0.2s;
  border: 1px solid transparent;
}
.btn.primary {
  background: var(--fg);
  color: var(--bg);
}
.btn.primary:hover { background: var(--accent); color: var(--bg); }
.btn.primary .mono { transition: transform 0.2s; }
.btn.primary:hover .mono { transform: translateX(3px); }

.btn.ghost {
  background: transparent;
  color: var(--fg);
  border-color: var(--border-strong);
}
.btn.ghost:hover { border-color: var(--accent); color: var(--accent); }
.btn.ghost:hover .mono { transform: translate(2px, -2px); }
.btn .mono { font-size: 13px; }

/* ── 分隔线 ── */
.rule {
  border: 0;
  border-top: 1px solid var(--hairline);
  width: 100%;
}

/* ── 段头 ── */
.section-head { margin-bottom: 32px; display: flex; flex-direction: column; gap: 12px; }
.section-head .eyebrow { color: var(--accent); }
.section-head h2 {
  font-size: clamp(28px, 3vw, 40px);
  font-weight: 400;
  letter-spacing: -0.02em;
}

/* ── 索引列表（无卡片，列表式） ── */
.index-list { list-style: none; display: flex; flex-direction: column; }
.index-row { border-top: 1px solid var(--hairline); }
.index-row:last-child { border-bottom: 1px solid var(--hairline); }
.index-link {
  display: grid;
  grid-template-columns: 56px 1.4fr 2fr 24px;
  align-items: baseline;
  gap: 24px;
  padding: 28px 0;
  color: var(--fg);
  transition: padding 0.25s, color 0.25s;
  position: relative;
}
.index-link::before {
  content: '';
  position: absolute;
  left: -16px;
  top: 50%;
  width: 0;
  height: 1px;
  background: var(--accent);
  transition: width 0.3s cubic-bezier(0.16, 1, 0.3, 1);
}
.index-link:hover { color: var(--accent); padding-left: 16px; }
.index-link:hover::before { width: 12px; }

.index-num { font-size: 12px; color: var(--fg-dim); letter-spacing: 0.05em; }
.index-link:hover .index-num { color: var(--accent); }

.index-title { display: flex; flex-direction: column; gap: 4px; }
.index-en { font-size: 22px; letter-spacing: -0.01em; }
.index-cn { font-size: 13px; color: var(--fg-muted); }
.index-link:hover .index-cn { color: var(--accent-soft); }

.index-desc { font-size: 14px; color: var(--fg-muted); line-height: 1.55; }
.index-arrow { font-size: 16px; color: var(--fg-dim); transition: transform 0.2s, color 0.2s; }
.index-link:hover .index-arrow { transform: translateX(6px); color: var(--accent); }

/* ── API 表格 ── */
.api-table { display: flex; flex-direction: column; border-top: 1px solid var(--hairline); }
.api-head, .api-row {
  display: grid;
  grid-template-columns: 80px 1.6fr 1fr;
  gap: 24px;
  padding: 14px 0;
  align-items: center;
  border-bottom: 1px solid var(--hairline);
}
.api-head {
  font-size: 10px;
  color: var(--fg-dim);
  letter-spacing: 0.12em;
  text-transform: uppercase;
}
.api-row { transition: background 0.2s, padding 0.2s; }
.api-row:hover {
  background: var(--bg-soft);
  padding-left: 12px;
  padding-right: 12px;
}
.api-m {
  display: inline-block;
  text-align: center;
  font-size: 10px;
  font-weight: 600;
  padding: 3px 8px;
  border-radius: 3px;
  color: var(--accent);
  background: var(--accent-faint);
  letter-spacing: 0.05em;
}
.api-p { font-size: 13px; color: var(--fg); }
.api-d { font-size: 13px; color: var(--fg-muted); }
.api-row:hover .api-d { color: var(--fg); }

/* ── 快速开始 ── */
.steps { list-style: none; display: flex; flex-direction: column; gap: 0; }
.step {
  display: grid;
  grid-template-columns: 64px 1fr;
  gap: 24px;
  padding: 24px 0;
  border-top: 1px solid var(--hairline);
  align-items: baseline;
}
.step:last-child { border-bottom: 1px solid var(--hairline); }
.step-num {
  font-size: 13px;
  color: var(--accent);
  letter-spacing: 0.05em;
}
.step-title {
  font-family: var(--font-display);
  font-size: 20px;
  letter-spacing: -0.01em;
  margin-bottom: 6px;
}
.step-sub {
  font-size: 13px;
  color: var(--fg-muted);
}
.step code {
  background: var(--bg-soft);
  border: 1px solid var(--border);
  padding: 2px 8px;
  border-radius: 3px;
  font-size: 12px;
}
.step-link {
  color: var(--accent);
  transition: opacity 0.2s;
}
.step-link:hover { opacity: 0.7; }

@media (max-width: 700px) {
  .home { gap: 56px; }
  .index-link { grid-template-columns: 32px 1fr 20px; gap: 12px; }
  .index-desc { display: none; }
  .api-head, .api-row { grid-template-columns: 60px 1fr; }
  .api-d { display: none; }
}
</style>
