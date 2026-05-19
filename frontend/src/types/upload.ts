export type OssUploadScene = 'USER_AVATAR' | 'MERCHANT_LOGO' | 'SERVICE_COVER' | 'SERVICE_MEDIA' | 'REVIEW_MEDIA'

export type UploadState = 'idle' | 'uploading' | 'success' | 'error'

export interface OssPresignParams {
  scene: OssUploadScene
  filename: string
  contentType: string
  fileSize: number
}

export interface OssPresignResult {
  host: string
  objectKey: string
  policy: string
  signature: string
  accessKeyId: string
  objectAcl?: string
  expire: number
  accessUrl: string
  contentType: string
  maxSize: number
}
