package com.sqx.app.hosting.admin.compat.service;

import com.sqx.app.hosting.admin.compat.domain.vo.AdminCompatPageVo;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 管理端遗留接口兼容服务。
 * <p>
 * 为老版管理后台（user/cash/message/dashboard 等路径）提供统一业务入口，
 * 内部映射到托管域实体与统计服务。
 */
public interface AdminHostingCompatService {

    /** 分页查询用户列表 */
    AdminCompatPageVo selectUserList(Long page, Long limit, String userName, String phone, Long userId, Integer userType);

    /** 切换用户启用/禁用状态 */
    void updateUserStatusByUserId(Long userId);

    /** 删除用户（可选关联消息 ID） */
    void deleteUserByUserId(Long userId, Long messageId);

    /** 更新用户资料 */
    void updateUserByUserId(Map<String, Object> data);

    /** 新增用户 */
    void insertUser(Map<String, Object> data);

    /** 按邀请码查询用户 */
    Map<String, Object> selectUserByInvitationCode(String invitationCode);

    /** 查询用户档案详情（含钱包、角色等扩展信息） */
    Map<String, Object> getUserArchiveDetail(Long userId);

    /** 充值/支付汇总统计 */
    Map<String, Object> payMoney(String time, Integer flag);

    /** 分页查询全站充值记录 */
    AdminCompatPageVo selectUserRecharge(Long page, Long limit, Integer state, String startTime, String endTime,
                                         String userName, String phone, String orderId);

    /** 按用户分页查询充值记录 */
    AdminCompatPageVo selectUserRechargeByUserId(Long userId, Long page, Long limit, String startTime, String endTime);

    /** 充值退款 */
    void refundMoney(Long payDetailsId, BigDecimal refundMoney);

    /** 发送系统消息（财务中心等场景） */
    Map<String, Object> sendMsg();

    /** 按类型分页查询用户消息/反馈/注销申请 */
    AdminCompatPageVo selectMessageByType(Long page, Long limit, Integer state, String platform, Integer status);

    /** 审核用户消息或注销申请；反馈/投诉需传 state=2/3 */
    void auditMessage(Long messageId, Integer status, String auditContent);

    /** 审核消息（指定 state，避免与反馈/投诉/注销 ID 冲突） */
    void auditMessage(Long messageId, Integer status, String auditContent, Integer state);

    /** 分页查询 Banner */
    AdminCompatPageVo selectBannerPage(Long page, Long limit, Integer state, Integer classify);

    /** 新增 Banner */
    void insertBanner(Map<String, Object> data);

    /** 更新 Banner */
    void updateBannerById(Map<String, Object> data);

    /** 批量删除 Banner */
    void deleteBannerById(String ids);

    /** 切换 Banner 上下架状态 */
    void updateBannerStateById(Long id);

    /** 分页查询评论（管理端列表） */
    AdminCompatPageVo selectCommentPage(Long page, Long limit, String commentUser, String content);

    /** 按用户分页查询评论（用户详情 Tab） */
    AdminCompatPageVo selectCommentList(Long page, Long limit, String commentUser, String content, Long userId);

    /** 评论详情 */
    Map<String, Object> commentInfo(Long id);

    /** 删除评论 */
    void deleteComment(Long id);

    /** 工作台概览汇总 */
    Map<String, Object> dashboardSummary();

    /** 用户分析图表数据 */
    Map<String, Object> dashboardUserAnalysis(Integer flag, String date);

    /** 学校维度分析数据 */
    List<Map<String, Object>> dashboardSchoolAnalysis(Integer flag, String date);

    /** 支付分析图表数据 */
    Map<String, Object> dashboardPaymentAnalysis(Integer flag, String date);

    /** 订单增长趋势 */
    Map<String, Object> dashboardOrderGrowth();

    /** 用户增长趋势 */
    Map<String, Object> dashboardUserGrowth();

    /** 运营概览 KPI */
    Map<String, Object> dashboardOperationOverview(Long campusId);

    /** 经营数据总览 */
    Map<String, Object> dashboardBusinessOverview(Long campusId);

    /** 趋势概览 */
    Map<String, Object> dashboardTrendOverview(String startDate, String endDate);

    /** 账单状态分布 */
    List<Map<String, Object>> dashboardBillStatusDistribution();

    /** 用户钱包明细分页 */
    AdminCompatPageVo balanceDetailed(Long userId, Long page, Long limit);

    /** 用户积分明细分页 */
    AdminCompatPageVo integralDetails(Long userId, Long page, Long limit);

    /** 查询用户当前积分 */
    Map<String, Object> selectIntegralByUserId(Long userId);

    /** 调整用户积分（增加/扣减） */
    void updateUserIntegral(Long userId, Integer num, Integer type);

    /** 用户订单分页 */
    AdminCompatPageVo selectOrdersList(Long userId, Long page, Long limit);

    /** 用户 AI 问答/聊天记录分页 */
    AdminCompatPageVo getChatList(Long userId, Long page, Long limit);

    /** 删除聊天记录 */
    void deleteChat(Long chatId);

    /** 新增聊天记录 */
    void saveChat(Long userId, String prompt, String answer);

    /** 修改聊天记录 */
    void updateChat(Long chatId, String prompt, String answer);

    /** 按家长或用户 ID 查询关联学员 */
    AdminCompatPageVo selectStudentByParentOrUserId(Long userId, Long page, Long limit);

    /** 调整用户余额 */
    void addCannotMoney(Long userId, BigDecimal money, Integer type, Integer isVip);

    /** 调整分销收益 */
    void updateInviteMoney(Long userId, BigDecimal money, Integer type);

    /** 调整保证金 */
    void updateSafetyMoney(Long userId, BigDecimal money, Integer type);

    /** 会员等级选项列表 */
    AdminCompatPageVo selectVipList(Long page, Long limit, String vipName, Integer isEnable);

    /** 周期卡选项列表 */
    AdminCompatPageVo selectVipCardList(Long page, Long limit);

    /** 设置用户周期卡 */
    void setUserVipCard(Long userId, Long vipCardId);

    /** 场馆/机构选项列表 */
    AdminCompatPageVo selectTearoomList(Long page, Long limit, String tearoomName);

    /** 用户会员值汇总 */
    Map<String, Object> selectUserVipDetailsByUserId(Long userId);

    /** 用户会员值明细分页 */
    AdminCompatPageVo selectUserVipDetailsList(Long userId, Long page, Long limit);

    /** 新增用户会员值 */
    void insertUserVipDetails(Map<String, Object> data);

    /** 删除用户会员值 */
    void deleteUserVipDetails(Long userVipDetailsId);

    /** 调整用户信用分 */
    void updateUserCredit(Long userId, Integer score, Integer type, String remark);

    /** 调整用户创作次数 */
    void giveUserCreateCount(Long userId, Integer num, Integer type);

    /** 按用户查询消息 */
    AdminCompatPageVo selectMessageByUserId(Long userId, Long page, Long limit, Integer state);

    /** 修改首充卡用户标记 */
    void updateUserIsPayUser(Long userId, Integer isPayUser);

    /** 按累计充值金额批量刷新会员等级 */
    void updateUserVipIndexByMoney(BigDecimal money);
}
