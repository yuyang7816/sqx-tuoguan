package com.sqx.app.hosting.homework.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.hosting.domain.bo.HomeworkInfoBo;
import com.sqx.app.hosting.domain.bo.HomeworkPageBo;
import com.sqx.app.hosting.domain.bo.HomeworkSubmitBo;
import com.sqx.app.hosting.domain.vo.HomeworkDetailVo;
import com.sqx.app.hosting.domain.vo.HomeworkVo;



/**
 * Parent Homework Service 服务接口。
 */
public interface ParentHomeworkService {

    IPage<HomeworkVo> list(HomeworkPageBo bo);

    HomeworkDetailVo detail(HomeworkInfoBo bo);

    void submit(HomeworkSubmitBo bo);

    int countPending(Long studentId);
}
