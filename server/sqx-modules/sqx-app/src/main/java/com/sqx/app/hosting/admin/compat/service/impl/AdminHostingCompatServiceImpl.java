package com.sqx.app.hosting.admin.compat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.base.user.db.service.IUserService;
import com.sqx.app.base.user.domain.entity.UserEntity;
import com.sqx.app.hosting.admin.compat.domain.vo.AdminCompatPageVo;
import com.sqx.app.hosting.admin.compat.service.AdminHostingCompatService;
import com.sqx.app.hosting.admin.service.AdminHostingDashboardService;
import com.sqx.app.hosting.admin.service.AdminHostingFinanceService;
import com.sqx.app.hosting.admin.utils.AdminHostingConvertHelper;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.app.hosting.enums.MessageType;
import com.sqx.app.hosting.enums.PaymentStatus;
import com.sqx.app.hosting.utils.HostingPhoneHelper;
import com.sqx.app.referral.user.db.service.IReferralUserCommissionService;
import com.sqx.app.referral.user.domain.entity.ReferralUserCommission;
import com.sqx.app.referral.withdraw.db.service.IWithdrawRecordService;
import com.sqx.app.referral.withdraw.domain.entity.WithdrawRecord;
import com.sqx.app.vip.plan.db.service.IVipPlanService;
import com.sqx.app.vip.plan.domain.entity.VipPlan;
import com.sqx.app.wallet.transaction.db.service.IUserWalletTransactionService;
import com.sqx.app.wallet.transaction.domain.entity.UserWalletTransaction;
import com.sqx.app.wallet.wallet.db.service.IUserWalletService;
import com.sqx.app.wallet.wallet.domain.entity.UserWallet;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.core.utils.GenUtil;
import com.sqx.common.mybatis.utils.PageUtil;
import com.sqx.system.db.entity.Banner;
import com.sqx.system.db.service.IBannerService;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;



/**
 * 管理端遗留接口兼容层实现。
 * 对接老版管理后台路径（user/cash/message/dashboard 等），映射到托管域数据模型。
 */
@Service
public class AdminHostingCompatServiceImpl implements AdminHostingCompatService {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Resource
    private IUserService userService;
    @Resource
    private IHostingUserRoleService hostingUserRoleService;
    @Resource
    private IParentProfileService parentProfileService;
    @Resource
    private ITeacherProfileService teacherProfileService;
    @Resource
    private IStudentProfileService studentProfileService;
    @Resource
    private IStudentParentRelationService studentParentRelationService;
    @Resource
    private IBillOrderService billOrderService;
    @Resource
    private IBillItemService billItemService;
    @Resource
    private IPaymentOrderService paymentOrderService;
    @Resource
    private IUserWalletService userWalletService;
    @Resource
    private IUserWalletTransactionService userWalletTransactionService;
    @Resource
    private IBannerService bannerService;
    @Resource
    private ITeacherCommentService teacherCommentService;
    @Resource
    private IAdminUserMessageService adminUserMessageService;
    @Resource
    private IHostingFeedbackService hostingFeedbackService;
    @Resource
    private IHostingMessageNotificationService hostingMessageNotificationService;
    @Resource
    private IUserIntegralDetailService userIntegralDetailService;
    @Resource
    private IHostingUserChatRecordService hostingUserChatRecordService;
    @Resource
    private IMessageRecordService messageRecordService;
    @Resource
    private IOrgInstitutionService orgInstitutionService;
    @Resource
    private IOrgClassService orgClassService;
    @Resource
    private AdminHostingDashboardService adminHostingDashboardService;
    @Resource
    private AdminHostingFinanceService adminHostingFinanceService;
    @Resource
    private IAdminUserExtensionService adminUserExtensionService;
    @Resource
    private IAdminVipCardService adminVipCardService;
    @Resource
    private IUserVipDetailService userVipDetailService;
    @Resource
    private IUserCertificationService userCertificationService;
    @Resource
    private IReferralUserCommissionService referralUserCommissionService;
    @Resource
    private IWithdrawRecordService withdrawRecordService;
    @Resource
    private IVipPlanService vipPlanService;

        /**
     * 分页查询用户列表
     */
public AdminCompatPageVo selectUserList(Long page, Long limit, String userName, String phone, Long userId, Integer userType) {
        LambdaQueryWrapper<UserEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(userId != null, UserEntity::getUserId, userId);
        wrapper.like(StringUtils.isNotBlank(userName), UserEntity::getUserName, userName);
        wrapper.like(StringUtils.isNotBlank(phone), UserEntity::getPhone, phone);
        if (userType != null) {
            List<Long> roleUserIds = hostingUserRoleService.list(new LambdaQueryWrapper<HostingUserRole>()
                            .eq(HostingUserRole::getRoleType, userType))
                    .stream().map(HostingUserRole::getUserId).distinct().collect(Collectors.toList());
            if (roleUserIds.isEmpty()) {
                return emptyPage();
            }
            wrapper.in(UserEntity::getUserId, roleUserIds);
        }
        wrapper.orderByDesc(UserEntity::getCreateTime);
        IPage<UserEntity> pageResult = userService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (UserEntity user : pageResult.getRecords()) {
            rows.add(buildUserRow(user));
        }
        return toPageVo(rows, pageResult.getTotal());
    }

        /**
     * 切换用户启用/禁用状态
     */
public void updateUserStatusByUserId(Long userId) {
        UserEntity user = requireUser(userId);
        user.setStatus(Objects.equals(user.getStatus(), 1) ? 2 : 1);
        userService.updateById(user);
    }

        /**
     * 删除用户
     */
public void deleteUserByUserId(Long userId, Long messageId) {
        requireUser(userId);
        if (messageId != null) {
            AdminUserMessage message = adminUserMessageService.getById(messageId);
            if (message != null) {
                message.setStatus(2);
                message.setAuditStatus(1);
                message.setAuditRemark("账号已注销");
                adminUserMessageService.updateById(message);
            }
        }
        hostingUserRoleService.remove(new LambdaQueryWrapper<HostingUserRole>().eq(HostingUserRole::getUserId, userId));
        parentProfileService.remove(new LambdaQueryWrapper<ParentProfile>().eq(ParentProfile::getUserId, userId));
        teacherProfileService.remove(new LambdaQueryWrapper<TeacherProfile>().eq(TeacherProfile::getUserId, userId));
        userService.removeById(userId);
    }

        /**
     * 更新用户资料
     */
public void updateUserByUserId(Map<String, Object> data) {
        Long userId = toLong(data.get("userId"));
        if (userId == null) {
            throw new BizException("userId不能为空");
        }
        UserEntity user = requireUser(userId);
        if (data.containsKey("userName")) {
            String phone = data.containsKey("phone") ? String.valueOf(data.get("phone")) : user.getPhone();
            user.setUserName(HostingPhoneHelper.resolveNickname(getString(data, "userName"), phone));
        }
        if (data.containsKey("phone")) {
            user.setPhone(String.valueOf(data.get("phone")));
        }
        if (data.containsKey("avatar")) {
            user.setAvatar(String.valueOf(data.get("avatar")));
        }
        if (data.containsKey("sex")) {
            user.setSex(toInteger(data.get("sex")));
        }
        if (data.containsKey("status")) {
            user.setStatus(toInteger(data.get("status")));
        }
        if (data.containsKey("userType")) {
            user.setUserType(toInteger(data.get("userType")));
        }
        if (data.containsKey("inviterCode")) {
            String inviterCode = String.valueOf(data.get("inviterCode"));
            validateInviterCode(user, inviterCode);
            user.setSuperiorInvitationCode(inviterCode);
        }
        userService.updateById(user);
        AdminUserExtension extension = requireUserExtension(userId);
        if (data.containsKey("birthday")) {
            extension.setBirthday(parseBirthday(data.get("birthday")));
        }
        if (data.containsKey("vipIndex")) {
            extension.setVipIndex(toInteger(data.get("vipIndex")));
        }
        adminUserExtensionService.updateById(extension);
        syncHostingRole(userId, toInteger(data.get("userType")));
        syncProfile(user, data);
    }

        /**
     * 新增用户
     */
public void insertUser(Map<String, Object> data) {
        UserEntity user = new UserEntity();
        String phone = getString(data, "phone");
        user.setUserName(HostingPhoneHelper.resolveNickname(getString(data, "userName"), phone));
        user.setPhone(phone);
        user.setAvatar(getString(data, "avatar"));
        user.setSex(toInteger(data.get("sex")));
        user.setStatus(toInteger(data.get("status")) == null ? 1 : toInteger(data.get("status")));
        user.setUserType(toInteger(data.get("userType")));
        String password = getString(data, "password");
        if (StringUtils.isNotBlank(password)) {
            user.setPassword(DigestUtils.md5Hex(password));
        }
        userService.save(user);
        syncHostingRole(user.getUserId(), toInteger(data.get("userType")));
        syncProfile(user, data);
    }

        /**
     * 按邀请码查询用户
     */
public Map<String, Object> selectUserByInvitationCode(String invitationCode) {
        if (StringUtils.isBlank(invitationCode)) {
            throw new BizException("invitationCode不能为空");
        }
        UserEntity user = userService.getOne(new LambdaQueryWrapper<UserEntity>()
                .eq(UserEntity::getInvitationCode, invitationCode).last("limit 1"));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userEntity", user);
        return result;
    }

        /**
     * 查询用户档案详情
     */
public Map<String, Object> getUserArchiveDetail(Long userId) {
        UserEntity user = requireUser(userId);
        AdminUserExtension extension = requireUserExtension(userId);
        Map<String, Object> userEntity = buildUserEntityMap(user, extension);
        BigDecimal money = resolveWalletAmount(userId);
        BigDecimal inviteMoney = resolveInviteMoney(userId);
        LocalDateTime[] monthRange = resolveTimeRange(2);
        BigDecimal consume = sumUserMonthPay(userId, monthRange[0], monthRange[1]);
        BigDecimal income = sumUserMonthWithdraw(userId, monthRange[0], monthRange[1]);
        int inviteCount = countInvitedUsers(user.getInvitationCode());
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("count", inviteCount);
        detail.put("consume", consume);
        detail.put("income", income);
        detail.put("money", money);
        detail.put("shopMoney", defaultDecimal(extension.getShopMoney()));
        detail.put("inviteMoney", inviteMoney);
        detail.put("createCount", extension.getCreateCount() == null ? 0 : extension.getCreateCount());
        detail.put("creditScore", extension.getCreditScore() == null ? 100 : extension.getCreditScore());
        detail.put("cashDeposit", defaultDecimal(extension.getCashDeposit()));
        detail.put("userEntity", userEntity);
//        detail.put("userCertification", buildCertificationMap(userId));
        detail.put("artificer", null);
        return detail;
    }

        /**
     * 充值/支付统计
     */
public Map<String, Object> payMoney(String time, Integer flag) {
        Integer timeFlag = flag == null ? 1 : flag;
        LocalDateTime[] range = resolveTimeRange(timeFlag, time);
        List<BillOrder> paidOrders = billOrderService.list(new LambdaQueryWrapper<BillOrder>()
                .eq(BillOrder::getStatus, 3)
                .ge(BillOrder::getPayTime, range[0])
                .le(BillOrder::getPayTime, range[1]));
        BigDecimal sumMoney = sumAmount(paidOrders);
        BigDecimal refundMoney = sumAmount(billOrderService.list(new LambdaQueryWrapper<BillOrder>()
                .eq(BillOrder::getStatus, 5)
                .ge(BillOrder::getUpdateTime, range[0])
                .le(BillOrder::getUpdateTime, range[1])));
        Map<String, BigDecimal> channelAmounts = splitByChannel(paidOrders, sumMoney);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sumMoney", sumMoney);
        result.put("weiXinXCXMoney", channelAmounts.get("weiXinXCXMoney"));
        result.put("weiXinAppMoney", channelAmounts.get("weiXinAppMoney"));
        result.put("weiXinGZHMoney", channelAmounts.get("weiXinGZHMoney"));
        result.put("zhiFuBaoAppMoney", channelAmounts.get("zhiFuBaoAppMoney"));
        result.put("zhiFuBaoH5Money", channelAmounts.get("zhiFuBaoH5Money"));
        result.put("xiTongMoney", channelAmounts.get("xiTongMoney"));
        result.put("refundMoney", refundMoney);
        return result;
    }

        /**
     * 分页查询充值记录
     */
public AdminCompatPageVo selectUserRecharge(Long page, Long limit, Integer state, String startTime, String endTime,
                                                String userName, String phone, String orderId) {
        return buildRechargePage(page, limit, state, startTime, endTime, userName, phone, orderId, null);
    }

        /**
     * 按用户查询充值记录
     */
public AdminCompatPageVo selectUserRechargeByUserId(Long userId, Long page, Long limit, String startTime, String endTime) {
        return buildRechargePage(page, limit, null, startTime, endTime, null, null, null, userId);
    }

        /**
     * 充值退款
     */
public void refundMoney(Long payDetailsId, BigDecimal refundMoney) {
        adminHostingFinanceService.refundMoney(payDetailsId, refundMoney);
    }

        /**
     * 发送系统消息
     */
public Map<String, Object> sendMsg() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("message", "推送成功");
        return result;
    }

        /**
     * 按类型分页查询消息
     * state: 2反馈(hosting_feedback) 3投诉(hosting_feedback) 4注销(admin_user_message) 5用户消息(站内通知，排除聊天)
     */
public AdminCompatPageVo selectMessageByType(Long page, Long limit, Integer state, String platform, Integer status) {
        if (Objects.equals(state, HostingConstant.ADMIN_MSG_STATE_FEEDBACK)
                || Objects.equals(state, HostingConstant.ADMIN_MSG_STATE_COMPLAINT)) {
            return pageFeedbackMessages(page, limit, state, platform, status, null);
        }
        if (Objects.equals(state, HostingConstant.ADMIN_MSG_STATE_USER_MSG)) {
            return pageUserNotifications(page, limit, platform, null);
        }
        LambdaQueryWrapper<AdminUserMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(state != null, AdminUserMessage::getState, state);
        wrapper.eq(StringUtils.isNotBlank(platform), AdminUserMessage::getPlatform, platform);
        wrapper.eq(status != null, AdminUserMessage::getStatus, status);
        wrapper.orderByDesc(AdminUserMessage::getId);
        IPage<AdminUserMessage> pageResult = adminUserMessageService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = pageResult.getRecords().stream().map(this::toMessageRow).collect(Collectors.toList());
        return toPageVo(rows, pageResult.getTotal());
    }

    @Override
    public void auditMessage(Long messageId, Integer status, String auditContent) {
        auditMessage(messageId, status, auditContent, null);
    }

    @Override
    public void auditMessage(Long messageId, Integer status, String auditContent, Integer state) {
        if (messageId == null) {
            throw new BizException("messageId不能为空");
        }
        boolean preferFeedback = state == null
                || Objects.equals(state, HostingConstant.ADMIN_MSG_STATE_FEEDBACK)
                || Objects.equals(state, HostingConstant.ADMIN_MSG_STATE_COMPLAINT);
        if (preferFeedback) {
            HostingFeedback feedback = hostingFeedbackService.getById(messageId);
            if (feedback != null) {
                if (state != null) {
                    Integer expectCategory = toFeedbackCategory(state);
                    if (!Objects.equals(feedback.getCategory(), expectCategory)) {
                        throw new BizException("消息不存在");
                    }
                }
                if (status != null) {
                    feedback.setStatus(status);
                }
                feedback.setAuditRemark(auditContent);
                hostingFeedbackService.updateById(feedback);
                return;
            }
            if (state != null) {
                throw new BizException("消息不存在");
            }
        }
        AdminUserMessage message = adminUserMessageService.getById(messageId);
        if (message == null) {
            throw new BizException("消息不存在");
        }
        if (status != null) {
            message.setStatus(status);
            message.setAuditStatus(status);
        }
        message.setAuditRemark(auditContent);
        adminUserMessageService.updateById(message);
    }

    private Integer toFeedbackCategory(Integer state) {
        if (Objects.equals(state, HostingConstant.ADMIN_MSG_STATE_COMPLAINT)) {
            return HostingConstant.FEEDBACK_CATEGORY_COMPLAINT;
        }
        return HostingConstant.FEEDBACK_CATEGORY_FEEDBACK;
    }

    private AdminCompatPageVo pageFeedbackMessages(Long page, Long limit, Integer state, String type,
                                                   Integer status, Long userId) {
        Integer category = toFeedbackCategory(state);
        LambdaQueryWrapper<HostingFeedback> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HostingFeedback::getCategory, category);
        wrapper.eq(userId != null, HostingFeedback::getUserId, userId);
        wrapper.eq(StringUtils.isNotBlank(type), HostingFeedback::getType, type);
        wrapper.eq(status != null, HostingFeedback::getStatus, status);
        wrapper.orderByDesc(HostingFeedback::getId);
        IPage<HostingFeedback> pageResult = hostingFeedbackService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = pageResult.getRecords().stream()
                .map(item -> toFeedbackMessageRow(item, state))
                .collect(Collectors.toList());
        return toPageVo(rows, pageResult.getTotal());
    }

    private AdminCompatPageVo pageUserNotifications(Long page, Long limit, String platform, Long userId) {
        LambdaQueryWrapper<HostingMessageNotification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(userId != null, HostingMessageNotification::getUserId, userId);
        // 排除聊天及聊天预览类通知
        wrapper.and(w -> w.isNull(HostingMessageNotification::getMsgType)
                .or().ne(HostingMessageNotification::getMsgType, MessageType.CHAT.getCode()));
        wrapper.and(w -> w.isNull(HostingMessageNotification::getBizType)
                .or().ne(HostingMessageNotification::getBizType, MessageType.CHAT.getCode()));
        if (StringUtils.isNotBlank(platform)) {
            if ("parent".equalsIgnoreCase(platform) || "1".equals(platform)) {
                wrapper.eq(HostingMessageNotification::getRoleType, HostingConstant.ROLE_PARENT);
            } else if ("teacher".equalsIgnoreCase(platform) || "2".equals(platform)) {
                wrapper.eq(HostingMessageNotification::getRoleType, HostingConstant.ROLE_TEACHER);
            } else {
                wrapper.eq(HostingMessageNotification::getMsgType, platform);
            }
        }
        wrapper.orderByDesc(HostingMessageNotification::getId);
        IPage<HostingMessageNotification> pageResult =
                hostingMessageNotificationService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = pageResult.getRecords().stream()
                .map(this::toNotificationMessageRow)
                .collect(Collectors.toList());
        return toPageVo(rows, pageResult.getTotal());
    }

    private Map<String, Object> toFeedbackMessageRow(HostingFeedback feedback, Integer state) {
        Map<String, Object> row = new LinkedHashMap<>();
        String createAt = AdminHostingConvertHelper.formatDateTime(feedback.getCreateTime());
        Long parentId = resolveParentProfileId(feedback.getUserId());
        Long teacherId = resolveTeacherProfileId(feedback.getUserId());
        row.put("id", feedback.getId());
        row.put("userId", feedback.getUserId());
        row.put("parentId", parentId);
        row.put("teacherId", teacherId);
        row.put("userName", StringUtils.defaultIfBlank(feedback.getUserName(),
                resolveHostingUserName(feedback.getUserId(), feedback.getRoleType())));
        row.put("byUserId", feedback.getTargetUserId());
        row.put("byUserName", StringUtils.defaultIfBlank(feedback.getTargetUserName(),
                resolveHostingUserName(feedback.getTargetUserId(), null)));
        row.put("byParentId", resolveParentProfileId(feedback.getTargetUserId()));
        row.put("byTeacherId", resolveTeacherProfileId(feedback.getTargetUserId()));
        row.put("title", StringUtils.defaultIfBlank(feedback.getContact(), feedback.getType()));
        row.put("content", feedback.getContent());
        row.put("image", feedback.getImage());
        row.put("state", state);
        row.put("type", feedback.getType());
        // 投诉 Tab 沿用 platform 展示投诉类型
        row.put("platform", feedback.getType());
        row.put("roleType", feedback.getRoleType());
        row.put("roleName", Objects.equals(feedback.getRoleType(), HostingConstant.ROLE_TEACHER) ? "教师" : "家长");
        row.put("status", feedback.getStatus() == null ? HostingConstant.FEEDBACK_STATUS_PENDING : feedback.getStatus());
        row.put("auditStatus", feedback.getStatus() == null || Objects.equals(feedback.getStatus(), 0) ? 0 : 1);
        row.put("auditRemark", feedback.getAuditRemark());
        row.put("auditContent", feedback.getAuditRemark());
        row.put("createTime", createAt);
        row.put("createAt", createAt);
        row.put("contact", feedback.getContact());
        return row;
    }

    private Map<String, Object> toNotificationMessageRow(HostingMessageNotification notification) {
        Map<String, Object> row = new LinkedHashMap<>();
        String createAt = AdminHostingConvertHelper.formatDateTime(notification.getCreateTime());
        Long parentId = resolveParentProfileId(notification.getUserId());
        Long teacherId = resolveTeacherProfileId(notification.getUserId());
        row.put("id", notification.getId());
        row.put("userId", notification.getUserId());
        row.put("parentId", parentId);
        row.put("teacherId", teacherId);
        row.put("userName", resolveHostingUserName(notification.getUserId(), notification.getRoleType()));
        row.put("title", notification.getTitle());
        row.put("content", notification.getContent());
        row.put("image", null);
        row.put("state", HostingConstant.ADMIN_MSG_STATE_USER_MSG);
        row.put("platform", Objects.equals(notification.getRoleType(), HostingConstant.ROLE_TEACHER) ? "teacher" : "parent");
        row.put("roleType", notification.getRoleType());
        row.put("roleName", Objects.equals(notification.getRoleType(), HostingConstant.ROLE_TEACHER) ? "教师" : "家长");
        row.put("msgType", notification.getMsgType());
        row.put("bizType", notification.getBizType());
        row.put("status", notification.getIsRead());
        row.put("auditStatus", null);
        row.put("auditRemark", null);
        row.put("auditContent", null);
        row.put("createTime", createAt);
        row.put("createAt", createAt);
        return row;
    }

    private Long resolveParentProfileId(Long userId) {
        if (userId == null) {
            return null;
        }
        ParentProfile parent = parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                .eq(ParentProfile::getUserId, userId).last("limit 1"));
        return parent == null ? null : parent.getId();
    }

    private Long resolveTeacherProfileId(Long userId) {
        if (userId == null) {
            return null;
        }
        TeacherProfile teacher = teacherProfileService.getOne(new LambdaQueryWrapper<TeacherProfile>()
                .eq(TeacherProfile::getUserId, userId).last("limit 1"));
        return teacher == null ? null : teacher.getId();
    }

    private String resolveHostingUserName(Long userId, Integer roleType) {
        if (userId == null) {
            return null;
        }
        if (Objects.equals(roleType, HostingConstant.ROLE_TEACHER)) {
            TeacherProfile teacher = teacherProfileService.getOne(new LambdaQueryWrapper<TeacherProfile>()
                    .eq(TeacherProfile::getUserId, userId).last("limit 1"));
            if (teacher != null && StringUtils.isNotBlank(teacher.getName())) {
                return teacher.getName();
            }
        } else if (Objects.equals(roleType, HostingConstant.ROLE_PARENT)) {
            ParentProfile parent = parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                    .eq(ParentProfile::getUserId, userId).last("limit 1"));
            if (parent != null && StringUtils.isNotBlank(parent.getName())) {
                return parent.getName();
            }
        }
        UserEntity user = userService.getById(userId);
        return user == null ? null : user.getUserName();
    }

        /**
     * 分页查询 Banner
     */
public AdminCompatPageVo selectBannerPage(Long page, Long limit, Integer state, Integer classify) {
        LambdaQueryWrapper<Banner> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(state != null, Banner::getState, state);
        wrapper.eq(classify != null, Banner::getClassify, classify);
        wrapper.orderByAsc(Banner::getSort).orderByDesc(Banner::getId);
        IPage<Banner> pageResult = bannerService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = pageResult.getRecords().stream().map(this::toBannerRow).collect(Collectors.toList());
        return toPageVo(rows, pageResult.getTotal());
    }

        /**
     * 新增 Banner
     */
public void insertBanner(Map<String, Object> data) {
        Banner banner = mapToBanner(data, new Banner());
        bannerService.save(banner);
    }

        /**
     * 更新 Banner
     */
public void updateBannerById(Map<String, Object> data) {
        Long id = toLong(data.get("id"));
        if (id == null) {
            throw new BizException("id不能为空");
        }
        Banner banner = bannerService.getById(id);
        if (banner == null) {
            throw new BizException("banner不存在");
        }
        bannerService.updateById(mapToBanner(data, banner));
    }

        /**
     * 删除 Banner
     */
public void deleteBannerById(String ids) {
        if (StringUtils.isBlank(ids)) {
            throw new BizException("ids不能为空");
        }
        List<Long> idList = Arrays.stream(ids.split(","))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .map(Long::valueOf)
                .collect(Collectors.toList());
        bannerService.removeByIds(idList);
    }

        /**
     * 切换 Banner 状态
     */
public void updateBannerStateById(Long id) {
        Banner banner = bannerService.getById(id);
        if (banner == null) {
            throw new BizException("banner不存在");
        }
        banner.setState(Objects.equals(banner.getState(), 1) ? 2 : 1);
        bannerService.updateById(banner);
    }

        /**
     * 分页查询评论
     */
public AdminCompatPageVo selectCommentPage(Long page, Long limit, String commentUser, String content) {
        return queryComments(page, limit, commentUser, content, null);
    }

        /**
     * 按用户分页查询评论
     */
public AdminCompatPageVo selectCommentList(Long page, Long limit, String commentUser, String content, Long userId) {
        return queryComments(page, limit, commentUser, content, userId);
    }

        /**
     * 评论详情
     */
public Map<String, Object> commentInfo(Long id) {
        TeacherComment comment = teacherCommentService.getById(id);
        if (comment == null) {
            throw new BizException("评论不存在");
        }
        return toCommentRow(comment);
    }

        /**
     * 删除评论
     */
public void deleteComment(Long id) {
        if (id == null) {
            throw new BizException("id不能为空");
        }
        teacherCommentService.removeById(id);
    }

        /**
     * 工作台汇总数据
     */
public Map<String, Object> dashboardSummary() {
        List<Object[]> rows = adminHostingDashboardService.summary();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalUsers", getSummaryValue(rows, "总用户数"));
        result.put("todayNewUsers", getSummaryValue(rows, "今日新增"));
        result.put("monthNewUsers", getSummaryValue(rows, "本月新增"));
        result.put("yearNewUsers", getSummaryValue(rows, "本年新增"));
        result.put("totalPayAmount", getSummaryValue(rows, "总支付"));
        result.put("todayPayAmount", getSummaryValue(rows, "今日支付"));
        result.put("monthPayAmount", getSummaryValue(rows, "本月支付"));
        result.put("yearPayAmount", getSummaryValue(rows, "本年支付"));
        return result;
    }

        /**
     * 用户分析数据
     */
public Map<String, Object> dashboardUserAnalysis(Integer flag, String date) {
        List<Object[]> rows = adminHostingDashboardService.userAnalysis(flag, date);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalUsers", getSummaryValue(rows, "总用户统计"));
        result.put("phoneUsers", getSummaryValue(rows, "手机号用户"));
        result.put("teacherUsers", getSummaryValue(rows, "教师用户"));
        result.put("studentUsers", getSummaryValue(rows, "学员用户"));
        result.put("parentUsers", getSummaryValue(rows, "家长用户"));
        return result;
    }

        /**
     * 学校分析数据
     */
public List<Map<String, Object>> dashboardSchoolAnalysis(Integer flag, String date) {
        return adminHostingDashboardService.schoolAnalysis(flag, date);
    }

        /**
     * 支付分析数据
     */
public Map<String, Object> dashboardPaymentAnalysis(Integer flag, String date) {
        List<Object[]> rows = adminHostingDashboardService.paymentAnalysis(flag, date);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sumMoney", getSummaryValue(rows, "支付总金额"));
        result.put("weiXinXCXMoney", getSummaryValue(rows, "微信小程序支付金额"));
        result.put("weiXinAppMoney", getSummaryValue(rows, "微信APP支付金额"));
        result.put("weiXinGZHMoney", getSummaryValue(rows, "微信公众号支付金额"));
        result.put("zhiFuBaoAppMoney", getSummaryValue(rows, "支付宝APP支付金额"));
        result.put("zhiFuBaoH5Money", getSummaryValue(rows, "支付H5支付金额"));
        result.put("xiTongMoney", getSummaryValue(rows, "系统支付金额"));
        result.put("refundMoney", getSummaryValue(rows, "退款金额"));
        return result;
    }

        /**
     * 订单增长趋势
     */
public Map<String, Object> dashboardOrderGrowth() {
        return adminHostingDashboardService.orderGrowth();
    }

        /**
     * 用户增长趋势
     */
public Map<String, Object> dashboardUserGrowth() {
        return adminHostingDashboardService.userGrowth();
    }

        /**
     * 运营概览 KPI
     */
public Map<String, Object> dashboardOperationOverview(Long campusId) {
        return adminHostingDashboardService.operationOverview(campusId);
    }

        /**
     * 经营数据总览
     */
public Map<String, Object> dashboardBusinessOverview(Long campusId) {
        return adminHostingDashboardService.businessOverview(campusId);
    }

        /**
     * 趋势概览
     */
public Map<String, Object> dashboardTrendOverview(String startDate, String endDate) {
        return adminHostingDashboardService.trendOverview(startDate, endDate);
    }

        /**
     * 账单状态分布
     */
public List<Map<String, Object>> dashboardBillStatusDistribution() {
        return adminHostingDashboardService.billStatusDistribution();
    }

        /**
     * 用户钱包明细分页
     */
public AdminCompatPageVo balanceDetailed(Long userId, Long page, Long limit) {
        if (userId == null) {
            throw new BizException("userId不能为空");
        }
        LambdaQueryWrapper<UserWalletTransaction> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserWalletTransaction::getUserId, userId);
        wrapper.orderByDesc(UserWalletTransaction::getId);
        IPage<UserWalletTransaction> pageResult = userWalletTransactionService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = pageResult.getRecords().stream().map(tx -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", tx.getId());
            row.put("title", tx.getTitle());
            row.put("content", tx.getDescription());
            row.put("type", Objects.equals(tx.getDirection(), 2) ? 2 : 1);
            row.put("money", tx.getAmount());
            row.put("createTime", AdminHostingConvertHelper.formatDateTime(tx.getCreateTime()));
            return row;
        }).collect(Collectors.toList());
        return toPageVo(rows, pageResult.getTotal());
    }

        /**
     * 用户积分明细分页
     */
public AdminCompatPageVo integralDetails(Long userId, Long page, Long limit) {
        if (userId == null) {
            throw new BizException("userId不能为空");
        }
        LambdaQueryWrapper<UserIntegralDetail> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserIntegralDetail::getUserId, userId);
        wrapper.orderByDesc(UserIntegralDetail::getId);
        IPage<UserIntegralDetail> pageResult = userIntegralDetailService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = pageResult.getRecords().stream().map(item -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", item.getId());
            row.put("userId", item.getUserId());
            row.put("content", item.getContent());
            row.put("type", item.getType());
            row.put("num", item.getNum());
            row.put("createTime", AdminHostingConvertHelper.formatDateTime(item.getCreateTime()));
            return row;
        }).collect(Collectors.toList());
        return toPageVo(rows, pageResult.getTotal());
    }

        /**
     * 查询用户当前积分
     */
public Map<String, Object> selectIntegralByUserId(Long userId) {
        if (userId == null) {
            throw new BizException("userId不能为空");
        }
        ParentProfile parent = parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                .eq(ParentProfile::getUserId, userId).last("limit 1"));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userId", userId);
        result.put("integralNum", parent == null || parent.getPoints() == null ? 0 : parent.getPoints());
        return result;
    }

        /**
     * 调整用户积分
     */
public void updateUserIntegral(Long userId, Integer num, Integer type) {
        if (userId == null || type == null) {
            throw new BizException("参数不完整");
        }
        if (num == null || num <= 0) {
            throw new BizException("积分数量必须大于0");
        }
        ParentProfile parent = parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                .eq(ParentProfile::getUserId, userId).last("limit 1"));
        if (parent == null) {
            throw new BizException("家长资料不存在");
        }
        int current = parent.getPoints() == null ? 0 : parent.getPoints();
        int delta = Objects.equals(type, 2) ? -num : num;
        if (Objects.equals(type, 2) && current < num) {
            throw new BizException("积分不足，无法扣减");
        }
        parent.setPoints(Math.max(0, current + delta));
        parentProfileService.updateById(parent);
        UserIntegralDetail detail = new UserIntegralDetail();
        detail.setUserId(userId);
        detail.setContent(Objects.equals(type, 2) ? "管理员扣减积分" : "管理员增加积分");
        detail.setType(type);
        detail.setNum(num);
        userIntegralDetailService.save(detail);
    }

        /**
     * 用户订单分页
     */
public AdminCompatPageVo selectOrdersList(Long userId, Long page, Long limit) {
        LambdaQueryWrapper<BillOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(userId != null, BillOrder::getParentUserId, userId);
        wrapper.orderByDesc(BillOrder::getId);
        IPage<BillOrder> pageResult = billOrderService.page(PageUtil.initPage(page, limit), wrapper);
        Map<Long, String> schoolNames = orgInstitutionService.list().stream()
                .collect(Collectors.toMap(OrgInstitution::getId, OrgInstitution::getName, (a, b) -> a));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (BillOrder order : pageResult.getRecords()) {
            BillItem item = billItemService.getOne(new LambdaQueryWrapper<BillItem>()
                    .eq(BillItem::getBillId, order.getId()).last("limit 1"));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("ordersId", order.getId());
            row.put("tearoomName", schoolNames.getOrDefault(order.getInstitutionId(), ""));
            row.put("goodsName", item != null ? item.getItemName() : order.getTitle());
            row.put("ordersNo", order.getBillNo());
            row.put("payMoney", order.getActualAmount());
            row.put("payWay", order.getPayChannel());
            row.put("status", order.getStatus());
            row.put("createTime", AdminHostingConvertHelper.formatDateTime(order.getCreateTime()));
            rows.add(row);
        }
        return toPageVo(rows, pageResult.getTotal());
    }

        /**
     * 用户聊天记录分页（优先家校会话消息；兼容旧 AI 问答表）
     */
public AdminCompatPageVo getChatList(Long userId, Long page, Long limit) {
        if (userId == null) {
            throw new BizException("userId不能为空");
        }
        long messageCount = messageRecordService.count(new LambdaQueryWrapper<MessageRecord>()
                .eq(MessageRecord::getSenderUserId, userId));
        if (messageCount > 0) {
            LambdaQueryWrapper<MessageRecord> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(MessageRecord::getSenderUserId, userId);
            wrapper.orderByDesc(MessageRecord::getId);
            IPage<MessageRecord> pageResult = messageRecordService.page(PageUtil.initPage(page, limit), wrapper);
            List<Map<String, Object>> rows = pageResult.getRecords().stream().map(record -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", record.getId());
                row.put("chatId", record.getId());
                row.put("userId", record.getSenderUserId());
                String content = StringUtils.defaultString(record.getContent());
                row.put("content", content);
                HostingRoleType roleType = HostingRoleType.fromCode(record.getSenderRole());
                row.put("senderRole", record.getSenderRole());
                row.put("senderRoleText", roleType != null ? roleType.getDesc() : "未知");
                // 兼容旧前端列：问题/答案
                row.put("prompt", "");
                row.put("answer", content);
                row.put("createTime", AdminHostingConvertHelper.formatDateTime(record.getCreateTime()));
                return row;
            }).collect(Collectors.toList());
            return toPageVo(rows, pageResult.getTotal());
        }
        LambdaQueryWrapper<HostingUserChatRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HostingUserChatRecord::getUserId, userId);
        wrapper.orderByDesc(HostingUserChatRecord::getId);
        IPage<HostingUserChatRecord> pageResult = hostingUserChatRecordService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = pageResult.getRecords().stream().map(record -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", record.getId());
            row.put("chatId", record.getId());
            row.put("userId", record.getUserId());
            String prompt = StringUtils.defaultString(record.getPrompt());
            String answer = StringUtils.defaultString(record.getAnswer());
            String content;
            if (StringUtils.isNotBlank(prompt) && StringUtils.isNotBlank(answer)) {
                content = prompt + "\n" + answer;
            } else {
                content = StringUtils.defaultIfBlank(prompt, answer);
            }
            row.put("content", content);
            row.put("senderRoleText", "用户");
            row.put("prompt", prompt);
            row.put("answer", answer);
            row.put("createTime", AdminHostingConvertHelper.formatDateTime(record.getCreateTime()));
            return row;
        }).collect(Collectors.toList());
        return toPageVo(rows, pageResult.getTotal());
    }

    @Override
    public void deleteChat(Long chatId) {
        if (chatId == null) {
            throw new BizException("chatId不能为空");
        }
        if (hostingUserChatRecordService.removeById(chatId)) {
            return;
        }
        if (!messageRecordService.removeById(chatId)) {
            throw new BizException("记录不存在");
        }
    }

    @Override
    public void saveChat(Long userId, String prompt, String answer) {
        if (userId == null) {
            throw new BizException("userId不能为空");
        }
        if (StringUtils.isBlank(prompt)) {
            throw new BizException("提问内容不能为空");
        }
        HostingUserChatRecord record = new HostingUserChatRecord();
        record.setUserId(userId);
        record.setPrompt(prompt.trim());
        record.setAnswer(StringUtils.defaultString(answer, ""));
        hostingUserChatRecordService.save(record);
    }

    @Override
    public void updateChat(Long chatId, String prompt, String answer) {
        if (chatId == null) {
            throw new BizException("chatId不能为空");
        }
        HostingUserChatRecord record = hostingUserChatRecordService.getById(chatId);
        if (record != null) {
            if (StringUtils.isNotBlank(prompt)) {
                record.setPrompt(prompt.trim());
            }
            if (answer != null) {
                record.setAnswer(answer);
            }
            hostingUserChatRecordService.updateById(record);
            return;
        }
        MessageRecord messageRecord = messageRecordService.getById(chatId);
        if (messageRecord == null) {
            throw new BizException("记录不存在");
        }
        if (StringUtils.isNotBlank(prompt) || answer != null) {
            messageRecord.setContent(StringUtils.defaultIfBlank(answer, prompt));
            messageRecordService.updateById(messageRecord);
        }
    }

        /**
     * 按家长或用户查询关联学员
     */
public AdminCompatPageVo selectStudentByParentOrUserId(Long userId, Long page, Long limit) {
        if (userId == null) {
            throw new BizException("userId不能为空");
        }
        List<Long> studentIds = studentParentRelationService.list(new LambdaQueryWrapper<StudentParentRelation>()
                        .eq(StudentParentRelation::getParentUserId, userId))
                .stream().map(StudentParentRelation::getStudentId).collect(Collectors.toList());
        if (studentIds.isEmpty()) {
            return emptyPage();
        }
        LambdaQueryWrapper<StudentProfile> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(StudentProfile::getId, studentIds);
        wrapper.orderByDesc(StudentProfile::getId);
        IPage<StudentProfile> pageResult = studentProfileService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = pageResult.getRecords().stream().map(student -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", student.getId());
            row.put("studentId", student.getId());
            row.put("studentName", student.getName());
            row.put("avatar", student.getAvatar());
            row.put("height", student.getHeight() == null ? null : student.getHeight() + "cm");
            row.put("weight", student.getWeight() == null ? null : student.getWeight() + "kg");
            row.put("className", resolveClassName(student.getClassId()));
            row.put("custodyClassName", student.getGroupName());
            row.put("custodyClass", student.getGroupName());
            row.put("integral", student.getPoints());
            row.put("points", student.getPoints());
            row.put("studentNo", student.getStudentNo());
            row.put("teacherComment", student.getComment());
            row.put("grade", student.getGrade());
            row.put("sex", student.getSex());
            row.put("birthday", student.getBirthday());
            row.put("status", student.getStatus());
            row.put("createTime", AdminHostingConvertHelper.formatDateTime(student.getCreateTime()));
            return row;
        }).collect(Collectors.toList());
        return toPageVo(rows, pageResult.getTotal());
    }

    private AdminCompatPageVo buildRechargePage(Long page, Long limit, Integer state, String startTime, String endTime,
                                                String userName, String phone, String orderId, Long userId) {
        LambdaQueryWrapper<PaymentOrder> wrapper = new LambdaQueryWrapper<>();
        if (userId != null) {
            wrapper.eq(PaymentOrder::getParentUserId, userId);
        } else if (StringUtils.isNotBlank(userName) || StringUtils.isNotBlank(phone)) {
            LambdaQueryWrapper<ParentProfile> parentWrapper = new LambdaQueryWrapper<>();
            parentWrapper.like(StringUtils.isNotBlank(userName), ParentProfile::getName, userName);
            parentWrapper.like(StringUtils.isNotBlank(phone), ParentProfile::getPhone, phone);
            List<Long> userIds = parentProfileService.list(parentWrapper).stream()
                    .map(ParentProfile::getUserId).collect(Collectors.toList());
            if (userIds.isEmpty()) {
                return emptyPage();
            }
            wrapper.in(PaymentOrder::getParentUserId, userIds);
        }
        if (StringUtils.isNotBlank(orderId)) {
            wrapper.like(PaymentOrder::getPayNo, orderId);
        }
        if (state != null && state >= 0) {
            Integer paymentStatus = mapAdminStateToPaymentStatus(state);
            if (paymentStatus != null) {
                wrapper.eq(PaymentOrder::getStatus, paymentStatus);
            }
        }
        if (StringUtils.isNotBlank(startTime)) {
            wrapper.ge(PaymentOrder::getCreateTime, parseDateTime(startTime, true));
        }
        if (StringUtils.isNotBlank(endTime)) {
            wrapper.le(PaymentOrder::getCreateTime, parseDateTime(endTime, false));
        }
        wrapper.orderByDesc(PaymentOrder::getId);
        IPage<PaymentOrder> pageResult = paymentOrderService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (PaymentOrder order : pageResult.getRecords()) {
            ParentProfile parent = parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                    .eq(ParentProfile::getUserId, order.getParentUserId()).last("limit 1"));
            BillOrder bill = order.getBillId() == null ? null : billOrderService.getById(order.getBillId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", order.getId());
            row.put("payDetailsId", order.getId());
            row.put("userId", order.getParentUserId());
            row.put("userName", parent == null ? "" : parent.getName());
            row.put("phone", parent == null ? "" : parent.getPhone());
            row.put("orderId", order.getPayNo());
            row.put("money", order.getAmount());
            row.put("refundMoney", Objects.equals(bill == null ? null : bill.getStatus(), 5) ? order.getAmount() : BigDecimal.ZERO);
            row.put("state", mapPaymentStateForAdmin(order.getStatus()));
            String channel = StringUtils.defaultString(order.getChannel());
            row.put("classify", isSystemRechargeChannel(channel) ? 6 : 1);
            row.put("type", channel);
            row.put("createTime", AdminHostingConvertHelper.formatDateTime(order.getCreateTime()));
            row.put("payTime", bill == null ? AdminHostingConvertHelper.formatDateTime(order.getUpdateTime())
                    : AdminHostingConvertHelper.formatDateTime(bill.getPayTime()));
            rows.add(row);
        }
        return toPageVo(rows, pageResult.getTotal());
    }

    private AdminCompatPageVo queryComments(Long page, Long limit, String commentUser, String content, Long userId) {
        LambdaQueryWrapper<TeacherComment> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.isNotBlank(commentUser), TeacherComment::getCommentUser, commentUser);
        wrapper.like(StringUtils.isNotBlank(content), TeacherComment::getContent, content);
        if (userId != null) {
            wrapper.eq(TeacherComment::getTeacherId, userId);
        }
        wrapper.orderByDesc(TeacherComment::getId);
        IPage<TeacherComment> pageResult = teacherCommentService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = pageResult.getRecords().stream().map(this::toCommentRow).collect(Collectors.toList());
        return toPageVo(rows, pageResult.getTotal());
    }

    private Map<String, Object> buildUserRow(UserEntity user) {
        AdminUserExtension extension = adminUserExtensionService.getOne(new LambdaQueryWrapper<AdminUserExtension>()
                .eq(AdminUserExtension::getUserId, user.getUserId()).last("limit 1"));
        return buildUserEntityMap(user, extension);
    }

    private Map<String, Object> buildUserEntityMap(UserEntity user, AdminUserExtension extension) {
        HostingUserRole role = hostingUserRoleService.getOne(new LambdaQueryWrapper<HostingUserRole>()
                .eq(HostingUserRole::getUserId, user.getUserId()).last("limit 1"));
        ParentProfile parent = parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                .eq(ParentProfile::getUserId, user.getUserId()).last("limit 1"));
        TeacherProfile teacher = teacherProfileService.getOne(new LambdaQueryWrapper<TeacherProfile>()
                .eq(TeacherProfile::getUserId, user.getUserId()).last("limit 1"));
        Integer resolvedUserType = role == null ? user.getUserType() : role.getRoleType();
        BigDecimal money = resolveWalletAmount(user.getUserId());
        BigDecimal inviteMoney = resolveInviteMoney(user.getUserId());
        AdminVipCard vipCard = extension != null && extension.getVipCardId() != null
                ? adminVipCardService.getById(extension.getVipCardId()) : null;
        VipPlan vipPlan = extension != null && extension.getVipIndex() != null
                ? vipPlanService.getById(extension.getVipIndex().longValue()) : null;
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("userId", user.getUserId());
        row.put("userName", StringUtils.defaultIfBlank(user.getUserName(),
                parent != null ? parent.getName() : teacher != null ? teacher.getName() : ""));
        row.put("phone", StringUtils.defaultIfBlank(user.getPhone(),
                parent != null ? parent.getPhone() : teacher != null ? teacher.getPhone() : ""));
        row.put("avatar", StringUtils.defaultIfBlank(user.getAvatar(),
                parent != null ? parent.getAvatar() : teacher != null ? teacher.getAvatar() : ""));
        row.put("sex", user.getSex());
        row.put("birthday", extension == null || extension.getBirthday() == null
                ? null : extension.getBirthday().toString());
        row.put("integralNum", parent == null || parent.getPoints() == null ? 0 : parent.getPoints());
        row.put("status", AdminHostingConvertHelper.adminStatus(user.getStatus()));
        row.put("createTime", AdminHostingConvertHelper.formatDateTime(user.getCreateTime()));
        row.put("userType", resolvedUserType);
        row.put("userTypeName", resolveUserTypeName(resolvedUserType));
        row.put("invitationCode", user.getInvitationCode());
        row.put("inviterCode", user.getSuperiorInvitationCode());
        row.put("zhiFuBao", extension == null ? null : extension.getZhiFuBao());
        row.put("zhiFuBaoName", extension == null ? null : extension.getZhiFuBaoName());
        row.put("openId", user.getMaOpenId());
        row.put("open_id", user.getMpOpenId());
        row.put("money", money);
        row.put("balance", money);
        row.put("shopMoney", extension == null ? BigDecimal.ZERO : defaultDecimal(extension.getShopMoney()));
        row.put("inviteMoney", inviteMoney);
        row.put("cashDeposit", extension == null ? BigDecimal.ZERO : defaultDecimal(extension.getCashDeposit()));
        row.put("safetyMoney", extension == null ? BigDecimal.ZERO : defaultDecimal(extension.getCashDeposit()));
        row.put("creditScore", extension == null || extension.getCreditScore() == null ? 100 : extension.getCreditScore());
        row.put("createCount", extension == null || extension.getCreateCount() == null ? 0 : extension.getCreateCount());
        row.put("vipIndex", extension == null ? null : extension.getVipIndex());
        row.put("vipName", vipPlan == null ? null : vipPlan.getName());
        row.put("vipCardId", extension == null ? null : extension.getVipCardId());
        row.put("vipCardName", vipCard == null ? null : vipCard.getCardName());
        row.put("isPayUser", extension == null || extension.getIsPayUser() == null ? 0 : extension.getIsPayUser());
        return row;
    }

        /**
     * to Message Row
     */
private Map<String, Object> toMessageRow(AdminUserMessage message) {
        Map<String, Object> row = new LinkedHashMap<>();
        String createAt = AdminHostingConvertHelper.formatDateTime(message.getCreateTime());
        row.put("id", message.getId());
        row.put("userId", message.getUserId());
        row.put("userName", message.getUserName());
        row.put("title", message.getTitle());
        row.put("content", message.getContent());
        row.put("image", message.getImage());
        row.put("state", message.getState());
        row.put("platform", message.getPlatform());
        row.put("status", message.getStatus());
        row.put("auditStatus", message.getAuditStatus());
        row.put("auditRemark", message.getAuditRemark());
        row.put("auditContent", message.getAuditRemark());
        row.put("createTime", createAt);
        row.put("createAt", createAt);
        return row;
    }

        /**
     * to Banner Row
     */
private Map<String, Object> toBannerRow(Banner banner) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", banner.getId());
        row.put("name", banner.getName());
        row.put("imageUrl", banner.getImageUrl());
        row.put("url", banner.getUrl());
        row.put("describes", banner.getDescription());
        row.put("state", banner.getState());
        row.put("sort", banner.getSort());
        row.put("classify", banner.getClassify());
        row.put("createTime", AdminHostingConvertHelper.formatDateTime(banner.getCreateTime()));
        return row;
    }

    private Banner mapToBanner(Map<String, Object> data, Banner banner) {
        if (data.containsKey("id")) {
            banner.setId(toLong(data.get("id")));
        }
        if (data.containsKey("name")) {
            banner.setName(getString(data, "name"));
        }
        if (data.containsKey("imageUrl")) {
            banner.setImageUrl(getString(data, "imageUrl"));
        }
        if (data.containsKey("url")) {
            banner.setUrl(getString(data, "url"));
        }
        if (data.containsKey("describes")) {
            banner.setDescription(getString(data, "describes"));
        } else if (data.containsKey("description")) {
            banner.setDescription(getString(data, "description"));
        }
        if (data.containsKey("state")) {
            banner.setState(toInteger(data.get("state")));
        }
        if (data.containsKey("sort")) {
            banner.setSort(toInteger(data.get("sort")));
        }
        if (data.containsKey("classify")) {
            banner.setClassify(toInteger(data.get("classify")));
        }
        return banner;
    }

        /**
     * to Comment Row
     */
private Map<String, Object> toCommentRow(TeacherComment comment) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", comment.getId());
        row.put("teacherId", comment.getTeacherId());
        row.put("teacherName", comment.getTeacherName());
        row.put("commentUser", comment.getCommentUser());
        row.put("userAvatar", comment.getUserAvatar());
        row.put("content", comment.getContent());
        row.put("rating", comment.getRating());
        row.put("commentTime", AdminHostingConvertHelper.formatDateTime(comment.getCommentTime()));
        row.put("createTime", AdminHostingConvertHelper.formatDateTime(comment.getCreateTime()));
        return row;
    }

    private void syncHostingRole(Long userId, Integer userType) {
        if (userId == null || userType == null) {
            return;
        }
        HostingUserRole role = hostingUserRoleService.getOne(new LambdaQueryWrapper<HostingUserRole>()
                .eq(HostingUserRole::getUserId, userId).last("limit 1"));
        if (role == null) {
            role = new HostingUserRole();
            role.setUserId(userId);
        }
        role.setRoleType(userType);
        role.setStatus(1);
        hostingUserRoleService.saveOrUpdate(role);
    }

    private void syncProfile(UserEntity user, Map<String, Object> data) {
        Integer userType = toInteger(data.get("userType"));
        String phone = StringUtils.defaultIfBlank(getString(data, "phone"), user.getPhone());
        if (Objects.equals(userType, 1)) {
            ParentProfile parent = parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                    .eq(ParentProfile::getUserId, user.getUserId()).last("limit 1"));
            if (parent == null) {
                parent = new ParentProfile();
                parent.setUserId(user.getUserId());
                parent.setName(HostingPhoneHelper.resolveNickname(getString(data, "userName"), phone));
            } else if (data.containsKey("userName")) {
                parent.setName(HostingPhoneHelper.resolveNickname(getString(data, "userName"), phone));
            }
            if (data.containsKey("phone")) {
                parent.setPhone(getString(data, "phone"));
            } else if (StringUtils.isBlank(parent.getPhone())) {
                parent.setPhone(phone);
            }
            if (data.containsKey("avatar")) {
                parent.setAvatar(getString(data, "avatar"));
            }
            parentProfileService.saveOrUpdate(parent);
        } else if (Objects.equals(userType, 2)) {
            TeacherProfile teacher = teacherProfileService.getOne(new LambdaQueryWrapper<TeacherProfile>()
                    .eq(TeacherProfile::getUserId, user.getUserId()).last("limit 1"));
            if (teacher == null) {
                teacher = new TeacherProfile();
                teacher.setUserId(user.getUserId());
                teacher.setName(HostingPhoneHelper.resolveNickname(getString(data, "userName"), phone));
            } else if (data.containsKey("userName")) {
                teacher.setName(HostingPhoneHelper.resolveNickname(getString(data, "userName"), phone));
            }
            if (data.containsKey("phone")) {
                teacher.setPhone(getString(data, "phone"));
            } else if (StringUtils.isBlank(teacher.getPhone())) {
                teacher.setPhone(phone);
            }
            if (data.containsKey("avatar")) {
                teacher.setAvatar(getString(data, "avatar"));
            }
            teacherProfileService.saveOrUpdate(teacher);
        }
    }

    private UserEntity requireUser(Long userId) {
        if (userId == null) {
            throw new BizException("userId不能为空");
        }
        UserEntity user = userService.getById(userId);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        return user;
    }

        /**
     * to Page Vo
     */
private AdminCompatPageVo toPageVo(List<Map<String, Object>> list, long total) {
        AdminCompatPageVo vo = new AdminCompatPageVo();
        vo.setList(list);
        vo.setTotal(total);
        return vo;
    }

    private AdminCompatPageVo emptyPage() {
        return toPageVo(Collections.emptyList(), 0);
    }

    private Object getSummaryValue(List<Object[]> rows, String label) {
        for (Object[] row : rows) {
            if (row.length > 0 && Objects.equals(String.valueOf(row[0]), label) && row.length > 1) {
                return row[1];
            }
        }
        return 0;
    }

    private LocalDateTime[] resolveTimeRange(Integer flag) {
        return resolveTimeRange(flag, null);
    }

    private LocalDateTime[] resolveTimeRange(Integer flag, String time) {
        if (StringUtils.isNotBlank(time)) {
            try {
                String trimmed = time.trim();
                if (Objects.equals(flag, 3) || trimmed.length() == 4) {
                    int year = Integer.parseInt(trimmed.substring(0, 4));
                    LocalDate start = LocalDate.of(year, 1, 1);
                    LocalDate end = LocalDate.of(year, 12, 31);
                    return new LocalDateTime[]{start.atStartOfDay(), end.atTime(LocalTime.MAX)};
                }
                if (Objects.equals(flag, 2) || trimmed.length() == 7) {
                    YearMonth month = YearMonth.parse(trimmed.substring(0, Math.min(7, trimmed.length())));
                    return new LocalDateTime[]{month.atDay(1).atStartOfDay(), month.atEndOfMonth().atTime(LocalTime.MAX)};
                }
                LocalDate day = LocalDate.parse(trimmed.substring(0, Math.min(10, trimmed.length())));
                return new LocalDateTime[]{day.atStartOfDay(), day.atTime(LocalTime.MAX)};
            } catch (Exception ignored) {
                // fallback below
            }
        }
        LocalDateTime start;
        LocalDateTime end;
        if (Objects.equals(flag, 2)) {
            YearMonth month = YearMonth.now();
            start = month.atDay(1).atStartOfDay();
            end = month.atEndOfMonth().atTime(LocalTime.MAX);
        } else if (Objects.equals(flag, 3)) {
            LocalDate now = LocalDate.now();
            start = now.withDayOfYear(1).atStartOfDay();
            end = now.withDayOfYear(now.lengthOfYear()).atTime(LocalTime.MAX);
        } else {
            start = LocalDate.now().atStartOfDay();
            end = LocalDate.now().atTime(LocalTime.MAX);
        }
        return new LocalDateTime[]{start, end};
    }

    private BigDecimal sumAmount(List<BillOrder> orders) {
        return orders.stream()
                .map(BillOrder::getActualAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Map<String, BigDecimal> splitByChannel(List<BillOrder> orders, BigDecimal total) {
        Map<String, BigDecimal> result = new LinkedHashMap<>();
        List<BillOrder> onlineOrders = orders.stream()
                .filter(order -> !isOfflineOrSystemChannel(order.getPayChannel()))
                .collect(Collectors.toList());
        result.put("weiXinXCXMoney", sumByChannelKeyword(onlineOrders, "xcx", "mini"));
        result.put("weiXinAppMoney", sumByChannelKeyword(onlineOrders, "wx_app", "wechat_app"));
        result.put("weiXinGZHMoney", sumByChannelKeyword(onlineOrders, "gzh", "mp"));
        result.put("zhiFuBaoAppMoney", sumByChannelKeyword(onlineOrders, "alipay_app", "ali_app"));
        result.put("zhiFuBaoH5Money", sumByChannelKeyword(onlineOrders, "alipay_h5", "ali_h5"));
        BigDecimal assigned = result.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        // 系统充值 / 线下收款 / 未匹配线上渠道
        result.put("xiTongMoney", total.subtract(assigned).max(BigDecimal.ZERO));
        return result;
    }

    private boolean isOfflineOrSystemChannel(String channel) {
        String value = StringUtils.defaultString(channel).toLowerCase();
        return value.contains("系统充值")
                || value.contains("系统")
                || value.contains("线下")
                || value.contains("现金")
                || value.contains("offline")
                || value.contains("system");
    }

    private boolean isSystemRechargeChannel(String channel) {
        String value = StringUtils.defaultString(channel).toLowerCase();
        return value.contains("系统充值") || value.contains("system");
    }

    /** 管理端前端约定：0待支付 1支付成功 2支付失败 */
    private Integer mapPaymentStateForAdmin(Integer status) {
        if (status == null) {
            return 0;
        }
        if (Objects.equals(status, PaymentStatus.SUCCESS.getCode()) || Objects.equals(status, 1)) {
            return 1;
        }
        if (Objects.equals(status, PaymentStatus.FAILED.getCode())
                || Objects.equals(status, PaymentStatus.CANCELLED.getCode())
                || Objects.equals(status, PaymentStatus.REFUNDED.getCode())) {
            return 2;
        }
        return 0;
    }

    private Integer mapAdminStateToPaymentStatus(Integer state) {
        if (state == null || state < 0) {
            return null;
        }
        if (Objects.equals(state, 1)) {
            return PaymentStatus.SUCCESS.getCode();
        }
        if (Objects.equals(state, 2)) {
            return PaymentStatus.FAILED.getCode();
        }
        return PaymentStatus.PENDING.getCode();
    }

    private BigDecimal sumByChannelKeyword(List<BillOrder> orders, String... keywords) {
        return orders.stream()
                .filter(order -> {
                    String channel = StringUtils.defaultString(order.getPayChannel()).toLowerCase();
                    for (String keyword : keywords) {
                        if (channel.contains(keyword)) {
                            return true;
                        }
                    }
                    return false;
                })
                .map(BillOrder::getActualAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private String resolveUserTypeName(Integer userType) {
        if (userType == null) {
            return "未知";
        }
        switch (userType) {
            case 1:
                return "家长";
            case 2:
                return "教师";
            case 3:
                return "学员";
            default:
                return "普通用户";
        }
    }

        /**
     * to Long
     */
private Long toLong(Object value) {
        if (value == null || StringUtils.isBlank(String.valueOf(value))) {
            return null;
        }
        return Long.valueOf(String.valueOf(value));
    }

        /**
     * to Integer
     */
private Integer toInteger(Object value) {
        if (value == null || StringUtils.isBlank(String.valueOf(value))) {
            return null;
        }
        return Integer.valueOf(String.valueOf(value));
    }

    private String getString(Map<String, Object> data, String key) {
        Object value = data.get(key);
        return value == null ? null : String.valueOf(value);
    }

    private String resolveClassName(Long classId) {
        if (classId == null) {
            return null;
        }
        OrgClass orgClass = orgClassService.getById(classId);
        return orgClass == null ? null : orgClass.getName();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addCannotMoney(Long userId, BigDecimal money, Integer type, Integer isVip) {
        if (userId == null || money == null || type == null) {
            throw new BizException("参数不完整");
        }
        if (money.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("金额必须大于0");
        }
        requireUser(userId);
        ensureUserWallet(userId);
        if (Objects.equals(type, 2)) {
            BigDecimal balance = resolveWalletAmount(userId);
            if (balance.compareTo(money) < 0) {
                throw new BizException("余额不足，无法扣减");
            }
            userWalletService.decr(userId, money);
            saveWalletTransaction(userId, money, 2, "管理员扣减余额", "管理员扣减余额");
        } else {
            userWalletService.incr(userId, money);
            saveWalletTransaction(userId, money, 1, "系统充值", "管理员系统充值");
            saveSystemRechargeBill(userId, money);
            if (Objects.equals(isVip, 1)) {
                UserEntity user = requireUser(userId);
                user.setIsVip(1);
                userService.updateById(user);
            }
        }
    }

    private void ensureUserWallet(Long userId) {
        UserWallet wallet = userWalletService.getOne(new LambdaQueryWrapper<UserWallet>()
                .eq(UserWallet::getUserId, userId).last("limit 1"));
        if (wallet != null) {
            return;
        }
        wallet = new UserWallet();
        wallet.setUserId(userId);
        wallet.setAmount(BigDecimal.ZERO);
        userWalletService.save(wallet);
    }

    private void saveSystemRechargeBill(Long userId, BigDecimal money) {
        LocalDateTime now = LocalDateTime.now();
        BillOrder bill = new BillOrder();
        bill.setBillNo("SR" + GenUtil.genOrderNo());
        bill.setParentUserId(userId);
        bill.setFeeType("系统充值");
        bill.setTitle("系统充值");
        bill.setAmount(money);
        bill.setDiscountAmount(BigDecimal.ZERO);
        bill.setActualAmount(money);
        bill.setStatus(3);
        bill.setPayTime(now);
        bill.setPayChannel("系统充值");
        billOrderService.save(bill);

        PaymentOrder payment = new PaymentOrder();
        payment.setPayNo("SP" + GenUtil.genOrderNo());
        payment.setBillId(bill.getId());
        payment.setParentUserId(userId);
        payment.setAmount(money);
        payment.setChannel("系统充值");
        payment.setStatus(PaymentStatus.SUCCESS.getCode());
        paymentOrderService.save(payment);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateInviteMoney(Long userId, BigDecimal money, Integer type) {
        if (userId == null || money == null || type == null) {
            throw new BizException("参数不完整");
        }
        if (money.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("金额必须大于0");
        }
        requireUser(userId);
        ReferralUserCommission commission = referralUserCommissionService.getOne(new LambdaQueryWrapper<ReferralUserCommission>()
                .eq(ReferralUserCommission::getUserId, userId).last("limit 1"));
        if (commission == null) {
            commission = new ReferralUserCommission();
            commission.setUserId(userId);
            commission.setCommission(BigDecimal.ZERO);
        }
        BigDecimal current = defaultDecimal(commission.getCommission());
        if (Objects.equals(type, 2)) {
            if (current.compareTo(money) < 0) {
                throw new BizException("分销收益不足，无法扣减");
            }
            commission.setCommission(current.subtract(money));
        } else {
            commission.setCommission(current.add(money));
        }
        referralUserCommissionService.saveOrUpdate(commission);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSafetyMoney(Long userId, BigDecimal money, Integer type) {
        if (userId == null || money == null || type == null) {
            throw new BizException("参数不完整");
        }
        if (money.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("金额必须大于0");
        }
        requireUser(userId);
        AdminUserExtension extension = requireUserExtension(userId);
        BigDecimal current = defaultDecimal(extension.getCashDeposit());
        if (Objects.equals(type, 2)) {
            if (current.compareTo(money) < 0) {
                throw new BizException("保证金不足，无法扣减");
            }
            extension.setCashDeposit(current.subtract(money));
            saveWalletTransaction(userId, money, 2, "管理员扣减保证金", "管理员扣减保证金");
        } else {
            extension.setCashDeposit(current.add(money));
            saveWalletTransaction(userId, money, 1, "管理员增加保证金", "管理员增加保证金");
        }
        adminUserExtensionService.updateById(extension);
    }

    @Override
    public AdminCompatPageVo selectVipList(Long page, Long limit, String vipName, Integer isEnable) {
        LambdaQueryWrapper<VipPlan> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.isNotBlank(vipName), VipPlan::getName, vipName);
        wrapper.orderByAsc(VipPlan::getSort).orderByAsc(VipPlan::getId);
        IPage<VipPlan> pageResult = vipPlanService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = pageResult.getRecords().stream().map(plan -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("vipIndex", plan.getId());
            row.put("vipId", plan.getId());
            row.put("vipName", plan.getName());
            row.put("name", plan.getName());
            row.put("amount", plan.getAmount());
            return row;
        }).collect(Collectors.toList());
        return toPageVo(rows, pageResult.getTotal());
    }

    @Override
    public AdminCompatPageVo selectVipCardList(Long page, Long limit) {
        LambdaQueryWrapper<AdminVipCard> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AdminVipCard::getStatus, 1);
        wrapper.orderByAsc(AdminVipCard::getId);
        IPage<AdminVipCard> pageResult = adminVipCardService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = pageResult.getRecords().stream().map(card -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("vipCardId", card.getId());
            row.put("id", card.getId());
            row.put("cardName", card.getCardName());
            row.put("vipCardName", card.getCardName());
            row.put("days", card.getDays());
            return row;
        }).collect(Collectors.toList());
        return toPageVo(rows, pageResult.getTotal());
    }

    @Override
    public void setUserVipCard(Long userId, Long vipCardId) {
        requireUser(userId);
        AdminUserExtension extension = requireUserExtension(userId);
        extension.setVipCardId(vipCardId);
        adminUserExtensionService.updateById(extension);
    }

    @Override
    public AdminCompatPageVo selectTearoomList(Long page, Long limit, String tearoomName) {
        LambdaQueryWrapper<OrgInstitution> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.isNotBlank(tearoomName), OrgInstitution::getName, tearoomName);
        wrapper.orderByDesc(OrgInstitution::getId);
        IPage<OrgInstitution> pageResult = orgInstitutionService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = pageResult.getRecords().stream().map(org -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("tearoomId", org.getId());
            row.put("id", org.getId());
            row.put("tearoomName", org.getName());
            row.put("name", org.getName());
            row.put("address", org.getAddress());
            return row;
        }).collect(Collectors.toList());
        return toPageVo(rows, pageResult.getTotal());
    }

    @Override
    public Map<String, Object> selectUserVipDetailsByUserId(Long userId) {
        if (userId == null) {
            throw new BizException("userId不能为空");
        }
        List<UserVipDetail> details = userVipDetailService.list(new LambdaQueryWrapper<UserVipDetail>()
                .eq(UserVipDetail::getUserId, userId)
                .orderByDesc(UserVipDetail::getId));
        BigDecimal sumMoney = details.stream()
                .map(UserVipDetail::getMoney)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal money = details.isEmpty() ? BigDecimal.ZERO : defaultDecimal(details.get(0).getMoney());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("money", money);
        result.put("sumMoney", sumMoney);
        return result;
    }

    @Override
    public AdminCompatPageVo selectUserVipDetailsList(Long userId, Long page, Long limit) {
        if (userId == null) {
            throw new BizException("userId不能为空");
        }
        LambdaQueryWrapper<UserVipDetail> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserVipDetail::getUserId, userId);
        wrapper.orderByDesc(UserVipDetail::getId);
        IPage<UserVipDetail> pageResult = userVipDetailService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = pageResult.getRecords().stream().map(item -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("userVipDetailsId", item.getId());
            row.put("id", item.getId());
            row.put("userId", item.getUserId());
            row.put("classify", item.getClassify());
            row.put("money", item.getMoney());
            row.put("ordersNo", item.getOrdersNo());
            row.put("remark", item.getRemark());
            row.put("createTime", AdminHostingConvertHelper.formatDateTime(item.getCreateTime()));
            return row;
        }).collect(Collectors.toList());
        return toPageVo(rows, pageResult.getTotal());
    }

    @Override
    public void insertUserVipDetails(Map<String, Object> data) {
        Long userId = toLong(data.get("userId"));
        if (userId == null) {
            throw new BizException("userId不能为空");
        }
        requireUser(userId);
        UserVipDetail detail = new UserVipDetail();
        detail.setUserId(userId);
        detail.setClassify(toInteger(data.get("classify")) == null ? 1 : toInteger(data.get("classify")));
        detail.setMoney(toBigDecimal(data.get("money")));
        detail.setOrdersNo(getString(data, "ordersNo"));
        detail.setRemark(getString(data, "remark"));
        userVipDetailService.save(detail);
    }

    @Override
    public void deleteUserVipDetails(Long userVipDetailsId) {
        if (userVipDetailsId == null) {
            throw new BizException("userVipDetailsId不能为空");
        }
        userVipDetailService.removeById(userVipDetailsId);
    }

    @Override
    public void updateUserCredit(Long userId, Integer score, Integer type, String remark) {
        if (userId == null || score == null || type == null) {
            throw new BizException("参数不完整");
        }
        AdminUserExtension extension = requireUserExtension(userId);
        int current = extension.getCreditScore() == null ? 100 : extension.getCreditScore();
        int delta = Objects.equals(type, 2) ? -score : score;
        extension.setCreditScore(Math.max(0, current + delta));
        adminUserExtensionService.updateById(extension);
    }

    @Override
    public void giveUserCreateCount(Long userId, Integer num, Integer type) {
        if (userId == null || num == null || type == null) {
            throw new BizException("参数不完整");
        }
        AdminUserExtension extension = requireUserExtension(userId);
        int current = extension.getCreateCount() == null ? 0 : extension.getCreateCount();
        int delta = Objects.equals(type, 2) ? -num : num;
        if (Objects.equals(type, 2) && current < num) {
            throw new BizException("创作次数不足，无法扣减");
        }
        extension.setCreateCount(Math.max(0, current + delta));
        adminUserExtensionService.updateById(extension);
    }

    @Override
    public AdminCompatPageVo selectMessageByUserId(Long userId, Long page, Long limit, Integer state) {
        if (Objects.equals(state, HostingConstant.ADMIN_MSG_STATE_FEEDBACK)
                || Objects.equals(state, HostingConstant.ADMIN_MSG_STATE_COMPLAINT)) {
            return pageFeedbackMessages(page, limit, state, null, null, userId);
        }
        if (Objects.equals(state, HostingConstant.ADMIN_MSG_STATE_USER_MSG) || state == null) {
            // 用户详情默认展示站内业务通知（排除聊天）；state=null 时合并反馈/投诉代价高，仍以通知为主
            if (Objects.equals(state, HostingConstant.ADMIN_MSG_STATE_USER_MSG)) {
                return pageUserNotifications(page, limit, null, userId);
            }
        }
        LambdaQueryWrapper<AdminUserMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(userId != null, AdminUserMessage::getUserId, userId);
        wrapper.eq(state != null, AdminUserMessage::getState, state);
        wrapper.orderByDesc(AdminUserMessage::getId);
        IPage<AdminUserMessage> pageResult = adminUserMessageService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = pageResult.getRecords().stream().map(this::toMessageRow).collect(Collectors.toList());
        return toPageVo(rows, pageResult.getTotal());
    }

    @Override
    public void updateUserIsPayUser(Long userId, Integer isPayUser) {
        if (userId == null || isPayUser == null) {
            throw new BizException("参数不完整");
        }
        requireUser(userId);
        AdminUserExtension extension = requireUserExtension(userId);
        extension.setIsPayUser(isPayUser);
        adminUserExtensionService.updateById(extension);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUserVipIndexByMoney(BigDecimal money) {
        BigDecimal threshold = money == null ? BigDecimal.ZERO : money;
        List<VipPlan> plans = vipPlanService.list(new LambdaQueryWrapper<VipPlan>()
                .orderByDesc(VipPlan::getAmount)
                .orderByDesc(VipPlan::getId));
        if (plans.isEmpty()) {
            throw new BizException("未配置会员等级");
        }
        List<PaymentOrder> paidOrders = paymentOrderService.list(new LambdaQueryWrapper<PaymentOrder>()
                .eq(PaymentOrder::getStatus, PaymentStatus.SUCCESS.getCode()));
        Map<Long, BigDecimal> paidAmountMap = paidOrders.stream()
                .filter(order -> order.getParentUserId() != null && order.getAmount() != null)
                .collect(Collectors.groupingBy(PaymentOrder::getParentUserId,
                        Collectors.reducing(BigDecimal.ZERO, PaymentOrder::getAmount, BigDecimal::add)));
        for (Map.Entry<Long, BigDecimal> entry : paidAmountMap.entrySet()) {
            if (entry.getValue().compareTo(threshold) < 0) {
                continue;
            }
            VipPlan matched = matchVipPlan(plans, entry.getValue());
            if (matched == null) {
                continue;
            }
            AdminUserExtension extension = requireUserExtension(entry.getKey());
            extension.setVipIndex(matched.getId().intValue());
            adminUserExtensionService.updateById(extension);
        }
    }

    private VipPlan matchVipPlan(List<VipPlan> plans, BigDecimal totalPaid) {
        for (VipPlan plan : plans) {
            BigDecimal amount = plan.getAmount() == null ? BigDecimal.ZERO : plan.getAmount();
            if (totalPaid.compareTo(amount) >= 0) {
                return plan;
            }
        }
        return null;
    }

    private AdminUserExtension requireUserExtension(Long userId) {
        AdminUserExtension extension = adminUserExtensionService.getOne(new LambdaQueryWrapper<AdminUserExtension>()
                .eq(AdminUserExtension::getUserId, userId).last("limit 1"));
        if (extension == null) {
            extension = new AdminUserExtension();
            extension.setUserId(userId);
            extension.setShopMoney(BigDecimal.ZERO);
            extension.setCashDeposit(BigDecimal.ZERO);
            extension.setCreditScore(100);
            extension.setCreateCount(0);
            extension.setIsPayUser(0);
            adminUserExtensionService.save(extension);
        }
        return extension;
    }

    private Map<String, Object> buildCertificationMap(Long userId) {
        UserCertification certification = userCertificationService.getOne(new LambdaQueryWrapper<UserCertification>()
                .eq(UserCertification::getUserId, userId).last("limit 1"));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", certification == null ? 0 : certification.getStatus());
        return result;
    }

    private BigDecimal resolveWalletAmount(Long userId) {
        UserWallet wallet = userWalletService.getOne(new LambdaQueryWrapper<UserWallet>()
                .eq(UserWallet::getUserId, userId).last("limit 1"));
        return wallet == null || wallet.getAmount() == null ? BigDecimal.ZERO : wallet.getAmount();
    }

    private BigDecimal resolveInviteMoney(Long userId) {
        ReferralUserCommission commission = referralUserCommissionService.getOne(new LambdaQueryWrapper<ReferralUserCommission>()
                .eq(ReferralUserCommission::getUserId, userId).last("limit 1"));
        return commission == null || commission.getCommission() == null ? BigDecimal.ZERO : commission.getCommission();
    }

    private int countInvitedUsers(String invitationCode) {
        if (StringUtils.isBlank(invitationCode)) {
            return 0;
        }
        return (int) userService.count(new LambdaQueryWrapper<UserEntity>()
                .eq(UserEntity::getSuperiorInvitationCode, invitationCode));
    }

    private BigDecimal sumUserMonthPay(Long userId, LocalDateTime start, LocalDateTime end) {
        List<BillOrder> orders = billOrderService.list(new LambdaQueryWrapper<BillOrder>()
                .eq(BillOrder::getParentUserId, userId)
                .eq(BillOrder::getStatus, 3)
                .ge(BillOrder::getPayTime, start)
                .le(BillOrder::getPayTime, end));
        return sumAmount(orders);
    }

    private BigDecimal sumUserMonthWithdraw(Long userId, LocalDateTime start, LocalDateTime end) {
        List<WithdrawRecord> records = withdrawRecordService.list(new LambdaQueryWrapper<WithdrawRecord>()
                .eq(WithdrawRecord::getUserId, userId)
                .eq(WithdrawRecord::getStatus, 2)
                .ge(WithdrawRecord::getCreateTime, start)
                .le(WithdrawRecord::getCreateTime, end));
        return records.stream()
                .map(WithdrawRecord::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void saveWalletTransaction(Long userId, BigDecimal money, int direction, String title, String content) {
        UserWalletTransaction transaction = new UserWalletTransaction();
        transaction.setUserId(userId);
        transaction.setAmount(money);
        transaction.setTransactionType(5);
        transaction.setStatus(2);
        transaction.setDirection(direction);
        transaction.setTitle(title);
        transaction.setDescription(content);
        userWalletTransactionService.save(transaction);
    }

    private void validateInviterCode(UserEntity user, String inviterCode) {
        if (StringUtils.isBlank(inviterCode)) {
            return;
        }
        if (Objects.equals(inviterCode, user.getInvitationCode())) {
            throw new BizException("邀请人邀请码不能为自己");
        }
        UserEntity inviter = userService.getOne(new LambdaQueryWrapper<UserEntity>()
                .eq(UserEntity::getInvitationCode, inviterCode).last("limit 1"));
        if (inviter == null) {
            throw new BizException("邀请人邀请码无效");
        }
        if (Objects.equals(inviter.getSuperiorInvitationCode(), user.getInvitationCode())) {
            throw new BizException("邀请关系不能形成循环");
        }
    }

    private LocalDate parseBirthday(Object value) {
        if (value == null || StringUtils.isBlank(String.valueOf(value))) {
            return null;
        }
        try {
            return LocalDate.parse(String.valueOf(value));
        } catch (DateTimeParseException ex) {
            throw new BizException("生日格式不正确");
        }
    }

    private BigDecimal defaultDecimal(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null || StringUtils.isBlank(String.valueOf(value))) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(String.valueOf(value));
    }

    private LocalDateTime parseDateTime(String value, boolean startOfDay) {
        if (StringUtils.isBlank(value)) {
            return null;
        }
        if (value.length() <= 10) {
            LocalDate date = LocalDate.parse(value);
            return startOfDay ? date.atStartOfDay() : date.atTime(LocalTime.MAX);
        }
        return LocalDateTime.parse(value, DATE_TIME);
    }
}
