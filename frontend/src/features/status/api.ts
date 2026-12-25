import { keepPreviousData, useQuery } from '@tanstack/react-query'
import type { UseQueryResult } from '@tanstack/react-query'
import type { z } from 'zod'
import { checkDetailsSchema, statusViewSchema } from './model'
import type { CheckDetails, HistoryRange, StatusView } from './model'

export const REFRESH_SECONDS = 30

const MILLIS_PER_SECOND = 1000

const REFRESH_MILLIS = REFRESH_SECONDS * MILLIS_PER_SECOND

// Paths are relative, so a reverse proxy may serve the page under any prefix.
async function getJson<T>(path: string, schema: z.ZodType<T>): Promise<T> {
  const response = await fetch(path)
  if (!response.ok) {
    throw new Error(`HTTP ${String(response.status)}`)
  }
  return schema.parse(await response.json())
}

/** The page of one range; the previous one stays visible while another loads. */
export function useStatus(range: HistoryRange): UseQueryResult<StatusView> {
  return useQuery({
    queryKey: ['status', range],
    queryFn: () => getJson(`api/status?range=${range}`, statusViewSchema),
    refetchInterval: REFRESH_MILLIS,
    placeholderData: keepPreviousData,
  })
}

export function useCheckDetails(source: string, id: string): UseQueryResult<CheckDetails> {
  return useQuery({
    queryKey: ['check', source, id],
    queryFn: () => {
      const path = `api/checks/${encodeURIComponent(source)}/${encodeURIComponent(id)}`
      return getJson(path, checkDetailsSchema)
    },
    refetchInterval: REFRESH_MILLIS,
  })
}
