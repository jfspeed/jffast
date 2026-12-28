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
package cn.jfspeed.system.entity;

import cn.jfspeed.common.data.base.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 租户管理实体。
 *
 * @author jffast
 */
@Schema(title = "租户管理")
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_tenant")
public class SysTenant extends BaseEntity {

    @Schema(title = "租户名称")
    @TableField("tenant_name")
    private String tenantName;

    @Schema(title = "租户编码")
    @TableField("tenant_code")
    private String tenantCode;

    @Schema(title = "联系人")
    @TableField("contact_name")
    private String contactName;

    @Schema(title = "联系电话")
    @TableField("contact_phone")
    private String contactPhone;

    @Schema(title = "联系邮箱")
    @TableField("contact_email")
    private String contactEmail;

    @Schema(title = "租户状态：0-禁用 1-启用")
    @TableField("status")
    private Integer status;

    @Schema(title = "到期时间（yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss，空表示不限期）")
    @TableField("expire_time")
    private String expireTime;

    @Schema(title = "备注")
    @TableField("remark")
    private String remark;
}