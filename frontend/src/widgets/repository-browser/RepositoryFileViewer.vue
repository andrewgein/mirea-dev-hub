<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { Copy, FileCode2 } from 'lucide-vue-next'
import hljs from 'highlight.js/lib/common'
import kotlin from 'highlight.js/lib/languages/kotlin'
import 'highlight.js/styles/github.css'
import { Button } from '@/components/ui/button'
import type { RepositoryFile } from '@/entities/repository/types'
import RepositoryReadme from './RepositoryReadme.vue'

hljs.registerLanguage('kotlin', kotlin)
const props = defineProps<{ file: RepositoryFile }>()
const copied = ref(false)
const copyError = ref(false)
const preview = ref(false)
watch(() => props.file.entry.sha, () => { copied.value = false; copyError.value = false; preview.value = false })
const reasons: Record<string, string> = {
  TOO_LARGE: 'Файл превышает лимит предпросмотра (512 КиБ).',
  BINARY: 'Двоичный файл или текст не в кодировке UTF-8.',
  UNSUPPORTED_TYPE: 'Символические ссылки и подмодули не поддерживаются в предпросмотре.',
  UNAVAILABLE: 'Содержимое файла недоступно для предпросмотра.',
}
const text = computed(() => props.file.content ?? '')
const textLines = computed(() => text.value.split(/\r\n|\n|\r/))
const lines = computed(() => textLines.value.length)
const visibleLines = computed(() => Math.min(lines.value, 10_000))
const visibleText = computed(() => lines.value > visibleLines.value ? textLines.value.slice(0, visibleLines.value).join('\n') : text.value)
const isMarkdown = computed(() => /\.(md|markdown)$/i.test(props.file.entry.name))
const languages: Record<string, string> = {
  kt: 'kotlin', kts: 'kotlin', java: 'java', ts: 'typescript', tsx: 'typescript', js: 'javascript', jsx: 'javascript',
  vue: 'xml', html: 'xml', xml: 'xml', svg: 'xml', css: 'css', scss: 'scss', json: 'json', yml: 'yaml', yaml: 'yaml',
  sql: 'sql', sh: 'bash', bash: 'bash', py: 'python', go: 'go', c: 'c', cpp: 'cpp', h: 'c', hpp: 'cpp', cs: 'csharp',
  md: 'markdown', markdown: 'markdown', ini: 'ini', properties: 'properties', rb: 'ruby', rs: 'rust', diff: 'diff',
}
const language = computed(() => {
  const name = props.file.entry.name.toLowerCase()
  if (name === 'dockerfile' || name.startsWith('dockerfile.')) return 'dockerfile'
  if (name === 'makefile') return 'makefile'
  return languages[name.split('.').pop() ?? ''] ?? ''
})
const highlighted = computed(() => {
  if (!language.value || !hljs.getLanguage(language.value) || text.value.length > 100_000 || lines.value > 3000) return null
  try { return hljs.highlight(text.value, { language: language.value, ignoreIllegals: true }).value }
  catch { return null }
})
async function copy() {
  copyError.value = false
  try { await navigator.clipboard.writeText(text.value); copied.value = true }
  catch { copyError.value = true }
}
</script>

<template>
  <section class="min-w-0 space-y-3">
    <div class="flex min-w-0 flex-wrap items-center gap-2 rounded-md border bg-muted/30 p-3">
      <FileCode2 class="size-4 shrink-0" />
      <span class="min-w-0 break-all text-sm font-medium">{{ file.entry.name }}</span>
      <span class="text-xs text-muted-foreground">{{ file.entry.size }} Б<span v-if="file.content !== null"> · {{ lines }} строк</span></span>
      <div v-if="file.content !== null" class="ml-auto flex flex-wrap gap-2">
        <Button v-if="isMarkdown" size="sm" variant="outline" @click="preview = !preview">{{ preview ? 'Исходный код' : 'Предпросмотр' }}</Button>
        <Button size="sm" variant="outline" @click="copy"><Copy class="size-3.5" />{{ copied ? 'Скопировано' : 'Копировать' }}</Button>
      </div>
      <p v-if="copyError" class="w-full text-xs text-destructive">Не удалось скопировать содержимое.</p>
    </div>
    <p v-if="file.content === null" class="rounded-md border p-4 text-sm text-muted-foreground">{{ reasons[file.unavailableReason ?? 'UNAVAILABLE'] ?? reasons.UNAVAILABLE }}</p>
    <RepositoryReadme v-else-if="preview" :name="file.entry.name" :content="text" />
    <div v-else class="max-h-[70vh] max-w-full overflow-auto rounded-md border bg-background">
      <div class="flex w-max min-w-full font-mono text-xs leading-5">
        <pre class="sticky left-0 z-10 shrink-0 select-none border-r bg-muted px-3 py-3 text-right text-muted-foreground" aria-hidden="true">{{ Array.from({ length: visibleLines }, (_, index) => index + 1).join('\n') }}</pre>
        <pre class="min-w-0 flex-1 px-3 py-3"><code v-if="highlighted !== null" v-html="highlighted" /><code v-else>{{ visibleText }}</code></pre>
      </div>
    </div>
    <p v-if="file.content !== null && !preview && lines > visibleLines" class="text-xs text-muted-foreground">Показано первых {{ visibleLines }} строк. Копирование включает весь файл.</p>
  </section>
</template>
