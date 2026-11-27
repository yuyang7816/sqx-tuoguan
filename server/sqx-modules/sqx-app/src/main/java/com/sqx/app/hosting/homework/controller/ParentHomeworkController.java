package com.sqx.app.hosting.homework.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.bo.HomeworkInfoBo;
import com.sqx.app.hosting.domain.bo.HomeworkPageBo;
import com.sqx.app.hosting.domain.bo.HomeworkSubmitBo;
import com.sqx.app.hosting.domain.vo.HomeworkDetailVo;
import com.sqx.app.hosting.domain.vo.HomeworkVo;
import com.sqx.app.hosting.homework.service.ParentHomeworkService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 家长端作业接口，查询、查看详情与提交作业。
 */
@Tag(name = "托管-家长作业", description = "家长端作业")
@RestController
@RequestMapping(HostingConstant.HOSTING_PARENT_PREFIX + "/homework")
public class ParentHomeworkController {

    @Resource
    private ParentHomeworkService parentHomeworkService;

    /**
     * 分页查询孩子作业列表
     */
    @Operation(summary = "作业列表")
    @Login
    @PostMapping("list")
    public Result<IPage<HomeworkVo>> list(@RequestBody @Validated HomeworkPageBo bo) {
        return Result.success(parentHomeworkService.list(bo));
    }

    /**
     * 查询作业详情
     */
    @Operation(summary = "作业详情")
    @Login
    @PostMapping("detail")
    public Result<HomeworkDetailVo> detail(@RequestBody @Validated HomeworkInfoBo bo) {
        return Result.success(parentHomeworkService.detail(bo));
    }

    /**
     * 提交作业
     */
    @Operation(summary = "提交作业")
    @Login
    @PostMapping("submit")
    public Result<Void> submit(@RequestBody @Validated HomeworkSubmitBo bo) {
        parentHomeworkService.submit(bo);
        return Result.success();
    }
}
