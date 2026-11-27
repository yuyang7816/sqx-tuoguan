package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.StudentContractMapper;
import com.sqx.app.hosting.db.service.IStudentContractService;
import com.sqx.app.hosting.domain.entity.StudentContract;
import org.springframework.stereotype.Service;

/**
 * 学员托管合约数据服务实现。
 */
@Service
public class IStudentContractServiceImpl extends ServiceImpl<StudentContractMapper, StudentContract>
        implements IStudentContractService {
}
