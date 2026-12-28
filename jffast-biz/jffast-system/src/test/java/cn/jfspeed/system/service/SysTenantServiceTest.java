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
package cn.jfspeed.system.service;

import cn.jfspeed.common.core.exception.BusinessException;
import cn.jfspeed.system.entity.SysTenant;
import cn.jfspeed.system.mapper.SysTenantMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 租户生命周期校验单元测试。
 *
 * @author jffast
 */
class SysTenantServiceTest {

    private final SysTenantService service = new SysTenantService();

    @Test
    @DisplayName("到期时间支持空值、日期与日期时间格式")
    void normalizeExpireTime() {
        assertNull(service.normalizeExpireTime(null));
        assertNull(service.normalizeExpireTime("  "));
        assertEquals("2030-01-01", service.normalizeExpireTime("2030-01-01"));
        assertEquals("2030-01-01 12:30:00", service.normalizeExpireTime("2030-01-01 12:30:00"));
        assertThrows(BusinessException.class, () -> service.normalizeExpireTime("2030/13/40 bad"));
    }

    @Test
    @DisplayName("到期判定：过去已过期、未来未过期、非法值按已过期兜底")
    void isExpired() {
        assertFalse(service.isExpired(null));
        assertTrue(service.isExpired("2020-01-01"));
        assertFalse(service.isExpired(LocalDate.now().plusDays(1).toString()));
        assertTrue(service.isExpired("not-a-date"));
    }

    @Test
    @DisplayName("租户禁用、到期、不存在均拒绝；启用且未到期放行")
    void requireUsable() {
        SysTenantMapper mapper = mock(SysTenantMapper.class);
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        ReflectionTestUtils.setField(service, "tenantEnabled", true);

        SysTenant tenant = new SysTenant();
        tenant.setId(10L);
        tenant.setStatus(1);
        tenant.setExpireTime(LocalDate.now().plusDays(1).toString());
        when(mapper.selectById(10L)).thenReturn(tenant);
        assertDoesNotThrow(() -> service.requireUsable(10L));

        tenant.setStatus(0);
        BusinessException disabled = assertThrows(BusinessException.class, () -> service.requireUsable(10L));
        assertEquals("租户已禁用", disabled.getMessage());

        tenant.setStatus(1);
        tenant.setExpireTime("2020-01-01");
        BusinessException expired = assertThrows(BusinessException.class, () -> service.requireUsable(10L));
        assertEquals("租户已到期", expired.getMessage());

        when(mapper.selectById(99L)).thenReturn(null);
        BusinessException missing = assertThrows(BusinessException.class, () -> service.requireUsable(99L));
        assertEquals("租户不存在", missing.getMessage());
    }

    @Test
    @DisplayName("未启用多租户时不做租户生命周期校验")
    void skipWhenTenantDisabled() {
        ReflectionTestUtils.setField(service, "tenantEnabled", false);
        assertNull(service.requireUsable(10L));
    }
}