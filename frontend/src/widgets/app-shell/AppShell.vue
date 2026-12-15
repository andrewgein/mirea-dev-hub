<script setup lang="ts">
import LogoutMenuItem from './LogoutMenuItem.vue'
import NotificationBell from './NotificationBell.vue'
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ChevronDown, ClipboardCheck, FolderKanban, UserRound, Search, UsersRound, Network } from 'lucide-vue-next'
import { useRoles } from '@/entities/session/roles'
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
const { data: session, isAdmin, isReviewer, isStudent } = useRoles(
  computed(() => route.path !== '/register'),
)

</script>

<template>
  <div class="min-h-screen bg-background">
    <header class="sticky top-0 z-40 border-b border-border bg-background/90 backdrop-blur supports-[backdrop-filter]:bg-background/80">
      <div class="mx-auto flex h-14 max-w-7xl items-center gap-6 px-4 sm:px-6 lg:px-8">
        <RouterLink class="flex shrink-0 items-center gap-2.5 font-semibold tracking-tight" to="/projects">
          <img src="/mirea-gerb-colour.png" alt="" aria-hidden="true" class="size-9 shrink-0 object-contain" />
          <span>DevHub</span>
        </RouterLink>

        <div class="flex-1" aria-hidden="true" />

        <div class="flex shrink-0 items-center gap-2">
          <Button as-child variant="ghost" size="icon" class="size-9" :class="{ 'bg-muted': route.path === '/search' }">
            <RouterLink to="/search" aria-label="Глобальный поиск" title="Поиск проектов">
              <Search class="size-5" aria-hidden="true" />
            </RouterLink>
          </Button>
        <DropdownMenu>
          <DropdownMenuTrigger as-child>
            <Button variant="ghost" class="h-9 gap-2 px-2">
              <Avatar class="size-7">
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
          <DropdownMenuContent align="end" class="w-64">
            <DropdownMenuItem as-child>
              <RouterLink to="/profile">
                <UserRound class="mr-2 size-4" aria-hidden="true" />
                Профиль
              </RouterLink>
            </DropdownMenuItem>
            <DropdownMenuItem v-if="session?.username && (!isAdmin || isStudent || isReviewer)" as-child>
              <RouterLink to="/projects/mine">
                <FolderKanban class="mr-2 size-4" aria-hidden="true" />
                Мои проекты
              </RouterLink>
            </DropdownMenuItem>
            <DropdownMenuItem v-if="isReviewer" as-child>
              <RouterLink to="/projects/review">
                <ClipboardCheck class="mr-2 size-4" aria-hidden="true" />
                Экспертиза проектов
              </RouterLink>
            </DropdownMenuItem>
            <DropdownMenuItem v-if="isAdmin" as-child>
              <RouterLink to="/admin/accounts">
                <UsersRound class="mr-2 size-4" aria-hidden="true" />
                Управление аккаунтами
              </RouterLink>
            </DropdownMenuItem>
            <DropdownMenuItem v-if="isAdmin" as-child>
              <RouterLink to="/admin/organization">
                <Network class="mr-2 size-4" aria-hidden="true" />
                Организационная структура
              </RouterLink>
            </DropdownMenuItem>
            <DropdownMenuItem as-child>
              <NotificationBell v-if="session?.username && route.path !== '/register'" :account-key="session.username" />
            </DropdownMenuItem>
            <DropdownMenuSeparator />
            <LogoutMenuItem />
          </DropdownMenuContent>
        </DropdownMenu>
        </div>
      </div>
    </header>

    <main class="mx-auto max-w-7xl px-4 py-7 sm:px-6 lg:px-8">
      <slot />
    </main>
  </div>
</template>
