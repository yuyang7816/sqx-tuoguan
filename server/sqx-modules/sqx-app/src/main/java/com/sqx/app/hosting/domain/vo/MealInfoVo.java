package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 今日餐食信息。
 */
@Data
public class MealInfoVo {
    @Schema(description = "餐食标题") private String title;
    @Schema(description = "餐食描述") private String desc;
    @Schema(description = "餐食图片") private String imageUrl;
}
