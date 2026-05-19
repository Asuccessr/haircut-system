import type { LocationQuery, LocationQueryRaw } from 'vue-router'

import type { ServiceQuery, SortOption } from '@/types/models'

const fallbackPageSize = 6

export function parseServiceQuery(query: LocationQuery): ServiceQuery {
  return {
    keyword: typeof query.keyword === 'string' ? query.keyword : '',
    category: typeof query.category === 'string' ? query.category : '',
    homeService: query.homeService === 'true',
    merchantId: typeof query.merchantId === 'string' ? query.merchantId : '',
    sort: (typeof query.sort === 'string' ? query.sort : 'popular') as SortOption,
    page: Number(query.page ?? 1) || 1,
    pageSize: Number(query.pageSize ?? fallbackPageSize) || fallbackPageSize,
  }
}

export function buildServiceQuery(query: ServiceQuery): LocationQueryRaw {
  return {
    keyword: query.keyword || undefined,
    category: query.category || undefined,
    homeService: query.homeService ? 'true' : undefined,
    merchantId: query.merchantId || undefined,
    sort: query.sort || 'popular',
    page: query.page && query.page > 1 ? String(query.page) : undefined,
    pageSize: query.pageSize && query.pageSize !== fallbackPageSize ? String(query.pageSize) : undefined,
  }
}
