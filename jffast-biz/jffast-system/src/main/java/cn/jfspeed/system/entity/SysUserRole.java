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

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 用户角色关联
 * <p>表为联合主键 (user_id, role_id)；MyBatis-Plus 只支持单主键，这里用 {@code @TableId}
 * 标出 user_id 仅用于消除启动时的「无主键」告警——本实体没有 byId 语义，
 * 查询/删除请一律走 Wrapper，不要调用 {@code selectById} / {@code deleteById}。
 *
 * @author jffast
 */
@Data
@TableName("sys_user_role")
public class SysUserRole {

    /**
     * 用户ID（联合主键之一，仅作 MyBatis-Plus 主键占位）
     */
    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;

    /**
     * 部门ID
     */
    @TableField(value = "role_id")
    private Long roleId;

    public SysUserRole() {}

    public SysUserRole(Long userId, Long roleId) {
        this.userId = userId;
        this.roleId = roleId;
    }
}
