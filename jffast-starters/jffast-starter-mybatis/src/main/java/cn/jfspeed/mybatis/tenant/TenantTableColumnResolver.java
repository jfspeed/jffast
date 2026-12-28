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

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 判断表上是否真的有租户列。
 *
 * <p>租户拦截器只按表名决定是否追加条件，不看表结构；库中存在大量没有 tenant_id 列的表
 * （配置表、工作流/定时任务引擎表、平台级表等），如果盲目追加会导致 Unknown column。
 * 这里通过一条独立的 JDBC 元数据查询确认列是否存在，并按「表名|列名」缓存结果。
 * 列不存在、无数据源或查询失败一律返回 false（跳过隔离，优先保证接口可用）。
 *
 * @author jffast
 */
@Slf4j
public class TenantTableColumnResolver {

    private static final String COLUMN_EXISTS_SQL =
            "SELECT 1 FROM information_schema.COLUMNS "
                    + "WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = LOWER(?) "
                    + "AND LOWER(COLUMN_NAME) = LOWER(?) LIMIT 1";

    private final ObjectProvider<DataSource> dataSourceProvider;

    private final Map<String, Boolean> columnCache = new ConcurrentHashMap<>();

    public TenantTableColumnResolver(ObjectProvider<DataSource> dataSourceProvider) {
        this.dataSourceProvider = dataSourceProvider;
    }

    public boolean hasColumn(String tableName, String columnName) {
        if (tableName == null || tableName.isEmpty() || columnName == null || columnName.isEmpty()) {
            return false;
        }
        String cacheKey = tableName + "|" + columnName;
        Boolean cached = columnCache.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        boolean exists = queryColumnExists(tableName, columnName);
        columnCache.put(cacheKey, exists);
        if (!exists) {
            log.debug("表 {} 上不存在租户列 {}，跳过租户条件追加", tableName, columnName);
        }
        return exists;
    }

    private boolean queryColumnExists(String tableName, String columnName) {
        DataSource dataSource = dataSourceProvider.getIfAvailable();
        if (dataSource == null) {
            log.warn("未找到数据源，无法确认表 {} 是否有租户列 {}，按无租户列跳过隔离", tableName, columnName);
            return false;
        }
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(COLUMN_EXISTS_SQL)) {
            statement.setString(1, tableName);
            statement.setString(2, columnName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (Exception e) {
            log.warn("查询表 {} 的租户列失败，按无租户列跳过隔离：{}", tableName, e.getMessage());
            return false;
        }
    }
}