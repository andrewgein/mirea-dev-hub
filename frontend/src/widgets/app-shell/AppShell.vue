<script setup lang="ts">
import NotificationBell from './NotificationBell.vue'
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { Building2, ChevronDown, FolderKanban, LogOut, UserRound } from 'lucide-vue-next'
import { useSession } from '../../entities/session/session'
import { Avatar, AvatarFallback } from '@/components/ui/avatar'
import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'

const route = useRoute()
const { data: session } = useSession(
  computed(() => route.path !== '/register'),
)

const navItems = [
  { label: 'Реестр проектов', to: '/projects', icon: FolderKanban },
  { label: 'Подразделения', to: '/organization', icon: Building2 },
]

function isNavActive(to: string) {
  if (to === '/projects') {
    return (
      route.path === to ||
      (route.path.startsWith('/projects/') &&
        route.path !== '/projects/mine' &&
        route.path !== '/projects/new')
    )
  }

  return route.path === to || route.path.startsWith(`${to}/`)
}
</script>

<template>
  <div class="min-h-screen bg-background">
    <header class="sticky top-0 z-40 border-b bg-card/95 backdrop-blur supports-[backdrop-filter]:bg-card/80">
      <div class="mx-auto flex h-16 max-w-7xl items-center gap-8 px-4 sm:px-6 lg:px-8">
        <RouterLink class="flex shrink-0 items-center gap-2.5 font-semibold tracking-tight" to="/projects">
          <span class="grid size-9 place-items-center rounded-xl bg-primary text-primary-foreground">
            <FolderKanban class="size-5" aria-hidden="true" />
          </span>
          <span>DevHub</span>
        </RouterLink>

        <nav class="flex h-full flex-1 items-center gap-1 overflow-x-auto" aria-label="Основная навигация">
          <RouterLink
            v-for="item in navItems"
            :key="item.to"
            :to="item.to"
            class="inline-flex h-full shrink-0 items-center gap-2 border-b-2 border-transparent px-3 text-sm font-medium text-muted-foreground transition-colors hover:text-foreground"
            :class="{ 'border-primary text-primary hover:text-primary': isNavActive(item.to) }"
          >
            <component :is="item.icon" class="size-4" aria-hidden="true" />
            {{ item.label }}
          </RouterLink>
          <RouterLink
            to="/projects/mine"
            class="inline-flex h-full shrink-0 items-center gap-2 border-b-2 border-transparent px-3 text-sm font-medium text-muted-foreground transition-colors hover:text-foreground"
            :class="{ 'border-primary text-primary hover:text-primary': route.path === '/projects/mine' }"
          >
            Мои проекты
          </RouterLink>
        </nav>

        <NotificationBell v-if="session?.username && route.path !== '/register'" :account-key="session.username" />
        <DropdownMenu>
          <DropdownMenuTrigger as-child>
            <Button variant="ghost" class="h-10 gap-2 px-2">
              <Avatar class="size-8">
                <AvatarFallback>
                  {{ session?.username?.slice(0, 1).toUpperCase() ?? 'П' }}
                </AvatarFallback>
              </Avatar>
              <span class="hidden max-w-32 truncate text-sm sm:inline">
                {{ session?.username ?? 'Профиль' }}
              </span>
              <ChevronDown class="size-4 text-muted-foreground" aria-hidden="true" />
            </Button>
          </DropdownMenuTrigger>
          <DropdownMenuContent align="end" class="w-52">
            <DropdownMenuItem as-child>
              <RouterLink to="/profile">
                <UserRound class="mr-2 size-4" aria-hidden="true" />
                Профиль
              </RouterLink>
            </DropdownMenuItem>
            <DropdownMenuItem as-child>
              <RouterLink to="/settings/git">
                <FolderKanban class="mr-2 size-4" aria-hidden="true" />
                Пароль Git
              </RouterLink>
            </DropdownMenuItem>
            <DropdownMenuItem v-if="session?.roles.includes('ADMIN')" as-child>
              <RouterLink to="/admin/accounts">Управление аккаунтами</RouterLink>
            </DropdownMenuItem>
            <DropdownMenuItem as-child><RouterLink to="/transfers">Передача проектов</RouterLink></DropdownMenuItem>
            <DropdownMenuSeparator />
            <DropdownMenuItem as-child>
              <a href="/logout">
                <LogOut class="mr-2 size-4" aria-hidden="true" />
                Выйти
              </a>
            </DropdownMenuItem>
          </DropdownMenuContent>
        </DropdownMenu>
      </div>
    </header>

    <main class="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <slot />
    </main>
  </div>
</template>
