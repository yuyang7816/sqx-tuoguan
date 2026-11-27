package com.sqx.app.hosting.admin.compat.controller;

import com.sqx.app.hosting.admin.compat.domain.vo.AdminCompatPageVo;
import com.sqx.app.hosting.admin.compat.service.AdminContentCompatService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Map;

@Tag(name = "管理端兼容-升级配置", description = "legacy appinfo API")
@RestController
@RequestMapping("appinfo")
public class AdminAppInfoCompatController {

    @Resource
    private AdminContentCompatService adminContentCompatService;

    @Operation(summary = "升级配置分页")
    @ApiResponse(content = @Content(schema = @Schema(implementation = AdminCompatPageVo.class)))
    @GetMapping("list")
    public Result<AdminCompatPageVo> list(@RequestParam(required = false) Long page,
                                          @RequestParam(required = false) Long limit) {
        return Result.success(adminContentCompatService.selectAppInfoList(page, limit));
    }

    @Operation(summary = "保存升级配置")
    @PostMapping("save")
    public Result<Void> save(@RequestBody Map<String, Object> data) {
        adminContentCompatService.saveAppInfo(data);
        return Result.success();
    }

    @Operation(summary = "删除升级配置")
    @GetMapping("delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        adminContentCompatService.deleteAppInfo(id);
        return Result.success();
    }
}
