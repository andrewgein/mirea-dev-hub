<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { ChevronRight, ChevronDown, Folder, FolderOpen, FileText } from 'lucide-vue-next'
import { repositoryApi } from '@/entities/repository/api'
import type { RepositoryEntry } from '@/entities/repository/types'

const props = defineProps<{ repositoryId: string; gitRef: string; entry: RepositoryEntry; activePath: string; depth?: number }>()
const emit = defineEmits<{ open: [entry: RepositoryEntry] }>()
const isDirectory = computed(() => props.entry.type === 'dir')
const active = computed(() => props.activePath === props.entry.path)
const open = ref(false)
watch(() => [props.activePath, props.entry.path], () => {
  if (isDirectory.value && (active.value || props.activePath.startsWith(`${props.entry.path}/`))) open.value = true
}, { immediate: true })
const children = useQuery({
  queryKey: computed(() => ['repository', props.repositoryId, 'tree', props.gitRef, props.entry.path]),
  queryFn: ({ signal }) => repositoryApi.getTree(props.repositoryId, props.gitRef, props.entry.path, signal),
  enabled: computed(() => isDirectory.value && open.value),
  retry: false, staleTime: 15_000,
})
const { data, isPending, error } = children
function select() {
  if (isDirectory.value) open.value = true
  emit('open', props.entry)
}
</script>

<template>
  <div class="min-w-0">
    <div class="flex min-w-0 items-center rounded-sm hover:bg-muted/50" :class="{ 'bg-muted font-medium': active }" :style="{ paddingLeft: `${Math.min(depth ?? 0, 15) * 12}px` }">
      <button v-if="isDirectory" type="button" class="grid size-6 shrink-0 place-items-center" :aria-label="open ? 'Свернуть папку' : 'Раскрыть папку'" :aria-expanded="open" @click="open = !open">
        <component :is="open ? ChevronDown : ChevronRight" class="size-3.5 text-muted-foreground" />
      </button>
      <span v-else class="w-6 shrink-0" />
      <button type="button" class="flex min-w-0 flex-1 items-center gap-1.5 py-1 pr-1 text-left text-xs" :title="entry.path" @click="select">
        <component :is="isDirectory ? (open ? FolderOpen : Folder) : FileText" class="size-4 shrink-0" :class="isDirectory ? 'text-primary' : 'text-muted-foreground'" />
        <span class="truncate">{{ entry.name }}</span>
      </button>
    </div>
    <template v-if="isDirectory && open">
      <p v-if="isPending" class="ml-6 p-1 text-xs text-muted-foreground">Загрузка…</p>
      <button v-else-if="error" type="button" class="ml-6 p-1 text-left text-xs text-destructive" @click="children.refetch()">Ошибка загрузки. Повторить</button>
      <p v-else-if="!data?.length" class="ml-6 p-1 text-xs text-muted-foreground">Пусто</p>
      <RepositoryTreeNode v-for="child in data ?? []" v-else :key="child.path" :repository-id="repositoryId" :git-ref="gitRef" :entry="child" :active-path="activePath" :depth="(depth ?? 0) + 1" @open="emit('open', $event)" />
    </template>
  </div>
</template>
