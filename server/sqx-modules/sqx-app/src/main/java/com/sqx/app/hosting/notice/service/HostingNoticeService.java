package com.sqx.app.hosting.notice.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.hosting.domain.bo.NoticePageBo;
import com.sqx.app.hosting.domain.bo.NoticeReadBo;
import com.sqx.app.hosting.domain.vo.NoticeBriefVo;
import com.sqx.app.hosting.domain.vo.NoticeDetailVo;

public interface HostingNoticeService {

    IPage<NoticeBriefVo> list(NoticePageBo bo);

    NoticeDetailVo detail(Long noticeId, Integer roleType);

    void read(NoticeReadBo bo);
}
