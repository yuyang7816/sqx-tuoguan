package com.sqx.app.hosting.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.app.base.user.db.service.IUserService;
import com.sqx.app.hosting.admin.service.AdminHostingDashboardService;
import com.sqx.app.hosting.common.service.HostingClassScheduleService;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.enums.*;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;



/**
 * 管理端托管工作台统计服务实现。
 */
@Service
public class AdminHostingDashboardServiceImpl implements AdminHostingDashboardService {

    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    @Resource
    private IUserService userService;
    @Resource
    private IParentProfileService parentProfileService;
    @Resource
    private ITeacherProfileService teacherProfileService;
    @Resource
    private IStudentProfileService studentProfileService;
    @Resource
    private IBillOrderService billOrderService;
    @Resource
    private IOrgInstitutionService orgInstitutionService;
    @Resource
    private IAttendanceRecordService attendanceRecordService;
    @Resource
    private ILeaveRequestService leaveRequestService;
    @Resource
    private IPickupRequestService pickupRequestService;
    @Resource
    private IStudentContractService studentContractService;
    @Resource
    private IHomeworkTaskService homeworkTaskService;
    @Resource
    private IHomeworkSubmissionService homeworkSubmissionService;
    @Resource
    private IWrongQuestionStudentService wrongQuestionStudentService;
    @Resource
    private IStudentClassRelationService studentClassRelationService;
    @Resource
    private HostingClassScheduleService hostingClassScheduleService;

        /**
     * summary
     */
public List<Object[]> summary() {
        long totalUsers = userService.count();
        long todayUsers = countUsersBetween(todayStart(), todayEnd());
        long monthUsers = countUsersBetween(monthStart(LocalDate.now()), monthEnd(LocalDate.now()));
        long yearUsers = countUsersBetween(yearStart(LocalDate.now()), yearEnd(LocalDate.now()));

        BigDecimal totalPay = sumPaidAmount(null, null);
        BigDecimal todayPay = sumPaidAmount(todayStart(), todayEnd());
        BigDecimal monthPay = sumPaidAmount(monthStart(LocalDate.now()), monthEnd(LocalDate.now()));
        BigDecimal yearPay = sumPaidAmount(yearStart(LocalDate.now()), yearEnd(LocalDate.now()));

        return Arrays.asList(
                new Object[]{"总用户数", totalUsers, "人"},
                new Object[]{"今日新增", todayUsers, "人"},
                new Object[]{"本月新增", monthUsers, "人"},
                new Object[]{"本年新增", yearUsers, "人"},
                new Object[]{"总支付", totalPay, "元"},
                new Object[]{"今日支付", todayPay, "元"},
                new Object[]{"本月支付", monthPay, "元"},
                new Object[]{"本年支付", yearPay, "元"}
        );
    }

        /**
     * user Analysis
     */
public List<Object[]> userAnalysis(Integer flag, String date) {
        LocalDateTime start = resolveStart(flag, date);
        LocalDateTime end = resolveEnd(flag, date);
        long phoneUsers = userService.count(new LambdaQueryWrapper<com.sqx.app.base.user.domain.entity.UserEntity>()
                .isNotNull(com.sqx.app.base.user.domain.entity.UserEntity::getPhone));
        long teachers = teacherProfileService.count();
        long students = studentProfileService.count();
        long parents = parentProfileService.count();
        long total = phoneUsers;
        return Arrays.asList(
                new Object[]{"总用户统计", total, "人"},
                new Object[]{"手机号用户", phoneUsers, "人"},
                new Object[]{"教师用户", teachers, "人"},
                new Object[]{"学员用户", students, "人"},
                new Object[]{"家长用户", parents, "人"}
        );
    }

        /**
     * school Analysis
     */
public List<Map<String, Object>> schoolAnalysis(Integer flag, String date) {
        LocalDateTime start = resolveStart(flag, date);
        LocalDateTime end = resolveEnd(flag, date);
        List<OrgInstitution> schools = orgInstitutionService.list();
        return schools.stream().map(school -> {
            BigDecimal revenue = billOrderService.list(new LambdaQueryWrapper<BillOrder>()
                            .eq(BillOrder::getInstitutionId, school.getId())
                            .eq(BillOrder::getStatus, 3)
                            .ge(BillOrder::getPayTime, start)
                            .le(BillOrder::getPayTime, end))
                    .stream()
                    .map(BillOrder::getActualAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", school.getId());
            row.put("schoolName", school.getName());
            row.put("address", school.getAddress());
            row.put("revenue", revenue);
            return row;
        }).collect(Collectors.toList());
    }

        /**
     * payment Analysis — 按 BillOrder.payChannel 真实聚合
     */
public List<Object[]> paymentAnalysis(Integer flag, String date) {
        LocalDateTime start = resolveStart(flag, date);
        LocalDateTime end = resolveEnd(flag, date);
        List<BillOrder> orders = billOrderService.list(new LambdaQueryWrapper<BillOrder>()
                .eq(BillOrder::getStatus, BillStatus.PAID.getCode())
                .ge(BillOrder::getPayTime, start)
                .le(BillOrder::getPayTime, end));
        BigDecimal total = sumAmount(orders);
        Map<String, BigDecimal> channelAmounts = splitByChannel(orders, total);
        BigDecimal refund = billOrderService.list(new LambdaQueryWrapper<BillOrder>()
                        .eq(BillOrder::getStatus, BillStatus.REFUNDED.getCode())
                        .ge(BillOrder::getUpdateTime, start)
                        .le(BillOrder::getUpdateTime, end))
                .stream().map(BillOrder::getActualAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        return Arrays.asList(
                new Object[]{"支付总金额", total, "元"},
                new Object[]{"微信小程序支付金额", channelAmounts.get("weiXinXCXMoney"), "元"},
                new Object[]{"微信APP支付金额", channelAmounts.get("weiXinAppMoney"), "元"},
                new Object[]{"微信公众号支付金额", channelAmounts.get("weiXinGZHMoney"), "元"},
                new Object[]{"支付宝APP支付金额", channelAmounts.get("zhiFuBaoAppMoney"), "元"},
                new Object[]{"支付H5支付金额", channelAmounts.get("zhiFuBaoH5Money"), "元"},
                new Object[]{"系统支付金额", channelAmounts.get("xiTongMoney"), "元"},
                new Object[]{"退款金额", refund, "元"}
        );
    }

    @Override
    public Map<String, Object> operationOverview(Long campusId) {
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();
        Set<Long> studentIds = resolveActiveStudentIds(campusId);
        long enrolledCount = studentIds.size();

        long checkedIn = 0;
        long absent = 0;
        long onLeave = 0;
        if (!studentIds.isEmpty()) {
            List<AttendanceRecord> attendanceList = attendanceRecordService.list(new LambdaQueryWrapper<AttendanceRecord>()
                    .in(AttendanceRecord::getStudentId, studentIds)
                    .eq(AttendanceRecord::getAttendanceDate, today));
            Map<Long, AttendanceRecord> attendanceMap = new HashMap<>();
            for (AttendanceRecord record : attendanceList) {
                attendanceMap.putIfAbsent(record.getStudentId(), record);
            }
            for (Long studentId : studentIds) {
                AttendanceRecord record = attendanceMap.get(studentId);
                if (record == null) {
                    absent++;
                    continue;
                }
                Integer status = record.getStatus();
                if (AttendanceStatus.CHECKED_IN.getCode().equals(status)
                        || AttendanceStatus.CHECKED_OUT.getCode().equals(status)) {
                    checkedIn++;
                } else if (AttendanceStatus.LEAVE.getCode().equals(status)
                        || AttendanceStatus.SICK_LEAVE.getCode().equals(status)) {
                    onLeave++;
                } else if (AttendanceStatus.ABSENT.getCode().equals(status)
                        || AttendanceStatus.ABNORMAL.getCode().equals(status)
                        || AttendanceStatus.PENDING.getCode().equals(status)) {
                    absent++;
                } else {
                    absent++;
                }
            }
        }

        long pendingLeave = leaveRequestService.count(new LambdaQueryWrapper<LeaveRequest>()
                .eq(LeaveRequest::getStatus, LeaveStatus.PENDING.getCode())
                .in(!studentIds.isEmpty(), LeaveRequest::getStudentId, studentIds));

        List<PickupRequest> pendingPickups = pickupRequestService.list(new LambdaQueryWrapper<PickupRequest>()
                .eq(PickupRequest::getStatus, PickupStatus.PENDING.getCode())
                .in(!studentIds.isEmpty(), PickupRequest::getStudentId, studentIds));
        long pendingPickupCount = pendingPickups.size();
        long overtimePickupCount = pendingPickups.stream()
                .filter(item -> item.getClassId() != null
                        && hostingClassScheduleService.calculateOvertimeMinutes(
                        item.getClassId(), item.getRequestTime() == null ? now : item.getRequestTime()) > 0)
                .count();

        List<BillOrder> pendingBills = billOrderService.list(new LambdaQueryWrapper<BillOrder>()
                .eq(BillOrder::getStatus, BillStatus.PENDING.getCode())
                .in(!studentIds.isEmpty(), BillOrder::getStudentId, studentIds));
        long pendingBillCount = pendingBills.size();
        BigDecimal pendingBillAmount = pendingBills.stream()
                .map(BillOrder::getActualAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        LocalDate expireEnd7 = today.plusDays(7);
        LocalDate expireEnd30 = today.plusDays(30);
        long contractExpire7 = studentContractService.count(new LambdaQueryWrapper<StudentContract>()
                .eq(StudentContract::getStatus, 2)
                .ge(StudentContract::getExpireDate, today)
                .le(StudentContract::getExpireDate, expireEnd7)
                .in(!studentIds.isEmpty(), StudentContract::getStudentId, studentIds));
        long contractExpire30 = studentContractService.count(new LambdaQueryWrapper<StudentContract>()
                .eq(StudentContract::getStatus, 2)
                .ge(StudentContract::getExpireDate, today)
                .le(StudentContract::getExpireDate, expireEnd30)
                .in(!studentIds.isEmpty(), StudentContract::getStudentId, studentIds));

        List<HomeworkTask> todayHomework = homeworkTaskService.list(new LambdaQueryWrapper<HomeworkTask>()
                .ge(HomeworkTask::getCreateTime, todayStart())
                .le(HomeworkTask::getCreateTime, todayEnd()));
        long homeworkTaskCount = todayHomework.size();
        long homeworkSubmitted = 0;
        long homeworkExpected = 0;
        for (HomeworkTask task : todayHomework) {
            long classStudentCount = studentClassRelationService.count(new LambdaQueryWrapper<StudentClassRelation>()
                    .eq(StudentClassRelation::getClassId, task.getClassId())
                    .eq(StudentClassRelation::getStatus, 1));
            homeworkExpected += classStudentCount;
            homeworkSubmitted += homeworkSubmissionService.count(new LambdaQueryWrapper<HomeworkSubmission>()
                    .eq(HomeworkSubmission::getHomeworkId, task.getId()));
        }
        BigDecimal homeworkCompletionRate = homeworkExpected <= 0
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(homeworkSubmitted)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(homeworkExpected), 1, RoundingMode.HALF_UP);

        long wrongPendingCorrect = wrongQuestionStudentService.count(new LambdaQueryWrapper<WrongQuestionStudent>()
                .eq(WrongQuestionStudent::getCorrectStatus, WrongQuestionCorrectStatus.PENDING.getCode())
                .in(!studentIds.isEmpty(), WrongQuestionStudent::getStudentId, studentIds));

        BigDecimal attendanceRate = enrolledCount <= 0
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(checkedIn)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(enrolledCount), 1, RoundingMode.HALF_UP);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("enrolledCount", enrolledCount);
        result.put("attendanceRate", attendanceRate);
        result.put("checkedInCount", checkedIn);
        result.put("absentCount", absent);
        result.put("leaveCount", onLeave);
        result.put("pendingLeaveCount", pendingLeave);
        result.put("pendingPickupCount", pendingPickupCount);
        result.put("overtimePickupCount", overtimePickupCount);
        result.put("pendingBillCount", pendingBillCount);
        result.put("pendingBillAmount", pendingBillAmount);
        result.put("contractExpireIn7Days", contractExpire7);
        result.put("contractExpireIn30Days", contractExpire30);
        result.put("homeworkTaskCount", homeworkTaskCount);
        result.put("homeworkCompletionRate", homeworkCompletionRate);
        result.put("wrongPendingCorrectCount", wrongPendingCorrect);
        long todoTotal = pendingLeave + pendingPickupCount + pendingBillCount + contractExpire7 + wrongPendingCorrect;
        result.put("todoTotal", todoTotal);
        return result;
    }

    @Override
    public Map<String, Object> businessOverview(Long campusId) {
        Map<String, Object> ops = operationOverview(campusId);
        BigDecimal todayIncome = sumPaidAmount(todayStart(), todayEnd());
        BigDecimal monthIncome = sumPaidAmount(monthStart(LocalDate.now()), monthEnd(LocalDate.now()));
        long todayOrderCount = billOrderService.count(new LambdaQueryWrapper<BillOrder>()
                .ge(BillOrder::getCreateTime, todayStart())
                .le(BillOrder::getCreateTime, todayEnd()));
        long pendingBillCount = ((Number) ops.getOrDefault("pendingBillCount", 0)).longValue();
        long todayNewUsers = countUsersBetween(todayStart(), todayEnd());
        long totalUsers = userService.count();
        long todoTotal = ((Number) ops.getOrDefault("todoTotal", 0)).longValue();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("todayIncome", todayIncome);
        result.put("monthIncome", monthIncome);
        result.put("todayOrderCount", todayOrderCount);
        result.put("pendingBillCount", pendingBillCount);
        result.put("todayNewUsers", todayNewUsers);
        result.put("totalUsers", totalUsers);
        result.put("todoTotal", todoTotal);

        result.put("attendanceRate", ops.get("attendanceRate"));
        result.put("leaveCount", ops.get("leaveCount"));
        result.put("homeworkCompletionRate", ops.get("homeworkCompletionRate"));
        result.put("wrongPendingCorrectCount", ops.get("wrongPendingCorrectCount"));

        result.put("pendingLeaveCount", ops.get("pendingLeaveCount"));
        result.put("pendingPickupCount", ops.get("pendingPickupCount"));
        result.put("overtimePickupCount", ops.get("overtimePickupCount"));
        result.put("pendingBillAmount", ops.get("pendingBillAmount"));
        result.put("contractExpireIn7Days", ops.get("contractExpireIn7Days"));
        result.put("contractExpireIn30Days", ops.get("contractExpireIn30Days"));
        return result;
    }

    @Override
    public Map<String, Object> trendOverview(String startDate, String endDate) {
        LocalDate end = StringUtils.isBlank(endDate) ? LocalDate.now() : LocalDate.parse(endDate);
        LocalDate start = StringUtils.isBlank(startDate) ? end.minusDays(6) : LocalDate.parse(startDate);
        if (start.isAfter(end)) {
            LocalDate tmp = start;
            start = end;
            end = tmp;
        }
        // 防止超长区间拖垮查询
        if (start.plusDays(90).isBefore(end)) {
            start = end.minusDays(90);
        }

        List<String> labels = new ArrayList<>();
        List<Long> orderCounts = new ArrayList<>();
        List<BigDecimal> orderAmounts = new ArrayList<>();
        List<Long> userGrowth = new ArrayList<>();
        List<BigDecimal> incomeAmounts = new ArrayList<>();

        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            labels.add(day.toString());
            LocalDateTime dayStart = day.atStartOfDay();
            LocalDateTime dayEnd = day.atTime(LocalTime.MAX);
            orderCounts.add(billOrderService.count(new LambdaQueryWrapper<BillOrder>()
                    .ge(BillOrder::getCreateTime, dayStart)
                    .le(BillOrder::getCreateTime, dayEnd)));
            BigDecimal paid = sumPaidAmount(dayStart, dayEnd);
            orderAmounts.add(paid);
            incomeAmounts.add(paid);
            userGrowth.add(countUsersBetween(dayStart, dayEnd));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("labels", labels);
        result.put("orderCounts", orderCounts);
        result.put("orderAmounts", orderAmounts);
        result.put("userGrowth", userGrowth);
        result.put("incomeAmounts", incomeAmounts);
        result.put("startDate", start.toString());
        result.put("endDate", end.toString());
        return result;
    }

    @Override
    public List<Map<String, Object>> billStatusDistribution() {
        List<Map<String, Object>> rows = new ArrayList<>();
        rows.add(statusSlice("待支付", BillStatus.PENDING.getCode()));
        rows.add(statusSlice("支付中", BillStatus.PAYING.getCode()));
        rows.add(statusSlice("已支付", BillStatus.PAID.getCode()));
        rows.add(statusSlice("已取消", BillStatus.CANCELLED.getCode()));
        rows.add(statusSlice("已退款", BillStatus.REFUNDED.getCode()));
        return rows;
    }

    private Map<String, Object> statusSlice(String name, Integer status) {
        long value = billOrderService.count(new LambdaQueryWrapper<BillOrder>().eq(BillOrder::getStatus, status));
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("name", name);
        row.put("value", value);
        return row;
    }

        /**
     * order Growth
     */
public Map<String, Object> orderGrowth() {
        Map<String, Object> trend = trendOverview(LocalDate.now().minusDays(6).toString(), LocalDate.now().toString());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("labels", trend.get("labels"));
        result.put("values", trend.get("orderCounts"));
        return result;
    }

        /**
     * user Growth
     */
public Map<String, Object> userGrowth() {
        Map<String, Object> trend = trendOverview(LocalDate.now().minusDays(6).toString(), LocalDate.now().toString());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("labels", trend.get("labels"));
        result.put("values", trend.get("userGrowth"));
        return result;
    }

    private Set<Long> resolveActiveStudentIds(Long campusId) {
        LambdaQueryWrapper<StudentProfile> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(campusId != null, StudentProfile::getCampusId, campusId);
        // 在读/在托学员
        wrapper.in(StudentProfile::getStatus, 1, 2);
        return studentProfileService.list(wrapper).stream()
                .map(StudentProfile::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private BigDecimal sumAmount(List<BillOrder> orders) {
        return orders.stream()
                .map(BillOrder::getActualAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private Map<String, BigDecimal> splitByChannel(List<BillOrder> orders, BigDecimal total) {
        Map<String, BigDecimal> result = new LinkedHashMap<>();
        List<BillOrder> onlineOrders = orders.stream()
                .filter(order -> !isOfflineOrSystemChannel(order.getPayChannel()))
                .collect(Collectors.toList());
        result.put("weiXinXCXMoney", sumByChannelKeyword(onlineOrders, "xcx", "mini", "jsapi"));
        result.put("weiXinAppMoney", sumByChannelKeyword(onlineOrders, "wx_app", "wechat_app"));
        result.put("weiXinGZHMoney", sumByChannelKeyword(onlineOrders, "gzh", "oa"));
        result.put("zhiFuBaoAppMoney", sumByChannelKeyword(onlineOrders, "alipay_app", "ali_app"));
        result.put("zhiFuBaoH5Money", sumByChannelKeyword(onlineOrders, "alipay_h5", "ali_h5"));
        BigDecimal wxPlain = sumByExactOrKeyword(onlineOrders, Arrays.asList("wx", "wechat", "微信支付"),
                Arrays.asList("xcx", "mini", "jsapi", "wx_app", "wechat_app", "gzh", "oa"));
        BigDecimal aliPlain = sumByExactOrKeyword(onlineOrders, Arrays.asList("ali", "alipay", "支付宝"),
                Arrays.asList("alipay_app", "ali_app", "alipay_h5", "ali_h5"));
        if (result.get("weiXinXCXMoney").compareTo(BigDecimal.ZERO) == 0
                && result.get("weiXinAppMoney").compareTo(BigDecimal.ZERO) == 0
                && result.get("weiXinGZHMoney").compareTo(BigDecimal.ZERO) == 0
                && wxPlain.compareTo(BigDecimal.ZERO) > 0) {
            result.put("weiXinXCXMoney", wxPlain);
        }
        if (result.get("zhiFuBaoAppMoney").compareTo(BigDecimal.ZERO) == 0
                && result.get("zhiFuBaoH5Money").compareTo(BigDecimal.ZERO) == 0
                && aliPlain.compareTo(BigDecimal.ZERO) > 0) {
            result.put("zhiFuBaoAppMoney", aliPlain);
        }
        BigDecimal assigned = result.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        result.put("xiTongMoney", total.subtract(assigned).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));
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

    private BigDecimal sumByExactOrKeyword(List<BillOrder> orders, List<String> includes, List<String> excludes) {
        return orders.stream()
                .filter(order -> {
                    String channel = StringUtils.defaultString(order.getPayChannel()).toLowerCase();
                    for (String exclude : excludes) {
                        if (channel.contains(exclude.toLowerCase())) {
                            return false;
                        }
                    }
                    for (String include : includes) {
                        if (channel.equals(include.toLowerCase()) || channel.contains(include.toLowerCase())) {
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

    private BigDecimal sumByChannelKeyword(List<BillOrder> orders, String... keywords) {
        return orders.stream()
                .filter(order -> {
                    String channel = StringUtils.defaultString(order.getPayChannel()).toLowerCase();
                    for (String keyword : keywords) {
                        if (channel.contains(keyword.toLowerCase())) {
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

    private long countUsersBetween(LocalDateTime start, LocalDateTime end) {
        return userService.count(new LambdaQueryWrapper<com.sqx.app.base.user.domain.entity.UserEntity>()
                .ge(com.sqx.app.base.user.domain.entity.UserEntity::getCreateTime, start)
                .le(com.sqx.app.base.user.domain.entity.UserEntity::getCreateTime, end));
    }

    private BigDecimal sumPaidAmount(LocalDateTime start, LocalDateTime end) {
        LambdaQueryWrapper<BillOrder> wrapper = new LambdaQueryWrapper<BillOrder>().eq(BillOrder::getStatus, 3);
        if (start != null) {
            wrapper.ge(BillOrder::getPayTime, start);
        }
        if (end != null) {
            wrapper.le(BillOrder::getPayTime, end);
        }
        return billOrderService.list(wrapper).stream()
                .map(BillOrder::getActualAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private LocalDateTime todayStart() {
        return LocalDate.now().atStartOfDay();
    }

    private LocalDateTime todayEnd() {
        return LocalDate.now().atTime(LocalTime.MAX);
    }

    private LocalDateTime monthStart(LocalDate date) {
        return date.withDayOfMonth(1).atStartOfDay();
    }

    private LocalDateTime monthEnd(LocalDate date) {
        return date.withDayOfMonth(date.lengthOfMonth()).atTime(LocalTime.MAX);
    }

    private LocalDateTime yearStart(LocalDate date) {
        return date.withDayOfYear(1).atStartOfDay();
    }

    private LocalDateTime yearEnd(LocalDate date) {
        return date.withDayOfYear(date.lengthOfYear()).atTime(LocalTime.MAX);
    }

    private LocalDateTime resolveStart(Integer flag, String date) {
        if (flag == null || flag == 1) {
            LocalDate day = date == null ? LocalDate.now() : LocalDate.parse(date);
            return day.atStartOfDay();
        }
        if (flag == 2) {
            YearMonth month = date == null ? YearMonth.now() : YearMonth.parse(date, MONTH_FORMAT);
            return month.atDay(1).atStartOfDay();
        }
        int year = date == null ? LocalDate.now().getYear() : Integer.parseInt(date);
        return LocalDate.of(year, 1, 1).atStartOfDay();
    }

    private LocalDateTime resolveEnd(Integer flag, String date) {
        if (flag == null || flag == 1) {
            LocalDate day = date == null ? LocalDate.now() : LocalDate.parse(date);
            return day.atTime(LocalTime.MAX);
        }
        if (flag == 2) {
            YearMonth month = date == null ? YearMonth.now() : YearMonth.parse(date, MONTH_FORMAT);
            return month.atEndOfMonth().atTime(LocalTime.MAX);
        }
        int year = date == null ? LocalDate.now().getYear() : Integer.parseInt(date);
        return LocalDate.of(year, 12, 31).atTime(LocalTime.MAX);
    }
}
