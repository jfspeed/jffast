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
package cn.jfspeed.security.filter;

import cn.hutool.core.util.StrUtil;
import cn.jfspeed.common.core.base.BaseConstant;
import cn.jfspeed.common.security.domain.dto.LoginUser;
import cn.jfspeed.common.security.util.LoginUtil;
import cn.jfspeed.mybatis.tenant.TenantContext;
import cn.jfspeed.mybatis.tenant.TenantRuleProvider;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.AntPathMatcher;

import java.io.IOException;
import java.util.Set;

/**
 * 租户上下文过滤器：把请求解析出的 tenantId 写入 {@link TenantContext}。
 *
 * <p>解析规则：
 * <ul>
 *   <li>匿名请求：按 {@code X-Tenant-Id} 请求头解析（未带则无租户上下文）；</li>
 *   <li>已登录用户：非超管固定使用登录用户自身 tenantId（忽略请求头）；超管可带
 *       {@code X-Tenant-Id} 切换租户视角，不带则按自身归属或平台视角；</li>
 *   <li>已登录但无租户归属的非超管用户：不采信请求头，使用无租户可见域哨兵 {@code -1}，
 *       避免退化为全量视角。</li>
 * </ul>
 *
 * <p>请求结束后无论成功失败都会清理 {@link TenantContext}，防止线程池复用串租户。
 *
 * @author jffast
 */
@Slf4j
public class TenantFilter implements Filter {

    private static final String TENANT_HEADER = "X-Tenant-Id";

    /** 无租户归属普通用户使用的哨兵租户 ID：查不到任何租户数据，也不会被当成平台全量视角 */
    private static final Long NO_TENANT_VIEW = -1L;

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    private final TenantRuleProvider ruleProvider;

    public TenantFilter(TenantRuleProvider ruleProvider) {
        this.ruleProvider = ruleProvider;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        try {
            if (ruleProvider.isEnabled() && !isIgnoredUrl(httpRequest)) {
                Long tenantId = resolveTenantId(httpRequest);
                if (tenantId != null) {
                    TenantContext.setTenantId(tenantId);
                }
            }
            chain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    private boolean isIgnoredUrl(HttpServletRequest request) {
        Set<String> ignoreUrls = ruleProvider.getIgnoreUrls();
        if (ignoreUrls == null || ignoreUrls.isEmpty()) {
            return false;
        }
        String path = resolvePath(request);
        for (String pattern : ignoreUrls) {
            if (pattern != null && (PATH_MATCHER.match(pattern, path) || pattern.equals(path))) {
                return true;
            }
        }
        return false;
    }

    private String resolvePath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (StrUtil.isNotBlank(contextPath) && uri.startsWith(contextPath)) {
            uri = uri.substring(contextPath.length());
        }
        return uri;
    }

    private Long resolveTenantId(HttpServletRequest request) {
        try {
            LoginUser loginUser = LoginUtil.getLoginUser();
            if (loginUser == null) {
                return resolveFromHeader(request, null);
            }

            Long userTenantId = loginUser.getTenantId();
            boolean isSuperAdmin = LoginUtil.getRoleCodeList().contains(BaseConstant.ROLE_SUPER_ADMIN);

            if (isSuperAdmin) {
                return resolveFromHeader(request, userTenantId);
            }
            if (userTenantId != null) {
                return userTenantId;
            }
            log.warn("用户 {} 无租户归属，本次请求按无租户可见域处理（tenant_id={}）",
                    loginUser.getUserName(), NO_TENANT_VIEW);
            return NO_TENANT_VIEW;
        } catch (Exception e) {
            // fail-closed：登录态解析异常时不采信任何可伪造请求头
            log.warn("租户解析异常，本次请求按无租户可见域处理: {}", e.getMessage());
            return NO_TENANT_VIEW;
        }
    }

    private Long resolveFromHeader(HttpServletRequest request, Long fallback) {
        String headerTenantId = request.getHeader(TENANT_HEADER);
        if (headerTenantId != null && !headerTenantId.isEmpty()) {
            try {
                return Long.parseLong(headerTenantId);
            } catch (NumberFormatException e) {
                log.warn("Invalid tenant id from header: {}", headerTenantId);
            }
        }
        return fallback;
    }
}