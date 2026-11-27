package com.sqx.app.hosting.admin.compat.controller;

import com.sqx.app.hosting.admin.compat.domain.vo.AdminCompatPageVo;
import com.sqx.app.hosting.admin.compat.service.AdminHostingCompatService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 管理端积分管理兼容接口，对接老版 integral/* 路径。
 */
@Tag(name = "管理端兼容-积分", description = "legacy integral API")
@RestController
@RequestMapping("integral")
public class AdminIntegralCompatController {

    @Resource
    private AdminHostingCompatService adminHostingCompatService;

    /**
     * 用户积分明细分页
     */
    @Operation(summary = "积分明细")
    @ApiResponse(content = @Content(schema = @Schema(implementation = AdminCompatPageVo.class)))
    @GetMapping("details")
    public Result<AdminCompatPageVo> integralDetails(@RequestParam Long userId,
                                                     @RequestParam(required = false) Long page,
                                                     @RequestParam(required = false) Long limit) {
        return Result.success(adminHostingCompatService.integralDetails(userId, page, limit));
    }

    /**
     * 查询用户当前积分
     */
    @Operation(summary = "用户积分")
    @GetMapping("selectByUserId")
    public Result<Map<String, Object>> selectByUserId(@RequestParam Long userId) {
        return Result.success(adminHostingCompatService.selectIntegralByUserId(userId));
    }

    /**
     * 调整用户积分
     */
    @Operation(summary = "调整积分")
    @PostMapping("updateUserIntegral")
    public Result<Void> updateUserIntegral(@RequestParam Long userId,
                                           @RequestParam(required = false) Integer num,
                                           @RequestParam(required = false) Integer integral,
                                           @RequestParam Integer type) {
        Integer amount = integral != null ? integral : num;
        adminHostingCompatService.updateUserIntegral(userId, amount, type);
        return Result.success();
    }
}
