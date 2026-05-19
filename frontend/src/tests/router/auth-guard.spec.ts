import { buildAdminAuthRedirectLocation, buildAuthRedirectLocation, resolveAuthGuard } from '@/router/auth-guard'

describe('auth guard', () => {
  it('redirects protected routes to the login page', () => {
    const result = resolveAuthGuard(
      {
        fullPath: '/checkout?serviceId=s1',
        meta: {
          requiresAuth: true,
        },
      },
      false,
      false,
    )

    expect(result).toEqual(buildAuthRedirectLocation('/checkout?serviceId=s1'))
  })

  it('allows public routes for guests', () => {
    const result = resolveAuthGuard(
      {
        fullPath: '/services',
        meta: {},
      },
      false,
      false,
    )

    expect(result).toBe(true)
  })

  it('keeps merchant join route protected when guest', () => {
    const result = resolveAuthGuard(
      {
        fullPath: '/merchant-join',
        meta: {
          requiresAuth: true,
        },
      },
      false,
      false,
    )

    expect(result).toEqual(buildAuthRedirectLocation('/merchant-join'))
  })

  it('keeps merchant workspace route protected when guest', () => {
    const result = resolveAuthGuard(
      {
        fullPath: '/merchant',
        meta: {
          requiresAuth: true,
        },
      },
      false,
      false,
    )

    expect(result).toEqual(buildAuthRedirectLocation('/merchant'))
  })

  it('redirects admin routes to admin login when admin session is missing', () => {
    const result = resolveAuthGuard(
      {
        fullPath: '/admin/services',
        meta: {
          requiresAdminAuth: true,
        },
      },
      true,
      false,
    )

    expect(result).toEqual(buildAdminAuthRedirectLocation('/admin/services'))
  })
})
