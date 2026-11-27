package com.sqx.app.hosting.admin.compat.controller;

import com.sqx.app.hosting.admin.compat.domain.vo.AdminCompatPageVo;
import com.sqx.app.hosting.admin.compat.service.AdminHostingCompatService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 管理端学员兼容接口，对接老版 student/* 路径。
 */
@Tag(name = "管理端兼容-学员", description = "legacy student API")
@RestController
@RequestMapping("student")
public class AdminStudentCompatController {

    @Resource
    private AdminHostingCompatService adminHostingCompatService;

    /**
     * 按家长或用户查询关联学员
     */
    @Operation(summary = "家长关联学员")
    @ApiResponse(content = @Content(schema = @Schema(implementation = AdminCompatPageVo.class)))
    @GetMapping("selectStudentByParentOrUserId")
    public Result<AdminCompatPageVo> selectStudentByParentOrUserId(@RequestParam Long userId,
                                                                   @RequestParam(required = false) Long page,
                                                                   @RequestParam(required = false) Long limit) {
        return Result.success(adminHostingCompatService.selectStudentByParentOrUserId(userId, page, limit));
    }
}
