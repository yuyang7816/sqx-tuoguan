package com.sqx.app.hosting.contract.service;

import com.sqx.app.hosting.domain.bo.AssignPackageBo;
import com.sqx.app.hosting.domain.bo.PackageInfoBo;
import com.sqx.app.hosting.domain.entity.BillOrder;
import com.sqx.app.hosting.domain.entity.ParentProfile;
import com.sqx.app.hosting.domain.entity.StudentProfile;
import com.sqx.app.hosting.domain.vo.PackageDetailVo;
import com.sqx.app.hosting.domain.vo.StudentContractVo;

import java.util.List;

/**
 * 学员托管合约服务。
 */
public interface HostingContractService {

    List<PackageDetailVo> listPackagesBySchool(Long schoolId);

    PackageDetailVo packageDetail(PackageInfoBo bo);

    PackageDetailVo packageDetailForParent(PackageInfoBo bo);

    StudentContractVo assignPackage(AssignPackageBo bo);

    StudentContractVo getStudentContract(Long studentId);

    void activateContractByBill(BillOrder bill);

    /**
     * 将家长新增时预选的「首次缴费待绑定」套餐账单关联到孩子，并生成/更新合约。
     * 支持多份待绑定账单按创建顺序一对一挂到多个孩子；管理端/家长端/教师端绑定亲子关系时均可调用。
     */
    void bindPendingFirstPackageIfAny(ParentProfile parent, StudentProfile student);
}
