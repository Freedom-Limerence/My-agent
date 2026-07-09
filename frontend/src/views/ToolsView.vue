<script setup lang="ts">
const tools = [
  { name: 'File · read', cn: '文件读取', desc: 'Read any local file the agent can reach.' },
  { name: 'File · write', cn: '文件写入', desc: 'Create or modify a file in the working directory.' },
  { name: 'Shell', cn: '终端操作', desc: 'Run a shell command inside a sandboxed environment.' },
  { name: 'Web search', cn: '网页搜索', desc: 'Query a search engine for real-time information.' },
  { name: 'PDF', cn: 'PDF 生成', desc: 'Generate a PDF document from structured content.' },
  { name: 'Download', cn: '资源下载', desc: 'Pull a file from a URL to the local working directory.' },
  { name: 'Time', cn: '获取时间', desc: 'Return the current time, with optional formatting.' },
  { name: 'Terminate', cn: '任务终止', desc: 'Stop the agent run early when the goal is met.' },
]
</script>

<template>
  <div class="page">
    <header class="head fade-up">
      <div class="eyebrow">§ 04 — Tools</div>
      <h1 class="serif display">A small, sharp toolkit.</h1>
      <p class="sub">Eight tools, each doing one thing well. The agent composes them into plans.</p>
    </header>

    <ol class="list stagger">
      <li v-for="(t, i) in tools" :key="t.name" class="row" data-testid="tool">
        <span class="num mono">{{ String(i + 1).padStart(2, '0') }}</span>
        <span class="name">
          <span class="serif en">{{ t.name }}</span>
          <span class="cn">{{ t.cn }}</span>
        </span>
        <span class="desc">{{ t.desc }}</span>
      </li>
    </ol>
  </div>
</template>

<style scoped>
.page { display: flex; flex-direction: column; }
.head { margin-bottom: 56px; }
.eyebrow { color: var(--accent); margin-bottom: 12px; }
.display {
  font-size: clamp(32px, 4.5vw, 48px);
  font-weight: 400;
  letter-spacing: -0.02em;
  line-height: 1.1;
  margin-bottom: 12px;
}
.sub { color: var(--fg-muted); font-size: 16px; max-width: 60ch; }

.list { list-style: none; display: flex; flex-direction: column; }
.row {
  display: grid;
  grid-template-columns: 56px 1.4fr 2fr;
  align-items: baseline;
  gap: 24px;
  padding: 24px 0;
  border-top: 1px solid var(--hairline);
  transition: padding 0.25s;
}
.row:last-child { border-bottom: 1px solid var(--hairline); }
.row:hover { padding-left: 8px; }

.num {
  font-size: 12px;
  color: var(--fg-dim);
  letter-spacing: 0.05em;
  transition: color 0.25s;
}
.row:hover .num { color: var(--accent); }

.name { display: flex; flex-direction: column; gap: 4px; }
.en { font-size: 20px; letter-spacing: -0.01em; }
.cn { font-size: 13px; color: var(--fg-muted); }

.desc {
  font-size: 14px;
  color: var(--fg-muted);
  line-height: 1.55;
}

@media (max-width: 700px) {
  .row { grid-template-columns: 32px 1fr; gap: 12px; }
  .desc { display: none; }
}
</style>
