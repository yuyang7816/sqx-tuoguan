package com.sqx.app.hosting.common.controller;

import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.common.service.HostingCommonService;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.bo.DictQueryBo;
import com.sqx.app.hosting.domain.bo.FileUploadRecordBo;
import com.sqx.app.hosting.domain.bo.OrgQueryBo;
import com.sqx.app.hosting.domain.bo.SchoolInfoBo;
import com.sqx.app.hosting.domain.vo.DictVo;
import com.sqx.app.hosting.domain.vo.ErrorBookFieldVo;
import com.sqx.app.hosting.domain.vo.FileResourceVo;
import com.sqx.app.hosting.domain.vo.MapConfigVo;
import com.sqx.app.hosting.domain.vo.SchoolDetailVo;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 托管通用能力接口，提供字典查询与文件登记。
 */
@Tag(name = "托管-通用", description = "托管通用能力")
@RestController
@RequestMapping(HostingConstant.HOSTING_COMMON_PREFIX)
public class HostingCommonController {

    @Resource
    private HostingCommonService hostingCommonService;

    /**
     * 查询托管业务字典数据
     */
    @Operation(summary = "字典查询")
    @PostMapping("dict")
    public Result<List<DictVo>> dict(@RequestBody @Validated DictQueryBo bo) {
        return Result.success(hostingCommonService.dictData(bo));
    }

    /**
     * 错题本动态字段配置（含选项）
     */
    @Operation(summary = "错题本字段配置")
    @PostMapping("errorbook/fields")
    public Result<List<ErrorBookFieldVo>> errorBookFields() {
        return Result.success(hostingCommonService.errorBookFields());
    }

    /**
     * 管理端配置项列表（科目/年级/题型等）
     */
    @Operation(summary = "业务配置列表")
    @GetMapping("configs")
    public Result<List<DictVo>> configs(@RequestParam String configType) {
        return Result.success(hostingCommonService.listConfigs(configType));
    }

    @Operation(summary = "业务配置列表")
    @PostMapping("configs")
    public Result<List<DictVo>> configsPost(@RequestParam String configType) {
        return Result.success(hostingCommonService.listConfigs(configType));
    }

    /**
     * 登记已上传文件资源
     */
    @Operation(summary = "文件登记")
    @Login
    @PostMapping("file/record")
    public Result<FileResourceVo> recordFile(@RequestBody @Validated FileUploadRecordBo bo) {
        return Result.success(hostingCommonService.recordFile(bo));
    }

    /**
     * 学校下拉列表
     */
    @Operation(summary = "学校列表")
    @Login
    @PostMapping("org/school/list")
    public Result<List<Map<String, Object>>> schoolList(@RequestBody(required = false) OrgQueryBo bo) {
        return Result.success(hostingCommonService.listSchool(bo == null ? new OrgQueryBo() : bo));
    }

    /**
     * 学校详情（含地址/经纬度，供导航与地图展示）
     */
    @Operation(summary = "学校详情")
    @Login
    @PostMapping("org/school/detail")
    public Result<SchoolDetailVo> schoolDetail(@RequestBody @Validated SchoolInfoBo bo) {
        return Result.success(hostingCommonService.schoolDetail(bo));
    }

    /**
     * 地图 SDK 配置（管理端选点 / 家长端导航共用）
     */
    @Operation(summary = "地图配置")
    @GetMapping("map/config")
    public Result<MapConfigVo> mapConfig() {
        return Result.success(hostingCommonService.mapConfig());
    }

    /**
     * 年级下拉列表
     */
    @Operation(summary = "年级列表")
    @Login
    @PostMapping("org/grade/list")
    public Result<List<Map<String, Object>>> gradeList(@RequestBody OrgQueryBo bo) {
        return Result.success(hostingCommonService.listGrade(bo));
    }

    /**
     * 班级下拉列表
     */
    @Operation(summary = "班级列表")
    @Login
    @PostMapping("org/class/list")
    public Result<List<Map<String, Object>>> classList(@RequestBody OrgQueryBo bo) {
        return Result.success(hostingCommonService.listClass(bo));
    }

    /**
     * 校区下拉列表（教师端）
     */
    @Operation(summary = "校区列表")
    @Login
    @PostMapping("org/campus/list")
    public Result<List<Map<String, Object>>> campusList(@RequestBody(required = false) OrgQueryBo bo) {
        return Result.success(hostingCommonService.listCampus(bo == null ? new OrgQueryBo() : bo));
    }

    @Operation(summary = "客服联系信息")
    @GetMapping("support/contact")
    public Result<com.sqx.app.hosting.domain.vo.SupportContactVo> supportContact() {
        return Result.success(hostingCommonService.supportContact());
    }

    @Operation(summary = "提交意见反馈")
    @Login
    @PostMapping("feedback/submit")
    public Result<Void> submitFeedback(@RequestBody @Validated com.sqx.app.hosting.domain.bo.HostingFeedbackBo bo) {
        hostingCommonService.submitFeedback(bo);
        return Result.success();
    }
}
