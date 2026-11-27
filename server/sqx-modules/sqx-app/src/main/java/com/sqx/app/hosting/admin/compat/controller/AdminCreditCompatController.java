package com.sqx.app.hosting.admin.compat.controller;

import com.sqx.app.hosting.admin.compat.domain.vo.AdminCompatPageVo;
import com.sqx.app.hosting.admin.compat.service.AdminHostingCompatService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Map;

/**
 * 管理端信用分/创作次数/金球用户兼容接口。
 */
@Tag(name = "管理端兼容-信用创作", description = "legacy admin/creditRecord API")
@RestController
@RequestMapping("admin")
public class AdminCreditCompatController {

    @Resource
    private AdminHostingCompatService adminHostingCompatService;

    /**
     * 调整用户信用分
     */
    @Operation(summary = "调整信用分")
    @PostMapping("creditRecord/updateUserCredit")
    public Result<Void> updateUserCredit(@RequestParam Long userId,
                                         @RequestParam Integer score,
                                         @RequestParam Integer type,
                                         @RequestParam(required = false) String remark) {
        adminHostingCompatService.updateUserCredit(userId, score, type, remark);
        return Result.success();
    }

    /**
     * 信用分记录列表（占位）
     */
    @Operation(summary = "信用分记录")
    @GetMapping("creditRecord/getCreditRecordList")
    public Result<AdminCompatPageVo> getCreditRecordList(@RequestParam Long userId,
                                                         @RequestParam(required = false) Long page,
                                                         @RequestParam(required = false) Long limit) {
        AdminCompatPageVo vo = new AdminCompatPageVo();
        vo.setList(Collections.emptyList());
        vo.setTotal(0);
        return Result.success(vo);
    }

    /**
     * 调整用户创作次数
     */
    @Operation(summary = "调整创作次数")
    @PostMapping("createCountRecord/giveUserCreateCount")
    public Result<Void> giveUserCreateCount(@RequestParam Long userId,
                                            @RequestParam Integer num,
                                            @RequestParam Integer type) {
        adminHostingCompatService.giveUserCreateCount(userId, num, type);
        return Result.success();
    }

    /**
     * 金球用户汇总（占位）
     */
    @Operation(summary = "金球用户汇总")
    @GetMapping("prizeGoldenUser/selectPrizeGoldenUser")
    public Result<Map<String, Object>> selectPrizeGoldenUser(@RequestParam Long userId,
                                                             @RequestParam(required = false) Long tearoomId) {
        return Result.success(Collections.emptyMap());
    }

    /**
     * 更新金球用户（占位）
     */
    @Operation(summary = "更新金球用户")
    @PostMapping("prizeGoldenUser/updatePrizeGoldenUser")
    public Result<Void> updatePrizeGoldenUser(@RequestParam Map<String, Object> params) {
        return Result.success();
    }

    /**
     * 金球用户明细（占位）
     */
    @Operation(summary = "金球用户明细")
    @GetMapping("prizeGoldenUser/selectPrizeGoldenUserDetailsList")
    public Result<AdminCompatPageVo> selectPrizeGoldenUserDetailsList(@RequestParam Long userId,
                                                                      @RequestParam(required = false) Long page,
                                                                      @RequestParam(required = false) Long limit) {
        AdminCompatPageVo vo = new AdminCompatPageVo();
        vo.setList(Collections.emptyList());
        vo.setTotal(0);
        return Result.success(vo);
    }
}
