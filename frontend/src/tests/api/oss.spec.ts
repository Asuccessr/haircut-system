import { vi } from 'vitest'

import { ApiRequestError } from '@/api/errors'
import { getOssPresign, uploadImageToOss, validateImageFile } from '@/api/oss'

const { apiGetMock } = vi.hoisted(() => ({
  apiGetMock: vi.fn(),
}))

vi.mock('@/api/client', () => ({
  apiClient: {
    get: apiGetMock,
  },
}))

describe('oss api', () => {
  beforeEach(() => {
    apiGetMock.mockReset()
    vi.restoreAllMocks()
  })

  it('maps presign params to /oss/presign', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          host: 'https://bucket.oss-cn.test.aliyuncs.com',
          objectKey: 'user/avatar/1/a.jpg',
          policy: 'policy',
          signature: 'signature',
          accessKeyId: 'ak',
          objectAcl: 'public-read',
          expire: 1000,
          accessUrl: 'https://bucket.oss-cn.test.aliyuncs.com/user/avatar/1/a.jpg',
          contentType: 'image/jpeg',
          maxSize: 2097152,
        },
      },
    })

    const result = await getOssPresign({
      scene: 'USER_AVATAR',
      filename: 'a.jpg',
      contentType: 'image/jpeg',
      fileSize: 100,
    })

    expect(apiGetMock).toHaveBeenCalledWith('/oss/presign', {
      params: {
        scene: 'USER_AVATAR',
        filename: 'a.jpg',
        contentType: 'image/jpeg',
        fileSize: 100,
      },
    })
    expect(result.accessUrl).toContain('/user/avatar/1/a.jpg')
  })

  it('throws ApiRequestError when presign business code fails', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 40043,
        message: '只支持 jpg、png、webp 图片',
        data: null,
      },
    })

    await expect(
      getOssPresign({
        scene: 'USER_AVATAR',
        filename: 'a.gif',
        contentType: 'image/gif',
        fileSize: 100,
      }),
    ).rejects.toBeInstanceOf(ApiRequestError)
  })

  it('validates image type and scene size before upload', () => {
    const gif = new File(['x'], 'a.gif', { type: 'image/gif' })
    expect(() => validateImageFile(gif, 'USER_AVATAR')).toThrow(ApiRequestError)

    const bigAvatar = new File([new Uint8Array(2 * 1024 * 1024 + 1)], 'a.jpg', { type: 'image/jpeg' })
    expect(() => validateImageFile(bigAvatar, 'USER_AVATAR')).toThrow(ApiRequestError)

    const reviewImage = new File(['x'], 'review.webp', { type: 'image/webp' })
    expect(() => validateImageFile(reviewImage, 'REVIEW_MEDIA')).not.toThrow()
  })

  it('uploads to OSS form endpoint and returns accessUrl', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          host: 'https://bucket.oss-cn.test.aliyuncs.com',
          objectKey: 'catalog/service/1/a.jpg',
          policy: 'policy',
          signature: 'signature',
          accessKeyId: 'ak',
          objectAcl: 'public-read',
          expire: 1000,
          accessUrl: 'https://bucket.oss-cn.test.aliyuncs.com/catalog/service/1/a.jpg',
          contentType: 'image/jpeg',
          maxSize: 10485760,
        },
      },
    })
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockResolvedValue({
      ok: true,
      status: 200,
    } as Response)

    const file = new File(['image'], 'a.jpg', { type: 'image/jpeg' })
    const accessUrl = await uploadImageToOss(file, 'SERVICE_COVER')

    expect(accessUrl).toBe('https://bucket.oss-cn.test.aliyuncs.com/catalog/service/1/a.jpg')
    expect(fetchMock).toHaveBeenCalledWith(
      'https://bucket.oss-cn.test.aliyuncs.com',
      expect.objectContaining({
        method: 'POST',
        body: expect.any(FormData),
      }),
    )

    const body = fetchMock.mock.calls[0]?.[1]?.body as FormData
    expect(body.get('key')).toBe('catalog/service/1/a.jpg')
    expect(body.get('OSSAccessKeyId')).toBe('ak')
    expect(body.get('Signature')).toBe('signature')
    expect(body.get('x-oss-object-acl')).toBe('public-read')
    expect(body.get('success_action_status')).toBe('200')
    expect(body.get('file')).toBe(file)
  })
})
