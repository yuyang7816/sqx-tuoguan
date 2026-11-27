package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 机构餐品，对应数据表 `hosting_meal`。
 */
@Getter
@Setter
@TableName("hosting_meal")
@Schema(name = "HostingMeal", description = "机构餐品")
public class HostingMeal implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "机构ID")
    @TableField("institution_id")
    private Long institutionId;

    @Schema(description = "标题")
    @TableField("title")
    private String title;

    @Schema(description = "内容")
    @TableField("content")
    private String content;

    @Schema(description = "图片")
    @TableField("image")
    private String image;

    @Schema(description = "供餐日期")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @TableField("meal_date")
    private java.time.LocalDate mealDate;

    @Schema(description = "餐次：1早餐 2午餐 3晚餐")
    @TableField("meal_type")
    private Integer mealType;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}
