package com.sqx.app.hosting.admin.service;

import com.sqx.app.hosting.admin.domain.bo.AdminEduDeleteBo;
import com.sqx.app.hosting.admin.domain.bo.AdminEduPageBo;
import com.sqx.app.hosting.admin.domain.bo.AdminEduSaveBo;
import com.sqx.app.hosting.admin.domain.bo.AdminInfoBo;
import com.sqx.app.hosting.admin.domain.vo.AdminPageVo;

import java.util.Map;

/**
 * 管理端托管教育业务服务。
 * <p>
 * 通过请求体中的 eduKey / childKey 路由到学校、教师、班级、学员、订单等子模块。
 */
public interface AdminHostingEduService {

    /** 分页列表 */
    AdminPageVo page(AdminEduPageBo bo);

    /** 新增 */
    void save(AdminEduSaveBo bo);

    /** 更新 */
    void update(AdminEduSaveBo bo);

    /** 删除 */
    void delete(AdminEduDeleteBo bo);

    /** 详情 */
    Map<String, Object> info(AdminInfoBo bo);
}
