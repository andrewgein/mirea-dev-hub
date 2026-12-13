<script setup lang="ts">
import { ref } from 'vue'
import { KeyRound, Copy, Check, LoaderCircle } from 'lucide-vue-next'
import { api, ApiError } from '../../shared/api/client'
import { Button } from '@/components/ui/button'
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card'
import {
  Alert,
  AlertTitle,
  AlertDescription,
} from '@/components/ui/alert'

interface GitCredentials {
  username: string
  password: string
}

const credentials = ref<GitCredentials | null>(null)
const confirming = ref(false)
const loading = ref(false)
const copied = ref(false)
const error = ref('')

async function rotatePassword() {
  if (loading.value) return

  loading.value = true
  error.value = ''
  copied.value = false
  credentials.value = null

  try {
    credentials.value = await api<GitCredentials>(
      '/repositories/credentials/rotate',
      {
        method: 'POST',
        cache: 'no-store',
      },
    )

    confirming.value = false
  } catch (err) {
    if (err instanceof ApiError && err.status === 409) {
      error.value = 'Git-аккаунт ещё не готов. Попробуйте позже.'
    } else {
      error.value = 'Не удалось выпустить пароль Git.'
    }
  } finally {
    loading.value = false
  }
}

async function copyPassword() {
  if (!credentials.value) return

  try {
    await navigator.clipboard.writeText(credentials.value.password)
    copied.value = true
  } catch {
    error.value = 'Не удалось скопировать пароль.'
  }
}

function dismissCredentials() {
  credentials.value = null
  copied.value = false
  error.value = ''
}
</script>

<template>
  <section class="space-y-6">
    <div>
      <h1 class="text-3xl font-semibold tracking-tight">
        Пароль Git
      </h1>
      <p class="mt-2 text-muted-foreground">
        Управление доступом Git-аккаунта
      </p>
    </div>

    <Card>
      <CardHeader>
        <div class="flex items-center gap-4">
          <div class="rounded-lg bg-muted p-3">
            <KeyRound class="size-6 text-muted-foreground" />
          </div>

          <div class="space-y-1">
            <CardTitle>Пароль Git</CardTitle>
            <CardDescription>
              Авторизация при работе с Git по HTTPS
            </CardDescription>
          </div>
        </div>
      </CardHeader>

      <CardContent class="space-y-6">
        <Alert v-if="error" variant="destructive">
          <AlertTitle>Ошибка</AlertTitle>
          <AlertDescription>{{ error }}</AlertDescription>
        </Alert>

        <template v-if="credentials">
          <Alert>
            <AlertTitle>Пароль успешно выпущен</AlertTitle>
            <AlertDescription>
              Сохраните новый пароль. Он показывается только один раз.
            </AlertDescription>
          </Alert>

          <div class="space-y-2">
            <p class="text-sm font-medium">
              Имя пользователя
            </p>

            <div class="rounded-md border bg-muted/50 p-3 font-mono text-sm">
              {{ credentials.username }}
            </div>
          </div>

          <div class="space-y-2">
            <p class="text-sm font-medium">
              Пароль Git
            </p>

            <div class="flex items-center gap-2">
              <div class="min-w-0 flex-1 select-all break-all rounded-md border bg-muted/50 p-3 font-mono text-sm">
                {{ credentials.password }}
              </div>

              <Button
                variant="outline"
                size="icon"
                :aria-label="copied ? 'Скопировано' : 'Копировать пароль'"
                @click="copyPassword"
              >
                <Check v-if="copied" class="size-4" />
                <Copy v-else class="size-4" />
              </Button>
            </div>
          </div>

          <Button
            variant="outline"
            @click="dismissCredentials"
          >
            Готово
          </Button>
        </template>

        <template v-else-if="confirming">
          <div class="space-y-2">
            <p class="font-medium">
              Выпустить новый пароль?
            </p>

            <p class="text-sm text-muted-foreground">
              Предыдущий Git-пароль перестанет действовать.
              Новый пароль будет показан только один раз.
            </p>
          </div>

          <div class="flex gap-2">
            <Button
              variant="outline"
              :disabled="loading"
              @click="confirming = false"
            >
              Отмена
            </Button>

            <Button
              :disabled="loading"
              @click="rotatePassword"
            >
              <LoaderCircle
                v-if="loading"
                class="size-4 animate-spin"
              />
              {{ loading ? 'Выпуск пароля...' : 'Подтвердить' }}
            </Button>
          </div>
        </template>

        <template v-else>
          <p class="text-sm text-muted-foreground">
            Используйте пароль Git для клонирования репозиториев,
            получения и отправки изменений. Этот пароль отличается
            от пароля вашей учётной записи.
          </p>

          <Button @click="confirming = true">
            <KeyRound class="size-4" />
            Выпустить пароль
          </Button>
        </template>
      </CardContent>
    </Card>
  </section>
</template>

