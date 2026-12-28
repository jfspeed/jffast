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

import cn.jfspeed.common.core.exception.BusinessException;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 租户列写入闸门单元测试。
 *
 * @author jffast
 */
class TenantColumnWriteGuardTest {

    private TenantRuleProvider provider;
    private TenantColumnWriteGuard guard;

    @BeforeEach
    void setUp() {
        provider = mock(TenantRuleProvider.class);
        when(provider.isEnabled()).thenReturn(true);
        when(provider.getColumn()).thenReturn("tenant_id");
        guard = new TenantColumnWriteGuard(provider);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("UpdateWrapper 显式写 tenant_id 直接拒绝")
    void rejectWrapperTenantAssignment() {
        UpdateWrapper<Object> wrapper = new UpdateWrapper<>();
        wrapper.set("tenant_id", 9L);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> guard.beforeUpdate(null, null, wrapper));
        assertEquals(403, ex.getCode());
    }

    @Test
    @DisplayName("UpdateWrapper 普通字段更新放行")
    void allowWrapperNormalAssignment() {
        UpdateWrapper<Object> wrapper = new UpdateWrapper<>();
        wrapper.set("title", "ok");
        assertDoesNotThrow(() -> guard.beforeUpdate(null, null, wrapper));
    }

    @Test
    @DisplayName("无租户上下文时实体租户列被剥离，归属保持原值")
    void stripTenantWithoutContext() {
        DemoEntity entity = new DemoEntity();
        entity.tenantId = 9L;
        guard.beforeUpdate(null, null, entity);
        assertNull(entity.tenantId);
    }

    @Test
    @DisplayName("有租户上下文时不剥离，交由自动填充强制覆盖")
    void keepTenantWithContext() {
        TenantContext.setTenantId(5L);
        DemoEntity entity = new DemoEntity();
        entity.tenantId = 9L;
        Map<String, Object> params = new HashMap<>();
        params.put("et", entity);
        guard.beforeUpdate(null, null, params);
        assertEquals(9L, entity.tenantId);
    }

    @Test
    @DisplayName("exclude=false 的 BaseEntity 软字段不视为持久化租户列")
    void ignoreNonPersistentTenantField() {
        NonPersistentTenantEntity entity = new NonPersistentTenantEntity();
        entity.tenantId = 9L;
        guard.beforeUpdate(null, null, entity);
        assertEquals(9L, entity.tenantId);
        assertNull(TenantColumnWriteGuard.findTenantColumnField(NonPersistentTenantEntity.class, "tenant_id"));
    }

    static class DemoEntity {
        @TableField("tenant_id")
        private Long tenantId;
    }

    static class NonPersistentTenantEntity {
        @TableField(exist = false)
        private Long tenantId;
    }
}