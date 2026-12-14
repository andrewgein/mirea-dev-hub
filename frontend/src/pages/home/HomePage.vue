<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { FolderKanban } from 'lucide-vue-next'
import { gatewayApi } from '@/entities/session/gateway-api'
import { ApiError } from '@/shared/api/client'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle, CardDescription } from '@/components/ui/card'
import { Alert, AlertDescription } from '@/components/ui/alert'

const router = useRouter()
const loading = ref(true)
const error = ref('')

async function checkSession() {
  loading.value = true
  error.value = ''
  try {
    await gatewayApi.getSession()
    await router.replace('/projects')
  } catch (err) {
    if (!(err instanceof ApiError && err.status === 401)) {
      error.value = err instanceof Error ? err.message : 'Не удалось проверить сессию'
    }
  } finally {
    loading.value = false
  }
}

onMounted(checkSession)
</script>

<template>
  <main class="grid min-h-screen place-items-center bg-background px-4 py-10">
    <Card class="w-full max-w-md">
      <CardHeader class="space-y-3 text-center">
        <div class="mx-auto grid size-12 place-items-center rounded-xl bg-primary text-primary-foreground"><FolderKanban class="size-6" /></div>
        <CardTitle as="h1" class="text-2xl">MIREA DevHub</CardTitle>
        <CardDescription>Платформа студенческих разработок</CardDescription>
      </CardHeader>
      <CardContent class="space-y-4">
        <p v-if="loading" class="text-center text-sm text-muted-foreground">Проверяем сессию…</p>
        <template v-else>
          <Alert v-if="error" variant="destructive"><AlertDescription>{{ error }}</AlertDescription></Alert>
          <Button v-if="error" class="w-full" variant="outline" @click="checkSession">Повторить проверку</Button>
          <Button class="w-full" @click="gatewayApi.login()">Войти</Button>
          <Button as-child variant="outline" class="w-full"><RouterLink to="/register">Зарегистрироваться</RouterLink></Button>
        </template>
      </CardContent>
    </Card>
  </main>
</template>
