package com.sqx.app.hosting.attendance.controller;

import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.attendance.service.ParentAttendanceService;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.bo.AttendanceDetailBo;
import com.sqx.app.hosting.domain.bo.AttendanceMonthBo;
import com.sqx.app.hosting.domain.vo.AttendanceVo;
import com.sqx.app.hosting.domain.vo.ParentAttendanceSummaryVo;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

/**
 * 家长端考勤查询接口，支持月历与单日明细。
 */
@Tag(name = "托管-家长考勤", description = "家长端考勤查询")
@RestController
@RequestMapping(HostingConstant.HOSTING_PARENT_PREFIX + "/attendance")
public class ParentAttendanceController {

    @Resource
    private ParentAttendanceService parentAttendanceService;

    /**
     * 查询孩子月度考勤摘要
     */
    @Operation(summary = "月历考勤")
    @Login
    @PostMapping("list")
    public Result<List<AttendanceVo>> list(@RequestBody @Validated AttendanceMonthBo bo) {
        return Result.success(parentAttendanceService.list(bo));
    }

    /**
     * 查询某日考勤明细
     */
    @Operation(summary = "考勤明细")
    @Login
    @PostMapping("detail")
    public Result<AttendanceVo> detail(@RequestBody @Validated AttendanceDetailBo bo) {
        return Result.success(parentAttendanceService.detail(bo));
    }

    /**
     * 考勤汇总（累计天数、月历、今日明细）
     */
    @Operation(summary = "考勤汇总")
    @Login
    @PostMapping("summary")
    public Result<ParentAttendanceSummaryVo> summary(@RequestBody @Validated AttendanceMonthBo bo) {
        return Result.success(parentAttendanceService.summary(bo));
    }
}
