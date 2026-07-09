<script setup lang="ts">
import ChatPanel from '../components/ChatPanel.vue'
import { chat } from '../api'

async function send(message: string, onChunk: (c: string) => void, signal: AbortSignal) {
  const full = await chat.loveSync(message, 'sync-' + Date.now())
  signal.throwIfAborted?.()
  onChunk(full)
}
</script>

<template>
  <ChatPanel
    title="Love · sync"
    subtitle="A single round-trip. Ask once, get a complete answer — no streaming, no surprises."
    placeholder="Ask a question…"
    test-id="love-sync"
    @send="send"
  />
</template>
