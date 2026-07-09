<script setup lang="ts">
import ChatPanel from '../components/ChatPanel.vue'
import { chat } from '../api'

async function send(message: string, onChunk: (c: string) => void, signal: AbortSignal) {
  await chat.loveSse(message, 'sse-' + Date.now(), onChunk, signal)
}
</script>

<template>
  <ChatPanel
    title="Love · stream"
    subtitle="Server-sent events push tokens as the model writes them. You watch the answer think itself into shape."
    placeholder="Ask a question…"
    test-id="love-sse"
    @send="send"
  />
</template>
