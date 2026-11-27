package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 托管机构，对应数据表 `org_institution`。
 */
@Getter
@Setter
@TableName("org_institution")
@Schema(name = "OrgInstitution", description = "托管机构")
public class OrgInstitution implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "机构ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "机构名称")
    @TableField("name")
    private String name;

    @Schema(description = "机构Logo")
    @TableField("logo")
    private String logo;

    @Schema(description = "联系电话")
    @TableField("contact_phone")
    private String contactPhone;

    @Schema(description = "地址")
    @TableField("address")
    private String address;

    @Schema(description = "经度")
    @TableField("longitude")
    private BigDecimal longitude;

    @Schema(description = "纬度")
    @TableField("latitude")
    private BigDecimal latitude;

    @Schema(description = "状态 1正常 2停用")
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