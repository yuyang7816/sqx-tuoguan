package com.sqx.app.hosting.notice.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.bo.NoticePageBo;
import com.sqx.app.hosting.domain.bo.NoticeReadBo;
import com.sqx.app.hosting.domain.vo.NoticeBriefVo;
import com.sqx.app.hosting.domain.vo.NoticeDetailVo;
import com.sqx.app.hosting.notice.service.HostingNoticeService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 托管通知公告接口。
 */
@Tag(name = "托管-通知公告", description = "通知公告")
@RestController
@RequestMapping(HostingConstant.HOSTING_APP_PREFIX + "/notice")
public class HostingNoticeController {

    @Resource
    private HostingNoticeService hostingNoticeService;

    @Operation(summary = "通知列表")
    @Login
    @PostMapping("list")
    public Result<IPage<NoticeBriefVo>> list(@RequestBody @Validated NoticePageBo bo) {
        return Result.success(hostingNoticeService.list(bo));
    }

    @Operation(summary = "通知详情")
    @Login
    @GetMapping("detail")
    public Result<NoticeDetailVo> detail(@RequestParam Long id,
                                       @RequestParam(required = false) Integer roleType) {
        return Result.success(hostingNoticeService.detail(id, roleType));
    }

    @Operation(summary = "通知已读回执")
    @Login
    @PostMapping("read")
    public Result<Void> read(@RequestBody @Validated NoticeReadBo bo) {
        hostingNoticeService.read(bo);
        return Result.success();
    }
}
