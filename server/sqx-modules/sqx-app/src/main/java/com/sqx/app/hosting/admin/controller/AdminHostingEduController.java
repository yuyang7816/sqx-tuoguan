package com.sqx.app.hosting.admin.controller;

import com.sqx.app.hosting.admin.domain.bo.AdminEduDeleteBo;
import com.sqx.app.hosting.admin.domain.bo.AdminEduPageBo;
import com.sqx.app.hosting.admin.domain.bo.AdminEduSaveBo;
import com.sqx.app.hosting.admin.domain.bo.AdminInfoBo;
import com.sqx.app.hosting.admin.domain.vo.AdminPageVo;
import com.sqx.app.hosting.admin.service.AdminHostingEduService;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 管理端托管教育业务接口，按 eduKey 路由子模块 CRUD。
 */
@Tag(name = "管理端-托管教育", description = "托管教育业务 CRUD")
@RestController
@RequestMapping(HostingConstant.HOSTING_ADMIN_PREFIX + "/edu")
public class AdminHostingEduController {

    @Resource
    private AdminHostingEduService adminHostingEduService;

    /**
     * 分页查询，按 eduKey 路由子模块
     */
    @Operation(summary = "教育业务分页")
    @ApiResponse(content = @Content(schema = @Schema(implementation = AdminPageVo.class)))
    @PostMapping("page")
    public Result<AdminPageVo> page(@RequestBody @Validated AdminEduPageBo bo) {
        return Result.success(adminHostingEduService.page(bo));
    }

    /**
     * 新增，按 eduKey 路由子模块
     */
    @Operation(summary = "教育业务新增")
    @PostMapping("save")
    public Result<Void> save(@RequestBody @Validated AdminEduSaveBo bo) {
        adminHostingEduService.save(bo);
        return Result.success();
    }

    /**
     * 更新，按 eduKey 路由子模块
     */
    @Operation(summary = "教育业务更新")
    @PostMapping("update")
    public Result<Void> update(@RequestBody @Validated AdminEduSaveBo bo) {
        adminHostingEduService.update(bo);
        return Result.success();
    }

    /**
     * 删除，按 eduKey 路由子模块
     */
    @Operation(summary = "教育业务删除")
    @PostMapping("delete")
    public Result<Void> delete(@RequestBody @Validated AdminEduDeleteBo bo) {
        adminHostingEduService.delete(bo);
        return Result.success();
    }

    /**
     * 详情查询，按 eduKey 路由子模块
     */
    @Operation(summary = "教育业务详情")
    @PostMapping("info")
    public Result<Map<String, Object>> info(@RequestBody @Validated AdminInfoBo bo) {
        return Result.success(adminHostingEduService.info(bo));
    }
}
