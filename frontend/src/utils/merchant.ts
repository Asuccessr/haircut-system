import type {
  MerchantRegisterFormErrors,
  MerchantRegisterFormModel,
  MerchantRegisterRequest,
} from '@/types/models'

export function validateMerchantRegisterForm(form: MerchantRegisterFormModel) {
  const errors: MerchantRegisterFormErrors = {}

  if (!form.shopName.trim()) {
    errors.shopName = '请输入店铺名称'
  }

  if (!form.contactName.trim()) {
    errors.contactName = '请输入联系人姓名'
  }

  if (!form.contactPhone.trim()) {
    errors.contactPhone = '请输入联系电话'
  } else if (!/^1\d{10}$/.test(form.contactPhone.trim())) {
    errors.contactPhone = '请输入有效的 11 位手机号'
  }

  if (!form.shopAddress.trim()) {
    errors.shopAddress = '请输入店铺地址'
  }

  if (!form.businessHours.trim()) {
    errors.businessHours = '请输入营业时间'
  }

  return errors
}

export function buildMerchantRegisterPayload(form: MerchantRegisterFormModel): MerchantRegisterRequest {
  return {
    shopName: form.shopName.trim(),
    shopLogo: form.shopLogo.trim() || undefined,
    contactName: form.contactName.trim(),
    contactPhone: form.contactPhone.trim(),
    shopAddress: form.shopAddress.trim(),
    businessHours: form.businessHours.trim(),
    description: form.description.trim() || undefined,
  }
}

export function toMerchantFormData(payload: MerchantRegisterRequest) {
  const formData = new URLSearchParams()
  formData.set('shopName', payload.shopName)
  if (payload.shopLogo) {
    formData.set('shopLogo', payload.shopLogo)
  }
  formData.set('contactName', payload.contactName)
  formData.set('contactPhone', payload.contactPhone)
  formData.set('shopAddress', payload.shopAddress)
  formData.set('businessHours', payload.businessHours)
  if (payload.description) {
    formData.set('description', payload.description)
  }

  return formData
}
