package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.BillOrderMapper;
import com.sqx.app.hosting.db.service.IBillOrderService;
import com.sqx.app.hosting.domain.entity.BillOrder;
import org.springframework.stereotype.Service;



/**
 * Bill Order 数据服务实现。
 */
@Service
public class IBillOrderServiceImpl extends ServiceImpl<BillOrderMapper, BillOrder> implements IBillOrderService {
}
