package com.sqx.app.hosting.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sqx.app.hosting.domain.entity.TeacherCampus;
import org.apache.ibatis.annotations.Mapper;

/**
 * 教师校区关系 Mapper。
 */
@Mapper
public interface TeacherCampusMapper extends BaseMapper<TeacherCampus> {
}
