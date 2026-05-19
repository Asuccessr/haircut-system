package com.lin.user.service.impl;

import com.lin.common.service.OssService;
import com.lin.user.domain.dto.MerchantRegistDTO;
import com.lin.user.domain.po.Merchant;
import com.lin.user.domain.po.SysUser;
import com.lin.user.domain.po.SysUserRole;
import com.lin.user.domain.vo.InternalMerchantPlatformCouponPreferenceVO;
import com.lin.user.domain.vo.MerchantPlatformCouponPreferenceVO;
import com.lin.user.domain.vo.MerchantSimpleVO;
import com.lin.user.enums.UserType;
import com.lin.user.exception.BizException;
import com.lin.user.mapper.MerchantMapper;
import com.lin.user.service.ISysRoleService;
import com.lin.user.service.ISysUserRoleService;
import com.lin.user.utils.UserHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MerchantServiceImplTest {

    @Mock
    private MerchantMapper merchantMapper;

    @Mock
    private ISysUserRoleService sysUserRoleService;

    @Mock
    private ISysRoleService sysRoleService;

    @Mock
    private OssService ossService;

    @InjectMocks
    private MerchantServiceImpl merchantService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(merchantService, "baseMapper", merchantMapper);
        UserHolder.saveUser(new SysUser().setId(7L).setUsername("merchant-user").setStatus(1));
    }

    @AfterEach
    void tearDown() {
        UserHolder.removeUser();
    }

    @Test
    void shouldCreateMerchantAndBindMerchantRole() {
        MerchantRegistDTO request = new MerchantRegistDTO()
                .setShopName("理发铺")
                .setContactName("老王")
                .setContactPhone("13812345678")
                .setShopAddress("上海市静安区")
                .setBusinessHours("09:00-21:00")
                .setDescription("测试门店");

        when(merchantMapper.selectOne(any())).thenReturn(null);
        when(merchantMapper.insert(org.mockito.ArgumentMatchers.<Merchant>any())).thenAnswer(invocation -> {
            Merchant merchant = invocation.getArgument(0);
            merchant.setId(99L);
            return 1;
        });
        when(sysRoleService.getOrCreateRoleId(UserType.MERCHANT)).thenReturn(2L);
        when(sysUserRoleService.save(any(SysUserRole.class))).thenReturn(true);

        merchantService.addMerchant(request);

        verify(merchantMapper).insert(org.mockito.ArgumentMatchers.<Merchant>argThat(merchant -> merchant.getUserId().equals(7L)
                && merchant.getMerchantStatus().equals(1)
                && "APPROVED".equals(merchant.getReviewStatus())
                && Boolean.TRUE.equals(merchant.getAllowPlatformCoupons())));
        verify(sysUserRoleService).save(argThat(userRole -> userRole.getUserId().equals(7L) && userRole.getRoleId().equals(2L)));
    }

    @Test
    void shouldRejectDuplicateMerchantRegistration() {
        when(merchantMapper.selectOne(any())).thenReturn(new Merchant().setId(1L).setUserId(7L));

        BizException exception = assertThrows(BizException.class, () -> merchantService.addMerchant(new MerchantRegistDTO()));

        assertEquals(40911, exception.getCode());
    }

    @Test
    void shouldReturnMerchantSimpleListByMerchantIds() {
        when(merchantMapper.selectList(any())).thenReturn(List.of(
                new Merchant().setId(11L).setShopName("Mori Atelier"),
                new Merchant().setId(12L).setShopName("Serein Color Lab")
        ));

        List<MerchantSimpleVO> result = merchantService.listMerchantSimple(Arrays.asList(11L, 12L, 11L, null));

        assertEquals(2, result.size());
        assertEquals(11L, result.get(0).getMerchantId());
        assertEquals("Mori Atelier", result.get(0).getShopName());
        assertEquals(12L, result.get(1).getMerchantId());
        assertEquals("Serein Color Lab", result.get(1).getShopName());
    }

    @Test
    void shouldReturnCurrentMerchantPlatformCouponPreference() {
        when(merchantMapper.selectOne(any())).thenReturn(new Merchant().setId(11L).setUserId(7L).setAllowPlatformCoupons(false));

        MerchantPlatformCouponPreferenceVO result = merchantService.getCurrentPlatformCouponPreference();

        assertEquals(false, result.getAllowPlatformCoupons());
    }

    @Test
    void shouldUpdateCurrentMerchantPlatformCouponPreference() {
        when(merchantMapper.selectOne(any())).thenReturn(new Merchant().setId(11L).setUserId(7L).setAllowPlatformCoupons(true));
        when(merchantMapper.updateById(org.mockito.ArgumentMatchers.any(Merchant.class))).thenReturn(1);

        MerchantPlatformCouponPreferenceVO result = merchantService.updateCurrentPlatformCouponPreference(false);

        assertEquals(false, result.getAllowPlatformCoupons());
        verify(merchantMapper).updateById(argThat((Merchant merchant) -> merchant.getId().equals(11L)
                && Boolean.FALSE.equals(merchant.getAllowPlatformCoupons())));
    }

    @Test
    void shouldReturnInternalMerchantPlatformCouponPreferenceWithDefaultEnabledFallback() {
        when(merchantMapper.selectById(18L)).thenReturn(new Merchant().setId(18L).setAllowPlatformCoupons(null));

        InternalMerchantPlatformCouponPreferenceVO result = merchantService.getMerchantPlatformCouponPreference(18L);

        assertEquals(18L, result.getMerchantId());
        assertEquals(true, result.getAllowPlatformCoupons());
    }
}
