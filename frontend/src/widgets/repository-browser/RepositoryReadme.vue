<script setup lang="ts">
import { computed } from 'vue'
import MarkdownIt from 'markdown-it'
import DOMPurify from 'dompurify'
import { BookOpen } from 'lucide-vue-next'

const props = defineProps<{ name: string; content: string }>()
// No raw HTML, external image requests, or active embedded content from a repository.
const markdown = new MarkdownIt({ html: false, linkify: false, breaks: false }).disable('image')
const rendered = computed(() => DOMPurify.sanitize(markdown.render(props.content), {
  ALLOWED_TAGS: ['h1', 'h2', 'h3', 'h4', 'h5', 'h6', 'p', 'br', 'hr', 'strong', 'em', 's', 'ul', 'ol', 'li', 'blockquote', 'pre', 'code', 'table', 'thead', 'tbody', 'tr', 'th', 'td', 'a'],
  ALLOWED_ATTR: ['href', 'title', 'class', 'start'],
}))
</script>

<template>
  <section class="min-w-0 overflow-hidden rounded-md border">
    <header class="flex items-center gap-2 border-b bg-muted/40 px-4 py-3 text-sm font-medium"><BookOpen class="size-4" />{{ name }}</header>
    <div class="repository-markdown p-4 text-sm leading-7 sm:p-6" v-html="rendered" />
  </section>
</template>

<style scoped>
.repository-markdown { overflow-wrap: anywhere; }
.repository-markdown :deep(h1), .repository-markdown :deep(h2) { border-bottom: 1px solid var(--border); padding-bottom: .35rem; margin: 1.2rem 0 .65rem; font-weight: 650; }
.repository-markdown :deep(h1) { font-size: 1.6rem; }
.repository-markdown :deep(h2) { font-size: 1.25rem; }
.repository-markdown :deep(h3), .repository-markdown :deep(h4), .repository-markdown :deep(h5), .repository-markdown :deep(h6) { font-size: 1.05rem; font-weight: 600; margin: 1rem 0 .5rem; }
.repository-markdown :deep(p), .repository-markdown :deep(ul), .repository-markdown :deep(ol), .repository-markdown :deep(pre), .repository-markdown :deep(blockquote), .repository-markdown :deep(table) { margin: .7rem 0; }
.repository-markdown :deep(ul), .repository-markdown :deep(ol) { padding-left: 1.6rem; }
.repository-markdown :deep(ul) { list-style: disc; }
.repository-markdown :deep(ol) { list-style: decimal; }
.repository-markdown :deep(pre) { overflow: auto; padding: .8rem; background: var(--muted); border-radius: .35rem; line-height: 1.5; }
.repository-markdown :deep(code) { font-size: .9em; font-family: monospace; }
.repository-markdown :deep(a) { color: var(--primary); text-decoration: underline; }
.repository-markdown :deep(blockquote) { border-left: 3px solid var(--border); padding-left: .8rem; }
.repository-markdown :deep(table) { display: block; overflow: auto; border-collapse: collapse; }
.repository-markdown :deep(td), .repository-markdown :deep(th) { border: 1px solid var(--border); padding: .3rem .6rem; }
</style>
