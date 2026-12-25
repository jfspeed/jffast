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
package cn.jfspeed.web.config;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import cn.hutool.json.JSONUtil;
import cn.jfspeed.common.core.base.BaseConstant;
import cn.jfspeed.common.web.domain.dto.R;
import cn.jfspeed.common.core.exception.BusinessException;
import cn.jfspeed.common.core.util.SensitiveMaskUtil;
import cn.jfspeed.common.security.util.LoginUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;


/**
 * @author jffast
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionConfig {

    /*
     * 错误响应统一走 R.error(code, msg) 两参重载：链路 traceId 统一由 TraceIdFilter
     * 通过响应头 X-Trace-Id 下发，body 的 data 不承载追踪标识。
     */

    /**
     * 取当前请求 URI，无请求上下文时返回占位符。
     *
     * <p>{@link LoginUtil#getRequest()} 在无请求上下文（异步线程、非 servlet 线程、
     * 容器级错误分发）时返回 null；handler 直接调用 {@code .getRequestURI()} 会在
     * 异常处理器内部抛出 NPE，吞掉原始异常并退化成 Tomcat 默认错误页，因此统一经本方法取 URI。
     */
    private static String safeUri() {
        HttpServletRequest request = LoginUtil.getRequest();
        return request == null ? "-" : request.getRequestURI();
    }

    @ExceptionHandler(value = BusinessException.class)
    public R processException(BusinessException e) {
        log.error("自定义异常，uri:{}==>{}", safeUri(),e.getLocalizedMessage());
        return R.error(e.getCode(), e.getMessage());
    }

    @ResponseBody
    @ExceptionHandler(BindException.class)
    public R bindExceptionHandler(BindException ex) {
        StringBuilder sb = new StringBuilder();
        BindingResult bindingResult = ex.getBindingResult();
        if (bindingResult.hasErrors()) {
            for (int i = 0; i < bindingResult.getAllErrors().size(); i++) {
                ObjectError error = bindingResult.getAllErrors().get(i);
                sb.append((i == 0 ? "" : "\n") + error.getDefaultMessage());
            }
        }
        return R.error(400, sb.toString());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseBody
    public R handler(ConstraintViolationException ex) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        for (ConstraintViolation violation : ex.getConstraintViolations()) {
            sb.append((++i == 1 ? "" : "\n") + violation.getMessage());
        }
        return R.error(400, sb.toString());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseBody
    public R methodArgumentNotValidHandler(MethodArgumentNotValidException ex) {
        StringBuilder sb = new StringBuilder();
        BindingResult bindingResult = ex.getBindingResult();
        if (bindingResult.hasErrors()) {
            for (int i = 0; i < bindingResult.getAllErrors().size(); i++) {
                ObjectError error = bindingResult.getAllErrors().get(i);
                sb.append((i == 0 ? "" : "\n") + error.getDefaultMessage());
            }
        }
        return R.error(400, sb.toString());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public R httpReqMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        log.error("请求方式不支持，uri:{}==>{}", safeUri(),e.getLocalizedMessage());
        return R.error(400, "请求方式不支持");
    }

    // Sa-Token 的两个处理器（NotLoginException / NotPermissionException）放在
    // SaTokenExceptionConfig，并用 @ConditionalOnClass 守卫。原因见那个类的 javadoc：
    // 本 starter 的 sa-token-core 是 provided，若应用没引 Sa-Token，本类因方法签名引用
    // Sa-Token 类型而在类自省时抛 NoClassDefFoundError，会导致整个应用起不来。

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public R missingParameterException(MissingServletRequestParameterException e) {
        log.error("缺少请求参数, uri:{} ==> 参数：{} 类型:{}",
                safeUri(),
                e.getParameterName(),
                e.getParameterType());
        String message = String.format("请求缺少必要的参数 [%s]，请检查请求参数是否完整", e.getParameterName());
        return R.error(400, message);
    }

    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ExceptionHandler(NoResourceFoundException.class)
    public R noResourceFoundException(NoResourceFoundException e) {
        log.warn("请求资源不存在, uri:{}==>{}", safeUri(), e.getLocalizedMessage());
        return R.error(404, "请求资源不存在");
    }

    /**
     * 数据完整性违例（唯一约束冲突 / NOT NULL 违例 / 长度超限等）。
     *
     * <p>缺少专门处理时会落到兜底 handler 并统一报成「系统繁忙」——
     * 用户看到的报错与真实原因完全无关（典型：用户名重复、姓名为空）。
     * 这里给出可操作的提示，真实原因只落服务端日志，不回显给客户端。
     */
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public R dataIntegrityViolation(DataIntegrityViolationException e) {
        log.error("数据完整性约束冲突, uri:{} ==> {}", safeUri(), e.getLocalizedMessage(), e);
        return R.error(400, "数据已存在或不符合约束（可能是用户名/手机号重复），请检查后重试");
    }

    /**
     * 兜底异常：返回 HTTP 500 + 业务 code=500。
     * 必须保持 5xx 状态码：若标注 {@code @ResponseStatus(OK)}，网关/监控会按 HTTP 2xx 计数，
     * 5xx 告警恒为 0。
     */
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    @ExceptionHandler(Exception.class)
    public R exception(Exception e) {
        // 对外只给通用文案：异常类名 / 驱动信息属内部细节，排障看日志。
        R<Object> error = R.error(500, BaseConstant.UNKNOWN_EXCEPTION);
        String safeMessage = SensitiveMaskUtil.maskText(e.getMessage());
        String safeErrorJson = SensitiveMaskUtil.maskText(JSONUtil.toJsonStr(error));
        log.error("GlobalException: {} [uri: {}] [return：{}]", safeMessage, safeUri(),
                safeErrorJson, e);

        return error;
    }

}

