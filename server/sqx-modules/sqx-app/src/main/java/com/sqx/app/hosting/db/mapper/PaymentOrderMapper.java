package com.sqx.app.hosting.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sqx.app.hosting.domain.entity.PaymentOrder;
import org.apache.ibatis.annotations.Mapper;



/**
 * Payment Order MyBatis Mapper。
 */
@Mapper
public interface PaymentOrderMapper extends BaseMapper<PaymentOrder> {
}
