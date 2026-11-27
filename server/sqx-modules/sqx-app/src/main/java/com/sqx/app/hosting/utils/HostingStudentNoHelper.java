package com.sqx.app.hosting.utils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.app.hosting.db.service.IStudentProfileService;
import com.sqx.app.hosting.domain.entity.StudentProfile;
import com.sqx.common.core.utils.GenUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 学员学号生成工具。
 */
@Component
public class HostingStudentNoHelper {

    private static final String STUDENT_NO_PREFIX = "XJ";

    @Resource
    private IStudentProfileService studentProfileService;

    /**
     * 生成唯一学号，忽略外部手输值。
     */
    public String generateUniqueStudentNo() {
        for (int i = 0; i < 5; i++) {
            String studentNo = STUDENT_NO_PREFIX + GenUtil.genOrderNo();
            if (!exists(studentNo)) {
                return studentNo;
            }
        }
        return STUDENT_NO_PREFIX + GenUtil.genOrderNo() + System.nanoTime();
    }

    /**
     * 学员无学号时补生成，已有学号则保持不变。
     */
    public String resolveStudentNo(String currentStudentNo) {
        if (StringUtils.isNotBlank(currentStudentNo)) {
            return currentStudentNo;
        }
        return generateUniqueStudentNo();
    }

    private boolean exists(String studentNo) {
        return studentProfileService.count(new LambdaQueryWrapper<StudentProfile>()
                .eq(StudentProfile::getStudentNo, studentNo)) > 0;
    }
}
