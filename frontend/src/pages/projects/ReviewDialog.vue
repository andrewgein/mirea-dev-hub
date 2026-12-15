<script setup lang="ts">
import { ref, watch } from 'vue'
import { Button } from '@/components/ui/button'

const props = defineProps<{ title: string; busy?: boolean }>()
const open = defineModel<boolean>({ required: true })
const element = ref<HTMLDialogElement | null>(null)
watch([element, open], ([dialog, visible]) => {
  if (!dialog) return
  if (visible && !dialog.open) dialog.showModal()
  else if (!visible && dialog.open) dialog.close()
}, { flush: 'post', immediate: true })
function close() { if (!props.busy) open.value = false }
</script>

<template>
  <dialog ref="element" :aria-label="title" class="fixed inset-0 m-auto max-h-[85vh] w-[90vw] max-w-lg overflow-y-auto rounded-xl border border-border bg-background p-5 text-foreground shadow-lg backdrop:bg-black/40" @cancel.prevent="close">
    <div class="mb-4 flex items-center justify-between gap-3">
      <h2 class="text-lg font-semibold">{{ title }}</h2>
      <Button type="button" size="sm" variant="ghost" :disabled="busy" @click="close">Закрыть</Button>
    </div>
    <slot v-if="open" />
  </dialog>
</template>
