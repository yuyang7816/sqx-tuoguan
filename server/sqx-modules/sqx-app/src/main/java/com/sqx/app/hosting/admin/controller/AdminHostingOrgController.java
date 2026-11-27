package com.sqx.app.hosting.admin.controller;

import com.sqx.app.hosting.admin.domain.bo.AdminGradeSaveBo;
import com.sqx.app.hosting.admin.domain.bo.AdminPageBo;
import com.sqx.app.hosting.admin.domain.vo.AdminPageVo;
import com.sqx.app.hosting.admin.service.AdminHostingOrgService;
import com.sqx.app.hosting.common.service.HostingClassScheduleService;
import com.sqx.app.hosting.domain.vo.ClassScheduleVo;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 管理端组织架构接口（学校-年级-班级联动）。
 */
@Tag(name = "管理端-组织架构", description = "学校-年级-班级联动")
@RestController
@RequestMapping(HostingConstant.HOSTING_ADMIN_PREFIX + "/org")
public class AdminHostingOrgController {

    @Resource
    private AdminHostingOrgService adminHostingOrgService;
    @Resource
    private HostingClassScheduleService hostingClassScheduleService;

    /**
     * 年级下拉列表
     */
    @Operation(summary = "年级列表")
    @GetMapping("grade/list")
    public Result<List<Map<String, Object>>> gradeList(@RequestParam(required = false) Long institutionId) {
        return Result.success(adminHostingOrgService.listGrades(institutionId, null));
    }

    /**
     * 年级分页列表（管理表格场景）
     */
    @Operation(summary = "年级分页列表")
    @PostMapping("grade/page")
    public Result<AdminPageVo> gradePage(@RequestBody @Validated AdminPageBo bo) {
        return Result.success(adminHostingOrgService.pageGrades(bo));
    }

    /**
     * 班级下拉列表
     */
    @Operation(summary = "班级列表")
    @GetMapping("class/list")
    public Result<List<Map<String, Object>>> classList(@RequestParam(required = false) Long institutionId,
                                                       @RequestParam(required = false) Long schoolId,
                                                       @RequestParam(required = false) Long gradeId) {
        Long resolvedSchoolId = institutionId != null ? institutionId : schoolId;
        return Result.success(adminHostingOrgService.listClasses(resolvedSchoolId, null, gradeId));
    }

    /**
     * 班级分页列表（管理表格场景）
     */
    @Operation(summary = "班级分页列表")
    @PostMapping("class/page")
    public Result<AdminPageVo> classPage(@RequestBody @Validated AdminPageBo bo) {
        return Result.success(adminHostingOrgService.pageClasses(bo));
    }

    /**
     * 新增年级
     */
    @Operation(summary = "新增年级")
    @PostMapping("grade/create")
    public Result<Void> saveGrade(@RequestBody @Validated AdminGradeSaveBo bo) {
        adminHostingOrgService.saveGrade(bo);
        return Result.success();
    }

    /**
     * 更新年级
     */
    @Operation(summary = "更新年级")
    @PostMapping("grade/update")
    public Result<Void> updateGrade(@RequestBody @Validated AdminGradeSaveBo bo) {
        adminHostingOrgService.updateGrade(bo);
        return Result.success();
    }

    /**
     * 删除年级
     */
    @Operation(summary = "删除年级")
    @PostMapping("grade/delete")
    public Result<Void> deleteGrade(@RequestBody Map<String, Long> body) {
        adminHostingOrgService.deleteGrade(body.get("id"));
        return Result.success();
    }

    /**
     * 查询班级课表
     */
    @Operation(summary = "班级课表")
    @GetMapping("class/schedule")
    public Result<List<ClassScheduleVo>> classSchedule(@RequestParam Long classId) {
        return Result.success(hostingClassScheduleService.listByClassId(classId));
    }

    /**
     * 保存班级课表
     */
    @Operation(summary = "保存班级课表")
    @PostMapping("class/schedule/save")
    public Result<Void> saveClassSchedule(@RequestBody Map<String, Object> body) {
        Long classId = body.get("classId") == null ? null : Long.valueOf(String.valueOf(body.get("classId")));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> raw = (List<Map<String, Object>>) body.get("schedules");
        List<ClassScheduleVo> schedules = new ArrayList<>();
        if (raw != null) {
            for (Map<String, Object> item : raw) {
                ClassScheduleVo vo = new ClassScheduleVo();
                vo.setWeekday(item.get("weekday") == null ? null : Integer.valueOf(String.valueOf(item.get("weekday"))));
                vo.setClassStartTime((String) item.get("classStartTime"));
                vo.setClassEndTime((String) item.get("classEndTime"));
                vo.setPickupDeadlineTime((String) item.get("pickupDeadlineTime"));
                vo.setOvertimeMinutes(item.get("overtimeMinutes") == null ? 15
                        : Integer.valueOf(String.valueOf(item.get("overtimeMinutes"))));
                vo.setStatus(item.get("status") == null ? 1 : Integer.valueOf(String.valueOf(item.get("status"))));
                schedules.add(vo);
            }
        }
        hostingClassScheduleService.saveSchedules(classId, schedules);
        return Result.success();
    }
}
