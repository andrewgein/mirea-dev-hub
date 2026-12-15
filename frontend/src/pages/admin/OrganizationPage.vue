<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { organizationApi, organizationLabels, organizationTypes, parentTypes, type OrganizationUnit, type OrganizationType } from '@/entities/organization/api'
import { useRoles } from '@/entities/session/roles'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Alert, AlertDescription } from '@/components/ui/alert'

const client = useQueryClient()
const { data: session, isAdmin, isPending: sessionPending } = useRoles()
const key = computed(() => ['organization-units', session.value?.id])
const { data: units, isPending, error: loadError, refetch } = useQuery({
  queryKey: key, queryFn: organizationApi.getAll,
  enabled: computed(() => isAdmin.value && !!session.value?.id), retry: false,
})
const filter = ref('')
const selected = ref<OrganizationUnit | null>(null)
const editing = ref(false)
const type = ref<OrganizationType>('UNIVERSITY')
const name = ref('')
const code = ref('')
const parentId = ref('')
const saving = ref(false)
const error = ref('')
const message = ref('')
const byId = computed(() => new Map((units.value ?? []).map(unit => [unit.id, unit])))
const eligibleParents = computed(() => (units.value ?? []).filter(unit => parentTypes[type.value].includes(unit.type)))
watch(type, () => { if (!selected.value && !eligibleParents.value.some(unit => unit.id === parentId.value)) parentId.value = '' })
const rows = computed(() => {
  const all = units.value ?? []
  const children = new Map<string | null, OrganizationUnit[]>()
  for (const unit of all) {
    const parent = unit.parentId && byId.value.has(unit.parentId) ? unit.parentId : null
    const group = children.get(parent) ?? []
    group.push(unit); children.set(parent, group)
  }
  const result: { unit: OrganizationUnit; depth: number }[] = []
  const seen = new Set<string>()
  function visit(unit: OrganizationUnit, depth: number) {
    if (seen.has(unit.id)) return
    seen.add(unit.id); result.push({ unit, depth })
    for (const child of children.get(unit.id) ?? []) visit(child, depth + 1)
  }
  for (const root of children.get(null) ?? []) visit(root, 0)
  for (const unit of all) visit(unit, 0)
  const q = filter.value.trim().toLowerCase()
  return q ? result.filter(({ unit }) => `${unit.name} ${unit.code} ${organizationLabels[unit.type]}`.toLowerCase().includes(q)) : result
})
function open(unit: OrganizationUnit | null) {
  selected.value = unit; editing.value = true; error.value = ''; message.value = ''
  type.value = unit?.type ?? ((units.value ?? []).length ? 'INSTITUTE' : 'UNIVERSITY')
  name.value = unit?.name ?? ''; code.value = unit?.code ?? ''; parentId.value = unit?.parentId ?? ''
}
function close() { editing.value = false; selected.value = null; error.value = '' }
async function save() {
  if (!isAdmin.value || saving.value || !name.value.trim() || !code.value.trim()) return
  if (!selected.value && type.value !== 'UNIVERSITY' && !eligibleParents.value.some(unit => unit.id === parentId.value)) return
  saving.value = true; error.value = ''; message.value = ''
  try {
    const fields = { name: name.value.trim(), code: code.value.trim() }
    if (selected.value) await organizationApi.update(selected.value.id, fields)
    else await organizationApi.create({ ...fields, type: type.value, parentId: type.value === 'UNIVERSITY' ? null : parentId.value })
    await client.invalidateQueries({ queryKey: ['organization-units'] })
    close(); message.value = 'Подразделение сохранено.'
  } catch (err) { error.value = err instanceof Error ? err.message : 'Не удалось сохранить подразделение' }
  finally { saving.value = false }
}
</script>

<template>
  <section class="space-y-5">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <h1 class="text-2xl font-semibold tracking-tight">Организационная структура</h1>
      <Button v-if="isAdmin" :disabled="saving || isPending || !!loadError" @click="open(null)">Добавить подразделение</Button>
    </div>
    <p v-if="sessionPending" class="text-muted-foreground">Загрузка…</p>
    <p v-else-if="!isAdmin" class="text-muted-foreground">Недостаточно прав.</p>
    <p v-else-if="isPending" class="text-muted-foreground">Загрузка…</p>
    <Alert v-else-if="loadError" variant="destructive"><AlertDescription>{{ loadError.message }} <Button variant="ghost" size="sm" @click="refetch()">Повторить</Button></AlertDescription></Alert>
    <template v-else>
      <Alert v-if="message"><AlertDescription>{{ message }}</AlertDescription></Alert>
      <Card v-if="editing">
        <CardHeader><CardTitle>{{ selected ? 'Редактирование подразделения' : 'Новое подразделение' }}</CardTitle></CardHeader>
        <CardContent>
          <form class="space-y-4" @submit.prevent="save">
            <Alert v-if="error" variant="destructive"><AlertDescription>{{ error }}</AlertDescription></Alert>
            <fieldset :disabled="saving" class="space-y-3">
              <div class="space-y-1"><Label for="org-type">Тип</Label><select id="org-type" v-model="type" :disabled="!!selected" class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm"><option v-for="item in organizationTypes" :key="item" :value="item">{{ organizationLabels[item] }}</option></select></div>
              <div v-if="type !== 'UNIVERSITY'" class="space-y-1">
                <Label for="org-parent">Вышестоящее подразделение</Label>
                <select id="org-parent" v-model="parentId" required :disabled="!!selected" class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm"><option value="" disabled>Выберите подразделение</option><option v-for="item in eligibleParents" :key="item.id" :value="item.id">{{ item.name }} ({{ item.code }})</option></select>
                <p v-if="!eligibleParents.length" class="text-xs text-muted-foreground">Сначала создайте вышестоящее подразделение.</p>
              </div>
              <div class="space-y-1"><Label for="org-name">Название</Label><Input id="org-name" v-model="name" required maxlength="255" /></div>
              <div class="space-y-1"><Label for="org-code">Код</Label><Input id="org-code" v-model="code" required maxlength="64" /></div>
            </fieldset>
            <div class="flex gap-2"><Button type="submit" :disabled="saving || !name.trim() || !code.trim() || (!selected && type !== 'UNIVERSITY' && !parentId)">Сохранить</Button><Button type="button" variant="outline" :disabled="saving" @click="close">Отмена</Button></div>
          </form>
        </CardContent>
      </Card>
      <Input v-model="filter" placeholder="Поиск по названию или коду" aria-label="Поиск подразделений" />
      <p v-if="!rows.length" class="text-sm text-muted-foreground">Подразделения не найдены.</p>
      <div v-else class="divide-y border-y">
        <button v-for="row in rows" :key="row.unit.id" type="button" :disabled="saving" class="flex w-full items-center justify-between gap-3 py-3 pr-2 text-left hover:bg-muted/50" :style="{ paddingLeft: `${Math.min(row.depth, 6) * 16 + 8}px` }" @click="open(row.unit)">
          <span class="min-w-0"><span class="block break-words font-medium">{{ row.unit.name }}</span><span class="text-xs text-muted-foreground">{{ organizationLabels[row.unit.type] }} · {{ row.unit.code }}</span></span>
          <span class="shrink-0 text-xs text-muted-foreground">Изменить</span>
        </button>
      </div>
    </template>
  </section>
</template>
