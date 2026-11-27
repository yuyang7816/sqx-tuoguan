package com.sqx.app.hosting.errorbook.service;

import com.sqx.app.hosting.domain.bo.WrongQuestionOcrBo;
import com.sqx.app.hosting.domain.vo.WrongQuestionOcrVo;

public interface ErrorBookOcrService {

    WrongQuestionOcrVo recognize(WrongQuestionOcrBo bo);
}
