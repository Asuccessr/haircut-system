package com.lin.ai.service;

import com.lin.ai.domain.po.AiUserQuota;
import com.lin.ai.exception.AiBizException;
import com.lin.ai.mapper.AiUserQuotaMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiQuotaServiceTest {

    @Mock
    private AiUserQuotaMapper quotaMapper;

    private AiQuotaService quotaService;

    @BeforeEach
    void setUp() {
        this.quotaService = new AiQuotaService(this.quotaMapper);
    }

    @Test
    void reserveQuotaShouldCreateMonthlyQuotaWhenAbsent() {
        AiUserQuota reservedQuota = new AiUserQuota();
        reservedQuota.setChatLimit(20);
        reservedQuota.setChatUsed(1);

        when(this.quotaMapper.selectByUserAndMonth(anyLong(), anyString()))
                .thenReturn(null)
                .thenReturn(reservedQuota);
        when(this.quotaMapper.incrementChatUsedIfAvailable(anyLong(), anyString())).thenReturn(1);

        AiUserQuota result = this.quotaService.reserveQuota(7L);

        ArgumentCaptor<AiUserQuota> captor = ArgumentCaptor.forClass(AiUserQuota.class);
        verify(this.quotaMapper).insert(captor.capture());
        assertThat(captor.getValue().getChatLimit()).isEqualTo(20);
        assertThat(captor.getValue().getChatUsed()).isEqualTo(0);
        assertThat(result.getChatUsed()).isEqualTo(1);
    }

    @Test
    void reserveQuotaShouldThrowWhenQuotaExhausted() {
        AiUserQuota existingQuota = new AiUserQuota();
        existingQuota.setChatLimit(20);
        existingQuota.setChatUsed(20);

        when(this.quotaMapper.selectByUserAndMonth(anyLong(), anyString())).thenReturn(existingQuota);
        when(this.quotaMapper.incrementChatUsedIfAvailable(anyLong(), anyString())).thenReturn(0);

        assertThatThrownBy(() -> this.quotaService.reserveQuota(8L))
                .isInstanceOf(AiBizException.class)
                .hasMessageContaining("已用完");
        verify(this.quotaMapper, times(1)).selectByUserAndMonth(anyLong(), anyString());
    }
}
