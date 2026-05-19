package com.lin.hscatalog;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lin.hscatalog.client.InternalMerchantClient;
import com.lin.hscatalog.client.UserClient;
import com.lin.hscatalog.client.dto.MerchantSimpleDTO;
import com.lin.hscatalog.client.dto.UserCurrentInfoDTO;
import com.lin.hscatalog.response.ApiResponse;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.cloud.bootstrap.enabled=false",
        "spring.cloud.nacos.config.enabled=false",
        "spring.cloud.nacos.config.import-check.enabled=false",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.config.import=",
        "aliyun.oss.endpoint=oss-cn-test.aliyuncs.com",
        "aliyun.oss.bucket-name=hscut-system",
        "aliyun.oss.access-key-id=test",
        "aliyun.oss.access-key-secret=test"
})
@AutoConfigureMockMvc
class CatalogControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserClient userClient;

    @MockBean
    private InternalMerchantClient internalMerchantClient;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("delete from service_media");
        jdbcTemplate.update("delete from service_tag");
        jdbcTemplate.update("delete from service_info");
        jdbcTemplate.update("delete from service_category");

        jdbcTemplate.update(
                "insert into service_category(id, name, icon, sort, status, created_at, updated_at) values (1, '洗剪吹', '/icon.png', 1, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)"
        );

        jdbcTemplate.update(
                "insert into service_info(id, merchant_id, category_id, service_name, cover_url, description, price, duration, support_home_service, audit_status, publish_status, sales_count, deleted, created_by, updated_by, created_at, updated_at) values (1, 101, 1, '公开服务', '/cover1.png', 'desc', 88.00, 60, 1, 'APPROVED', 'PUBLISHED', 20, 0, 101, 101, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)"
        );
        jdbcTemplate.update(
                "insert into service_tag(service_id, tag_name, created_at) values (1, '热门', CURRENT_TIMESTAMP)"
        );
        jdbcTemplate.update(
                "insert into service_info(id, merchant_id, category_id, service_name, cover_url, description, price, duration, support_home_service, audit_status, publish_status, sales_count, deleted, created_by, updated_by, created_at, updated_at) values (2, 101, 1, '草稿服务', '/cover2.png', 'desc', 66.00, 45, 0, 'PENDING', 'DRAFT', 0, 0, 101, 101, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)"
        );
        when(internalMerchantClient.listMerchantSimple(anyList()))
                .thenReturn(ApiResponse.success("success", List.of(buildMerchantSimple(101L, "Mori Atelier"))));
    }

    @Test
    void shouldReturnPagedPublicServicesOnly() throws Exception {
        mockMvc.perform(get("/catalog/services")
                        .param("pageNum", "1")
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].serviceId").value(1))
                .andExpect(jsonPath("$.data.items[0].merchantName").value("Mori Atelier"))
                .andExpect(jsonPath("$.data.items[0].tags[0]").value("热门"));
    }

    @Test
    void shouldReturnVisibleServiceDetailWithMerchantName() throws Exception {
        mockMvc.perform(get("/catalog/services/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.serviceId").value(1))
                .andExpect(jsonPath("$.data.merchantName").value("Mori Atelier"))
                .andExpect(jsonPath("$.data.categoryName").value("洗剪吹"));
    }

    @Test
    void shouldRejectInvisibleServiceDetail() throws Exception {
        mockMvc.perform(get("/catalog/services/2"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40403));
    }

    @Test
    void shouldCreateServiceWithTagsAndMedia() throws Exception {
        when(userClient.getMerchant()).thenReturn(101L);

        Map<String, Object> request = Map.of(
                "categoryId", 1,
                "serviceName", "上门洗护",
                "coverUrl", "https://hscut-system.oss-cn-test.aliyuncs.com/catalog/service/101/2026/04/19/cover3.png",
                "description", "适合预约",
                "price", 128.00,
                "duration", 90,
                "supportHomeService", 1,
                "mediaUrls", List.of(
                        "https://hscut-system.oss-cn-test.aliyuncs.com/catalog/service/101/2026/04/19/m1.png",
                        "https://hscut-system.oss-cn-test.aliyuncs.com/catalog/service/101/2026/04/19/m2.png"
                ),
                "tags", List.of("上门", "精选")
        );

        mockMvc.perform(post("/merchant/catalog/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        Integer serviceCount = jdbcTemplate.queryForObject("select count(*) from service_info where service_name = '上门洗护' and audit_status = 'PENDING' and publish_status = 'DRAFT'", Integer.class);
        Integer tagCount = jdbcTemplate.queryForObject("select count(*) from service_tag where tag_name in ('上门', '精选')", Integer.class);
        Integer mediaCount = jdbcTemplate.queryForObject("select count(*) from service_media where media_url like 'https://hscut-system.oss-cn-test.aliyuncs.com/catalog/service/101/%'", Integer.class);

        Assertions.assertEquals(1, serviceCount);
        Assertions.assertEquals(2, tagCount);
        Assertions.assertEquals(2, mediaCount);
    }

    @Test
    void shouldLogicalDeleteOwnServiceOnly() throws Exception {
        when(userClient.getMerchant()).thenReturn(101L);

        mockMvc.perform(delete("/merchant/catalog/services/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        Integer deleted = jdbcTemplate.queryForObject("select deleted from service_info where id = 1", Integer.class);
        Assertions.assertEquals(1, deleted);
    }

    @Test
    void shouldReturnAdminAuditListWhenCurrentUserIsAdmin() throws Exception {
        when(userClient.getCurrentUserInfo()).thenReturn(buildCurrentUserResponse(9001L, "ADMIN"));

        mockMvc.perform(get("/admin/catalogServices")
                        .param("pageNum", "1")
                        .param("pageSize", "10")
                        .param("auditStatus", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].serviceId").value(2))
                .andExpect(jsonPath("$.data.items[0].auditStatus").value("PENDING"));
    }

    @Test
    void shouldApprovePendingServiceAndPersistAuditRemark() throws Exception {
        when(userClient.getCurrentUserInfo()).thenReturn(buildCurrentUserResponse(9001L, "ADMIN"));

        mockMvc.perform(post("/admin/catalogServices/2/approve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("remark", "资料完整，审核通过"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        Map<String, Object> auditResult = jdbcTemplate.queryForMap(
                "select audit_status, publish_status, audit_remark, updated_by from service_info where id = 2"
        );
        Assertions.assertEquals("APPROVED", auditResult.get("audit_status"));
        Assertions.assertEquals("DRAFT", auditResult.get("publish_status"));
        Assertions.assertEquals("资料完整，审核通过", auditResult.get("audit_remark"));
        Assertions.assertEquals(9001L, ((Number) auditResult.get("updated_by")).longValue());
    }

    @Test
    void shouldRejectNonAdminAccessToAuditEndpoints() throws Exception {
        when(userClient.getCurrentUserInfo()).thenReturn(buildCurrentUserResponse(101L, "USER"));

        mockMvc.perform(post("/admin/catalogServices/2/reject")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("remark", "无管理员权限"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40303));
    }

    private ApiResponse<UserCurrentInfoDTO> buildCurrentUserResponse(Long userId, String... roleCodes) {
        UserCurrentInfoDTO currentUser = new UserCurrentInfoDTO();
        currentUser.setId(userId);
        currentUser.setRoleCodes(List.of(roleCodes));
        return ApiResponse.success("success", currentUser);
    }

    private MerchantSimpleDTO buildMerchantSimple(Long merchantId, String shopName) {
        MerchantSimpleDTO merchant = new MerchantSimpleDTO();
        merchant.setMerchantId(merchantId);
        merchant.setShopName(shopName);
        return merchant;
    }
}
