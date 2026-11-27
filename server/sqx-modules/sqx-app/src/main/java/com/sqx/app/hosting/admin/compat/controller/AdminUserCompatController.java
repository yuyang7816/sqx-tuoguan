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
import java.math.BigDecimal;
import java.util.Map;

/**
 * 管理端用户中心兼容接口，对接老版 user/* 路径。
 */
@Tag(name = "管理端兼容-用户", description = "legacy user API")
@RestController
@RequestMapping("user")
public class AdminUserCompatController {

    @Resource
    private AdminHostingCompatService adminHostingCompatService;

    /**
     * 分页查询用户列表
     */
    @Operation(summary = "用户分页")
    @ApiResponse(content = @Content(schema = @Schema(implementation = AdminCompatPageVo.class)))
    @GetMapping("selectUserList")
    public Result<AdminCompatPageVo> selectUserList(@RequestParam(required = false) Long page,
                                                    @RequestParam(required = false) Long limit,
                                                    @RequestParam(required = false) String userName,
                                                    @RequestParam(required = false) String phone,
                                                    @RequestParam(required = false) Long userId,
                                                    @RequestParam(required = false) Integer userType) {
        return Result.success(adminHostingCompatService.selectUserList(page, limit, userName, phone, userId, userType));
    }

    /**
     * 切换用户启用/禁用状态
     */
    @Operation(summary = "切换用户状态")
    @GetMapping("updateUserStatusByUserId")
    public Result<Void> updateUserStatusByUserId(@RequestParam Long userId) {
        adminHostingCompatService.updateUserStatusByUserId(userId);
        return Result.success();
    }

    /**
     * 删除用户
     */
    @Operation(summary = "删除用户")
    @PostMapping("deleteUserByUserId/{userId}")
    public Result<Void> deleteUserByUserId(@PathVariable Long userId,
                                           @RequestParam(required = false) Long messageId) {
        adminHostingCompatService.deleteUserByUserId(userId, messageId);
        return Result.success();
    }

    /**
     * 更新用户资料
     */
    @Operation(summary = "更新用户")
    @PostMapping("updateUserByUserId")
    public Result<Void> updateUserByUserId(@RequestBody Map<String, Object> data) {
        adminHostingCompatService.updateUserByUserId(data);
        return Result.success();
    }

    /**
     * 新增用户
     */
    @Operation(summary = "新增用户")
    @PostMapping("insertUser")
    public Result<Void> insertUser(@RequestBody Map<String, Object> data) {
        adminHostingCompatService.insertUser(data);
        return Result.success();
    }

    /**
     * 按邀请码查询用户
     */
    @Operation(summary = "邀请码查用户")
    @GetMapping("selectUserByInvitationCode")
    public Result<Map<String, Object>> selectUserByInvitationCode(@RequestParam String invitationCode) {
        return Result.success(adminHostingCompatService.selectUserByInvitationCode(invitationCode));
    }

    /**
     * 查询用户档案详情
     */
    @Operation(summary = "用户档案详情")
    @GetMapping("{userId}")
    public Result<Map<String, Object>> getUserArchiveDetail(@PathVariable Long userId) {
        return Result.success(adminHostingCompatService.getUserArchiveDetail(userId));
    }

    /**
     * 调整用户余额
     */
    @Operation(summary = "调整余额")
    @PostMapping("addCannotMoney/{userId}/{money}/{type}")
    public Result<Void> addCannotMoney(@PathVariable Long userId,
                                     @PathVariable BigDecimal money,
                                     @PathVariable Integer type,
                                     @RequestBody(required = false) Map<String, Object> body) {
        Integer isVip = body == null ? 2 : toInteger(body.get("isVip"));
        adminHostingCompatService.addCannotMoney(userId, money, type, isVip == null ? 2 : isVip);
        return Result.success();
    }

    /**
     * 调整分销收益
     */
    @Operation(summary = "调整分销收益")
    @PostMapping("updateInviteMoney/{userId}/{money}/{type}")
    public Result<Void> updateInviteMoney(@PathVariable Long userId,
                                          @PathVariable BigDecimal money,
                                          @PathVariable Integer type) {
        adminHostingCompatService.updateInviteMoney(userId, money, type);
        return Result.success();
    }

    /**
     * 调整保证金
     */
    @Operation(summary = "调整保证金")
    @PostMapping("updateSafetyMoney")
    public Result<Void> updateSafetyMoney(@RequestParam Long userId,
                                          @RequestParam Integer type,
                                          @RequestParam BigDecimal money) {
        adminHostingCompatService.updateSafetyMoney(userId, money, type);
        return Result.success();
    }

    /**
     * 修改首充卡用户标记
     */
    @Operation(summary = "修改首充卡用户标记")
    @PostMapping("updateUserIsPayUser")
    public Result<Void> updateUserIsPayUser(@RequestParam Long userId,
                                           @RequestParam Integer isPayUser) {
        adminHostingCompatService.updateUserIsPayUser(userId, isPayUser);
        return Result.success();
    }

    /**
     * 按累计充值金额刷新会员等级
     */
    @Operation(summary = "按金额刷新会员等级")
    @PostMapping("updateUserVipIndexByMoney")
    public Result<Void> updateUserVipIndexByMoney(@RequestParam(required = false) BigDecimal money) {
        adminHostingCompatService.updateUserVipIndexByMoney(money);
        return Result.success();
    }

    private Integer toInteger(Object value) {
        if (value == null) {
            return null;
        }
        return Integer.valueOf(String.valueOf(value));
    }
}
