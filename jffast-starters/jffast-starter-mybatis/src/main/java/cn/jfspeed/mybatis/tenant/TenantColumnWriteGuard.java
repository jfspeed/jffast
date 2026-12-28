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
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.Update;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlCommandType;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 租户列写入闸门：禁止通过 {@code UpdateWrapper} / {@code LambdaUpdateWrapper} 显式写租户列，
 * 并在无租户上下文时剥离实体 UPDATE 中的租户列，防止跨租户改写行归属。
 *
 * <p>合法通道：实体 insert/updateById 在租户上下文中由 {@link TenantAutoFillHandler} 强制覆盖；
 * 平台级/系统级 INSERT 允许业务服务显式指定 tenant_id（如全局配置 0）；
 * 租户拦截器自身在 WHERE 追加条件不受影响；自定义 SQL 由代码显式声明，不在此判定。
 *
 * @author jffast
 */
@Slf4j
public class TenantColumnWriteGuard implements InnerInterceptor {

    private final TenantRuleProvider ruleProvider;

    public TenantColumnWriteGuard(TenantRuleProvider ruleProvider) {
        this.ruleProvider = ruleProvider;
    }

    @Override
    public void beforeUpdate(Executor executor, MappedStatement ms, Object parameter) {
        if (parameter == null || !ruleProvider.isEnabled()) {
            return;
        }
        // 只约束 UPDATE：INSERT 的 tenant_id 可能由业务服务显式指定（如平台超管维护全局配置
        // tenant_id=0、创建租户用户），不能按「无上下文」剥离，否则会把 NOT NULL 列写成 null。
        if (ms != null && ms.getSqlCommandType() != SqlCommandType.UPDATE) {
            return;
        }
        String tenantColumn = ruleProvider.getColumn();
        if (tenantColumn == null || tenantColumn.isBlank()) {
            return;
        }

        Object wrapper;
        Object entity;
        if (parameter instanceof Wrapper<?>) {
            wrapper = parameter;
            entity = null;
        } else if (parameter instanceof Map<?, ?> map) {
            wrapper = valueIfPresent(map, Constants.WRAPPER);
            entity = valueIfPresent(map, Constants.ENTITY);
        } else {
            wrapper = null;
            entity = parameter;
        }

        if (wrapper instanceof Update<?, ?> update) {
            assertNoTenantAssignment(ms, update.getSqlSet(), tenantColumn);
        }
        if (entity != null) {
            auditEntityWrite(ms, entity, tenantColumn);
        }
    }

    private void assertNoTenantAssignment(MappedStatement ms, String sqlSet, String tenantColumn) {
        if (sqlSet == null || sqlSet.isEmpty() || !containsTenantAssignment(tenantColumn, sqlSet)) {
            return;
        }
        log.error("拒绝显式写入租户列：statement={}，set={}", statementId(ms), sqlSet);
        throw new BusinessException(403,
                "租户列不可写：" + tenantColumn + " 只能由租户上下文自动填充，禁止在 "
                        + "UpdateWrapper / LambdaUpdateWrapper 中显式 set；"
                        + "请改用实体更新（insert / updateById），或先显式切换租户上下文");
    }

    private void auditEntityWrite(MappedStatement ms, Object entity, String tenantColumn) {
        Field field = findTenantColumnField(entity.getClass(), tenantColumn);
        if (field == null) {
            return;
        }
        Object provided = readField(field, entity);
        if (provided == null) {
            return;
        }
        Long currentTenantId = TenantContext.getTenantId();
        if (currentTenantId != null) {
            log.debug("实体更新携带 {}={}，将由自动填充按租户上下文 {} 强制覆盖，statement={}",
                    tenantColumn, provided, currentTenantId, statementId(ms));
            return;
        }
        try {
            field.setAccessible(true);
            field.set(entity, null);
        } catch (IllegalAccessException | RuntimeException e) {
            log.error("实体更新携带租户列但无租户上下文，且无法剥离该字段，拒绝写入：column={}, statement={}, err={}",
                    tenantColumn, statementId(ms), e.getMessage());
            throw new BusinessException(403,
                    "租户列不可写：当前无租户上下文，且无法从实体中剥离 " + tenantColumn
                            + "；请显式设置租户上下文后重试");
        }
        log.warn("实体更新携带 {}={} 但当前无租户上下文：已从 SET 中剔除（该行租户归属保持原值）；"
                        + "如需跨租户改写归属，必须先显式设置租户上下文。statement={}",
                tenantColumn, provided, statementId(ms));
    }

    private static Object valueIfPresent(Map<?, ?> map, String key) {
        return map.containsKey(key) ? map.get(key) : null;
    }

    static Field findTenantColumnField(Class<?> type, String tenantColumn) {
        Class<?> clazz = type;
        while (clazz != null && !clazz.isInterface()) {
            for (Field field : clazz.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic()) {
                    continue;
                }
                if (!columnOf(field).equalsIgnoreCase(tenantColumn)) {
                    continue;
                }
                TableField tableField = field.getAnnotation(TableField.class);
                if (tableField != null && !tableField.exist()) {
                    return null;
                }
                return field;
            }
            clazz = clazz.getSuperclass();
        }
        return null;
    }

    private static Object readField(Field field, Object entity) {
        try {
            field.setAccessible(true);
            return field.get(entity);
        } catch (IllegalAccessException | RuntimeException e) {
            log.debug("读取实体租户列失败：type={}，err={}", entity.getClass().getName(), e.getMessage());
            return null;
        }
    }

    private static String columnOf(Field field) {
        TableField tableField = field.getAnnotation(TableField.class);
        if (tableField != null && !tableField.value().isBlank()) {
            return tableField.value();
        }
        return camelToUnderscore(field.getName());
    }

    private static String camelToUnderscore(String name) {
        StringBuilder builder = new StringBuilder(name.length() + 4);
        for (char c : name.toCharArray()) {
            if (Character.isUpperCase(c)) {
                if (!builder.isEmpty()) {
                    builder.append('_');
                }
                builder.append(Character.toLowerCase(c));
            } else {
                builder.append(c);
            }
        }
        return builder.toString();
    }

    private static String statementId(MappedStatement ms) {
        return ms == null ? "-" : ms.getId();
    }

    private static boolean containsTenantAssignment(String tenantColumn, String sqlSet) {
        Pattern pattern = Pattern.compile(
                "(?:^|,)\\s*(?:[A-Za-z_][A-Za-z0-9_$]*\\.)?" + Pattern.quote(tenantColumn) + "\\s*=",
                Pattern.CASE_INSENSITIVE);
        return pattern.matcher(sqlSet).find();
    }
}