package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 通知公告，对应数据表 `notice_announcement`。
 */
@Getter
@Setter
@TableName("notice_announcement")
@Schema(name = "NoticeAnnouncement", description = "通知公告")
public class NoticeAnnouncement implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "机构ID")
    @TableField("institution_id")
    private Long institutionId;

    @Schema(description = "校区ID")
    @TableField("campus_id")
    private Long campusId;

    @Schema(description = "班级ID")
    @TableField("class_id")
    private Long classId;

    @Schema(description = "标题")
    @TableField("title")
    private String title;

    @Schema(description = "内容")
    @TableField("content")
    private String content;

    @Schema(description = "范围类型")
    @TableField("scope_type")
    private Integer scopeType;

    @Schema(description = "通知类型 1普通公告 2需家长回执")
    @TableField("notice_type")
    private Integer noticeType;

    @Schema(description = "发布时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("publish_time")
    private LocalDateTime publishTime;

    @Schema(description = "状态")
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