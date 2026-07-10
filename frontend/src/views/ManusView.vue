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
    subtitle="一位多步推理的 AI 助手，能思考、能查资料、还能动手做事。"
    placeholder="Give Manus a task…"
    test-id="manus"
    @send="send"
  />
</template>
