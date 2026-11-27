package com.sqx.app.hosting.teacher.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.hosting.domain.bo.AssignPackageBo;
import com.sqx.app.hosting.domain.bo.TeacherStudentPageBo;
import com.sqx.app.hosting.domain.vo.StudentBriefVo;
import com.sqx.app.hosting.domain.bo.GuardianDeleteBo;
import com.sqx.app.hosting.domain.bo.GuardianSaveBo;
import com.sqx.app.hosting.domain.bo.PackageInfoBo;
import com.sqx.app.hosting.domain.bo.StudentClassRemoveBo;
import com.sqx.app.hosting.domain.bo.StudentHealthUpdateBo;
import com.sqx.app.hosting.domain.bo.StudentInfoBo;
import com.sqx.app.hosting.domain.bo.TeacherStudentCreateBo;
import com.sqx.app.hosting.domain.bo.TeacherStudentUpdateBo;
import com.sqx.app.hosting.domain.vo.PackageDetailVo;

import java.util.List;
import com.sqx.app.hosting.domain.vo.StudentContractVo;
import com.sqx.app.hosting.domain.vo.StudentDetailVo;
import com.sqx.app.hosting.domain.vo.TeacherStudentListVo;

/**
 * Teacher Student Service 服务接口。
 */
public interface TeacherStudentService {

    TeacherStudentListVo list(Long classId, String keyword);

    IPage<StudentBriefVo> picker(TeacherStudentPageBo bo);

    StudentDetailVo detail(StudentInfoBo bo);

    Long create(TeacherStudentCreateBo bo);

    void update(TeacherStudentUpdateBo bo);

    void removeFromClass(StudentClassRemoveBo bo);

    void updateHealth(StudentHealthUpdateBo bo);

    Long saveGuardian(GuardianSaveBo bo);

    void deleteGuardian(GuardianDeleteBo bo);

    StudentContractVo assignPackage(AssignPackageBo bo);

    List<PackageDetailVo> listPackages(Long schoolId);

    PackageDetailVo packageDetail(PackageInfoBo bo);
}
