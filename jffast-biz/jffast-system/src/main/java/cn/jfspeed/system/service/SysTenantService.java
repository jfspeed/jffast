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

import cn.hutool.core.util.StrUtil;
import cn.jfspeed.common.core.exception.BusinessException;
import cn.jfspeed.common.data.base.BaseService;
import cn.jfspeed.system.entity.SysTenant;
import cn.jfspeed.system.entity.SysUser;
import cn.jfspeed.system.mapper.SysTenantMapper;
import cn.jfspeed.system.mapper.SysUserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * 租户管理服务（含基础生命周期校验）。
 *
 * @author jffast
 */
@Slf4j
@Service
public class SysTenantService extends BaseService<SysTenantMapper, SysTenant> {

    public static final int STATUS_DISABLED = 0;
    public static final int STATUS_ENABLED = 1;
    public static final int MAX_TENANT_NAME_LENGTH = 100;
    public static final int MAX_TENANT_CODE_LENGTH = 50;

    @Value("${jffast.mybatis.tenant.enabled:false}")
    private boolean tenantEnabled = false;

    @Resource
    private SysUserMapper sysUserMapper;

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_TIME_NO_SECONDS_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter SLASH_DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");
    private static final DateTimeFormatter SLASH_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy/MM/dd");

    public boolean checkTenantCode(String tenantCode, Long id) {
        QueryWrapper<SysTenant> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("tenant_code", tenantCode);
        if (id != null) {
            queryWrapper.ne("id", id);
        }
        return baseMapper.selectCount(queryWrapper) > 0;
    }

    public boolean checkTenantName(String tenantName, Long id) {
        QueryWrapper<SysTenant> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("tenant_name", tenantName);
        if (id != null) {
            queryWrapper.ne("id", id);
        }
        return baseMapper.selectCount(queryWrapper) > 0;
    }

    public boolean hasUsers(Long tenantId) {
        if (tenantId == null) {
            return false;
        }
        QueryWrapper<SysUser> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("tenant_id", tenantId);
        return sysUserMapper.selectCount(queryWrapper) > 0;
    }

    public SysTenant getByCode(String tenantCode) {
        LambdaQueryWrapper<SysTenant> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysTenant::getTenantCode, tenantCode);
        return baseMapper.selectOne(queryWrapper);
    }

    /**
     * 校验到期时间格式；空串/null 表示不限期。
     *
     * @return 规范化后的到期时间字符串（空串归一为 null）
     */
    public String normalizeExpireTime(String expireTime) {
        if (StrUtil.isBlank(expireTime)) {
            return null;
        }
        String text = expireTime.trim();
        try {
            parseExpireDateTime(text);
            return text;
        } catch (DateTimeParseException e) {
            throw new BusinessException("到期时间格式不正确，支持 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss");
        }
    }

    /**
     * 租户是否已到期。无法解析的到期时间按已到期处理（fail-closed）。
     */
    public boolean isExpired(String expireTime) {
        if (StrUtil.isBlank(expireTime)) {
            return false;
        }
        try {
            LocalDateTime deadline = parseExpireDateTime(expireTime.trim());
            return !deadline.isAfter(LocalDateTime.now());
        } catch (DateTimeParseException e) {
            log.warn("租户到期时间无法解析，按已到期处理：expireTime={}", expireTime);
            return true;
        }
    }

    /**
     * 校验租户是否可用（存在、启用、未到期）；tenantId 为空表示平台/单租户身份，直接放行。
     */
    public SysTenant requireUsable(Long tenantId) {
        if (!tenantEnabled || tenantId == null) {
            return null;
        }
        SysTenant tenant = getById(tenantId);
        if (tenant == null) {
            throw new BusinessException("租户不存在");
        }
        if (tenant.getStatus() == null || tenant.getStatus() != STATUS_ENABLED) {
            throw new BusinessException("租户已禁用");
        }
        if (isExpired(tenant.getExpireTime())) {
            throw new BusinessException("租户已到期");
        }
        return tenant;
    }

    private LocalDateTime parseExpireDateTime(String text) {
        try {
            return LocalDateTime.parse(text, DATE_TIME_FORMATTER);
        } catch (DateTimeParseException ignored) {
            // try next
        }
        try {
            return LocalDateTime.parse(text, DATE_TIME_NO_SECONDS_FORMATTER);
        } catch (DateTimeParseException ignored) {
            // try next
        }
        try {
            return LocalDateTime.parse(text, SLASH_DATE_TIME_FORMATTER);
        } catch (DateTimeParseException ignored) {
            // try next
        }
        try {
            // 纯日期按当天结束时间处理：到期日当天仍可用
            LocalDate date = LocalDate.parse(text, DATE_FORMATTER);
            return date.atTime(23, 59, 59);
        } catch (DateTimeParseException ignored) {
            // try next
        }
        LocalDate date = LocalDate.parse(text, SLASH_DATE_FORMATTER);
        return date.atTime(23, 59, 59);
    }
}