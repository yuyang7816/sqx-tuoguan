package com.sqx.app.hosting.common.service;

import com.sqx.app.hosting.domain.bo.DictQueryBo;
import com.sqx.app.hosting.domain.bo.FileUploadRecordBo;
import com.sqx.app.hosting.domain.bo.HostingFeedbackBo;
import com.sqx.app.hosting.domain.bo.OrgQueryBo;
import com.sqx.app.hosting.domain.bo.SchoolInfoBo;
import com.sqx.app.hosting.domain.vo.DictVo;
import com.sqx.app.hosting.domain.vo.ErrorBookFieldVo;
import com.sqx.app.hosting.domain.vo.FileResourceVo;
import com.sqx.app.hosting.domain.vo.MapConfigVo;
import com.sqx.app.hosting.domain.vo.SchoolDetailVo;
import com.sqx.app.hosting.domain.vo.SupportContactVo;

import java.util.List;
import java.util.Map;



/**
 * Hosting Common Service 服务接口。
 */
public interface HostingCommonService {

    List<DictVo> dictData(DictQueryBo bo);

    List<ErrorBookFieldVo> errorBookFields();

    /** 按类型读取管理端 hosting_config 配置项 */
    List<DictVo> listConfigs(String configType);

    FileResourceVo recordFile(FileUploadRecordBo bo);

    List<Map<String, Object>> listSchool(OrgQueryBo bo);

    SchoolDetailVo schoolDetail(SchoolInfoBo bo);

    MapConfigVo mapConfig();

    List<Map<String, Object>> listGrade(OrgQueryBo bo);

    List<Map<String, Object>> listClass(OrgQueryBo bo);

    List<Map<String, Object>> listCampus(OrgQueryBo bo);

    SupportContactVo supportContact();

    void submitFeedback(HostingFeedbackBo bo);
}
