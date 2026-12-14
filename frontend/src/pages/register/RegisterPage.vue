<script setup lang="ts">
import { ref } from 'vue'
import { ArrowRight, UserRoundPlus } from 'lucide-vue-next'
import { ApiError } from '@/shared/api/client'
import { accountApi } from '@/entities/account/api'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'

const username = ref('')
const password = ref('')
const email = ref('')
const message = ref('')
const error = ref('')
const submitting = ref(false)

async function register() {
  error.value = ''
  message.value = ''
  submitting.value = true
  try {
    await accountApi.register({
      username: username.value,
      password: password.value,
      email: email.value,
    })
    message.value = 'Аккаунт создан. Профиль готовится; можно войти через университетский аккаунт.'
  } catch (err) {
    error.value = err instanceof ApiError ? err.message : 'Не удалось зарегистрироваться'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <section class="grid min-h-[calc(100vh-9rem)] place-items-center py-8">
    <Card class="w-full max-w-md">
      <CardHeader class="space-y-4 text-center">
        <div class="mx-auto grid size-12 place-items-center rounded-2xl bg-primary/10 text-primary">
          <UserRoundPlus class="size-6" aria-hidden="true" />
        </div>
        <div class="space-y-1.5">
          <CardTitle as="h1" class="text-2xl">Создать аккаунт</CardTitle>
          <CardDescription>Зарегистрируйтесь в MIREA DevHub</CardDescription>
        </div>
      </CardHeader>
      <CardContent>
        <form class="space-y-5" @submit.prevent="register">
          <div class="space-y-2">
            <Label for="username">Имя пользователя</Label>
            <Input id="username" v-model="username" autocomplete="username" minlength="3" maxlength="32" pattern="[a-zA-Z0-9]([a-zA-Z0-9_]|-){2,31}" required />
          </div>
          <div class="space-y-2">
            <Label for="email">Email</Label>
            <Input id="email" v-model="email" type="email" autocomplete="email" maxlength="254" required />
          </div>
          <div class="space-y-2">
            <Label for="password">Пароль</Label>
            <Input
              id="password"
              v-model="password"
              type="password"
              autocomplete="new-password"
              minlength="12"
              maxlength="72"
              required
            />
            <p class="text-xs text-muted-foreground">Не менее 12 символов</p>
          </div>

          <Alert v-if="error" variant="destructive">
            <AlertTitle>Регистрация не выполнена</AlertTitle>
            <AlertDescription>{{ error }}</AlertDescription>
          </Alert>
          <Alert v-if="message">
            <AlertTitle>Аккаунт зарегистрирован</AlertTitle>
            <AlertDescription>{{ message }}</AlertDescription>
          </Alert>

          <Button class="w-full gap-2" type="submit" :disabled="submitting">
            {{ submitting ? 'Создаём аккаунт…' : 'Зарегистрироваться' }}
            <ArrowRight v-if="!submitting" class="size-4" aria-hidden="true" />
          </Button>
          <p class="text-center text-sm text-muted-foreground">
            Уже есть аккаунт?
            <a
              class="font-medium text-primary underline-offset-4 hover:underline"
              href="/oauth2/authorization/devhub"
            >
              Войти
            </a>
          </p>
        </form>
      </CardContent>
    </Card>
  </section>
</template>
