package com.sqx.app.hosting.errorbook.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.hosting.domain.bo.*;
import com.sqx.app.hosting.domain.vo.SameQuestionVo;
import com.sqx.app.hosting.domain.vo.StudentErrorBookStatsVo;
import com.sqx.app.hosting.domain.vo.WrongQuestionCorrectVo;
import com.sqx.app.hosting.domain.vo.WrongQuestionRetryVo;
import com.sqx.app.hosting.domain.vo.WrongQuestionVo;
import com.sqx.app.hosting.domain.vo.ErrorBookShareParentVo;

import java.util.List;

/**
 * Teacher Error Book Service 服务接口。
 */
public interface TeacherErrorBookService {

    void save(WrongQuestionSaveBo bo);

    void update(WrongQuestionUpdateBo bo);

    void delete(WrongQuestionIdBo bo);

    void archive(WrongQuestionArchiveBo bo);

    WrongQuestionRetryVo retry(WrongQuestionRetryBo bo);

    IPage<WrongQuestionVo> list(WrongQuestionPageBo bo);

    WrongQuestionVo detail(Long id, Long studentId);

    List<SameQuestionVo> sameList(WrongQuestionSameBo bo);

    StudentErrorBookStatsVo studentStats(Long studentId);

    IPage<WrongQuestionCorrectVo> pendingCorrectPage(WrongQuestionCorrectPageBo bo);

    void reviewCorrect(WrongQuestionCorrectReviewBo bo);

    int countPendingCorrect();

    /** 将练习卷通知发给关联家长，家长端可打开打印/下载；fileUrl 由调用方先导出后传入 */
    int sharePrintToParents(WrongQuestionSharePrintBo bo, String fileUrl);

    /** 错题关联学员下可通知的家长列表（选人） */
    List<ErrorBookShareParentVo> listShareParents(Long wrongQuestionId);
}
