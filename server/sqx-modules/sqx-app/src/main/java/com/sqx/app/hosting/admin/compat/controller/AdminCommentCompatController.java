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
 * 管理端评论管理兼容接口，对接老版 comment/* 路径。
 */
@Tag(name = "管理端兼容-评论", description = "legacy comment API")
@RestController
@RequestMapping("comment")
public class AdminCommentCompatController {

    @Resource
    private AdminHostingCompatService adminHostingCompatService;

    /**
     * 分页查询评论
     */
    @Operation(summary = "评论分页")
    @ApiResponse(content = @Content(schema = @Schema(implementation = AdminCompatPageVo.class)))
    @GetMapping("selectCommentPage")
    public Result<AdminCompatPageVo> selectCommentPage(@RequestParam(required = false) Long page,
                                                       @RequestParam(required = false) Long limit,
                                                       @RequestParam(required = false) String commentUser,
                                                       @RequestParam(required = false) String content) {
        return Result.success(adminHostingCompatService.selectCommentPage(page, limit, commentUser, content));
    }

    /**
     * 按用户分页查询评论
     */
    @Operation(summary = "用户评论列表")
    @ApiResponse(content = @Content(schema = @Schema(implementation = AdminCompatPageVo.class)))
    @GetMapping("selectCommentList")
    public Result<AdminCompatPageVo> selectCommentList(@RequestParam(required = false) Long page,
                                                       @RequestParam(required = false) Long limit,
                                                       @RequestParam(required = false) String commentUser,
                                                       @RequestParam(required = false) String content,
                                                       @RequestParam(required = false) Long userId) {
        return Result.success(adminHostingCompatService.selectCommentList(page, limit, commentUser, content, userId));
    }

    /**
     * 评论详情
     */
    @Operation(summary = "评论详情")
    @GetMapping("info/{id}")
    public Result<Map<String, Object>> info(@PathVariable Long id) {
        return Result.success(adminHostingCompatService.commentInfo(id));
    }

    /**
     * 删除评论
     */
    @Operation(summary = "删除评论")
    @PostMapping("deleteComment")
    public Result<Void> deleteComment(@RequestParam Long id) {
        adminHostingCompatService.deleteComment(id);
        return Result.success();
    }
}
