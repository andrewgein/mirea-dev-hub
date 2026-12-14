<script setup lang="ts">
import { FileText, Folder, Link2, GitFork } from 'lucide-vue-next'
import type { RepositoryEntry } from '@/entities/repository/types'

defineProps<{ entries: RepositoryEntry[] }>()
const emit = defineEmits<{ open: [entry: RepositoryEntry] }>()
const icon = (type: string) => type === 'dir' ? Folder : type === 'symlink' ? Link2 : type === 'submodule' ? GitFork : FileText
function formatSize(size: number) {
  return size < 1024 ? `${size} Б` : `${(size / 1024).toFixed(1)} КБ`
}
</script>

<template>
  <div class="min-w-0 overflow-hidden rounded-md border">
    <div class="flex justify-between bg-muted/50 px-3 py-2 text-xs font-medium text-muted-foreground">
      <span>Имя</span><span>Размер</span>
    </div>
    <p v-if="!entries.length" class="p-4 text-sm text-muted-foreground">Директория пуста.</p>
    <button v-for="entry in entries" :key="entry.path" type="button"
      class="flex w-full min-w-0 items-center gap-2 border-t px-3 py-2 text-left text-sm hover:bg-muted/50"
      @click="emit('open', entry)">
      <component :is="icon(entry.type)" class="size-4 shrink-0" :class="entry.type === 'dir' ? 'text-primary' : 'text-muted-foreground'" />
      <span class="min-w-0 flex-1 break-all">{{ entry.name }}</span>
      <span v-if="entry.type === 'file'" class="shrink-0 text-xs tabular-nums text-muted-foreground">{{ formatSize(entry.size) }}</span>
      <span v-else-if="entry.type !== 'dir'" class="shrink-0 text-xs text-muted-foreground">{{ entry.type }}</span>
    </button>
  </div>
</template>
