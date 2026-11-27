package com.sqx.app.hosting.parent.controller;

import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.vo.ParentHomeVo;
import com.sqx.app.hosting.parent.service.ParentHomeService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 家长端首页接口，返回孩子状态、待办与通知摘要。
 */
@Tag(name = "托管-家长首页", description = "家长端首页")
@RestController
@RequestMapping(HostingConstant.HOSTING_PARENT_PREFIX + "/home")
public class ParentHomeController {

    @Resource
    private ParentHomeService parentHomeService;

    /**
     * 查询家长首页数据
     */
    @Operation(summary = "首页")
    @Login
    @GetMapping("index")
    public Result<ParentHomeVo> index() {
        return Result.success(parentHomeService.index());
    }
}
