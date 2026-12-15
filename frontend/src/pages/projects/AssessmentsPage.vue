<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import ProfileDisplayName from '@/entities/profile/ProfileDisplayName.vue'
import ReviewDialog from './ReviewDialog.vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { useRoles } from '@/entities/session/roles'
import { usePermissions } from '@/entities/access/access'
import { canReadReview } from '@/entities/access/policy'
import { reviewApi } from '@/entities/review/api'
import { recommendationLabels as labels, recommendations, type ReviewRecommendation } from '@/entities/review/types'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'

const route = useRoute()
const projectId = computed(() => String(route.params.id ?? ''))
const cache = useQueryClient()
const { isReviewer: reviewer, isPending: sessionPending, error: sessionError } = useRoles()
const { hasPermission, isPending: permissionsPending, error: permissionsError } = usePermissions(projectId)
const canRead = computed(() => canReadReview(hasPermission, reviewer.value))
const canCreate = computed(() => canRead.value && reviewer.value)
const page = ref(0)
const { data: assessments, isFetching: loading, error: loadError, refetch } = useQuery({
  queryKey: computed(() => ['assessments', projectId.value, page.value]),
  queryFn: () => reviewApi.getAssessments(projectId.value, page.value),
  enabled: canRead, retry: false, refetchInterval: 10000,
})
const showCreate = ref(false)
const recommendation = ref<ReviewRecommendation | ''>('')
const comment = ref('')
const saving = ref(false)
const error = ref('')
const success = ref('')
const valid = computed(() => !!recommendation.value && !!comment.value.trim() && comment.value.length <= 10000)
watch(projectId, () => { page.value = 0; recommendation.value = ''; comment.value = ''; error.value = ''; success.value = '' })
async function create() {
  if (!canCreate.value || !valid.value || !recommendation.value || saving.value) return
  const pid = projectId.value
  saving.value = true; error.value = ''; success.value = ''
  try {
    await reviewApi.createAssessment(pid, { recommendation: recommendation.value, comment: comment.value.trim() })
    if (pid === projectId.value) { showCreate.value = false; recommendation.value = ''; comment.value = ''; page.value = 0; success.value = 'Заключение опубликовано.' }
    await cache.invalidateQueries({ queryKey: ['assessments', pid] })
  } catch (err) { if (pid === projectId.value) error.value = err instanceof Error ? err.message : 'Не удалось опубликовать заключение.' }
  finally { saving.value = false }
}
</script>

<template>
  <section class="min-w-0 space-y-4">
    <Card>
      <CardContent class="space-y-4">
        <div class="flex flex-wrap items-center justify-between gap-2">
          <h2 class="text-lg font-semibold">Заключения</h2>
          <Button v-if="canCreate" size="sm" variant="outline" :disabled="saving" @click="showCreate = true">Добавить</Button>
        </div>
        <p v-if="sessionPending || permissionsPending" class="text-sm text-muted-foreground">Загрузка прав доступа…</p>
        <Alert v-else-if="sessionError || permissionsError" variant="destructive"><AlertTitle>Не удалось проверить доступ</AlertTitle><AlertDescription>{{ sessionError?.message || permissionsError?.message }}</AlertDescription></Alert>
        <p v-else-if="!canRead" class="text-sm text-muted-foreground">У вас нет доступа к заключениям проекта.</p>
        <template v-else>
          <Alert v-if="error" variant="destructive"><AlertDescription>{{ error }}</AlertDescription></Alert><Alert v-if="success"><AlertDescription>{{ success }}</AlertDescription></Alert>
          <ReviewDialog v-model="showCreate" title="Новое заключение" :busy="saving">
          <form v-if="canCreate" class="space-y-3" @submit.prevent="create">
            <Label for="assessment-recommendation">Рекомендация</Label><select id="assessment-recommendation" v-model="recommendation" required class="h-9 w-full rounded-md border bg-background px-2 text-sm"><option value="" disabled>Выберите рекомендацию</option><option v-for="item in recommendations" :key="item" :value="item">{{ labels[item] }}</option></select>
            <Label for="assessment-comment">Комментарий</Label><Textarea id="assessment-comment" v-model="comment" required maxlength="10000" rows="5" /><p class="text-xs text-muted-foreground">{{ comment.length }} / 10000</p>
            <Alert v-if="error" variant="destructive"><AlertDescription>{{ error }}</AlertDescription></Alert>
            <Button type="submit" :disabled="saving || !valid">Опубликовать</Button>
          </form>
          </ReviewDialog>

          <Alert v-if="loadError" variant="destructive"><AlertDescription>{{ loadError.message }} <Button size="sm" variant="ghost" :disabled="loading" @click="refetch()">Повторить</Button></AlertDescription></Alert><p v-else-if="loading && !assessments" class="text-sm text-muted-foreground">Загрузка…</p><p v-else-if="!assessments?.content.length" class="text-sm text-muted-foreground">Заключений пока нет.</p>
          <article v-for="item in assessments?.content ?? []" :key="item.id" class="space-y-2 border-b border-border py-3"><Badge variant="secondary">{{ labels[item.recommendation] }}</Badge><p class="whitespace-pre-wrap break-words text-sm">{{ item.comment }}</p><p class="text-xs text-muted-foreground">{{ new Date(item.createdAt).toLocaleString('ru-RU') }}</p><p class="break-all text-xs text-muted-foreground">Эксперт: <ProfileDisplayName :user-id="item.expertId" /></p></article>
          <div v-if="page > 0 || (assessments?.page.totalPages ?? 0) > 1" class="flex items-center justify-between gap-2 text-sm"><Button variant="outline" size="sm" :disabled="page === 0 || loading" @click="page--">Назад</Button><span>{{ page + 1 }} / {{ Math.max(1, assessments?.page.totalPages ?? 1) }}</span><Button variant="outline" size="sm" :disabled="!assessments || page + 1 >= assessments.page.totalPages || loading" @click="page++">Далее</Button></div>
        </template>
      </CardContent>
    </Card>
  </section>
</template>
