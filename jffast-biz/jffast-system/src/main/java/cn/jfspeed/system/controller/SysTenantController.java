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
package cn.jfspeed.system.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaCheckRole;
import cn.hutool.core.util.StrUtil;
import cn.jfspeed.common.core.base.BaseConstant;
import cn.jfspeed.common.core.util.generator.IdUtils;
import cn.jfspeed.common.core.util.page.PageReq;
import cn.jfspeed.common.core.util.page.PageRes;
import cn.jfspeed.common.data.base.BaseController;
import cn.jfspeed.common.data.util.page.PageUtil;
import cn.jfspeed.common.web.domain.dto.R;
import cn.jfspeed.log.annotation.SLog;
import cn.jfspeed.system.entity.SysTenant;
import cn.jfspeed.system.service.SysTenantService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;

/**
 * 租户管理接口（仅启用多租户时注册，仅超级管理员可访问）。
 *
 * @author jffast
 */
@RestController
@RequestMapping("/sys/tenant")
@Tag(name = "租户管理")
@ConditionalOnProperty(prefix = "jffast.mybatis.tenant", name = "enabled", havingValue = "true")
public class SysTenantController extends BaseController<SysTenantService, SysTenant> {

    @GetMapping("/page")
    @SaCheckRole(BaseConstant.ROLE_SUPER_ADMIN)
    @SaCheckPermission("system:tenant:view")
    @Operation(summary = "租户分页列表")
    public R<PageRes<SysTenant>> page(@RequestParam(required = false) String tenantName,
                                      @RequestParam(required = false) String tenantCode,
                                      @RequestParam(required = false) Integer status,
                                      @ParameterObject PageReq pageReq) {
        LambdaQueryWrapper<SysTenant> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StrUtil.isNotBlank(tenantName), SysTenant::getTenantName, tenantName);
        queryWrapper.like(StrUtil.isNotBlank(tenantCode), SysTenant::getTenantCode, tenantCode);
        queryWrapper.eq(Objects.nonNull(status), SysTenant::getStatus, status);
        queryWrapper.orderByDesc(SysTenant::getCreateTime);
        return R.success(PageUtil.resultPageMp(service.page(pageReq.getPage(), queryWrapper)));
    }

    @GetMapping("/detail/{id}")
    @SaCheckRole(BaseConstant.ROLE_SUPER_ADMIN)
    @SaCheckPermission("system:tenant:view")
    @Operation(summary = "根据id获取租户")
    public R<SysTenant> getById(@PathVariable("id") Long id) {
        return R.success(service.getById(id));
    }

    @GetMapping("/list")
    @SaCheckRole(BaseConstant.ROLE_SUPER_ADMIN)
    @SaCheckPermission("system:tenant:view")
    @Operation(summary = "租户下拉列表")
    public R list() {
        LambdaQueryWrapper<SysTenant> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysTenant::getStatus, SysTenantService.STATUS_ENABLED);
        queryWrapper.orderByDesc(SysTenant::getCreateTime);
        return R.success(service.list(queryWrapper));
    }

    @SLog(title = "新增租户")
    @PostMapping("/create")
    @SaCheckRole(BaseConstant.ROLE_SUPER_ADMIN)
    @SaCheckPermission("system:tenant:add")
    @Operation(summary = "新增租户")
    public R create(@RequestBody SysTenant tenant) {
        if (tenant == null || StrUtil.isBlank(tenant.getTenantName())) {
            return R.error("租户名称不能为空");
        }
        if (StrUtil.isBlank(tenant.getTenantCode())) {
            return R.error("租户编码不能为空");
        }
        tenant.setTenantCode(tenant.getTenantCode().trim());
        tenant.setTenantName(tenant.getTenantName().trim());
        if (tenant.getTenantName().length() > SysTenantService.MAX_TENANT_NAME_LENGTH) {
            return R.error("租户名称长度不能超过" + SysTenantService.MAX_TENANT_NAME_LENGTH + "个字符");
        }
        if (tenant.getTenantCode().length() > SysTenantService.MAX_TENANT_CODE_LENGTH) {
            return R.error("租户编码长度不能超过" + SysTenantService.MAX_TENANT_CODE_LENGTH + "个字符");
        }
        if (service.checkTenantCode(tenant.getTenantCode(), tenant.getId())) {
            return R.error("租户编码已存在");
        }
        if (service.checkTenantName(tenant.getTenantName(), tenant.getId())) {
            return R.error("租户名称已存在");
        }
        tenant.setId(IdUtils.snowflakeShort());
        if (tenant.getStatus() == null) {
            tenant.setStatus(SysTenantService.STATUS_ENABLED);
        } else if (tenant.getStatus() != SysTenantService.STATUS_ENABLED
                && tenant.getStatus() != SysTenantService.STATUS_DISABLED) {
            return R.error("租户状态不合法");
        }
        tenant.setExpireTime(service.normalizeExpireTime(tenant.getExpireTime()));
        service.save(tenant);
        return R.success();
    }

    @SLog(title = "修改租户")
    @PutMapping("/update")
    @SaCheckRole(BaseConstant.ROLE_SUPER_ADMIN)
    @SaCheckPermission("system:tenant:update")
    @Operation(summary = "修改租户")
    public R update(@RequestBody SysTenant tenant) {
        if (tenant == null || tenant.getId() == null) {
            return R.error("租户ID不能为空");
        }
        SysTenant oldTenant = service.getById(tenant.getId());
        if (oldTenant == null) {
            return R.error("租户不存在");
        }
        if (BaseConstant.TENANT_DEFAULT.equals(oldTenant.getTenantCode())) {
            return R.error("默认租户禁止修改");
        }
        if (tenant.getStatus() != null && tenant.getStatus() != SysTenantService.STATUS_ENABLED
                && tenant.getStatus() != SysTenantService.STATUS_DISABLED) {
            return R.error("租户状态不合法");
        }
        if (StrUtil.isNotBlank(tenant.getTenantName())) {
            tenant.setTenantName(tenant.getTenantName().trim());
            if (tenant.getTenantName().length() > SysTenantService.MAX_TENANT_NAME_LENGTH) {
                return R.error("租户名称长度不能超过" + SysTenantService.MAX_TENANT_NAME_LENGTH + "个字符");
            }
            if (service.checkTenantName(tenant.getTenantName(), tenant.getId())) {
                return R.error("租户名称已存在");
            }
        }
        if (StrUtil.isNotBlank(tenant.getTenantCode())) {
            tenant.setTenantCode(tenant.getTenantCode().trim());
            if (tenant.getTenantCode().length() > SysTenantService.MAX_TENANT_CODE_LENGTH) {
                return R.error("租户编码长度不能超过" + SysTenantService.MAX_TENANT_CODE_LENGTH + "个字符");
            }
            if (service.checkTenantCode(tenant.getTenantCode(), tenant.getId())) {
                return R.error("租户编码已存在");
            }
        }
        String expireTime = service.normalizeExpireTime(tenant.getExpireTime());
        tenant.setExpireTime(expireTime);
        LambdaUpdateWrapper<SysTenant> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(SysTenant::getId, tenant.getId());
        updateWrapper.set(SysTenant::getExpireTime, expireTime);
        service.update(tenant, updateWrapper);
        return R.success();
    }

    @SLog(title = "删除租户")
    @DeleteMapping("/{id}")
    @SaCheckRole(BaseConstant.ROLE_SUPER_ADMIN)
    @SaCheckPermission("system:tenant:delete")
    @Operation(summary = "删除租户")
    public R delete(@PathVariable("id") Long id) {
        SysTenant tenant = service.getById(id);
        if (tenant != null && BaseConstant.TENANT_DEFAULT.equals(tenant.getTenantCode())) {
            return R.error("默认租户禁止删除");
        }
        if (service.hasUsers(id)) {
            return R.error("该租户下仍有用户，禁止删除");
        }
        service.removeById(id);
        return R.success();
    }
}