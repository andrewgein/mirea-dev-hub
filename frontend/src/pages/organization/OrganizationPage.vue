<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { Building2, Plus, Pencil, ChevronRight } from 'lucide-vue-next'
import { useSession } from '@/entities/session/session'
import { organizationApi } from '@/entities/organization/api'
import {
  allowedParentTypes, organizationUnitTypes, organizationUnitTypeLabels as labels,
} from '@/entities/organization/types'
import type { OrganizationUnit, OrganizationUnitType } from '@/entities/organization/types'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Skeleton } from '@/components/ui/skeleton'

const queryClient = useQueryClient()
const { data: session } = useSession()
const isAdmin = computed(() => session.value?.roles?.includes('ADMIN') ?? false)
const { data: units, isLoading, error: listError } = useQuery({
  queryKey: ['organization', 'units'],
  queryFn: () => organizationApi.getAll(),
})
const selectedId = ref('')
const selectedQuery = useQuery({
  queryKey: computed(() => ['organization', 'unit', selectedId.value]),
  queryFn: ({ queryKey }) => organizationApi.getById(String(queryKey[2])),
  enabled: computed(() => Boolean(selectedId.value)),
})
const childrenQuery = useQuery({
  queryKey: computed(() => ['organization', 'children', selectedId.value]),
  queryFn: ({ queryKey }) => organizationApi.getChildren(String(queryKey[2])),
  enabled: computed(() => Boolean(selectedId.value)),
})
const selected = selectedQuery.data
const children = childrenQuery.data
const selectedError = selectedQuery.error
const childrenError = childrenQuery.error
const selectedLoading = selectedQuery.isLoading
const childrenLoading = childrenQuery.isLoading

const typeFilter = ref<OrganizationUnitType | ''>('')
const search = ref('')
const allUnits = computed(() => units.value ?? [])
const byId = computed(() => new Map(allUnits.value.map(unit => [unit.id, unit])))
const parentName = computed(() => {
  const id = selected.value?.parentId
  return id ? byId.value.get(id)?.name ?? id : '—'
})

// Derive a tree from the complete list; keep a guard against invalid cyclic data.
const rows = computed(() => {
  const result: { unit: OrganizationUnit; depth: number }[] = []
  const seen = new Set<string>()
  const byParent = new Map<string | null, OrganizationUnit[]>()
  for (const unit of allUnits.value) {
    const parent = unit.parentId && byId.value.has(unit.parentId) ? unit.parentId : null
    const siblings = byParent.get(parent) ?? []
    siblings.push(unit)
    byParent.set(parent, siblings)
  }
  function visit(unit: OrganizationUnit, depth: number) {
    if (seen.has(unit.id)) return
    seen.add(unit.id)
    result.push({ unit, depth })
    for (const child of byParent.get(unit.id) ?? []) visit(child, depth + 1)
  }
  for (const unit of byParent.get(null) ?? []) visit(unit, 0)
  for (const unit of allUnits.value) visit(unit, 0)
  const q = search.value.trim().toLocaleLowerCase()
  return result.filter(({ unit }) =>
    (!typeFilter.value || unit.type === typeFilter.value) &&
    (!q || `${unit.name} ${unit.code}`.toLocaleLowerCase().includes(q)),
  )
})

const mode = ref<'create' | 'edit' | null>(null)
const formType = ref<OrganizationUnitType>('UNIVERSITY')
const name = ref('')
const code = ref('')
const parentId = ref('')
const editingId = ref('')
const saving = ref(false)
const error = ref('')
const message = ref('')
const possibleParents = computed(() => allUnits.value.filter(unit => allowedParentTypes[formType.value].includes(unit.type)))
watch(formType, () => {
  if (mode.value === 'create' && !possibleParents.value.some(unit => unit.id === parentId.value)) parentId.value = ''
})
const valid = computed(() => Boolean(
  name.value.trim() && name.value.trim().length <= 255 &&
  code.value.trim() && code.value.trim().length <= 64 &&
  (mode.value === 'edit' || formType.value === 'UNIVERSITY' || possibleParents.value.some(unit => unit.id === parentId.value)),
))

function selectUnit(id: string) {
  if (saving.value) return
  mode.value = null
  error.value = ''
  message.value = ''
  selectedId.value = id
}
function startCreate() {
  if (!isAdmin.value || saving.value) return
  mode.value = 'create'
  formType.value = selected.value?.type === 'UNIVERSITY' ? 'INSTITUTE' : 'UNIVERSITY'
  parentId.value = formType.value === 'INSTITUTE' ? selected.value?.id ?? '' : ''
  name.value = ''
  code.value = ''
  error.value = ''
  message.value = ''
}
function startEdit() {
  if (!isAdmin.value || !selected.value || saving.value) return
  const unit = selected.value
  editingId.value = unit.id
  formType.value = unit.type
  name.value = unit.name
  code.value = unit.code
  parentId.value = unit.parentId ?? ''
  mode.value = 'edit'
  error.value = ''
  message.value = ''
}
async function save() {
  if (!isAdmin.value || !mode.value || !valid.value || saving.value) return
  saving.value = true
  error.value = ''
  message.value = ''
  try {
    const request = { name: name.value.trim(), code: code.value.trim() }
    const unit = mode.value === 'create'
      ? await organizationApi.create({ ...request, type: formType.value, parentId: formType.value === 'UNIVERSITY' ? null : parentId.value })
      : await organizationApi.update(editingId.value, request)
    queryClient.setQueryData(['organization', 'unit', unit.id], unit)
    selectedId.value = unit.id
    mode.value = null
    message.value = 'Подразделение сохранено.'
    await queryClient.invalidateQueries({ queryKey: ['organization'] })
  } catch (err) {
    error.value = err instanceof Error ? err.message : 'Не удалось сохранить подразделение'
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <section class="space-y-6">
    <div class="flex flex-wrap items-end justify-between gap-4">
      <div>
        <h1 class="text-3xl font-semibold tracking-tight">Подразделения</h1>
        <p class="mt-2 text-muted-foreground">Структура РТУ МИРЭА</p>
      </div>
      <Button v-if="isAdmin" :disabled="saving || isLoading || !!listError" @click="startCreate">
        <Plus class="size-4" /> Добавить подразделение
      </Button>
    </div>
    <Alert v-if="listError" variant="destructive">
      <AlertTitle>Не удалось загрузить подразделения</AlertTitle>
      <AlertDescription>{{ listError.message }}</AlertDescription>
    </Alert>
    <div class="grid items-start gap-6 lg:grid-cols-2">
      <Card>
        <CardHeader><CardTitle>Организационная структура</CardTitle></CardHeader>
        <CardContent class="space-y-4">
          <Input v-model="search" placeholder="Название или код" aria-label="Поиск подразделений" />
          <select v-model="typeFilter" class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm" aria-label="Тип подразделения">
            <option value="">Все типы</option>
            <option v-for="type in organizationUnitTypes" :key="type" :value="type">{{ labels[type] }}</option>
          </select>
          <div v-if="isLoading" class="space-y-2"><Skeleton v-for="i in 4" :key="i" class="h-12 w-full" /></div>
          <p v-else-if="!rows.length && !listError" class="py-6 text-center text-sm text-muted-foreground">Подразделения не найдены.</p>
          <div v-else class="space-y-1">
            <button v-for="row in rows" :key="row.unit.id" type="button"
              class="flex w-full items-center gap-2 rounded-md p-2 text-left text-sm hover:bg-muted disabled:opacity-50"
              :class="{ 'bg-muted': selectedId === row.unit.id }" :aria-pressed="selectedId === row.unit.id"
              :style="{ paddingLeft: `${8 + Math.min(row.depth, 8) * 14}px` }" :disabled="saving" @click="selectUnit(row.unit.id)">
              <Building2 class="size-4 shrink-0 text-muted-foreground" />
              <span class="min-w-0 flex-1 break-words"><span class="block font-medium">{{ row.unit.name }}</span><span class="text-xs text-muted-foreground">{{ row.unit.code }} · {{ labels[row.unit.type] }}</span></span>
              <ChevronRight class="size-4 shrink-0 text-muted-foreground" />
            </button>
          </div>
        </CardContent>
      </Card>
      <div class="space-y-6">
        <Alert v-if="message"><AlertTitle>{{ message }}</AlertTitle></Alert>
        <Card v-if="mode && isAdmin">
          <CardHeader><CardTitle>{{ mode === 'create' ? 'Новое подразделение' : 'Редактирование подразделения' }}</CardTitle></CardHeader>
          <CardContent>
            <form class="space-y-4" @submit.prevent="save">
              <div class="space-y-2"><Label for="unit-type">Тип</Label>
                <select id="unit-type" v-model="formType" :disabled="mode === 'edit' || saving" class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm">
                  <option v-for="type in organizationUnitTypes" :key="type" :value="type">{{ labels[type] }}</option>
                </select>
              </div>
              <div class="space-y-2"><Label for="unit-name">Название</Label><Input id="unit-name" v-model="name" required maxlength="255" :disabled="saving" /></div>
              <div class="space-y-2"><Label for="unit-code">Код</Label><Input id="unit-code" v-model="code" required maxlength="64" :disabled="saving" /></div>
              <div v-if="mode === 'create' && formType !== 'UNIVERSITY'" class="space-y-2">
                <Label for="unit-parent">Родительское подразделение</Label>
                <select id="unit-parent" v-model="parentId" required :disabled="saving" class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm">
                  <option value="" disabled>Выберите подразделение</option>
                  <option v-for="unit in possibleParents" :key="unit.id" :value="unit.id">{{ unit.name }} ({{ unit.code }})</option>
                </select>
                <p v-if="!possibleParents.length" class="text-sm text-muted-foreground">Сначала создайте подходящее родительское подразделение.</p>
              </div>
              <p v-if="mode === 'edit'" class="text-xs text-muted-foreground">Тип и родитель не изменяются через существующий API.</p>
              <Alert v-if="error" variant="destructive"><AlertTitle>Ошибка</AlertTitle><AlertDescription>{{ error }}</AlertDescription></Alert>
              <div class="flex flex-wrap gap-2"><Button type="submit" :disabled="saving || !valid">{{ saving ? 'Сохранение…' : 'Сохранить' }}</Button><Button type="button" variant="outline" :disabled="saving" @click="mode = null">Отмена</Button></div>
            </form>
          </CardContent>
        </Card>
        <Card v-else>
          <CardHeader><CardTitle>Подразделение</CardTitle><CardDescription>Выберите элемент структуры для просмотра.</CardDescription></CardHeader>
          <CardContent class="space-y-4">
            <Skeleton v-if="selectedLoading" class="h-32 w-full" />
            <Alert v-else-if="selectedError" variant="destructive"><AlertTitle>Ошибка загрузки</AlertTitle><AlertDescription>{{ selectedError.message }}</AlertDescription></Alert>
            <template v-else-if="selected">
              <div class="flex flex-wrap items-start justify-between gap-2"><div class="min-w-0"><h2 class="break-words font-semibold">{{ selected.name }}</h2><Badge variant="secondary" class="mt-2">{{ labels[selected.type] }}</Badge></div><Button v-if="isAdmin" variant="outline" size="sm" @click="startEdit"><Pencil class="size-4" /> Изменить</Button></div>
              <dl class="space-y-3 text-sm"><div><dt class="text-muted-foreground">Код</dt><dd>{{ selected.code }}</dd></div><div><dt class="text-muted-foreground">Родитель</dt><dd>{{ parentName }}</dd></div><div><dt class="text-muted-foreground">UUID</dt><dd class="break-all font-mono text-xs">{{ selected.id }}</dd></div></dl>
              <div class="space-y-2 border-t pt-4"><h3 class="font-medium">Дочерние подразделения</h3>
                <Skeleton v-if="childrenLoading" class="h-12 w-full" />
                <Alert v-else-if="childrenError" variant="destructive"><AlertTitle>Ошибка загрузки</AlertTitle><AlertDescription>{{ childrenError.message }}</AlertDescription></Alert>
                <p v-else-if="!children?.length" class="text-sm text-muted-foreground">Нет дочерних подразделений.</p>
                <button v-for="child in children ?? []" :key="child.id" type="button" class="flex w-full items-center justify-between gap-2 rounded-md border p-2 text-left text-sm hover:bg-muted" @click="selectUnit(child.id)"><span>{{ child.name }} ({{ child.code }})</span><ChevronRight class="size-4 shrink-0" /></button>
              </div>
            </template>
            <p v-else class="text-sm text-muted-foreground">Подразделение не выбрано.</p>
          </CardContent>
        </Card>
      </div>
    </div>
  </section>
</template>
