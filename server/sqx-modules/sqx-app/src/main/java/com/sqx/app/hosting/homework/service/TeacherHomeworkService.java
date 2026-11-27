package com.sqx.app.hosting.homework.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.hosting.domain.bo.*;
import com.sqx.app.hosting.domain.vo.HomeworkDetailVo;
import com.sqx.app.hosting.domain.vo.HomeworkMetaVo;
import com.sqx.app.hosting.domain.vo.HomeworkSubmissionVo;
import com.sqx.app.hosting.domain.vo.HomeworkVo;



/**
 * Teacher Homework Service 服务接口。
 */
public interface TeacherHomeworkService {

    void create(HomeworkCreateBo bo);

    void update(HomeworkUpdateBo bo);

    void publish(Long homeworkId);

    void delete(Long homeworkId);

    IPage<HomeworkVo> list(HomeworkPageBo bo);

    void review(HomeworkReviewBo bo);

    HomeworkDetailVo detail(HomeworkInfoBo bo);

    HomeworkMetaVo meta(Long homeworkId);

    IPage<HomeworkSubmissionVo> listSubmissions(HomeworkSubmissionListBo bo);
}
