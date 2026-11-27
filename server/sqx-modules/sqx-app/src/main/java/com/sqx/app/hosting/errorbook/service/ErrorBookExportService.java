package com.sqx.app.hosting.errorbook.service;

import com.sqx.app.hosting.domain.bo.WrongQuestionExportBo;
import com.sqx.app.hosting.domain.vo.ErrorBookExportVo;
import com.sqx.app.hosting.domain.vo.WrongQuestionVo;

/**
 * 错题本导出服务。
 */
public interface ErrorBookExportService {

    ErrorBookExportVo export(WrongQuestionExportBo bo);

    /** 已鉴权场景下按详情拼卷，避免重复鉴权（家长端复用） */
    ErrorBookExportVo exportWithDetail(WrongQuestionVo detail, WrongQuestionExportBo bo);
}
