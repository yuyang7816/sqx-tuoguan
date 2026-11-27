package com.sqx.app.hosting.admin.compat.controller;

import com.sqx.app.hosting.admin.compat.domain.vo.AdminCompatPageVo;
import com.sqx.app.hosting.admin.compat.service.AdminHostingCompatService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 管理端场馆兼容接口，对接老版 tearoom/* 路径。
 */
@Tag(name = "管理端兼容-场馆", description = "legacy tearoom API")
@RestController
@RequestMapping("tearoom")
public class AdminTearoomCompatController {

    @Resource
    private AdminHostingCompatService adminHostingCompatService;

    /**
     * 场馆/机构选项列表
     */
    @Operation(summary = "场馆列表")
    @GetMapping("selectTearoomList")
    public Result<AdminCompatPageVo> selectTearoomList(@RequestParam(required = false) Long page,
                                                       @RequestParam(required = false) Long limit,
                                                       @RequestParam(required = false) String tearoomName) {
        return Result.success(adminHostingCompatService.selectTearoomList(page, limit, tearoomName));
    }
}
