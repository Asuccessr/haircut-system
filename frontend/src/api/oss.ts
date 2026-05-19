import { apiClient } from './client'
import { ApiRequestError } from './errors'

import type { OssPresignParams, OssPresignResult, OssUploadScene } from '@/types/upload'

interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

const IMAGE_TYPES = ['image/jpeg', 'image/png', 'image/webp']

const SCENE_MAX_SIZE: Record<OssUploadScene, number> = {
  USER_AVATAR: 2 * 1024 * 1024,
  MERCHANT_LOGO: 5 * 1024 * 1024,
  SERVICE_COVER: 10 * 1024 * 1024,
  SERVICE_MEDIA: 10 * 1024 * 1024,
  REVIEW_MEDIA: 10 * 1024 * 1024,
}

function ensureSuccess<T>(payload: ApiResponse<T>, fallbackMessage: string, status?: number) {
  if (!payload || payload.code !== 200) {
    throw new ApiRequestError(payload?.message || fallbackMessage, {
      status,
      code: payload?.code,
    })
  }

  return payload.data
}

export function validateImageFile(file: File, scene: OssUploadScene) {
  if (!IMAGE_TYPES.includes(file.type)) {
    throw new ApiRequestError('只支持 jpg、png、webp 图片。', {
      status: 400,
      code: 40043,
    })
  }

  const maxSize = SCENE_MAX_SIZE[scene]
  if (file.size <= 0) {
    throw new ApiRequestError('文件大小不能为空。', {
      status: 400,
      code: 40044,
    })
  }

  if (file.size > maxSize) {
    throw new ApiRequestError(`图片大小不能超过 ${Math.floor(maxSize / 1024 / 1024)}MB。`, {
      status: 400,
      code: 40045,
    })
  }
}

export async function getOssPresign(params: OssPresignParams): Promise<OssPresignResult> {
  const response = await apiClient.get<ApiResponse<OssPresignResult>>('/oss/presign', {
    params,
  })
  return ensureSuccess(response.data, '获取图片上传签名失败，请稍后重试。', response.status)
}

export async function uploadImageToOss(file: File, scene: OssUploadScene): Promise<string> {
  validateImageFile(file, scene)

  const presign = await getOssPresign({
    scene,
    filename: file.name,
    contentType: file.type,
    fileSize: file.size,
  })

  const formData = new FormData()
  formData.set('key', presign.objectKey)
  formData.set('policy', presign.policy)
  formData.set('OSSAccessKeyId', presign.accessKeyId)
  formData.set('Signature', presign.signature)
  formData.set('Content-Type', presign.contentType)
  if (presign.objectAcl) {
    formData.set('x-oss-object-acl', presign.objectAcl)
  }
  formData.set('success_action_status', '200')
  formData.set('file', file)

  const uploadResponse = await fetch(presign.host, {
    method: 'POST',
    body: formData,
  })

  if (!uploadResponse.ok) {
    throw new ApiRequestError('图片上传到 OSS 失败，请稍后重试。', {
      status: uploadResponse.status,
      code: uploadResponse.status,
    })
  }

  return presign.accessUrl
}
