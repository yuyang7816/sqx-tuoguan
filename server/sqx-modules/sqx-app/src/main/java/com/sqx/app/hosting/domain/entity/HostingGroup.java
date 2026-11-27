package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 托管群组，对应数据表 `hosting_group`。
 */
@Getter
@Setter
@TableName("hosting_group")
@Schema(name = "HostingGroup", description = "托管群组")
public class HostingGroup implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "群主名称")
    @TableField("owner_name")
    private String ownerName;

    @Schema(description = "群名称")
    @TableField("group_name")
    private String groupName;

    @Schema(description = "群编号")
    @TableField("group_no")
    private String groupNo;

    @Schema(description = "群头像")
    @TableField("group_avatar")
    private String groupAvatar;

    @Schema(description = "群人数")
    @TableField("member_count")
    private Integer memberCount;

    @Schema(description = "状态 1启用 0停用")
    @TableField("status")
    private Integer status;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}
