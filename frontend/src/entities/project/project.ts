import { useQuery } from '@tanstack/vue-query'
import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { projectApi } from './api'
import type { ProjectListParams } from './types'

export type { Project, ProjectPage } from './types'

export function useProjects(
  path: MaybeRefOrGetter<'/projects' | '/projects/owned'> = '/projects',
  params: MaybeRefOrGetter<ProjectListParams> = {},
) {
  return useQuery({
    queryKey: computed(() => ['projects', toValue(path), toValue(params)]),
    queryFn: () => toValue(path) === '/projects/owned'
      ? projectApi.getOwned(toValue(params))
      : projectApi.getAll(toValue(params)),
  })
}

export function useProject(id: MaybeRefOrGetter<string>) {
  return useQuery({
    queryKey: computed(() => ['project', toValue(id)]),
    queryFn: () => projectApi.getById(toValue(id)),
    enabled: computed(() => Boolean(toValue(id))),
  })
}
