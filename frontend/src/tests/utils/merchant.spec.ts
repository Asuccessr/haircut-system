import {
  buildMerchantRegisterPayload,
  toMerchantFormData,
  validateMerchantRegisterForm,
} from '@/utils/merchant'

describe('merchant utilities', () => {
  it('validates required fields and phone format', () => {
    const errors = validateMerchantRegisterForm({
      shopName: '',
      shopLogo: '',
      contactName: '',
      contactPhone: '123',
      shopAddress: '',
      businessHours: '',
      description: '',
    })

    expect(errors.shopName).toBe('请输入店铺名称')
    expect(errors.contactName).toBe('请输入联系人姓名')
    expect(errors.contactPhone).toBe('请输入有效的 11 位手机号')
    expect(errors.shopAddress).toBe('请输入店铺地址')
    expect(errors.businessHours).toBe('请输入营业时间')
  })

  it('builds payload and serializes to form data', () => {
    const payload = buildMerchantRegisterPayload({
      shopName: '  森屿发型工作室  ',
      shopLogo: '',
      contactName: '  林霖  ',
      contactPhone: '13800138000',
      shopAddress: '  静安区愚园路 100 号  ',
      businessHours: ' 10:00 - 21:30 ',
      description: '  主打轻法式层次剪  ',
    })

    expect(payload).toEqual({
      shopName: '森屿发型工作室',
      shopLogo: undefined,
      contactName: '林霖',
      contactPhone: '13800138000',
      shopAddress: '静安区愚园路 100 号',
      businessHours: '10:00 - 21:30',
      description: '主打轻法式层次剪',
    })

    const formData = toMerchantFormData(payload)
    expect(formData.get('shopName')).toBe('森屿发型工作室')
    expect(formData.get('contactPhone')).toBe('13800138000')
    expect(formData.get('description')).toBe('主打轻法式层次剪')
    expect(formData.get('shopLogo')).toBeNull()
  })
})
