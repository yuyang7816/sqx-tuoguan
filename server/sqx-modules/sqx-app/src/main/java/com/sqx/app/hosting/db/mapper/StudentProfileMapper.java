package com.sqx.app.hosting.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sqx.app.hosting.domain.entity.StudentProfile;
import org.apache.ibatis.annotations.Mapper;



/**
 * Student Profile MyBatis Mapper。
 */
@Mapper
public interface StudentProfileMapper extends BaseMapper<StudentProfile> {
}
