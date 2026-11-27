package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.BillItemMapper;
import com.sqx.app.hosting.db.service.IBillItemService;
import com.sqx.app.hosting.domain.entity.BillItem;
import org.springframework.stereotype.Service;



/**
 * Bill Item 数据服务实现。
 */
@Service
public class IBillItemServiceImpl extends ServiceImpl<BillItemMapper, BillItem> implements IBillItemService {
}
