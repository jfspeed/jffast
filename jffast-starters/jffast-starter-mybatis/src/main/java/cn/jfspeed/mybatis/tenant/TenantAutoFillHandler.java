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

import cn.jfspeed.common.core.annotation.IgnoreBaseField;
import cn.jfspeed.common.core.context.AuditContext;
import cn.jfspeed.common.security.domain.dto.LoginUser;
import cn.jfspeed.common.security.util.LoginUtil;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.reflection.MetaObject;

import java.time.LocalDateTime;

/**
 * 租户自动填充处理器：审计字段之外，在存在租户上下文时强制写入当前租户。
 *
 * <p>写侧只认租户上下文：请求体里携带的 tenantId 与上下文不一致时按上下文覆盖；
 * 无租户上下文时不填充（平台级写入保持原有语义，更新路径的防篡改由写入闸门兜底）。
 *
 * @author jffast
 */
@Slf4j
public class TenantAutoFillHandler implements MetaObjectHandler {

    private final TenantRuleProvider ruleProvider;

    public TenantAutoFillHandler(TenantRuleProvider ruleProvider) {
        this.ruleProvider = ruleProvider;
    }

    @Override
    public void insertFill(MetaObject metaObject) {
        IgnoreBaseField ignore = getIgnoreAnnotation(metaObject);
        Long userId = getUserId();

        if (!isIgnored(ignore, "createBy") && metaObject.hasSetter("createBy")) {
            Object val = metaObject.getValue("createBy");
            if (val == null) {
                this.setFieldValByName("createBy", userId, metaObject);
            }
        }
        if (!isIgnored(ignore, "createTime") && metaObject.hasSetter("createTime")) {
            Object val = metaObject.getValue("createTime");
            if (val == null) {
                this.setFieldValByName("createTime", LocalDateTime.now(), metaObject);
            }
        }
        if (!isIgnored(ignore, "updateBy") && metaObject.hasSetter("updateBy")) {
            Object val = metaObject.getValue("updateBy");
            if (val == null) {
                this.setFieldValByName("updateBy", userId, metaObject);
            }
        }
        if (!isIgnored(ignore, "updateTime") && metaObject.hasSetter("updateTime")) {
            Object val = metaObject.getValue("updateTime");
            if (val == null) {
                this.setFieldValByName("updateTime", LocalDateTime.now(), metaObject);
            }
        }
        if (!isIgnored(ignore, "deptId") && metaObject.hasSetter("deptId")) {
            Object deptId = metaObject.getValue("deptId");
            if (deptId == null) {
                Long currentDeptId = getCurrentDeptId();
                if (currentDeptId != null) {
                    this.setFieldValByName("deptId", currentDeptId, metaObject);
                }
            }
        }
        fillTenantId(metaObject, ignore);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        IgnoreBaseField ignore = getIgnoreAnnotation(metaObject);
        Long userId = getUserId();

        if (!isIgnored(ignore, "updateBy") && metaObject.hasSetter("updateBy")) {
            this.setFieldValByName("updateBy", userId, metaObject);
        }
        if (!isIgnored(ignore, "updateTime") && metaObject.hasSetter("updateTime")) {
            this.setFieldValByName("updateTime", LocalDateTime.now(), metaObject);
        }
        fillTenantId(metaObject, ignore);
    }

    /**
     * 写侧只认租户上下文：请求体里带的 tenantId 一律忽略/覆盖。
     */
    private void fillTenantId(MetaObject metaObject, IgnoreBaseField ignore) {
        if (isIgnored(ignore, "tenantId") || (ignore != null && ignore.skipTenantAutoFill())
                || !ruleProvider.isEnabled() || !metaObject.hasSetter("tenantId")) {
            return;
        }
        Long currentTenantId = TenantContext.getTenantId();
        if (currentTenantId == null) {
            return;
        }
        Object provided = metaObject.getValue("tenantId");
        if (provided != null && !currentTenantId.equals(toLong(provided))) {
            log.warn("请求携带 tenantId={} 与当前租户上下文 {} 不一致，已按上下文强制覆盖",
                    provided, currentTenantId);
        }
        this.setFieldValByName("tenantId", currentTenantId, metaObject);
    }

    private static Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private IgnoreBaseField getIgnoreAnnotation(MetaObject metaObject) {
        try {
            Object original = metaObject.getOriginalObject();
            if (original != null) {
                return original.getClass().getAnnotation(IgnoreBaseField.class);
            }
        } catch (Exception e) {
            log.debug("Failed to get @IgnoreBaseField annotation: {}", e.getMessage());
        }
        return null;
    }

    private boolean isIgnored(IgnoreBaseField ignore, String fieldName) {
        if (ignore == null) {
            return false;
        }
        return switch (fieldName) {
            case "tenantId" -> ignore.tenantId();
            case "deptId" -> ignore.deptId();
            case "createBy" -> ignore.createBy();
            case "createTime" -> ignore.createTime();
            case "updateBy" -> ignore.updateBy();
            case "updateTime" -> ignore.updateTime();
            default -> false;
        };
    }

    private Long getUserId() {
        Long auditUserId = AuditContext.getUserId();
        if (auditUserId != null) {
            return auditUserId;
        }
        try {
            Long id = LoginUtil.getLoginUserId();
            return id != null ? id : 0L;
        } catch (Throwable e) {
            // 没有 Sa-Token 上下文时可能抛 NoClassDefFoundError(Error)，必须捕获 Throwable
            return 0L;
        }
    }

    private Long getCurrentDeptId() {
        try {
            LoginUser user = LoginUtil.getLoginUser();
            return user != null ? user.getDeptId() : null;
        } catch (Throwable e) {
            return null;
        }
    }
}