package com.sqx.app.hosting.domain.vo;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 教师端班级考勤列表（含统计）。
 */
@Data
public class TeacherAttendanceListVo {
    @Schema(description = "班级ID") private Long classId;
    @Schema(description = "班级名称") private String className;
    @Schema(description = "全部人数") private Integer totalCount;
    @Schema(description = "已签到人数（在校+超时待接）") private Integer checkedInCount;
    @Schema(description = "缺勤人数") private Integer absentCount;
    @Schema(description = "请假人数") private Integer leaveCount;
    @Schema(description = "学员考勤列表（分页）") private IPage<TeacherAttendanceItemVo> items;
}
