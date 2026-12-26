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
package cn.jfspeed.excel.util;

import cn.idev.excel.annotation.ExcelProperty;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletResponse;
import lombok.Data;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Excel 导入导出单元测试（内存流往返，不依赖 Servlet 环境）。
 *
 * @author jffast
 */
class ExcelUtilTest {

    @Test
    @DisplayName("导出到输出流后能原样读回")
    void shouldRoundTripThroughExcel() {
        DemoRow row = new DemoRow();
        row.setName("jffast");
        row.setCount(3);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ExcelUtil.export(out, List.of(row), DemoRow.class);
        assertTrue(out.size() > 0, "导出内容不应为空");

        List<DemoRow> readBack = ExcelUtil.read(new ByteArrayInputStream(out.toByteArray()), DemoRow.class);
        assertEquals(1, readBack.size());
        assertEquals("jffast", readBack.get(0).getName());
        assertEquals(Integer.valueOf(3), readBack.get(0).getCount());
    }

    @Test
    @DisplayName("导出空集合不报错")
    void shouldExportEmptyList() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ExcelUtil.export(out, List.of(), DemoRow.class);
        assertTrue(out.size() > 0, "空集合也会写出表头");
    }

    @Test
    @DisplayName("导出到响应流：设置 xlsx 下载头并写出非空内容")
    void shouldExportToHttpServletResponse() throws Exception {
        DemoRow row = new DemoRow();
        row.setName("jffast");
        row.setCount(3);

        ByteArrayOutputStream body = new ByteArrayOutputStream();
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(response.getOutputStream()).thenReturn(new ServletOutputStream() {
            @Override
            public void write(int b) {
                body.write(b);
            }

            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public void setWriteListener(WriteListener listener) {
            }
        });

        ExcelUtil.export(response, "测试导出.xlsx", List.of(row), DemoRow.class);

        assertTrue(body.size() > 0, "响应体不应为空");
        verify(response).setContentType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        verify(response).setHeader(eq("Content-disposition"), contains("filename="));
    }

    @Test
    @DisplayName("导出失败：运行时异常也包装为 RuntimeException，消息带文件名与原始异常信息")
    void shouldWrapFailureWithFileName() throws Exception {
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(response.getOutputStream()).thenThrow(new IllegalStateException("stream broken"));

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> ExcelUtil.export(response, "失败导出.xlsx", List.of(), DemoRow.class));
        assertTrue(error.getMessage().contains("导出Excel失败"), "消息应标明导出失败");
        assertTrue(error.getMessage().contains("stream broken"), "消息应带原始异常信息");
        assertTrue(error.getCause() instanceof IllegalStateException, "应保留原始异常为 cause");
    }

    /** 测试用行模型 */
    @Data
    public static class DemoRow {

        @ExcelProperty("名称")
        private String name;

        @ExcelProperty("数量")
        private Integer count;
    }
}
