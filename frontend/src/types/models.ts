export type DeliveryMode = 'in_store' | 'home'
export type SortOption = 'popular' | 'price_asc' | 'price_desc' | 'rating'
export type PaymentMethod = 'mock' | 'wechat' | 'alipay' | 'card'
export type MessageRole = 'user' | 'merchant'
export type AiChatRole = 'user' | 'assistant'

export interface ServiceCategory {
  id: string
  name: string
  description: string
  icon: string
}

export interface MerchantSummary {
  id: string
  name: string
  rating: number
  reviewCount: number
  address: string
  district: string
  distanceLabel: string
  supportsHomeService: boolean
  specialties: string[]
  openHours: string
  phone: string
  responseTime: string
  heroGradient: string
  shortBio: string
}

export interface ServiceSummary {
  id: string
  name: string
  categoryId: string
  categoryName: string
  coverUrl?: string
  price: number
  durationMinutes: number
  supportsHomeService: boolean
  merchantId: string
  merchantName: string
  rating: number
  reviewCount: number
  popularity: number
  coverGradient: string
  shortDescription: string
  highlight: string
  tags: string[]
}

export interface ServiceDetail extends ServiceSummary {
  description: string
  idealFor: string[]
  processSteps: string[]
  gallery: string[]
  policies: string[]
  merchant: MerchantSummary
}

export interface ReviewSummary {
  id: string
  serviceId: string
  userName: string
  rating: number
  title: string
  content: string
  createdAt: string
  avatar?: string
  mediaUrls?: string[]
  replyContent?: string
}

export type ReviewStatus = 'VISIBLE' | 'HIDDEN'
export type ReviewSort = 'latest' | 'highest' | 'lowest'

export interface ReviewReply {
  replyId: string
  merchantId: string
  content: string
  createdAt: string
  updatedAt: string
}

export interface ReviewItem {
  reviewId: string
  orderId: string
  userId: string
  merchantId: string
  serviceId: string
  serviceName: string
  coverUrl: string
  overallScore: number
  serviceScore?: number
  attitudeScore?: number
  environmentScore?: number
  onTimeScore?: number
  content: string
  hasMedia: boolean
  anonymousFlag: boolean
  status: ReviewStatus | string
  nickname: string
  avatar: string
  mediaUrls: string[]
  reply?: ReviewReply | null
  createdAt: string
  updatedAt: string
}

export interface ReviewStat {
  serviceId?: string
  merchantId?: string
  reviewCount: number
  avgScore: number
  score1Count: number
  score2Count: number
  score3Count: number
  score4Count: number
  score5Count: number
  mediaReviewCount: number
  updatedAt: string
}

export interface ReviewCreatePayload {
  orderId: string
  overallScore: number
  serviceScore?: number
  attitudeScore?: number
  environmentScore?: number
  onTimeScore?: number
  content?: string
  mediaUrls?: string[]
  anonymousFlag?: boolean
}

export interface ReviewQuery {
  pageNum?: number
  pageSize?: number
  score?: number | string
  hasMedia?: number | boolean | string
  sort?: ReviewSort | string
}

export interface MerchantReviewQuery {
  pageNum?: number
  pageSize?: number
  serviceId?: string
  score?: number | string
  hasReply?: boolean | string
}

export interface AdminReviewQuery extends MerchantReviewQuery {
  keyword?: string
  merchantId?: string
  userId?: string
  status?: ReviewStatus | string
  hasMedia?: number | boolean | string
}

export interface PortfolioItem {
  id: string
  merchantId: string
  title: string
  note: string
  styleTag: string
  imageGradient: string
}

export interface CouponSummary {
  id: string
  merchantId?: string
  title: string
  amount: number
  minimumSpend: number
  description: string
  expiresAt: string
  badge: string
}

export interface AvailableCouponTemplate {
  templateId: string
  merchantId: string
  title: string
  couponType: CouponType
  thresholdAmount: number
  discountAmount: number
  discountRate: number
  totalStock: number
  remainingStock: number
  receiveLimitPerUser: number
  issueMode: CouponIssueMode
  validType: CouponValidType
  startTime: string
  endTime: string
  validDays: number
  issueStartTime: string
  issueEndTime: string
  isClaimed: boolean
}

export type CouponClaimActionState = 'login' | 'claim' | 'claimed'

export type CouponIssueMode = 'NORMAL' | 'SECKILL'

export type AsyncRequestStatus = 'PROCESSING' | 'SUCCESS' | 'FAILED'

export type CouponType = 1 | 2 | 3

export type CouponValidType = 1 | 3

export type CouponTemplateStatus = 0 | 1 | 2 | 3

export type UserCouponStatus = 0 | 1 | 2 | 3

export type UserCouponDisplayStatus = 0 | 1 | 2

export interface UserCouponListItem {
  userCouponId: string
  templateId: string
  merchantId: string
  title: string
  couponType: CouponType
  thresholdAmount: number
  discountAmount: number
  discountRate: number
  validStartTime: string
  validEndTime: string
  status: UserCouponStatus
  displayStatus: UserCouponDisplayStatus
  orderNo: string
  lockedAt: string
  usedAt: string
  expiredAt: string
  source: string
  createdAt: string
}

export interface UserCouponQuery {
  status?: 0 | 1 | 2
  merchantId?: string
  pageNum?: number
  pageSize?: number
}

export interface CouponTemplateListItem {
  id: string
  merchantId: string
  title: string
  couponType: CouponType
  thresholdAmount: number
  discountAmount: number
  discountRate: number
  totalStock: number
  issuedStock: number
  usedStock: number
  remainingStock: number
  receiveLimitPerUser: number
  issueMode: CouponIssueMode
  validType: CouponValidType
  startTime: string
  endTime: string
  validDays: number
  issueStartTime: string
  issueEndTime: string
  status: CouponTemplateStatus
  createdAt: string
  updatedAt: string
}

export interface CouponTemplateQuery {
  merchantId?: string
  title?: string
  status?: CouponTemplateStatus | ''
  pageNum?: number
  pageSize?: number
}

export interface CouponTemplateCreateInput {
  title: string
  couponType: CouponType
  thresholdAmount?: number
  discountAmount?: number
  discountRate?: number
  totalStock: number
  receiveLimitPerUser?: number
  issueMode: CouponIssueMode
  validType: CouponValidType
  startTime?: string
  endTime?: string
  validDays?: number
  issueStartTime: string
  issueEndTime: string
}

export interface CouponClaimResult {
  accepted: boolean
  requestId: string
  requestStatus: AsyncRequestStatus
  message: string
  userCouponId: string
}

export interface HomeIndexData {
  categories: ServiceCategory[]
  hotServices: ServiceSummary[]
  featuredMerchants: MerchantSummary[]
  coupons: CouponSummary[]
  popularSearches: string[]
  steps: Array<{ title: string; description: string }>
  faqs: Array<{ question: string; answer: string }>
  heroStats: Array<{ label: string; value: string }>
}

export interface ServiceQuery {
  keyword?: string
  category?: string
  homeService?: boolean
  merchantId?: string
  sort?: SortOption
  page?: number
  pageSize?: number
}

export interface PagedResult<T> {
  items: T[]
  total: number
  page: number
  pageSize: number
}

export interface AvailableSlot {
  date: string
  label: string
  available: boolean
  startTime?: string
  endTime?: string
}

export type AppointmentStatus =
  | 'PENDING_CONFIRM'
  | 'CONFIRMED'
  | 'REJECTED'
  | 'CANCELLED'
  | 'COMPLETED'
  | 'NO_SHOW'

export interface AppointmentSlot {
  startTime: string
  endTime: string
  available: boolean
}

export interface AppointmentDetail {
  appointmentId: string
  appointmentNo: string
  userId: string
  merchantId: string
  serviceId: string
  appointmentDate: string
  startTime: string
  endTime: string
  duration: number
  isHomeService: boolean
  addressId?: string
  addressSnapshot: string
  contactName: string
  contactPhone: string
  userRemark: string
  merchantRemark: string
  status: AppointmentStatus
  source: string
  cancelledBy: string
  cancelledReason: string
  createdAt: string
  updatedAt: string
}

export interface AppointmentListItem {
  id: string
  appointmentId: string
  appointmentNo: string
  merchantId: string
  serviceId: string
  tradeOrderId?: string
  tradeOrderNo?: string
  tradeOrderStatus?: TradeOrderStatus
  serviceName?: string
  merchantName?: string
  scheduledAt?: string
  startTime: string
  endTime: string
  duration: number
  isHomeService: boolean
  status: AppointmentStatus
  userRemark: string
  merchantRemark: string
  createdAt: string
  updatedAt: string
}

export interface MerchantAppointmentItem extends AppointmentListItem {
  userId: string
  contactName: string
  contactPhone: string
}

export interface ScheduleRule {
  id: string
  merchantId: string
  weekday: number
  startTime: string
  endTime: string
  unitMinutes: number
  status: number
  createdAt: string
  updatedAt: string
}

export interface ScheduleException {
  id: string
  merchantId: string
  scheduleDate: string
  exceptionType: 'CLOSED' | 'OPEN' | 'CUSTOM' | string
  startTime: string
  endTime: string
  remark: string
  status: number
  createdAt: string
  updatedAt: string
}

export interface OrderPreview {
  originalAmount: number
  discountAmount: number
  serviceFee: number
  payableAmount: number
}

export interface BookingDraft {
  serviceId: string
  merchantId: string
  date: string
  time: string
  deliveryMode: DeliveryMode
  address: string
  contactName?: string
  contactPhone?: string
  note: string
  paymentMethod: PaymentMethod
}

export interface OrderSummary {
  id: string
  serviceName: string
  merchantName: string
  date: string
  time: string
  deliveryMode: DeliveryMode
  status: '待支付' | '已预约' | '进行中' | '已完成' | '待确认'
  payableAmount: number
}

export type TradeOrderStatus =
  | 'PENDING_PAYMENT'
  | 'PAID'
  | 'CONFIRMED'
  | 'SERVING'
  | 'COMPLETED'
  | 'CANCELLED'
  | 'REFUNDING'
  | 'REFUNDED'
  | 'CLOSED'

export type TradePayChannel = 'MOCK'

export interface TradeOrderPreview {
  appointmentId: string
  serviceId: string
  merchantId: string
  serviceName: string
  coverUrl: string
  categoryId: string
  price: number
  duration: number
  supportHomeService: boolean
  appointmentDate: string
  startTime: string
  endTime: string
  totalAmount: number
  discountAmount: number
  payableAmount: number
}

export interface TradeOrderCreateResult {
  accepted: boolean
  orderId: string
  orderNo: string
  status: TradeOrderStatus
  requestId: string
  requestStatus: AsyncRequestStatus
  message: string
}

export interface TradeOrderListItem {
  orderId: string
  orderNo: string
  merchantId: string
  appointmentId: string
  payableAmount: number
  paidAmount: number
  status: TradeOrderStatus
  payDeadline: string
  createdAt: string
  updatedAt: string
}

export interface TradeOrderDetail extends TradeOrderListItem {
  userId: string
  totalAmount: number
  discountAmount: number
  couponId: string
  userRemark: string
  cancelledReason: string
  cancelledBy: string
  completedTime: string
  closedTime: string
  serviceId: string
  serviceName: string
  coverUrl: string
  categoryId: string
  price: number
  duration: number
  quantity: number
  supportHomeService: boolean
  appointmentDate: string
  startTime: string
  endTime: string
}

export interface MerchantTradeOrderItem {
  orderId: string
  orderNo: string
  userId: string
  appointmentId: string
  payableAmount: number
  paidAmount: number
  status: TradeOrderStatus
  appointmentDate: string
  startTime: string
  endTime: string
  createdAt: string
  updatedAt: string
}

export interface PayResult {
  payNo: string
  payAmount: number
  payChannel: TradePayChannel | string
  payStatus: string
  mockPayUrl: string
}

export interface RefundResult {
  refundNo: string
  refundAmount: number
  refundStatus: string
}

export interface ChatSession {
  id: string
  merchantId: string
  merchantName: string
  serviceId?: string
  serviceName?: string
  unreadCount: number
  lastMessage: string
  updatedAt: string
}

export interface ChatMessage {
  id: string
  sessionId: string
  role: MessageRole
  content: string
  createdAt: string
}

export interface AiChatMessage {
  id: string
  role: AiChatRole
  content: string
  createdAt: string
  streaming?: boolean
}

export interface AiAppointmentDraftView {
  serviceId?: string
  appointmentDate: string
  startTime: string
  isHomeService: boolean
  addressId?: string
  addressSnapshot: string
  contactName: string
  contactPhone: string
  userRemark: string
  ready: boolean
  missingFields: string[]
  updatedAt: string
}

export interface AiMemoryProfile {
  sessionId?: string
  memorySummary: string
  monthlyQuota: number
  usedQuota: number
  remainingQuota: number
  shortTermMessageCount: number
  draft: AiAppointmentDraftView | null
  lastSummarizedAt: string
}

export interface AiServiceContext {
  serviceId: string
  merchantId: string
  merchantName: string
  name: string
  price: number
  durationMinutes: number
  supportsHomeService: boolean
  shortDescription: string
  tags: string[]
  coverUrl?: string
}

export interface AIRecord {
  id: string
  createdAt: string
  faceShape: string
  recommendedStyle: string
  recommendedColor: string
}

export interface AppointmentRecord {
  id: string
  serviceName: string
  merchantName: string
  scheduledAt: string
  status: '待到店' | '待上门' | '已完成'
}

export interface AddressRecord {
  id: string
  label: string
  contactName: string
  phone: string
  address: string
  isDefault: boolean
}

export interface UserInfo {
  id: number
  username: string
  phone: string
  email: string
  nickname: string
  avatar: string
  avatarText: string
  level: string
  city: string
  introduction: string
  preferredStyles: string[]
  addresses: AddressRecord[]
  gender: number
  status: number
  createdAt: string
  lastLoginAt: string
  lastLoginIp: string
  roleCodes?: string[]
  merchant?: boolean
  merchantId?: number
  merchantReviewStatus?: string
}

export interface UserProfile {
  id: string
  nickname: string
  level: string
  city: string
  joinedAt: string
  avatarText: string
  introduction: string
  preferredStyles: string[]
  orders: OrderSummary[]
  coupons: CouponSummary[]
  aiRecords: AIRecord[]
  appointments: AppointmentRecord[]
  addresses: AddressRecord[]
}

export interface DashboardStat {
  label: string
  value: string
  hint: string
  delta?: string
}

export interface MerchantDashboardData {
  stats: DashboardStat[]
  pendingOrders: OrderSummary[]
  sessions: ChatSession[]
  quickActions: string[]
}

export interface AdminDashboardData {
  stats: DashboardStat[]
  alerts: Array<{ id: string; title: string; description: string; level: '高' | '中' | '低' }>
}

export interface MerchantServiceInput {
  id?: string
  categoryId: string
  serviceName: string
  coverUrl?: string
  description?: string
  price: number
  duration: number
  supportHomeService: boolean
  tags?: string[]
  mediaUrls?: string[]
}

export interface MerchantOwnedService {
  id: string
  categoryId: string
  categoryName: string
  serviceName: string
  coverUrl: string
  mediaUrls: string[]
  price: number
  duration: number
  supportHomeService: boolean
  auditStatus: string
  publishStatus: string
  salesCount: number
  createdAt: string
  updatedAt: string
}

export interface MerchantProfile {
  name: string
  contactPhone: string
  address: string
  openingHours: string
  introduction: string
}

export interface MerchantInfo {
  id: number
  userId: number
  shopName: string
  shopLogo?: string
  contactName: string
  contactPhone: string
  shopAddress: string
  businessHours: string
  description?: string
  reviewStatus?: string
  merchantStatus: number
  allowPlatformCoupons?: boolean
  createdAt?: string
  updatedAt?: string
}

export interface MerchantPlatformCouponPreference {
  allowPlatformCoupons: boolean
}

export interface MerchantRegisterRequest {
  shopName: string
  shopLogo?: string
  contactName: string
  contactPhone: string
  shopAddress: string
  businessHours: string
  description?: string
}

export interface MerchantRegisterFormModel {
  shopName: string
  shopLogo: string
  contactName: string
  contactPhone: string
  shopAddress: string
  businessHours: string
  description: string
}

export interface MerchantRegisterFormErrors {
  shopName?: string
  contactName?: string
  contactPhone?: string
  shopAddress?: string
  businessHours?: string
}

export interface AdminUserRow {
  id: string
  nickname: string
  city: string
  orders: number
  status: '正常' | '受限'
}

export interface AdminMerchantRow {
  id: string
  name: string
  district: string
  services: number
  rating: number
  status: '待审核' | '正常' | '下线'
}

export interface AdminServiceRow {
  id: string
  name: string
  merchantName: string
  price: number
  categoryName: string
  status: '上架' | '待审核' | '下架'
}

export interface AdminCatalogServiceQuery {
  pageNum?: number
  pageSize?: number
  keyword?: string
  auditStatus?: string
  publishStatus?: string
  merchantId?: string
}

export interface AdminCatalogServiceRow {
  serviceId: string
  merchantId: string
  categoryId: string
  categoryName: string
  serviceName: string
  coverUrl: string
  price: number
  duration: number
  supportHomeService: boolean
  auditStatus: string
  publishStatus: string
  salesCount: number
  auditRemark: string
  createdAt: string
  updatedAt: string
}

export interface PlatformSettings {
  featuredBanner: string
  customerSupport: string
  onboardingNotice: string
}
