package com.sqx.app.hosting.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sqx.app.hosting.domain.entity.MessageRecord;
import org.apache.ibatis.annotations.Mapper;



/**
 * Message Record MyBatis Mapper。
 */
@Mapper
public interface MessageRecordMapper extends BaseMapper<MessageRecord> {
}
