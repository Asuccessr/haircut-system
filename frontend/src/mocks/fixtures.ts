import type {
  AdminDashboardData,
  AdminMerchantRow,
  AdminServiceRow,
  AdminUserRow,
  AvailableSlot,
  ChatMessage,
  ChatSession,
  CouponSummary,
  HomeIndexData,
  MerchantDashboardData,
  MerchantProfile,
  MerchantSummary,
  PlatformSettings,
  PortfolioItem,
  ReviewSummary,
  ServiceCategory,
  ServiceDetail,
  ServiceSummary,
  UserProfile,
} from '@/types/models'

export const serviceCategories: ServiceCategory[] = [
  { id: 'cut', name: '精致剪发', description: '男士、女士与风格修型', icon: '剪' },
  { id: 'color', name: '质感染发', description: '显白、冷棕与通勤发色', icon: '染' },
  { id: 'perm', name: '蓬松烫发', description: '空气感、纹理与卷度塑形', icon: '烫' },
  { id: 'care', name: '头皮护理', description: '放松、净屑与修护护理', icon: '护' },
  { id: 'combo', name: '焕新套餐', description: '剪烫染组合与季度焕新', icon: '套' },
]

export const merchants: MerchantSummary[] = [
  {
    id: 'm1',
    name: 'Mori Atelier',
    rating: 4.9,
    reviewCount: 382,
    address: '静安区愚园路 288 号 2F',
    district: '静安',
    distanceLabel: '距你 1.8km',
    supportsHomeService: false,
    specialties: ['通勤精修', '轻法式层次', '冷棕发色'],
    openHours: '10:00 - 21:30',
    phone: '021-5555-1208',
    responseTime: '平均 6 分钟回复',
    heroGradient: 'from-stone-900 via-amber-900 to-rose-900',
    shortBio: '以轻奢生活方式审美见长，擅长自然层次与职场友好造型。',
  },
  {
    id: 'm2',
    name: 'NOVA Hair Studio',
    rating: 4.8,
    reviewCount: 256,
    address: '徐汇区永康路 56 号',
    district: '徐汇',
    distanceLabel: '距你 3.2km',
    supportsHomeService: true,
    specialties: ['上门剪发', '男士造型', '快速修边'],
    openHours: '09:30 - 22:00',
    phone: '021-5555-8231',
    responseTime: '平均 10 分钟回复',
    heroGradient: 'from-zinc-900 via-stone-800 to-amber-700',
    shortBio: '适合节奏紧凑的城市客群，提供到店与上门双场景服务。',
  },
  {
    id: 'm3',
    name: 'Serein Color Lab',
    rating: 4.9,
    reviewCount: 418,
    address: '浦东新区张杨路 1088 号',
    district: '浦东',
    distanceLabel: '距你 5.1km',
    supportsHomeService: false,
    specialties: ['高阶染发', '雾感发色', '褪色管理'],
    openHours: '11:00 - 20:30',
    phone: '021-5555-4102',
    responseTime: '平均 8 分钟回复',
    heroGradient: 'from-rose-950 via-stone-900 to-amber-800',
    shortBio: '擅长冷调、奶茶调与亚洲肤色适配的高完成度染发方案。',
  },
  {
    id: 'm4',
    name: 'Aster Grooming Club',
    rating: 4.7,
    reviewCount: 198,
    address: '黄浦区复兴中路 122 号',
    district: '黄浦',
    distanceLabel: '距你 2.6km',
    supportsHomeService: true,
    specialties: ['商务修型', '胡须整理', '到店快剪'],
    openHours: '10:30 - 22:30',
    phone: '021-5555-3108',
    responseTime: '平均 12 分钟回复',
    heroGradient: 'from-slate-900 via-stone-700 to-amber-900',
    shortBio: '为商务场景打造快速、清爽、易打理的造型方案。',
  },
]

export const services: ServiceSummary[] = [
  {
    id: 's1',
    name: '轻法式层次剪',
    categoryId: 'cut',
    categoryName: '精致剪发',
    price: 188,
    durationMinutes: 70,
    supportsHomeService: false,
    merchantId: 'm1',
    merchantName: 'Mori Atelier',
    rating: 4.9,
    reviewCount: 126,
    popularity: 96,
    coverGradient: 'from-amber-200 via-stone-100 to-rose-100',
    shortDescription: '适合通勤与日常出片，塑造轻盈层次与脸部留白。',
    highlight: '首屏热门',
    tags: ['显脸小', '通勤感', '自然蓬松'],
  },
  {
    id: 's2',
    name: '奶茶冷棕染发',
    categoryId: 'color',
    categoryName: '质感染发',
    price: 468,
    durationMinutes: 180,
    supportsHomeService: false,
    merchantId: 'm3',
    merchantName: 'Serein Color Lab',
    rating: 4.9,
    reviewCount: 188,
    popularity: 93,
    coverGradient: 'from-amber-100 via-orange-100 to-stone-200',
    shortDescription: '低饱和显白发色，褪色过程自然，适合亚洲肤色。',
    highlight: '本周热选',
    tags: ['显白发色', '雾感', '高级棕'],
  },
  {
    id: 's3',
    name: '城市上门快剪',
    categoryId: 'cut',
    categoryName: '精致剪发',
    price: 128,
    durationMinutes: 45,
    supportsHomeService: true,
    merchantId: 'm2',
    merchantName: 'NOVA Hair Studio',
    rating: 4.8,
    reviewCount: 72,
    popularity: 88,
    coverGradient: 'from-stone-200 via-amber-50 to-white',
    shortDescription: '适合加班党与宝妈用户，节省通勤时间。',
    highlight: '上门友好',
    tags: ['上门服务', '时间友好', '高效率'],
  },
  {
    id: 's4',
    name: '空气感纹理烫',
    categoryId: 'perm',
    categoryName: '蓬松烫发',
    price: 398,
    durationMinutes: 160,
    supportsHomeService: false,
    merchantId: 'm1',
    merchantName: 'Mori Atelier',
    rating: 4.8,
    reviewCount: 91,
    popularity: 86,
    coverGradient: 'from-stone-100 via-rose-50 to-amber-100',
    shortDescription: '增强头顶蓬松与发尾线条，提升整体精致度。',
    highlight: '氛围感',
    tags: ['空气感', '修饰脸型', '轻卷度'],
  },
  {
    id: 's5',
    name: '头皮净澈护理',
    categoryId: 'care',
    categoryName: '头皮护理',
    price: 168,
    durationMinutes: 60,
    supportsHomeService: true,
    merchantId: 'm4',
    merchantName: 'Aster Grooming Club',
    rating: 4.7,
    reviewCount: 64,
    popularity: 79,
    coverGradient: 'from-emerald-50 via-stone-50 to-amber-100',
    shortDescription: '适合换季敏感与油脂堆积，帮助头皮恢复轻盈状态。',
    highlight: '舒缓修护',
    tags: ['放松护理', '净屑', '头皮舒缓'],
  },
  {
    id: 's6',
    name: '商务修型套餐',
    categoryId: 'combo',
    categoryName: '焕新套餐',
    price: 268,
    durationMinutes: 90,
    supportsHomeService: true,
    merchantId: 'm4',
    merchantName: 'Aster Grooming Club',
    rating: 4.7,
    reviewCount: 58,
    popularity: 75,
    coverGradient: 'from-slate-200 via-stone-100 to-amber-100',
    shortDescription: '剪发、洗护和胡须修整一站式完成，适合工作日预约。',
    highlight: '男士精选',
    tags: ['清爽利落', '商务感', '套餐价'],
  },
  {
    id: 's7',
    name: '初夏焕新剪染套餐',
    categoryId: 'combo',
    categoryName: '焕新套餐',
    price: 688,
    durationMinutes: 240,
    supportsHomeService: false,
    merchantId: 'm3',
    merchantName: 'Serein Color Lab',
    rating: 4.9,
    reviewCount: 111,
    popularity: 91,
    coverGradient: 'from-rose-100 via-amber-100 to-stone-100',
    shortDescription: '剪发与高质感染发组合，适合季节变化时整体焕新。',
    highlight: '组合首选',
    tags: ['剪染搭配', '风格升级', '焕新方案'],
  },
  {
    id: 's8',
    name: '男士渐层修边',
    categoryId: 'cut',
    categoryName: '精致剪发',
    price: 118,
    durationMinutes: 40,
    supportsHomeService: true,
    merchantId: 'm2',
    merchantName: 'NOVA Hair Studio',
    rating: 4.8,
    reviewCount: 83,
    popularity: 82,
    coverGradient: 'from-zinc-100 via-stone-50 to-white',
    shortDescription: '保持边缘利落和顶部层次，适合高频维护。',
    highlight: '复购高',
    tags: ['男士修边', '清爽感', '快服务'],
  },
]

export const serviceDetails: Record<string, ServiceDetail> = Object.fromEntries(
  services.map((service) => {
    const merchant = merchants.find((item) => item.id === service.merchantId)!

    return [
      service.id,
      {
        ...service,
        description:
          '从发质、脸型、职业场景到日常打理习惯，先做沟通再定制方案，兼顾当下好看和后续易打理。',
        idealFor: ['希望提升气质与精致度的人群', '想兼顾日常通勤和周末出片的用户', '注重服务体验与稳定审美的人群'],
        processSteps: ['到店沟通 / 线上确认需求', '发质与脸型判断', '方案确认与服务执行', '收尾造型与居家建议'],
        gallery: [
          service.coverGradient,
          'from-stone-900 via-stone-700 to-amber-500',
          'from-rose-100 via-white to-amber-200',
        ],
        policies: ['支持改期一次，请至少提前 4 小时联系', '上门服务会提前确认地址与停车条件', '染烫类服务请在服务前进行发质评估'],
        merchant,
      },
    ]
  }),
)

export const reviewsByService: Record<string, ReviewSummary[]> = {
  s1: [
    {
      id: 'r1',
      serviceId: 's1',
      userName: 'Luna',
      rating: 5,
      title: '层次自然，洗完也很好整理',
      content: '发型师会先听需求，再根据脸型做调整，吹干后轮廓非常自然，第二天自己打理也不费劲。',
      createdAt: '2026-04-02',
    },
    {
      id: 'r2',
      serviceId: 's1',
      userName: 'Mia',
      rating: 5,
      title: '很适合通勤',
      content: '不会过分夸张，但整个人气质明显提起来了，拍照和上班都很好看。',
      createdAt: '2026-03-21',
    },
  ],
  s2: [
    {
      id: 'r3',
      serviceId: 's2',
      userName: 'Iris',
      rating: 5,
      title: '发色很显白',
      content: '冷棕的层次做得很细，褪色过程也没有发黄，推荐给第一次染发的人。',
      createdAt: '2026-04-07',
    },
  ],
}

export const portfolioByMerchant: Record<string, PortfolioItem[]> = {
  m1: [
    {
      id: 'p1',
      merchantId: 'm1',
      title: '轻法式长层次',
      note: '保留长度，强化脸周修饰。',
      styleTag: '通勤氛围',
      imageGradient: 'from-amber-100 via-white to-rose-100',
    },
    {
      id: 'p2',
      merchantId: 'm1',
      title: '空气感卷度',
      note: '头顶蓬松更明显，脸型更立体。',
      styleTag: '卷度塑形',
      imageGradient: 'from-stone-100 via-amber-100 to-stone-200',
    },
  ],
  m3: [
    {
      id: 'p3',
      merchantId: 'm3',
      title: '冷棕奶茶色',
      note: '低饱和、褪色顺滑。',
      styleTag: '显白发色',
      imageGradient: 'from-amber-100 via-orange-100 to-rose-50',
    },
    {
      id: 'p4',
      merchantId: 'm3',
      title: '雾感玫瑰棕',
      note: '适合柔和通勤风格。',
      styleTag: '柔雾染发',
      imageGradient: 'from-rose-100 via-stone-100 to-white',
    },
  ],
}

export const coupons: CouponSummary[] = [
  {
    id: 'c1',
    merchantId: 'm1',
    title: '新客立减 30',
    amount: 30,
    minimumSpend: 180,
    description: '首次下单可用，适用于精致剪发与烫发类服务。',
    expiresAt: '2026-04-30',
    badge: '新客礼',
  },
  {
    id: 'c2',
    merchantId: 'm3',
    title: '染发满 500 减 60',
    amount: 60,
    minimumSpend: 500,
    description: '仅限染发及剪染套餐，周一至周四可使用。',
    expiresAt: '2026-04-28',
    badge: '工作日',
  },
  {
    id: 'c3',
    title: '全站预约券',
    amount: 20,
    minimumSpend: 120,
    description: '平台精选服务通用券，支持到店与上门服务。',
    expiresAt: '2026-05-05',
    badge: '平台券',
  },
]

export const homeIndex: HomeIndexData = {
  categories: serviceCategories,
  hotServices: services.slice(0, 6),
  featuredMerchants: merchants.slice(0, 4),
  coupons,
  popularSearches: ['通勤短发', '显白染发', '上门快剪', '男士渐层', '头皮护理'],
  steps: [
    { title: '看服务', description: '先按风格、商家和是否支持上门快速筛选。' },
    { title: '比作品', description: '重点查看作品、评价和商家擅长方向。' },
    { title: '选时间', description: '直接确认日期、时段、到店或上门方式。' },
    { title: '完成预约', description: '单页结算完成下单，后续可继续咨询商家。' },
  ],
  faqs: [
    {
      question: '没有确定发型，也能先预约吗？',
      answer: '可以，详情页会给出 AI 发型灵感入口与商家咨询入口，帮助你先缩小方向。',
    },
    {
      question: '上门服务范围怎么判断？',
      answer: '服务卡片和详情页都会明确展示是否支持上门，下单前也会再次校验地址。',
    },
    {
      question: '可以先领券再预约吗？',
      answer: '可以，首页和个人中心都能查看可用优惠券，结算页会自动带出适用优惠。',
    },
  ],
  heroStats: [
    { label: '精选商家', value: '24+' },
    { label: '可预约时段', value: '每周 7 天' },
    { label: '平均评分', value: '4.8 / 5' },
  ],
}

export const availableSlotsByService: Record<string, AvailableSlot[]> = {
  s1: [
    { date: '2026-04-12', label: '10:00', available: true },
    { date: '2026-04-12', label: '13:30', available: true },
    { date: '2026-04-12', label: '17:30', available: false },
    { date: '2026-04-13', label: '11:00', available: true },
    { date: '2026-04-13', label: '15:00', available: true },
  ],
  s2: [
    { date: '2026-04-12', label: '12:00', available: true },
    { date: '2026-04-12', label: '16:30', available: true },
    { date: '2026-04-13', label: '11:30', available: false },
    { date: '2026-04-13', label: '14:00', available: true },
  ],
}

export const chatSessions: ChatSession[] = [
  {
    id: 'chat-1',
    merchantId: 'm1',
    merchantName: 'Mori Atelier',
    serviceId: 's1',
    serviceName: '轻法式层次剪',
    unreadCount: 1,
    lastMessage: '今天 19:00 前还有一个时段，适合你这边吗？',
    updatedAt: '2026-04-12 10:32',
  },
  {
    id: 'chat-2',
    merchantId: 'm2',
    merchantName: 'NOVA Hair Studio',
    serviceId: 's3',
    serviceName: '城市上门快剪',
    unreadCount: 0,
    lastMessage: '上门前我们会先确认地址和停车信息。',
    updatedAt: '2026-04-11 19:24',
  },
]

export const chatMessagesBySession: Record<string, ChatMessage[]> = {
  'chat-1': [
    { id: 'msg-1', sessionId: 'chat-1', role: 'user', content: '这款层次剪更适合圆脸还是方脸？', createdAt: '10:22' },
    {
      id: 'msg-2',
      sessionId: 'chat-1',
      role: 'merchant',
      content: '圆脸和轻方脸都适合，我们会通过脸周线条做修饰，让轮廓更轻盈。',
      createdAt: '10:24',
    },
    {
      id: 'msg-3',
      sessionId: 'chat-1',
      role: 'merchant',
      content: '今天 19:00 前还有一个时段，适合你这边吗？',
      createdAt: '10:32',
    },
  ],
  'chat-2': [
    { id: 'msg-4', sessionId: 'chat-2', role: 'user', content: '上门需要提前多久预约？', createdAt: '昨天' },
    {
      id: 'msg-5',
      sessionId: 'chat-2',
      role: 'merchant',
      content: '建议至少提前 3 小时，我们会先确认地址和停车信息。',
      createdAt: '昨天',
    },
  ],
}

export const userProfile: UserProfile = {
  id: 'u1',
  nickname: 'Lin',
  level: '城市焕新会员',
  city: '上海',
  joinedAt: '2025-11-03',
  avatarText: 'LI',
  introduction: '偏爱轻通勤感和自然雾面发色，希望预约流程省心、稳定。',
  preferredStyles: ['轻法式层次', '奶茶冷棕', '上门服务'],
  orders: [
    {
      id: 'o1',
      serviceName: '轻法式层次剪',
      merchantName: 'Mori Atelier',
      date: '2026-04-15',
      time: '19:00',
      deliveryMode: 'in_store',
      status: '待支付',
      payableAmount: 158,
    },
    {
      id: 'o2',
      serviceName: '城市上门快剪',
      merchantName: 'NOVA Hair Studio',
      date: '2026-04-05',
      time: '20:30',
      deliveryMode: 'home',
      status: '已完成',
      payableAmount: 128,
    },
  ],
  coupons,
  aiRecords: [
    {
      id: 'ai-1',
      createdAt: '2026-04-04',
      faceShape: '偏圆脸',
      recommendedStyle: '锁骨层次发',
      recommendedColor: '雾感冷棕',
    },
  ],
  appointments: [
    { id: 'a1', serviceName: '轻法式层次剪', merchantName: 'Mori Atelier', scheduledAt: '2026-04-15 19:00', status: '待到店' },
  ],
  addresses: [
    {
      id: 'addr-1',
      label: '家',
      contactName: 'Lin',
      phone: '13800000001',
      address: '上海市静安区武定路 188 号 8 幢 1203',
      isDefault: true,
    },
    {
      id: 'addr-2',
      label: '公司',
      contactName: 'Lin',
      phone: '13800000001',
      address: '上海市徐汇区淮海中路 838 号 10 楼',
      isDefault: false,
    },
  ],
}

export const merchantDashboard: MerchantDashboardData = {
  stats: [
    { label: '今日订单', value: '18', hint: '较昨日 +3', delta: '+20%' },
    { label: '待处理预约', value: '6', hint: '含 2 笔改期请求', delta: '+2' },
    { label: '本月收入', value: '¥32,680', hint: '染发类贡献最高', delta: '+12%' },
    { label: '未回复咨询', value: '4', hint: '建议 30 分钟内处理', delta: '需跟进' },
  ],
  pendingOrders: userProfile.orders,
  sessions: chatSessions,
  quickActions: ['新建服务', '发放新客券', '查看日程', '设置门店资料'],
}

export const merchantProfile: MerchantProfile = {
  name: 'Mori Atelier',
  contactPhone: '021-5555-1208',
  address: '静安区愚园路 288 号 2F',
  openingHours: '10:00 - 21:30',
  introduction: '主打轻奢审美与日常易打理方案，擅长层次修型、卷度塑形与高级感发色。',
}

export const adminDashboard: AdminDashboardData = {
  stats: [
    { label: '平台用户', value: '12,540', hint: '过去 30 天新增 1,124', delta: '+9%' },
    { label: '合作商家', value: '168', hint: '其中待审核 6 家', delta: '+4' },
    { label: '在架服务', value: '524', hint: '剪发类占比 43%', delta: '+18' },
    { label: '今日订单', value: '326', hint: '移动端转化率 6.8%', delta: '+0.7%' },
  ],
  alerts: [
    { id: 'alert-1', title: '新商家待审核', description: '静安区新增 2 家门店提交入驻申请。', level: '高' },
    { id: 'alert-2', title: '优惠券即将过期', description: '平台券「全站预约券」将在 3 天后失效。', level: '中' },
  ],
}

export const adminUsers: AdminUserRow[] = [
  { id: 'u1', nickname: 'Lin', city: '上海', orders: 12, status: '正常' },
  { id: 'u2', nickname: 'Aki', city: '杭州', orders: 7, status: '正常' },
  { id: 'u3', nickname: 'Momo', city: '苏州', orders: 2, status: '受限' },
]

export const adminMerchants: AdminMerchantRow[] = [
  { id: 'm1', name: 'Mori Atelier', district: '静安', services: 12, rating: 4.9, status: '正常' },
  { id: 'm2', name: 'NOVA Hair Studio', district: '徐汇', services: 9, rating: 4.8, status: '正常' },
  { id: 'm9', name: 'Cloud Fade Lab', district: '长宁', services: 6, rating: 0, status: '待审核' },
]

export const adminServices: AdminServiceRow[] = [
  { id: 's1', name: '轻法式层次剪', merchantName: 'Mori Atelier', price: 188, categoryName: '精致剪发', status: '上架' },
  { id: 's2', name: '奶茶冷棕染发', merchantName: 'Serein Color Lab', price: 468, categoryName: '质感染发', status: '上架' },
  { id: 's10', name: '新客焕新套餐', merchantName: 'Cloud Fade Lab', price: 328, categoryName: '焕新套餐', status: '待审核' },
]

export const adminOrders = [
  ...userProfile.orders,
  {
    id: 'o9',
    serviceName: '奶茶冷棕染发',
    merchantName: 'Serein Color Lab',
    date: '2026-04-14',
    time: '14:00',
    deliveryMode: 'in_store' as const,
    status: '待确认' as const,
    payableAmount: 628,
  },
]

export const platformSettings: PlatformSettings = {
  featuredBanner: '春季焕新周：精选商家预约立减 20，AI 风格灵感入口同步开放。',
  customerSupport: 'service@haircutview.demo',
  onboardingNotice: '商家入驻默认进入人工审核，预计 1 个工作日内反馈。',
}
