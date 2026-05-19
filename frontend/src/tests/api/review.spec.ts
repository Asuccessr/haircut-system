import { vi } from 'vitest'

import {
  createReview,
  getAdminReviews,
  getMerchantReviews,
  getServiceReviewPage,
  hideAdminReview,
  replyMerchantReview,
} from '@/api/review'

const { apiGetMock, apiPostMock } = vi.hoisted(() => ({
  apiGetMock: vi.fn(),
  apiPostMock: vi.fn(),
}))

vi.mock('@/api/client', () => ({
  apiClient: {
    get: apiGetMock,
    post: apiPostMock,
  },
}))

describe('review api', () => {
  beforeEach(() => {
    apiGetMock.mockReset()
    apiPostMock.mockReset()
  })

  it('loads service reviews with normalized params', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          items: [
            {
              reviewId: 1,
              serviceId: 99,
              overallScore: '5',
              content: '很好',
              anonymousFlag: 1,
              hasMedia: 1,
              mediaUrls: ['https://img/review.jpg'],
              reply: { replyId: 7, merchantId: 8, content: '感谢认可' },
            },
          ],
          total: 1,
          page: 1,
          pageSize: 10,
        },
      },
    })

    const result = await getServiceReviewPage('99', { pageNum: 1, pageSize: 10, hasMedia: true, sort: 'highest' })

    expect(apiGetMock).toHaveBeenCalledWith('/services/99/reviews', {
      params: { pageNum: 1, pageSize: 10, hasMedia: 1, sort: 'highest' },
    })
    expect(result.items[0]?.nickname).toBe('匿名用户')
    expect(result.items[0]?.reply?.content).toBe('感谢认可')
  })

  it('creates review with order id and image urls', async () => {
    apiPostMock.mockResolvedValue({
      status: 200,
      data: { code: 200, message: 'ok', data: { reviewId: 18 } },
    })

    const result = await createReview({
      orderId: '9',
      overallScore: 5,
      content: '体验不错',
      mediaUrls: ['https://img/a.jpg'],
      anonymousFlag: true,
    })

    expect(apiPostMock).toHaveBeenCalledWith('/reviews', {
      orderId: 9,
      overallScore: 5,
      serviceScore: undefined,
      attitudeScore: undefined,
      environmentScore: undefined,
      onTimeScore: undefined,
      content: '体验不错',
      mediaUrls: ['https://img/a.jpg'],
      anonymousFlag: 1,
    })
    expect(result.reviewId).toBe('18')
  })

  it('loads merchant reviews and replies once', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: { code: 200, message: 'ok', data: { items: [], total: 0, page: 1, pageSize: 10 } },
    })
    apiPostMock.mockResolvedValue({
      status: 200,
      data: { code: 200, message: 'ok', data: null },
    })

    await getMerchantReviews({ pageNum: 1, pageSize: 10, hasReply: false })
    await replyMerchantReview('3', '感谢反馈')

    expect(apiGetMock).toHaveBeenCalledWith('/merchant/reviews', {
      params: { pageNum: 1, pageSize: 10, hasReply: false },
    })
    expect(apiPostMock).toHaveBeenCalledWith('/merchant/reviews/3/reply', { content: '感谢反馈' })
  })

  it('loads admin reviews and hides review', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: { code: 200, message: 'ok', data: { items: [], total: 0, page: 1, pageSize: 10 } },
    })
    apiPostMock.mockResolvedValue({
      status: 200,
      data: { code: 200, message: 'ok', data: null },
    })

    await getAdminReviews({ keyword: '好', status: 'VISIBLE', hasMedia: true })
    await hideAdminReview('11')

    expect(apiGetMock).toHaveBeenCalledWith('/admin/reviews', {
      params: { pageNum: 1, pageSize: 10, keyword: '好', status: 'VISIBLE', hasMedia: 1 },
    })
    expect(apiPostMock).toHaveBeenCalledWith('/admin/reviews/11/hide')
  })
})
