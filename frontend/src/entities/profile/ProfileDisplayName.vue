<script setup lang="ts">
import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { profileApi } from './api'

const props = defineProps<{ userId: string }>()
const { data: profile, isPending, error } = useQuery({
  queryKey: computed(() => ['profile', props.userId]),
  queryFn: () => profileApi.getById(props.userId),
  enabled: computed(() => !!props.userId),
  staleTime: 60_000,
  retry: false,
})
const name = computed(() => {
  const p = profile.value
  if (p) return [p.lastName, p.firstName, p.middleName].filter(Boolean).join(' ') || p.username
  return props.userId && isPending.value && !error.value ? '…' : 'Имя недоступно'
})
</script>

<template>{{ name }}</template>
