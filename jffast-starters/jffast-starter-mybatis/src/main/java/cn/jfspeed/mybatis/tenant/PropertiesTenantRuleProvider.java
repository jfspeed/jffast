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

import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 基于 {@link TenantProperties} 的默认租户规则实现。
 *
 * @author jffast
 */
@Slf4j
public class PropertiesTenantRuleProvider implements TenantRuleProvider {

    private final TenantProperties properties;

    public PropertiesTenantRuleProvider(TenantProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean isEnabled() {
        return properties.isEnabled();
    }

    @Override
    public String getColumn() {
        return StrUtil.isBlank(properties.getColumn()) ? "tenant_id" : properties.getColumn().trim();
    }

    @Override
    public Set<String> getIgnoreTables() {
        return copy(properties.getIgnoreTables());
    }

    @Override
    public Set<String> getIgnoreUrls() {
        return copy(properties.getIgnoreUrls());
    }

    private Set<String> copy(List<String> source) {
        if (source == null || source.isEmpty()) {
            return Collections.emptySet();
        }
        Set<String> result = new LinkedHashSet<>();
        for (String item : source) {
            if (StrUtil.isNotBlank(item)) {
                result.add(item.trim());
            }
        }
        return result;
    }
}