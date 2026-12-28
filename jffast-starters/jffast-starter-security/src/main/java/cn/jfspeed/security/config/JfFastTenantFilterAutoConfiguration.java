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
package cn.jfspeed.security.config;

import cn.jfspeed.mybatis.tenant.TenantRuleProvider;
import cn.jfspeed.security.filter.TenantFilter;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;

/**
 * 租户请求过滤器自动配置（仅在启用多租户且 mybatis 租户核心存在时注册）。
 *
 * @author jffast
 */
@AutoConfiguration
@AutoConfigureAfter(name = "cn.jfspeed.mybatis.config.JfFastTenantAutoConfiguration")
@ConditionalOnClass(name = {"org.springframework.boot.web.servlet.FilterRegistrationBean",
        "cn.jfspeed.mybatis.tenant.TenantRuleProvider"})
@ConditionalOnBean(TenantRuleProvider.class)
@ConditionalOnProperty(prefix = "jffast.mybatis.tenant", name = "enabled", havingValue = "true")
public class JfFastTenantFilterAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(name = "tenantFilterRegistration")
    public FilterRegistrationBean<TenantFilter> tenantFilterRegistration(TenantRuleProvider ruleProvider) {
        FilterRegistrationBean<TenantFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new TenantFilter(ruleProvider));
        registration.addUrlPatterns("/*");
        // 必须排在 Spring Boot 的 RequestContextFilter（order = -105）之后：
        // TenantFilter 需要读取登录会话，依赖 RequestContextHolder 绑定完成。
        registration.setOrder(-105 + 1);
        registration.setName("tenantFilter");
        return registration;
    }
}