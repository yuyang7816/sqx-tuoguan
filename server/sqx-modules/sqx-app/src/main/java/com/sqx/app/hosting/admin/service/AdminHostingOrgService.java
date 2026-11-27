package com.sqx.app.hosting.admin.service;

import com.sqx.app.hosting.admin.domain.bo.AdminGradeSaveBo;
import com.sqx.app.hosting.admin.domain.bo.AdminPageBo;
import com.sqx.app.hosting.admin.domain.vo.AdminPageVo;

import java.util.List;
import java.util.Map;

/**
 * 管理端组织架构服务（年级/班级联动）。
 */
public interface AdminHostingOrgService {

    List<Map<String, Object>> listGrades(Long institutionId, Long campusId);

    AdminPageVo pageGrades(AdminPageBo bo);

    List<Map<String, Object>> listClasses(Long institutionId, Long campusId, Long gradeId);

    AdminPageVo pageClasses(AdminPageBo bo);

    void saveGrade(AdminGradeSaveBo bo);

    void updateGrade(AdminGradeSaveBo bo);

    void deleteGrade(Long id);

    /**
     * 获取学校默认校区（学校即校区，内部关联用）。
     */
    Long resolveDefaultCampusId(Long institutionId);
}
