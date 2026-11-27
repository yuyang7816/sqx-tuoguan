package com.sqx.app.hosting.errorbook.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.hosting.domain.bo.WrongQuestionCorrectSubmitBo;
import com.sqx.app.hosting.domain.bo.WrongQuestionExportBo;
import com.sqx.app.hosting.domain.bo.WrongQuestionPageBo;
import com.sqx.app.hosting.domain.vo.ErrorBookExportVo;
import com.sqx.app.hosting.domain.vo.WrongQuestionVo;

public interface ParentErrorBookService {

    IPage<WrongQuestionVo> list(WrongQuestionPageBo bo);

    WrongQuestionVo detail(Long id, Long studentId);

    void submitCorrect(WrongQuestionCorrectSubmitBo bo);

    /** 家长导出可打印练习卷（重练本/同款） */
    ErrorBookExportVo export(WrongQuestionExportBo bo);
}
