<script setup lang="ts">
import ChatPanel from '../components/ChatPanel.vue'
import { chat } from '../api'

async function send(message: string, onChunk: (c: string) => void, signal: AbortSignal) {
  await chat.manus(message, onChunk, signal)
}
</script>

<template>
  <ChatPanel
    title="Manus"
    subtitle="A ReAct agent that reasons step-by-step and reaches for real tools — file I/O, shell, web search, PDF, downloads."
    placeholder="Give Manus a task…"
    test-id="manus"
    @send="send"
  />
</template>
