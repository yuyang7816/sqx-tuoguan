package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.util.List;



/**
 * 家长姓名
 */
@Data
public class ParentHomeVo {
    @Schema(description = "家长姓名") private String parentName;
    @Schema(description = "家长头像") private String parentAvatar;
    @Schema(description = "默认孩子") private StudentBriefVo defaultStudent;
    @Schema(description = "孩子列表") private List<StudentBriefVo> students;
    @Schema(description = "是否需要绑定孩子（无孩子时首页引导绑定）") private Boolean needBindChild;
    @Schema(description = "是否存在待开通套餐的孩子") private Boolean needSelectPackage;
    @Schema(description = "待缴账单数") private Integer pendingBillCount;
    @Schema(description = "未读消息数") private Integer unreadCount;
    @Schema(description = "默认孩子最新一条消息") private HostingMessageBriefVo latestMessage;
    @Schema(description = "最新通知") private List<NoticeBriefVo> notices;
    @Schema(description = "今日餐食") private MealInfoVo mealInfo;
}
