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
package cn.jfspeed.mybatis.config;

import cn.jfspeed.common.core.context.TenantScopeBridge;
import cn.jfspeed.mybatis.tenant.JfFastTenantLineHandler;
import cn.jfspeed.mybatis.tenant.PropertiesTenantRuleProvider;
import cn.jfspeed.mybatis.tenant.TenantAutoFillHandler;
import cn.jfspeed.mybatis.tenant.TenantColumnWriteGuard;
import cn.jfspeed.mybatis.tenant.TenantProperties;
import cn.jfspeed.mybatis.tenant.TenantRuleProvider;
import cn.jfspeed.mybatis.tenant.TenantScopeBridgeImpl;
import cn.jfspeed.mybatis.tenant.TenantTableColumnResolver;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * 多租户基础能力自动配置。
 *
 * <p>仅当 {@code jffast.mybatis.tenant.enabled=true} 时装配；默认关闭，单租户部署
 * 保持原有行为。装配后提供：租户规则、列探测器、行级 SQL 拦截器、自动填充、
 * 写入闸门与跨线程上下文桥。
 *
 * @author jffast
 */
@AutoConfiguration
@AutoConfigureAfter(JfFastMybatisAutoConfiguration.class)
@ConditionalOnClass(TenantLineInnerInterceptor.class)
@EnableConfigurationProperties(TenantProperties.class)
@ConditionalOnProperty(prefix = "jffast.mybatis.tenant", name = "enabled", havingValue = "true")
public class JfFastTenantAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(TenantRuleProvider.class)
    public TenantRuleProvider tenantRuleProvider(TenantProperties tenantProperties) {
        return new PropertiesTenantRuleProvider(tenantProperties);
    }

    @Bean
    @ConditionalOnMissingBean
    public TenantTableColumnResolver tenantTableColumnResolver(ObjectProvider<javax.sql.DataSource> dataSourceProvider) {
        return new TenantTableColumnResolver(dataSourceProvider);
    }

    @Bean
    @ConditionalOnMissingBean
    public JfFastTenantLineHandler jfFastTenantLineHandler(TenantRuleProvider ruleProvider,
                                                           TenantTableColumnResolver tableColumnResolver) {
        return new JfFastTenantLineHandler(ruleProvider, tableColumnResolver);
    }

    @Bean
    @ConditionalOnMissingBean
    public TenantLineInnerInterceptor tenantLineInnerInterceptor(JfFastTenantLineHandler tenantLineHandler) {
        return new TenantLineInnerInterceptor(tenantLineHandler);
    }

    @Bean
    @ConditionalOnMissingBean
    public TenantColumnWriteGuard tenantColumnWriteGuard(TenantRuleProvider ruleProvider) {
        return new TenantColumnWriteGuard(ruleProvider);
    }

    @Bean
    @Primary
    @ConditionalOnMissingBean(TenantAutoFillHandler.class)
    public TenantAutoFillHandler tenantAutoFillHandler(TenantRuleProvider ruleProvider) {
        return new TenantAutoFillHandler(ruleProvider);
    }

    @Bean
    @ConditionalOnMissingBean(TenantScopeBridge.class)
    public TenantScopeBridge tenantScopeBridge() {
        return new TenantScopeBridgeImpl();
    }
}