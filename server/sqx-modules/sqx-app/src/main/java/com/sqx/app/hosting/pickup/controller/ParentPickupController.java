package com.sqx.app.hosting.pickup.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.bo.ParentPickupConfirmBo;
import com.sqx.app.hosting.domain.bo.ParentPickupQrBo;
import com.sqx.app.hosting.domain.bo.ParentPickupRequestBo;
import com.sqx.app.hosting.domain.bo.PickupPageBo;
import com.sqx.app.hosting.domain.vo.PickupQrVo;
import com.sqx.app.hosting.domain.vo.PickupRecordVo;
import com.sqx.app.hosting.pickup.service.ParentPickupService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 家长端离托接送接口。
 */
@Tag(name = "托管-家长接送", description = "家长端离托接送")
@RestController
@RequestMapping(HostingConstant.HOSTING_PARENT_PREFIX + "/pickup")
public class ParentPickupController {

    @Resource
    private ParentPickupService parentPickupService;

    /**
     * 家长发起接送请求
     */
    @Operation(summary = "发起接送")
    @Login
    @PostMapping("request")
    public Result<PickupQrVo> request(@RequestBody @Validated ParentPickupRequestBo bo) {
        return Result.success(parentPickupService.request(bo));
    }

    /**
     * 获取待接送二维码
     */
    @Operation(summary = "接送二维码")
    @Login
    @PostMapping("qrcode")
    public Result<PickupQrVo> qrcode(@RequestBody @Validated ParentPickupQrBo bo) {
        return Result.success(parentPickupService.qrCode(bo));
    }

    /**
     * 家长确认接走
     */
    @Operation(summary = "确认接走")
    @Login
    @PostMapping("confirm")
    public Result<Void> confirm(@RequestBody @Validated ParentPickupConfirmBo bo) {
        parentPickupService.confirm(bo);
        return Result.success();
    }

    /**
     * 接送记录
     */
    @Operation(summary = "接送记录")
    @Login
    @PostMapping("records")
    public Result<IPage<PickupRecordVo>> records(@RequestBody @Validated PickupPageBo bo) {
        return Result.success(parentPickupService.records(bo));
    }
}
