package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 群组成员，对应数据表 `hosting_group_member`。
 */
@Getter
@Setter
@TableName("hosting_group_member")
@Schema(name = "HostingGroupMember", description = "群组成员")
public class HostingGroupMember implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "群组ID")
    @TableField("group_id")
    private Long groupId;

    @Schema(description = "群编号")
    @TableField("group_no")
    private String groupNo;

    @Schema(description = "用户昵称")
    @TableField("user_nickname")
    private String userNickname;

    @Schema(description = "群里昵称")
    @TableField("group_nickname")
    private String groupNickname;

    @Schema(description = "用户头像")
    @TableField("user_avatar")
    private String userAvatar;

    @Schema(description = "进群时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("joined_at")
    private LocalDateTime joinedAt;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;
}
