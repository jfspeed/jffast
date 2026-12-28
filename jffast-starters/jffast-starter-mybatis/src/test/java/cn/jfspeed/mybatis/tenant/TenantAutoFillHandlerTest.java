/*
 * Copyright 2024-2026 jffast
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package cn.jfspeed.mybatis.tenant;

import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 租户自动填充单元测试。
 *
 * @author jffast
 */
class TenantAutoFillHandlerTest {

    private TenantRuleProvider provider;
    private TenantAutoFillHandler handler;

    @BeforeEach
    void setUp() {
        provider = mock(TenantRuleProvider.class);
        when(provider.isEnabled()).thenReturn(true);
        when(provider.getColumn()).thenReturn("tenant_id");
        handler = new TenantAutoFillHandler(provider);
        TableInfoHelper.initTableInfo(new org.apache.ibatis.builder.MapperBuilderAssistant(
                new com.baomidou.mybatisplus.core.MybatisConfiguration(), ""), DemoEntity.class);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("插入时按租户上下文强制覆盖请求体携带的 tenantId")
    void insertOverridesTenantId() {
        TenantContext.setTenantId(5L);
        DemoEntity entity = new DemoEntity();
        entity.tenantId = 99L;
        MetaObject metaObject = SystemMetaObject.forObject(entity);
        handler.insertFill(metaObject);
        assertEquals(5L, entity.tenantId);
        assertNotNull(entity.createTime);
    }

    @Test
    @DisplayName("更新时有租户上下文同样强制覆盖 tenantId")
    void updateOverridesTenantId() {
        TenantContext.setTenantId(7L);
        DemoEntity entity = new DemoEntity();
        entity.tenantId = 99L;
        MetaObject metaObject = SystemMetaObject.forObject(entity);
        handler.updateFill(metaObject);
        assertEquals(7L, entity.tenantId);
        assertNotNull(entity.updateTime);
    }

    @Test
    @DisplayName("无租户上下文时不填充 tenantId")
    void noContextKeepsValue() {
        DemoEntity entity = new DemoEntity();
        entity.tenantId = 99L;
        MetaObject metaObject = SystemMetaObject.forObject(entity);
        handler.insertFill(metaObject);
        assertEquals(99L, entity.tenantId);
    }

    static class DemoEntity {
        private Long tenantId;
        private Long createBy;
        private LocalDateTime createTime;
        private Long updateBy;
        private LocalDateTime updateTime;

        public Long getTenantId() { return tenantId; }
        public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
        public Long getCreateBy() { return createBy; }
        public void setCreateBy(Long createBy) { this.createBy = createBy; }
        public LocalDateTime getCreateTime() { return createTime; }
        public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
        public Long getUpdateBy() { return updateBy; }
        public void setUpdateBy(Long updateBy) { this.updateBy = updateBy; }
        public LocalDateTime getUpdateTime() { return updateTime; }
        public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
    }
}