import { apiClient } from './client'
import { ApiRequestError, isApiRequestError } from './errors'
import { getUserInfo } from './user'

import type {
  CouponSummary,
  HomeIndexData,
  MerchantServiceInput,
  MerchantSummary,
  PagedResult,
  ServiceCategory,
  ServiceDetail,
  ServiceQuery,
  ServiceSummary,
  SortOption,
} from '@/types/models'

interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

interface PageResultRaw<T> {
  items?: T[] | null
  total?: number | string | null
  page?: number | string | null
  pageSize?: number | string | null
}

interface ServiceCategoryVO {
  id?: number | string | null
  name?: string | null
  icon?: string | null
}

interface ServiceListItemVO {
  serviceId?: number | string | null
  merchantId?: number | string | null
  merchantName?: string | null
  categoryId?: number | string | null
  serviceName?: string | null
  coverUrl?: string | null
  price?: number | string | null
  duration?: number | string | null
  supportHomeService?: number | string | null
  salesCount?: number | string | null
  tags?: string[] | null
}

interface ServiceDetailVO extends ServiceListItemVO {
  categoryName?: string | null
  description?: string | null
  mediaUrls?: string[] | null
}

interface ServiceCreatePayload {
  categoryId: number
  serviceName: string
  coverUrl?: string
  description?: string
  price: number
  duration: number
  supportHomeService: 0 | 1
  tags?: string[]
  mediaUrls?: string[]
}

const CATEGORY_ICONS = ['✂️', '🎨', '✨', '🧴', '💇']
const COVER_GRADIENTS = [
  'from-amber-100 to-orange-100',
  'from-rose-100 to-orange-100',
  'from-slate-100 to-stone-200',
  'from-teal-100 to-cyan-100',
  'from-yellow-100 to-amber-200',
]
const MERCHANT_HERO_GRADIENTS = [
  'from-stone-700 to-amber-500',
  'from-zinc-700 to-orange-500',
  'from-slate-700 to-amber-500',
]

function ensureSuccess<T>(payload: ApiResponse<T>, fallbackMessage: string, status?: number) {
  if (!payload || payload.code !== 200) {
    throw new ApiRequestError(payload?.message || fallbackMessage, {
      status,
      code: payload?.code,
    })
  }

  return payload.data
}

function toNumber(value: number | string | null | undefined): number {
  if (typeof value === 'number') {
    return Number.isFinite(value) ? value : 0
  }

  if (typeof value === 'string' && value.trim()) {
    const parsed = Number(value)
    return Number.isNaN(parsed) ? 0 : parsed
  }

  return 0
}

function toOptionalPositiveNumber(value: string | number | null | undefined) {
  const parsed = toNumber(value)
  return parsed > 0 ? parsed : undefined
}

function normalizeSort(sort?: SortOption) {
  if (sort === 'price_asc' || sort === 'price_desc') {
    return sort
  }

  return 'popular'
}

function buildServiceQueryParams(query: ServiceQuery) {
  const params: Record<string, string | number> = {
    pageNum: Math.max(1, query.page ?? 1),
    pageSize: Math.max(1, query.pageSize ?? 10),
    sort: normalizeSort(query.sort),
  }

  const keyword = query.keyword?.trim()
  if (keyword) {
    params.keyword = keyword
  }

  const categoryId = toOptionalPositiveNumber(query.category)
  if (categoryId) {
    params.categoryId = categoryId
  }

  const merchantId = toOptionalPositiveNumber(query.merchantId)
  if (merchantId) {
    params.merchantId = merchantId
  }

  if (query.homeService) {
    params.supportHomeService = 1
  }

  return params
}

function normalizeTextArray(values?: string[] | null) {
  if (!Array.isArray(values)) {
    return []
  }

  return values
    .map((value) => value?.trim())
    .filter((value): value is string => Boolean(value))
}

function pickGradient(seed: string, gradients: string[]) {
  const parsed = toNumber(seed)
  const index = Math.abs(parsed) % gradients.length
  return gradients[index] ?? gradients[0] ?? 'from-slate-100 to-stone-200'
}

function mapCategory(item: ServiceCategoryVO, index: number): ServiceCategory {
  const icon = item.icon?.trim()
  return {
    id: String(item.id ?? index + 1),
    name: item.name?.trim() || `分类 ${index + 1}`,
    icon: icon || CATEGORY_ICONS[index % CATEGORY_ICONS.length] || '✂️',
    description: '服务分类已接入后端，更多分类描述会逐步完善。',
  }
}

function mapServiceSummary(item: ServiceListItemVO): ServiceSummary {
  const id = String(item.serviceId ?? '')
  const merchantId = String(item.merchantId ?? '')
  const merchantName = item.merchantName?.trim() || '商家信息待完善'
  const tags = normalizeTextArray(item.tags)
  const popularity = toNumber(item.salesCount)

  return {
    id,
    name: item.serviceName?.trim() || '未命名服务',
    categoryId: String(item.categoryId ?? ''),
    categoryName: '精选服务',
    coverUrl: item.coverUrl?.trim() || '',
    price: toNumber(item.price),
    durationMinutes: toNumber(item.duration),
    supportsHomeService: toNumber(item.supportHomeService) === 1,
    merchantId,
    merchantName,
    rating: 4.8,
    reviewCount: Math.max(0, Math.round(popularity / 3)),
    popularity,
    coverGradient: pickGradient(id || merchantId, COVER_GRADIENTS),
    shortDescription: tags.length ? `风格标签：${tags.slice(0, 2).join(' / ')}` : '专业发型师服务，支持在线预约。',
    highlight: toNumber(item.supportHomeService) === 1 ? '支持上门' : '到店优先',
    tags,
  }
}

function mapServiceDetail(item: ServiceDetailVO): ServiceDetail {
  const summary = mapServiceSummary(item)
  const mediaUrls = normalizeTextArray(item.mediaUrls)
  const gallery = [item.coverUrl?.trim(), ...mediaUrls].filter((value): value is string => Boolean(value))
  const tags = summary.tags.length ? summary.tags : ['预约服务']

  return {
    ...summary,
    categoryName: item.categoryName?.trim() || summary.categoryName,
    description: item.description?.trim() || '服务详情完善中，建议先咨询商家确认发型诉求。',
    idealFor: tags.slice(0, 3).map((tag) => `适合偏好「${tag}」风格的人群`),
    processSteps: ['到店沟通发型诉求', '设计并执行服务流程', '确认效果并给出打理建议'],
    gallery: gallery.length ? gallery : ['from-amber-100 to-orange-100', 'from-slate-100 to-stone-200'],
    policies: ['如需改约请提前 2 小时联系商家', '上门服务请确认地址与联系电话可用'],
    merchant: {
      id: summary.merchantId,
      name: summary.merchantName,
      rating: summary.rating,
      reviewCount: summary.reviewCount,
      address: '门店地址待完善',
      district: item.categoryName?.trim() || '附近门店',
      distanceLabel: '距离待补充',
      supportsHomeService: summary.supportsHomeService,
      specialties: tags.slice(0, 4),
      openHours: '10:00 - 21:00',
      phone: '联系方式待补充',
      responseTime: '平均 10 分钟内响应',
      heroGradient: pickGradient(summary.merchantId, MERCHANT_HERO_GRADIENTS),
      shortBio: summary.shortDescription,
    },
  }
}

function mapPageResult<T>(raw: PageResultRaw<T>) {
  return {
    items: Array.isArray(raw.items) ? raw.items : [],
    total: toNumber(raw.total),
    page: Math.max(1, toNumber(raw.page) || 1),
    pageSize: Math.max(1, toNumber(raw.pageSize) || 10),
  }
}

function buildHomeCoupons(): CouponSummary[] {
  return [
    {
      id: 'catalog-pending-coupon',
      title: '优惠券模块开发中',
      amount: 0,
      minimumSpend: 0,
      description: '优惠券数据接口正在联调，近期将切换为真实可领取数据。',
      expiresAt: '长期',
      badge: '后端联调中',
    },
  ]
}

function buildHomeFaqs() {
  return [
    { question: '为什么有些模块显示开发中？', answer: '当前页面已接入真实服务分类与服务数据，其他模块会按后端进度逐步切换。' },
    { question: '现在可以预约吗？', answer: '可以浏览并选择服务，结算与支付链路会继续按接口完成情况逐步接入。' },
  ]
}

function buildHomeSteps() {
  return [
    { title: '挑选服务', description: '按分类与关键词快速筛选服务。' },
    { title: '查看详情', description: '确认价格、时长与是否支持上门。' },
    { title: '进入预约', description: '在详情页直接进入预约与咨询入口。' },
  ]
}

function buildFeaturedMerchants(services: ServiceSummary[]): MerchantSummary[] {
  const seen = new Set<string>()
  const merchants: MerchantSummary[] = []

  for (const service of services) {
    if (!service.merchantId || seen.has(service.merchantId)) {
      continue
    }

    seen.add(service.merchantId)
    merchants.push({
      id: service.merchantId,
      name: service.merchantName,
      rating: service.rating,
      reviewCount: service.reviewCount,
      address: '门店地址待完善',
      district: service.categoryName,
      distanceLabel: '附近',
      supportsHomeService: service.supportsHomeService,
      specialties: service.tags.slice(0, 3),
      openHours: '10:00 - 21:00',
      phone: '联系方式待补充',
      responseTime: '平均 10 分钟内响应',
      heroGradient: pickGradient(service.merchantId, MERCHANT_HERO_GRADIENTS),
      shortBio: service.shortDescription,
    })

    if (merchants.length >= 4) {
      break
    }
  }

  if (merchants.length === 0) {
    merchants.push({
      id: 'pending-merchant',
      name: '商家推荐模块联调中',
      rating: 4.8,
      reviewCount: 0,
      address: '门店信息即将上线',
      district: '推荐位',
      distanceLabel: '待更新',
      supportsHomeService: false,
      specialties: ['真实商家数据接入中'],
      openHours: '营业时间待补充',
      phone: '联系方式待补充',
      responseTime: '响应时间待补充',
      heroGradient: MERCHANT_HERO_GRADIENTS[0] || 'from-stone-700 to-amber-500',
      shortBio: '当前页面已接入服务数据，商家推荐区会随着后端接口同步切换为真实内容。',
    })
  }

  return merchants
}

function resolveServiceId(serviceId: string) {
  const value = toOptionalPositiveNumber(serviceId)
  if (!value) {
    throw new ApiRequestError('服务ID不合法，请刷新后重试。', { status: 400, code: 400 })
  }
  return value
}

function mapCreatePayload(payload: MerchantServiceInput): ServiceCreatePayload {
  const categoryId = toOptionalPositiveNumber(payload.categoryId)
  if (!categoryId) {
    throw new ApiRequestError('请选择服务分类。', { status: 400, code: 400 })
  }

  const serviceName = payload.serviceName?.trim()
  if (!serviceName) {
    throw new ApiRequestError('服务名称不能为空。', { status: 400, code: 400 })
  }

  if (payload.price <= 0) {
    throw new ApiRequestError('服务价格必须大于 0。', { status: 400, code: 400 })
  }

  if (payload.duration <= 0) {
    throw new ApiRequestError('服务时长必须大于 0。', { status: 400, code: 400 })
  }

  return {
    categoryId,
    serviceName,
    coverUrl: payload.coverUrl?.trim() || undefined,
    description: payload.description?.trim() || undefined,
    price: payload.price,
    duration: payload.duration,
    supportHomeService: payload.supportHomeService ? 1 : 0,
    tags: normalizeTextArray(payload.tags),
    mediaUrls: normalizeTextArray(payload.mediaUrls),
  }
}

export async function getServiceCategories(): Promise<ServiceCategory[]> {
  const response = await apiClient.get<ApiResponse<ServiceCategoryVO[]>>('/catalog/categories')
  const data = ensureSuccess(response.data, '加载服务分类失败，请稍后重试。', response.status)
  const categories = Array.isArray(data) ? data : []
  return categories.map((item, index) => mapCategory(item, index))
}

export async function getServices(query: ServiceQuery): Promise<PagedResult<ServiceSummary>> {
  const response = await apiClient.get<ApiResponse<PageResultRaw<ServiceListItemVO>>>('/catalog/services', {
    params: buildServiceQueryParams(query),
  })
  const data = ensureSuccess(response.data, '加载服务列表失败，请稍后重试。', response.status)
  const pageResult = mapPageResult(data ?? {})

  return {
    ...pageResult,
    items: pageResult.items.map((item) => mapServiceSummary(item)),
  }
}

export async function getServiceDetail(serviceId: string): Promise<ServiceDetail | null> {
  const response = await apiClient.get<ApiResponse<ServiceDetailVO>>(`/catalog/services/${resolveServiceId(serviceId)}`)
  const data = ensureSuccess(response.data, '加载服务详情失败，请稍后重试。', response.status)
  if (!data) {
    return null
  }

  return mapServiceDetail(data)
}

export async function getHomeIndex(): Promise<HomeIndexData> {
  const [categories, servicePage] = await Promise.all([
    getServiceCategories(),
    getServices({
      sort: 'popular',
      page: 1,
      pageSize: 6,
    }),
  ])

  const hotServices = servicePage.items
  const featuredMerchants = buildFeaturedMerchants(hotServices)
  const categoryNames = categories.map((item) => item.name).slice(0, 4)
  const popularSearches = categoryNames.length ? categoryNames : ['染发', '剪发', '上门理发']

  return {
    categories,
    hotServices,
    featuredMerchants,
    coupons: buildHomeCoupons(),
    popularSearches,
    steps: buildHomeSteps(),
    faqs: buildHomeFaqs(),
    heroStats: [
      { label: '可预约服务', value: String(servicePage.total) },
      { label: '服务分类', value: String(categories.length) },
      { label: '联调状态', value: '持续接入中' },
    ],
  }
}

export async function saveMerchantService(payload: MerchantServiceInput): Promise<void> {
  const requestPayload = mapCreatePayload(payload)
  const response = await apiClient.post<ApiResponse<null>>('/merchant/catalog/add', requestPayload)
  ensureSuccess(response.data, '保存商家服务失败，请稍后重试。', response.status)
}

export async function deleteMerchantService(serviceId: string): Promise<void> {
  const resolvedServiceId = resolveServiceId(serviceId)

  try {
    const response = await apiClient.delete<ApiResponse<null>>(`/merchant/catalog/services/${resolvedServiceId}`)
    ensureSuccess(response.data, '删除商家服务失败，请稍后重试。', response.status)
    return
  } catch (error) {
    if (isApiRequestError(error) && (error.status === 401 || error.status === 403)) {
      throw error
    }
  }

  const fallbackResponse = await apiClient.post<ApiResponse<null>>('/merchant/catalog/delete', {
    serviceId: resolvedServiceId,
  })
  ensureSuccess(fallbackResponse.data, '删除商家服务失败，请稍后重试。', fallbackResponse.status)
}

export async function getMerchantServices(): Promise<ServiceSummary[]> {
  const profile = await getUserInfo()
  const merchantId = profile.merchantId
  if (!merchantId) {
    throw new ApiRequestError('当前账号还未完成商家入驻。', {
      status: 404,
      code: 40401,
    })
  }

  const result = await getServices({
    merchantId: String(merchantId),
    sort: 'popular',
    page: 1,
    pageSize: 100,
  })

  return result.items
}
