package com.sqx.app.hosting.teacher.service;

import com.sqx.app.hosting.domain.bo.HostingSettingsUpdateBo;
import com.sqx.app.hosting.domain.bo.SwitchCampusBo;
import com.sqx.app.hosting.domain.bo.SwitchClassBo;
import com.sqx.app.hosting.domain.vo.HostingSettingsVo;
import com.sqx.app.hosting.domain.vo.TeacherGradeClassGroupVo;
import com.sqx.app.hosting.domain.vo.TeacherBindInfoVo;
import com.sqx.app.hosting.domain.vo.TeacherDashboardVo;
import com.sqx.app.hosting.domain.vo.TeacherShareInfoVo;

import java.util.List;

/**
 * Teacher Home Service 服务接口。
 */
public interface TeacherHomeService {

    TeacherDashboardVo dashboard();

    TeacherBindInfoVo bindInfo();

    List<TeacherGradeClassGroupVo> listClasses();

    void switchClass(SwitchClassBo bo);

    void switchCampus(SwitchCampusBo bo);

    HostingSettingsVo settings();

    void updateSettings(HostingSettingsUpdateBo bo);

    TeacherShareInfoVo shareInfo();
}
