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
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.expression.NullValue;

import java.util.Set;

/**
 * 租户行级过滤处理器。
 *
 * <p>忽略判定顺序：内部固定忽略表 → 动态规则开关（关闭放行）→ 无租户上下文（放行）→
 * 规则忽略表 → 实体 {@link IgnoreBaseField#tenantId()} → 表无租户列（跳过）→ 追加条件。
 *
 * @author jffast
 */
public class JfFastTenantLineHandler implements TenantLineHandler {

    /**
     * 框架级默认忽略表：平台级配置/全局资源，不属于任何租户。
     * <p>sys_tenant 是租户定义表本身；扩展组件需要的内部配置表由 {@link TenantRuleProvider#internalIgnoreTables()}
     * 补充，且必须在读取动态配置前判定。
     */
    public static final Set<String> DEFAULT_IGNORE_TABLES = Set.of(
            "sys_menu",
            "sys_role_menu",
            "sys_safe",
            "sys_tenant",
            "sys_oauth2_client_config",
            "sys_notification_template_group");

    private final TenantRuleProvider ruleProvider;

    private final TenantTableColumnResolver tableColumnResolver;

    public JfFastTenantLineHandler(TenantRuleProvider ruleProvider,
                                   TenantTableColumnResolver tableColumnResolver) {
        this.ruleProvider = ruleProvider;
        this.tableColumnResolver = tableColumnResolver;
    }

    @Override
    public Expression getTenantId() {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId != null) {
            return new LongValue(tenantId);
        }
        return new NullValue();
    }

    @Override
    public String getTenantIdColumn() {
        return ruleProvider.getColumn();
    }

    @Override
    public boolean ignoreTable(String tableName) {
        // 读取动态配置前必须先判断内部表，避免「读配置 → 查配置表 → 又读配置」递归
        if (ruleProvider.internalIgnoreTables().contains(tableName)) {
            return true;
        }
        if (DEFAULT_IGNORE_TABLES.contains(tableName)) {
            return true;
        }
        if (!ruleProvider.isEnabled()) {
            return true;
        }
        // 无租户上下文（登录前未带租户头、启动 Runner、平台级任务等）不追加租户条件
        if (TenantContext.getTenantId() == null) {
            return true;
        }
        if (ruleProvider.getIgnoreTables().contains(tableName)) {
            return true;
        }
        if (isEntityTenantIgnored(tableName)) {
            return true;
        }
        if (!tableColumnResolver.hasColumn(tableName, ruleProvider.getColumn())) {
            return true;
        }
        return false;
    }

    private boolean isEntityTenantIgnored(String tableName) {
        try {
            TableInfo tableInfo = TableInfoHelper.getTableInfo(tableName);
            if (tableInfo != null) {
                Class<?> entityClass = tableInfo.getEntityType();
                if (entityClass != null) {
                    IgnoreBaseField annotation = entityClass.getAnnotation(IgnoreBaseField.class);
                    return annotation != null && annotation.tenantId();
                }
            }
        } catch (Exception e) {
            // 实体信息不可用时按未忽略处理，由列探测兜底
        }
        return false;
    }
}