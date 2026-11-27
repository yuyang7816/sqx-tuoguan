package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.HostingGroupMemberMapper;
import com.sqx.app.hosting.db.service.IHostingGroupMemberService;
import com.sqx.app.hosting.domain.entity.HostingGroupMember;
import org.springframework.stereotype.Service;



/**
 * Hosting Group Member 数据服务实现。
 */
@Service
public class IHostingGroupMemberServiceImpl extends ServiceImpl<HostingGroupMemberMapper, HostingGroupMember> implements IHostingGroupMemberService {
}
