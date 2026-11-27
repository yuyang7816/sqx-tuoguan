package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.FileResourceMapper;
import com.sqx.app.hosting.db.service.IFileResourceService;
import com.sqx.app.hosting.domain.entity.FileResource;
import org.springframework.stereotype.Service;



/**
 * File Resource 数据服务实现。
 */
@Service
public class IFileResourceServiceImpl extends ServiceImpl<FileResourceMapper, FileResource> implements IFileResourceService {
}
