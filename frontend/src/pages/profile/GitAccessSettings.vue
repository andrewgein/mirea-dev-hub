<script setup lang="ts">
import { ref, onBeforeUnmount } from 'vue'
import { Check, Copy, LoaderCircle } from 'lucide-vue-next'
import { ApiError } from '@/shared/api/client'
import { repositoryApi } from '@/entities/repository/api'
import type { GitCredentials } from '@/entities/repository/types'
import { Button } from '@/components/ui/button'

const credentials = ref<GitCredentials | null>(null)
const confirming = ref(false)
const loading = ref(false)
const copied = ref<'username' | 'password' | null>(null)
const error = ref('')
let disposed = false
onBeforeUnmount(() => { disposed = true; credentials.value = null })

async function rotatePassword() {
  if (loading.value || !confirming.value) return
  loading.value = true
  error.value = ''
  copied.value = null
  try {
    const result = await repositoryApi.rotateCredentials()
    if (!disposed) { credentials.value = result; confirming.value = false }
  } catch (err) {
    if (!disposed) error.value = err instanceof ApiError && err.status === 409
      ? 'Git-аккаунт ещё не готов. Попробуйте позже.'
      : 'Не удалось создать пароль для Git.'
  } finally { loading.value = false }
}

async function copyCredential(field: 'username' | 'password') {
  const current = credentials.value
  if (!current) return
  try {
    await navigator.clipboard.writeText(current[field])
    if (!disposed && credentials.value === current) { copied.value = field; error.value = '' }
  } catch {
    if (!disposed && credentials.value === current) error.value = 'Не удалось скопировать. Выделите текст вручную.'
  }
}
function dismissCredentials() { credentials.value = null; copied.value = null; error.value = '' }
function cancel() { confirming.value = false; error.value = '' }
</script>

<template>
  <section class="max-w-3xl space-y-4">
    <div class="space-y-1">
      <h2 class="text-base font-semibold">Аутентификация по HTTPS</h2>
      <p class="text-sm text-muted-foreground">Отдельный пароль для git clone, pull и push.</p>
    </div>
    <p v-if="error" role="alert" class="text-sm text-destructive">{{ error }}</p>
    <template v-if="credentials">
      <p class="text-sm font-medium" role="status">Сохраните пароль: повторно посмотреть его нельзя.</p>
      <dl class="space-y-3">
        <div v-for="field in (['username', 'password'] as const)" :key="field" class="space-y-1">
          <dt class="text-sm font-medium">{{ field === 'username' ? 'Имя пользователя' : 'Пароль' }}</dt>
          <dd class="flex min-w-0 items-center gap-2">
            <code class="min-w-0 flex-1 select-all break-all rounded-md border px-3 py-2 text-sm">{{ credentials[field] }}</code>
            <Button size="icon" variant="ghost" class="shrink-0" :aria-label="copied === field ? 'Скопировано' : field === 'username' ? 'Копировать имя пользователя' : 'Копировать пароль'" @click="copyCredential(field)">
              <Check v-if="copied === field" class="size-4" />
              <Copy v-else class="size-4" />
            </Button>
          </dd>
        </div>
      </dl>
      <Button size="sm" variant="outline" @click="dismissCredentials">Готово</Button>
    </template>
    <template v-else-if="confirming">
      <p class="text-sm">Предыдущий пароль перестанет действовать. Новый будет показан один раз.</p>
      <div class="flex flex-wrap gap-2">
        <Button size="sm" :disabled="loading" @click="rotatePassword">
          <LoaderCircle v-if="loading" class="size-4 animate-spin" />
          {{ loading ? 'Создаём…' : 'Создать пароль' }}
        </Button>
        <Button size="sm" variant="ghost" :disabled="loading" @click="cancel">Отмена</Button>
      </div>
    </template>
    <Button v-else size="sm" variant="outline" @click="confirming = true">Создать новый пароль</Button>
  </section>
</template>
