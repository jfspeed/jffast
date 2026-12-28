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
import cn.jfspeed.mybatis.tenant.TenantRuleProvider;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * 多租户自动配置装配测试。
 *
 * @author jffast
 */
class JfFastTenantAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JfFastTenantAutoConfiguration.class));

    @Test
    @DisplayName("enabled=true 时装配默认规则、行级拦截器、写入闸门、自动填充与上下文桥")
    void wiresBeansWhenEnabled() {
        runner.withPropertyValues("jffast.mybatis.tenant.enabled=true")
                .run(context -> {
                    assertEquals(1, context.getBeansOfType(TenantRuleProvider.class).size());
                    assertInstanceOf(PropertiesTenantRuleProvider.class,
                            context.getBean(TenantRuleProvider.class));
                    assertEquals(1, context.getBeansOfType(TenantLineInnerInterceptor.class).size());
                    assertEquals(1, context.getBeansOfType(TenantColumnWriteGuard.class).size());
                    assertEquals(1, context.getBeansOfType(TenantAutoFillHandler.class).size());
                    assertEquals(1, context.getBeansOfType(TenantScopeBridge.class).size());
                    assertEquals(1, context.getBeansOfType(JfFastTenantLineHandler.class).size());
                });
    }

    @Test
    @DisplayName("enabled=false（默认）时不装配任何租户能力")
    void backsOffWhenDisabled() {
        runner.run(context -> {
            assertEquals(0, context.getBeansOfType(TenantRuleProvider.class).size());
            assertEquals(0, context.getBeansOfType(TenantLineInnerInterceptor.class).size());
            assertEquals(0, context.getBeansOfType(TenantScopeBridge.class).size());
        });
    }
}