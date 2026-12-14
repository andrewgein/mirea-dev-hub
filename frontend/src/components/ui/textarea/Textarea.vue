<script setup lang="ts">
import type { HTMLAttributes } from 'vue'
import { useVModel } from '@vueuse/core'
import { cn } from 'cn'

const props = defineProps<{
  class?: HTMLAttributes['class']
  defaultValue?: string | number
  modelValue?: string | number
}>()

const emits = defineEmits<{
  (e: 'update:modelValue', payload: string | number): void
}>()

const modelValue = useVModel(props, 'modelValue', emits, {
  passive: true,
  defaultValue: props.defaultValue,
})
</script>

<template>
  <textarea
    v-model="modelValue"
    data-slot="textarea"
    :class="cn('border-input focus-visible:border-ring focus-visible:ring-ring/20 aria-invalid:ring-destructive/15 aria-invalid:border-destructive rounded-md border bg-card px-3 py-2 text-sm shadow-none transition-[color,box-shadow] focus-visible:ring-2 flex field-sizing-content min-h-20 w-full outline-none placeholder:text-muted-foreground disabled:cursor-not-allowed disabled:opacity-60', props.class)"
  />
</template>
