package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.HostingFeedbackMapper;
import com.sqx.app.hosting.db.service.IHostingFeedbackService;
import com.sqx.app.hosting.domain.entity.HostingFeedback;
import org.springframework.stereotype.Service;

@Service
public class IHostingFeedbackServiceImpl extends ServiceImpl<HostingFeedbackMapper, HostingFeedback> implements IHostingFeedbackService {
}
