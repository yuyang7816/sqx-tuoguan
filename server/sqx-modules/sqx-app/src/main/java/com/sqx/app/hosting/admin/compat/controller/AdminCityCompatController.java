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

@Tag(name = "管理端兼容-城市", description = "legacy city API")
@RestController
@RequestMapping("city")
public class AdminCityCompatController {

    @Resource
    private AdminContentCompatService adminContentCompatService;

    @Operation(summary = "城市分页")
    @ApiResponse(content = @Content(schema = @Schema(implementation = AdminCompatPageVo.class)))
    @GetMapping("selectCityList")
    public Result<AdminCompatPageVo> selectCityList(@RequestParam(required = false) Long page,
                                                    @RequestParam(required = false) Long limit,
                                                    @RequestParam(required = false) String city) {
        return Result.success(adminContentCompatService.selectCityList(page, limit, city));
    }

    @Operation(summary = "新增城市")
    @PostMapping("insertCity")
    public Result<Void> insertCity(@RequestBody Map<String, Object> data) {
        adminContentCompatService.insertCity(data);
        return Result.success();
    }

    @Operation(summary = "更新城市")
    @PostMapping("updateCity")
    public Result<Void> updateCity(@RequestBody Map<String, Object> data) {
        adminContentCompatService.updateCity(data);
        return Result.success();
    }

    @Operation(summary = "删除城市")
    @PostMapping("deleteCity")
    public Result<Void> deleteCity(@RequestParam Long cityId) {
        adminContentCompatService.deleteCity(cityId);
        return Result.success();
    }
}
