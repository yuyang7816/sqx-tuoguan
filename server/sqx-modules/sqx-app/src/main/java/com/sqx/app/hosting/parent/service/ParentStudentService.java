package com.sqx.app.hosting.parent.service;

import com.sqx.app.hosting.domain.bo.ParentBindChildBo;
import com.sqx.app.hosting.domain.bo.ParentStudentUpdateBo;
import com.sqx.app.hosting.domain.bo.StudentInfoBo;
import com.sqx.app.hosting.domain.bo.PackageInfoBo;
import com.sqx.app.hosting.domain.vo.PackageDetailVo;
import com.sqx.app.hosting.domain.vo.SchoolDetailVo;
import com.sqx.app.hosting.domain.vo.StudentBriefVo;
import com.sqx.app.hosting.domain.vo.StudentDetailVo;

import java.util.List;



/**
 * Parent Student Service 服务接口。
 */
public interface ParentStudentService {

    List<StudentBriefVo> list();

    StudentDetailVo detail(StudentInfoBo bo);

    /**
     * 查询孩子所在学校（含地址/经纬度，便于导航）。
     */
    SchoolDetailVo schoolOfStudent(StudentInfoBo bo);

    StudentDetailVo bindChild(ParentBindChildBo bo);

    /**
     * 家长更新孩子档案（头像等）。
     */
    StudentDetailVo updateChild(ParentStudentUpdateBo bo);

    PackageDetailVo packageDetail(PackageInfoBo bo);
}
