<script setup lang="ts">
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { computed, ref, watch } from 'vue'
import { onMounted } from 'vue'
import { chat } from '../api'

const route = useRoute()
const router = useRouter()
const backendStatus = ref<'checking' | 'online' | 'offline'>('checking')
const username = ref(localStorage.getItem('username') || '')
const token = ref(localStorage.getItem('token') || '')

// 路由变化时重新读取 localStorage（登录/注册后跳转会触发）
watch(() => route.path, () => {
  username.value = localStorage.getItem('username') || ''
  token.value = localStorage.getItem('token') || ''
})

onMounted(async () => {
  try {
    const r = await chat.health()
    backendStatus.value = r === 'ok' ? 'online' : 'offline'
  } catch {
    backendStatus.value = 'offline'
  }
})

const isLoggedIn = computed(() => !!token.value)

function logout() {
  localStorage.removeItem('token')
  localStorage.removeItem('username')
  token.value = ''
  username.value = ''
  router.push('/')
}

const currentLabel = computed(() => {
  const m = routes.find((r) => r.to === route.path)
  return m ? `${m.num} / ${m.label}` : 'Index'
})

const routes = [
  { to: '/', label: 'Index', num: '00' },
  { to: '/chat/love/sync', label: 'Love', num: '01' },
  { to: '/chat/love/sse', label: 'Love · stream', num: '02' },
  { to: '/chat/manus', label: 'Manus', num: '03' },
  { to: '/tools', label: 'Tools', num: '04' },
  { to: '/health', label: 'Health', num: '05' },
]
</script>

<template>
  <div class="shell">
    <header class="topbar fade-in">
      <div class="topbar-inner">
        <RouterLink to="/" class="brand">
          <span class="brand-mark" />
          <span class="brand-word serif">Yupi</span>
          <span class="brand-sep">/</span>
          <span class="brand-sub mono">AI · Agent</span>
        </RouterLink>

        <nav class="nav">
          <RouterLink
            v-for="r in routes"
            :key="r.to"
            :to="r.to"
            class="nav-link"
            active-class="active"
          >
            <span class="nav-num mono">{{ r.num }}</span>
            <span class="nav-label">{{ r.label }}</span>
          </RouterLink>
        </nav>

        <div class="status" data-testid="backend-status">
          <span class="status-dot" :class="backendStatus" />
          <span class="status-text mono">
            {{ backendStatus === 'online' ? 'API · live' : backendStatus === 'offline' ? 'API · down' : 'checking' }}
          </span>
          <template v-if="isLoggedIn">
            <span class="status-sep">|</span>
            <span class="status-user mono">{{ username }}</span>
            <button class="status-btn" @click="logout">退出</button>
          </template>
          <template v-else>
            <span class="status-sep">|</span>
            <RouterLink to="/login" class="status-link">登录</RouterLink>
            <RouterLink to="/register" class="status-link">注册</RouterLink>
          </template>
        </div>
      </div>
      <div class="topbar-meta mono">
        <span>route · {{ currentLabel }}</span>
      </div>
    </header>

    <main class="page">
      <slot />
    </main>

    <footer class="foot">
      <div class="foot-inner">
        <span class="mono">v1.0 · Spring AI · DashScope · Vue 3</span>
        <span class="mono">© yupi-ai-agent</span>
      </div>
    </footer>
  </div>
</template>

<style scoped>
.shell {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

/* ── Topbar ── */
.topbar {
  position: sticky;
  top: 0;
  z-index: 50;
  background: rgba(13, 13, 14, 0.85);
  backdrop-filter: saturate(140%) blur(10px);
  -webkit-backdrop-filter: saturate(140%) blur(10px);
  border-bottom: 1px solid var(--hairline);
}
.topbar-inner {
  max-width: var(--container);
  margin: 0 auto;
  padding: 14px 32px;
  display: grid;
  grid-template-columns: auto 1fr auto;
  align-items: center;
  gap: 32px;
}
.brand {
  display: flex;
  align-items: baseline;
  gap: 8px;
  font-size: 17px;
  letter-spacing: -0.01em;
  color: var(--fg);
  transition: color 0.2s;
}
.brand:hover { color: var(--accent-soft); }
.brand-mark {
  display: inline-block;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--accent);
  box-shadow: 0 0 0 4px var(--accent-faint);
  transform: translateY(1px);
  transition: box-shadow 0.3s;
}
.brand:hover .brand-mark { box-shadow: 0 0 0 6px var(--accent-faint); }
.brand-word {
  font-weight: 500;
  font-style: italic;
  font-size: 22px;
}
.brand-sep { color: var(--fg-dim); font-family: var(--font-mono); }
.brand-sub { font-size: 11px; color: var(--fg-muted); letter-spacing: 0.05em; }

.nav { display: flex; gap: 4px; justify-self: center; }
.nav-link {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: var(--radius);
  font-size: 13px;
  color: var(--fg-muted);
  transition: color 0.18s, background 0.18s;
}
.nav-link:hover { color: var(--fg); background: var(--bg-soft); }
.nav-link.active {
  color: var(--accent);
  background: var(--accent-faint);
}
.nav-num {
  font-size: 10px;
  color: var(--fg-dim);
  letter-spacing: 0.05em;
}
.nav-link.active .nav-num { color: var(--accent-soft); }
.nav-label { font-weight: 500; }

.status {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 11px;
  color: var(--fg-muted);
}
.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--fg-dim);
  animation: pulse 1.6s ease-in-out infinite;
}
.status-dot.online { background: var(--success); }
.status-dot.offline { background: var(--danger); animation: none; }
.status-text { letter-spacing: 0.05em; }
.status-sep { color: var(--fg-dim); margin: 0 2px; }
.status-user { color: var(--accent-soft); font-weight: 500; }
.status-link {
  font-size: 11px;
  color: var(--fg-muted);
  text-decoration: none;
  padding: 3px 8px;
  border-radius: 4px;
  transition: color 0.18s, background 0.18s;
}
.status-link:hover { color: var(--fg); background: var(--bg-soft); }
.status-btn {
  font-size: 10px;
  color: var(--fg-dim);
  background: none;
  border: 1px solid var(--hairline);
  border-radius: 4px;
  padding: 2px 8px;
  cursor: pointer;
  transition: color 0.18s, border-color 0.18s;
  letter-spacing: 0.03em;
}
.status-btn:hover { color: var(--danger); border-color: var(--danger); }

.topbar-meta {
  max-width: var(--container);
  margin: 0 auto;
  padding: 6px 32px 8px;
  font-size: 10px;
  color: var(--fg-dim);
  letter-spacing: 0.1em;
  text-transform: uppercase;
  border-top: 1px solid var(--hairline);
}

/* ── Page ── */
.page {
  flex: 1;
  width: 100%;
  max-width: var(--container);
  margin: 0 auto;
  padding: 56px 32px 96px;
}

/* ── Foot ── */
.foot {
  border-top: 1px solid var(--hairline);
  margin-top: 64px;
}
.foot-inner {
  max-width: var(--container);
  margin: 0 auto;
  padding: 20px 32px;
  display: flex;
  justify-content: space-between;
  font-size: 10px;
  color: var(--fg-dim);
  letter-spacing: 0.05em;
  text-transform: uppercase;
}

@media (max-width: 900px) {
  .topbar-inner { grid-template-columns: 1fr; gap: 12px; padding: 14px 18px; }
  .nav { justify-self: start; flex-wrap: wrap; }
  .topbar-meta { padding: 6px 18px 8px; }
  .page { padding: 32px 18px 64px; }
  .foot-inner { padding: 16px 18px; flex-direction: column; gap: 6px; }
}
</style>
