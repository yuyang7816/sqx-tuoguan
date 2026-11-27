package com.sqx.app.hosting.common.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.sqx.app.hosting.admin.service.AdminHostingOrgService;
import com.sqx.app.hosting.common.service.HostingCommonService;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.constants.HostingSysConfigKeys;
import com.sqx.app.base.user.db.service.IUserService;
import com.sqx.app.base.user.domain.entity.UserEntity;
import com.sqx.app.hosting.db.service.IFileResourceService;
import com.sqx.app.hosting.db.service.IHostingConfigService;
import com.sqx.app.hosting.db.service.IHostingFeedbackService;
import com.sqx.app.hosting.db.service.IOrgCampusService;
import com.sqx.app.hosting.db.service.IOrgClassService;
import com.sqx.app.hosting.db.service.IOrgInstitutionService;
import com.sqx.app.hosting.db.service.IParentProfileService;
import com.sqx.app.hosting.db.service.ITeacherCampusService;
import com.sqx.app.hosting.db.service.ITeacherProfileService;
import com.sqx.app.hosting.domain.bo.DictQueryBo;
import com.sqx.app.hosting.domain.bo.FileUploadRecordBo;
import com.sqx.app.hosting.domain.bo.HostingFeedbackBo;
import com.sqx.app.hosting.domain.bo.OrgQueryBo;
import com.sqx.app.hosting.domain.bo.SchoolInfoBo;
import com.sqx.app.hosting.domain.entity.FileResource;
import com.sqx.app.hosting.domain.entity.HostingConfig;
import com.sqx.app.hosting.domain.entity.HostingFeedback;
import com.sqx.app.hosting.domain.entity.OrgCampus;
import com.sqx.app.hosting.domain.entity.OrgClass;
import com.sqx.app.hosting.domain.entity.OrgInstitution;
import com.sqx.app.hosting.domain.entity.ParentProfile;
import com.sqx.app.hosting.domain.entity.TeacherCampus;
import com.sqx.app.hosting.domain.entity.TeacherProfile;
import com.sqx.app.hosting.domain.vo.DictVo;
import com.sqx.app.hosting.domain.vo.ErrorBookFieldVo;
import com.sqx.app.hosting.domain.vo.FileResourceVo;
import com.sqx.app.hosting.domain.vo.MapConfigVo;
import com.sqx.app.hosting.domain.vo.SchoolDetailVo;
import com.sqx.app.hosting.domain.vo.SupportContactVo;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.app.hosting.utils.WrongQuestionFieldHelper;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.core.exception.SqxException;
import com.sqx.system.db.entity.SysDictEntity;
import com.sqx.system.db.service.ISysConfigService;
import com.sqx.system.db.service.ISysDictService;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;



/**
 * Hosting Common Service 服务实现。
 */
@Service
public class HostingCommonServiceImpl implements HostingCommonService {

    @Resource
    private ISysDictService iSysDictService;
    @Resource
    private IFileResourceService iFileResourceService;
    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private AdminHostingOrgService adminHostingOrgService;
    @Resource
    private IOrgInstitutionService orgInstitutionService;
    @Resource
    private IOrgCampusService orgCampusService;
    @Resource
    private IOrgClassService orgClassService;
    @Resource
    private ITeacherCampusService teacherCampusService;
    @Resource
    private ITeacherProfileService teacherProfileService;
    @Resource
    private IParentProfileService parentProfileService;
    @Resource
    private IUserService userService;
    @Resource
    private IHostingFeedbackService hostingFeedbackService;
    @Resource
    private ISysConfigService sysConfigService;
    @Resource
    private IHostingConfigService hostingConfigService;

    private static final List<String> ERROR_BOOK_CONFIG_TYPES = Arrays.asList(
            HostingConstant.CONFIG_TYPE_SUBJECT,
            HostingConstant.CONFIG_TYPE_GRADE,
            HostingConstant.CONFIG_TYPE_QUESTION_TYPE,
            HostingConstant.CONFIG_TYPE_KNOWLEDGE,
            HostingConstant.CONFIG_TYPE_WRONG_REASON,
            HostingConstant.CONFIG_TYPE_SOURCE
    );

        /**
     * dict Data
     */
public List<DictVo> dictData(DictQueryBo bo) {
        QueryWrapper<SysDictEntity> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(SysDictEntity::getType, bo.getType())
                .eq(SysDictEntity::getDelFlag, 0)
                .orderByAsc(SysDictEntity::getOrderNum);
        return iSysDictService.list(qw).stream().map(d -> {
            DictVo vo = new DictVo();
            vo.setCode(d.getCode());
            vo.setValue(d.getValue());
            vo.setOrderNum(d.getOrderNum());
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public List<ErrorBookFieldVo> errorBookFields() {
        List<HostingConfig> configs = hostingConfigService.list(new LambdaQueryWrapper<HostingConfig>()
                .in(HostingConfig::getConfigType, ERROR_BOOK_CONFIG_TYPES)
                .orderByAsc(HostingConfig::getSortNo)
                .orderByAsc(HostingConfig::getId));
        Map<String, List<HostingConfig>> grouped = configs.stream()
                .filter(item -> StringUtils.isNotBlank(item.getConfigType()))
                .collect(Collectors.groupingBy(HostingConfig::getConfigType, LinkedHashMap::new, Collectors.toList()));

        List<ErrorBookFieldVo> fields = new ArrayList<>();
        for (int i = 0; i < ERROR_BOOK_CONFIG_TYPES.size(); i++) {
            String configType = ERROR_BOOK_CONFIG_TYPES.get(i);
            List<HostingConfig> rows = grouped.getOrDefault(configType, Collections.emptyList());
            if (CollectionUtils.isEmpty(rows)) {
                continue;
            }
            ErrorBookFieldVo field = new ErrorBookFieldVo();
            field.setDictType(configType);
            field.setFieldKey(WrongQuestionFieldHelper.configTypeToFieldKey(configType));
            field.setLabel(WrongQuestionFieldHelper.configTypeLabel(configType));
            field.setOrderNum(i + 1);
            field.setOptions(rows.stream().map(this::toConfigDictVo).collect(Collectors.toList()));
            fields.add(field);
        }
        return fields;
    }

    @Override
    public List<DictVo> listConfigs(String configType) {
        if (StringUtils.isBlank(configType)) {
            throw new BizException("configType不能为空");
        }
        return hostingConfigService.list(new LambdaQueryWrapper<HostingConfig>()
                        .eq(HostingConfig::getConfigType, configType)
                        .orderByAsc(HostingConfig::getSortNo)
                        .orderByAsc(HostingConfig::getId))
                .stream()
                .map(this::toConfigDictVo)
                .collect(Collectors.toList());
    }

    private DictVo toConfigDictVo(HostingConfig entity) {
        DictVo vo = new DictVo();
        vo.setCode(String.valueOf(entity.getId()));
        vo.setValue(entity.getConfigName());
        vo.setOrderNum(entity.getSortNo());
        return vo;
    }

        /**
     * record File
     */
public FileResourceVo recordFile(FileUploadRecordBo bo) {
        Long userId = hostingContextHelper.getCurrentUserId();
        FileResource resource = new FileResource();
        resource.setUserId(userId);
        resource.setBizType(bo.getBizType());
        resource.setFileName(bo.getFileName());
        resource.setFileUrl(bo.getFileUrl());
        resource.setFileType(bo.getFileType());
        resource.setFileSize(bo.getFileSize());
        iFileResourceService.save(resource);

        FileResourceVo vo = new FileResourceVo();
        BeanUtils.copyProperties(resource, vo);
        return vo;
    }

    @Override
    public List<Map<String, Object>> listSchool(OrgQueryBo bo) {
        LambdaQueryWrapper<OrgInstitution> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrgInstitution::getStatus, HostingConstant.STATUS_NORMAL);
        wrapper.orderByDesc(OrgInstitution::getId);
        return orgInstitutionService.list(wrapper).stream().map(school -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("schoolId", school.getId());
            row.put("id", school.getId());
            row.put("schoolName", school.getName());
            row.put("name", school.getName());
            row.put("address", school.getAddress());
            row.put("longitude", school.getLongitude());
            row.put("latitude", school.getLatitude());
            row.put("contactPhone", school.getContactPhone());
            return row;
        }).collect(Collectors.toList());
    }

    @Override
    public SchoolDetailVo schoolDetail(SchoolInfoBo bo) {
        if (bo == null || bo.getSchoolId() == null) {
            throw new BizException("学校ID不能为空");
        }
        OrgInstitution school = orgInstitutionService.getById(bo.getSchoolId());
        if (school == null) {
            throw new BizException("学校不存在");
        }
        return toSchoolDetailVo(school);
    }

    @Override
    public MapConfigVo mapConfig() {
        MapConfigVo vo = new MapConfigVo();
        // 管理端选点用腾讯；高德 Key 仍下发，供家长端等场景使用
        vo.setProvider("tencent");
        vo.setTencentJsKey(configOrEmpty(HostingSysConfigKeys.MAP_TENCENT_JS_KEY));
        vo.setAmapJsKey(configOrEmpty(HostingSysConfigKeys.AMAP_JS_KEY));
        vo.setAmapSecurityCode(configOrEmpty(HostingSysConfigKeys.AMAP_SECURITY_CODE));
        return vo;
    }

    private String configOrEmpty(String paramKey) {
        try {
            String value = sysConfigService.getConfigValue(paramKey);
            return StringUtils.defaultString(StringUtils.trimToEmpty(value));
        } catch (SqxException | BizException ex) {
            return "";
        } catch (RuntimeException ex) {
            return "";
        }
    }

    private SchoolDetailVo toSchoolDetailVo(OrgInstitution school) {
        SchoolDetailVo vo = new SchoolDetailVo();
        vo.setSchoolId(school.getId());
        vo.setSchoolName(school.getName());
        vo.setSchoolImage(school.getLogo());
        vo.setContactPhone(school.getContactPhone());
        vo.setAddress(school.getAddress());
        vo.setLongitude(school.getLongitude());
        vo.setLatitude(school.getLatitude());
        vo.setStatus(school.getStatus());
        return vo;
    }

    @Override
    public List<Map<String, Object>> listGrade(OrgQueryBo bo) {
        return adminHostingOrgService.listGrades(bo.resolveSchoolId(), null);
    }

    @Override
    public List<Map<String, Object>> listClass(OrgQueryBo bo) {
        return adminHostingOrgService.listClasses(bo.resolveSchoolId(), null, bo.getGradeId());
    }

    @Override
    public List<Map<String, Object>> listCampus(OrgQueryBo bo) {
        hostingContextHelper.requireTeacher();
        Long userId = hostingContextHelper.getCurrentUserId();
        TeacherProfile profile = teacherProfileService.getOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<TeacherProfile>()
                .eq(TeacherProfile::getUserId, userId)
                .last("limit 1"));
        List<Long> campusIds = resolveTeacherCampusIds(userId);
        if (CollectionUtils.isEmpty(campusIds)) {
            return new ArrayList<>();
        }
        Long currentCampusId = profile == null ? null : profile.getCampusId();
        List<OrgCampus> campuses = orgCampusService.listByIds(campusIds);
        return campuses.stream()
                .filter(c -> c.getStatus() == null || Objects.equals(c.getStatus(), HostingConstant.STATUS_NORMAL))
                .sorted((a, b) -> Long.compare(a.getId(), b.getId()))
                .map(campus -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("campusId", campus.getId());
                    row.put("id", campus.getId());
                    row.put("campusName", campus.getName());
                    row.put("name", campus.getName());
                    row.put("address", campus.getAddress());
                    row.put("schoolId", campus.getInstitutionId());
                    row.put("institutionId", campus.getInstitutionId());
                    row.put("current", Objects.equals(currentCampusId, campus.getId()));
                    if (campus.getInstitutionId() != null) {
                        OrgInstitution school = orgInstitutionService.getById(campus.getInstitutionId());
                        row.put("schoolName", school == null ? "" : school.getName());
                    }
                    return row;
                })
                .collect(Collectors.toList());
    }

    private List<Long> resolveTeacherCampusIds(Long teacherUserId) {
        List<Long> campusIds = teacherCampusService.list(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<TeacherCampus>()
                        .eq(TeacherCampus::getTeacherUserId, teacherUserId))
                .stream()
                .map(TeacherCampus::getCampusId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollectionUtils.isNotEmpty(campusIds)) {
            return campusIds;
        }
        List<Long> classIds = hostingContextHelper.getTeacherClassIds(teacherUserId);
        if (CollectionUtils.isEmpty(classIds)) {
            return campusIds;
        }
        return orgClassService.listByIds(classIds).stream()
                .map(OrgClass::getCampusId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    @Override
    public SupportContactVo supportContact() {
        SupportContactVo vo = new SupportContactVo();
        vo.setPhone("400-800-1234");
        vo.setWechat("hosting_service");
        vo.setEmail("support@hosting.local");
        vo.setServiceTime("工作日 09:00-18:00");
        return vo;
    }

    @Override
    public void submitFeedback(HostingFeedbackBo bo) {
        hostingContextHelper.requireRole(bo.getRoleType());
        Long userId = hostingContextHelper.getCurrentUserId();
        Integer category = bo.getCategory() == null
                ? HostingConstant.FEEDBACK_CATEGORY_FEEDBACK
                : bo.getCategory();
        if (!Objects.equals(category, HostingConstant.FEEDBACK_CATEGORY_FEEDBACK)
                && !Objects.equals(category, HostingConstant.FEEDBACK_CATEGORY_COMPLAINT)) {
            category = HostingConstant.FEEDBACK_CATEGORY_FEEDBACK;
        }

        HostingFeedback feedback = new HostingFeedback();
        feedback.setUserId(userId);
        feedback.setUserName(resolveFeedbackUserName(userId, bo.getRoleType()));
        feedback.setRoleType(bo.getRoleType());
        feedback.setCategory(category);
        feedback.setType(bo.getType());
        feedback.setContent(bo.getContent());
        feedback.setContact(bo.getContact());
        feedback.setImage(bo.getImage());
        feedback.setTargetUserId(bo.getTargetUserId());
        feedback.setTargetUserName(bo.getTargetUserName());
        feedback.setStatus(HostingConstant.FEEDBACK_STATUS_PENDING);
        hostingFeedbackService.save(feedback);
    }

    private String resolveFeedbackUserName(Long userId, Integer roleType) {
        if (Objects.equals(roleType, HostingConstant.ROLE_TEACHER)) {
            TeacherProfile teacher = teacherProfileService.getOne(new LambdaQueryWrapper<TeacherProfile>()
                    .eq(TeacherProfile::getUserId, userId).last("limit 1"));
            if (teacher != null && StringUtils.isNotBlank(teacher.getName())) {
                return teacher.getName();
            }
        } else {
            ParentProfile parent = parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                    .eq(ParentProfile::getUserId, userId).last("limit 1"));
            if (parent != null && StringUtils.isNotBlank(parent.getName())) {
                return parent.getName();
            }
        }
        UserEntity user = userService.getById(userId);
        return user == null ? null : user.getUserName();
    }
}
