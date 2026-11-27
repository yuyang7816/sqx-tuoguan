package com.sqx.app.hosting.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * App 升级配置，对应数据表 `admin_app_info`。
 */
@Getter
@Setter
@TableName("admin_app_info")
@Schema(name = "AdminAppInfo", description = "App升级配置")
public class AdminAppInfo implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("wgt_url")
    private String wgtUrl;

    @TableField("android_wgt_url")
    private String androidWgtUrl;

    @TableField("ios_wgt_url")
    private String iosWgtUrl;

    @TableField("version")
    private String version;

    @TableField("ios_version")
    private String iosVersion;

    @TableField("method")
    private String method;

    @TableField("des")
    private String des;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private LocalDateTime updateTime;
}
