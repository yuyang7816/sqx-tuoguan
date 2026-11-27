package com.sqx.app.hosting.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sqx.app.hosting.chat.service.ChatService;
import com.sqx.app.hosting.chat.service.HostingChatWsPushService;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.bo.ChatHistoryBo;
import com.sqx.app.hosting.domain.bo.ChatSendBo;
import com.sqx.app.hosting.domain.bo.ChatSessionPageBo;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.domain.vo.ChatMessageVo;
import com.sqx.app.hosting.domain.vo.ChatSessionVo;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.app.hosting.message.service.HostingNotificationService;
import com.sqx.app.hosting.utils.HostingAvatarHelper;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.mybatis.utils.PageUtil;
import com.sqx.common.websocket.holder.WebSocketSessionHolder;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 家校聊天：会话按「家长 + 老师」唯一；学员仅作上下文，不再拆成多条会话。
 */
@Service
public class ChatServiceImpl implements ChatService {

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private IMessageSessionService iMessageSessionService;
    @Resource
    private IMessageRecordService iMessageRecordService;
    @Resource
    private IParentProfileService iParentProfileService;
    @Resource
    private ITeacherProfileService iTeacherProfileService;
    @Resource
    private IStudentProfileService iStudentProfileService;
    @Resource
    private IStudentParentRelationService iStudentParentRelationService;
    @Resource
    private ITeacherClassRelationService iTeacherClassRelationService;
    @Resource
    private HostingChatWsPushService hostingChatWsPushService;
    @Resource
    private HostingNotificationService hostingNotificationService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public IPage<ChatSessionVo> sessionPage(ChatSessionPageBo bo) {
        Long userId = hostingContextHelper.getCurrentUserId();
        Integer roleType = bo.getRoleType();
        // 先合并历史重复会话（同一家长↔老师多学员拆分的旧数据）
        consolidateDuplicateSessions(userId, roleType);

        QueryWrapper<MessageSession> qw = new QueryWrapper<>();
        if (HostingRoleType.PARENT.getCode().equals(roleType)) {
            qw.lambda().eq(MessageSession::getParentUserId, userId);
        } else {
            qw.lambda().eq(MessageSession::getTeacherUserId, userId);
        }
        if (StringUtils.isNotBlank(bo.getKeyword())) {
            List<Long> matchedParentIds = searchSessionParentUserIds(bo.getKeyword().trim());
            List<Long> matchedStudentIds = searchSessionStudentIds(bo.getKeyword().trim());
            if (matchedParentIds.isEmpty() && matchedStudentIds.isEmpty()) {
                Page<ChatSessionVo> emptyPage = PageUtil.initPage(bo.getPage(), bo.getLimit());
                return PageUtil.copyPage(emptyPage, new ArrayList<>());
            }
            qw.and(w -> {
                if (!matchedParentIds.isEmpty()) {
                    w.in("parent_user_id", matchedParentIds);
                }
                if (!matchedStudentIds.isEmpty()) {
                    if (!matchedParentIds.isEmpty()) {
                        w.or();
                    }
                    w.in("student_id", matchedStudentIds);
                    List<Long> parentByStudents = listParentUserIdsByStudentIds(matchedStudentIds);
                    if (!parentByStudents.isEmpty()) {
                        w.or().in("parent_user_id", parentByStudents);
                    }
                }
            });
        }
        qw.lambda().orderByDesc(MessageSession::getLastMessageTime);
        Page<MessageSession> page = PageUtil.initPage(bo.getPage(), bo.getLimit());
        IPage<MessageSession> iPage = iMessageSessionService.page(page, qw);
        List<ChatSessionVo> voList = iPage.getRecords().stream()
                .map(s -> toSessionVo(s, roleType))
                .collect(Collectors.toList());
        return PageUtil.copyPage(iPage, voList);
    }

    private List<Long> searchSessionStudentIds(String keyword) {
        QueryWrapper<StudentProfile> qw = new QueryWrapper<>();
        qw.lambda().like(StudentProfile::getName, keyword);
        return iStudentProfileService.list(qw).stream()
                .map(StudentProfile::getId)
                .collect(Collectors.toList());
    }

    private List<Long> searchSessionParentUserIds(String keyword) {
        QueryWrapper<ParentProfile> qw = new QueryWrapper<>();
        qw.lambda().like(ParentProfile::getName, keyword);
        return iParentProfileService.list(qw).stream()
                .map(ParentProfile::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private List<Long> listParentUserIdsByStudentIds(List<Long> studentIds) {
        if (studentIds == null || studentIds.isEmpty()) {
            return new ArrayList<>();
        }
        return iStudentParentRelationService.list(new QueryWrapper<StudentParentRelation>().lambda()
                        .in(StudentParentRelation::getStudentId, studentIds))
                .stream()
                .map(StudentParentRelation::getParentUserId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ChatMessageVo send(ChatSendBo bo, Integer roleType) {
        Long userId = hostingContextHelper.getCurrentUserId();
        MessageSession session = resolveSession(bo, userId, roleType);

        MessageRecord record = new MessageRecord();
        record.setSessionId(session.getId());
        record.setSenderUserId(userId);
        record.setSenderRole(roleType);
        record.setMsgType(bo.getMsgType());
        record.setContent(bo.getContent());
        record.setFileUrl(bo.getFileUrl());
        record.setIsRead(0);
        iMessageRecordService.save(record);

        String lastMsg = resolveLastMessagePreview(bo.getMsgType(), bo.getContent(), bo.getFileUrl());
        session.setLastMessage(lastMsg);
        session.setLastMessageTime(LocalDateTime.now());
        if (Objects.nonNull(bo.getStudentId())) {
            session.setStudentId(bo.getStudentId());
        }
        if (HostingRoleType.PARENT.getCode().equals(roleType)) {
            session.setTeacherUnread(Objects.nonNull(session.getTeacherUnread()) ? session.getTeacherUnread() + 1 : 1);
        } else {
            session.setParentUnread(Objects.nonNull(session.getParentUnread()) ? session.getParentUnread() + 1 : 1);
        }
        iMessageSessionService.updateById(session);

        ChatMessageVo vo = new ChatMessageVo();
        BeanUtils.copyProperties(record, vo);
        hostingChatWsPushService.pushChatMessage(session, record, roleType);
        pushChatNotification(session, roleType, lastMsg);
        return vo;
    }

    private void pushChatNotification(MessageSession session, Integer senderRole, String preview) {
        Long targetUserId;
        Integer targetRole;
        String jumpUrl;
        if (HostingRoleType.PARENT.getCode().equals(senderRole)) {
            targetUserId = session.getTeacherUserId();
            targetRole = HostingRoleType.TEACHER.getCode();
            jumpUrl = "/packageMessage/pages/chat/index?sessionId=" + session.getId();
        } else {
            targetUserId = session.getParentUserId();
            targetRole = HostingRoleType.PARENT.getCode();
            jumpUrl = "/packageCenter/pages/chat/detail?sessionId=" + session.getId();
        }
        if (targetUserId == null) {
            return;
        }
        if (WebSocketSessionHolder.isOnline(targetUserId)) {
            return;
        }
        hostingNotificationService.notifyChatOffline(targetUserId, session.getStudentId(), targetRole,
                preview, session.getId(), jumpUrl);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public IPage<ChatMessageVo> history(ChatHistoryBo bo, Integer roleType) {
        Long userId = hostingContextHelper.getCurrentUserId();
        MessageSession session = iMessageSessionService.getById(bo.getSessionId());
        if (Objects.isNull(session) || !canAccessSession(session, userId, roleType)) {
            throw new BizException(HostingError.SESSION_NOT_FOUND);
        }
        // 打开历史时也合并同对端重复会话，避免旧消息散落
        session = consolidatePairSessions(session.getParentUserId(), session.getTeacherUserId(),
                session.getStudentId(), session.getId());

        Page<MessageRecord> page = PageUtil.initPage(bo.getPage(), bo.getLimit());
        QueryWrapper<MessageRecord> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(MessageRecord::getSessionId, session.getId())
                .orderByDesc(MessageRecord::getCreateTime);
        IPage<MessageRecord> iPage = iMessageRecordService.page(page, qw);

        clearUnread(session, roleType);
        List<ChatMessageVo> voList = iPage.getRecords().stream().map(r -> {
            ChatMessageVo vo = new ChatMessageVo();
            BeanUtils.copyProperties(r, vo);
            return vo;
        }).collect(Collectors.toList());
        return PageUtil.copyPage(iPage, voList);
    }

    @Override
    public int unreadCount(Integer roleType) {
        Long userId = hostingContextHelper.getCurrentUserId();
        QueryWrapper<MessageSession> qw = new QueryWrapper<>();
        if (HostingRoleType.PARENT.getCode().equals(roleType)) {
            qw.lambda().eq(MessageSession::getParentUserId, userId).gt(MessageSession::getParentUnread, 0);
            return iMessageSessionService.list(qw).stream()
                    .mapToInt(s -> Objects.nonNull(s.getParentUnread()) ? s.getParentUnread() : 0)
                    .sum();
        }
        qw.lambda().eq(MessageSession::getTeacherUserId, userId).gt(MessageSession::getTeacherUnread, 0);
        return iMessageSessionService.list(qw).stream()
                .mapToInt(s -> Objects.nonNull(s.getTeacherUnread()) ? s.getTeacherUnread() : 0)
                .sum();
    }

    /**
     * 解析会话：同一家长 + 同一老师只保留一条；发现历史多条则合并消息。
     */
    @Transactional(rollbackFor = Exception.class)
    protected MessageSession resolveSession(ChatSendBo bo, Long userId, Integer roleType) {
        if (Objects.nonNull(bo.getSessionId())) {
            MessageSession session = iMessageSessionService.getById(bo.getSessionId());
            if (Objects.isNull(session) || !canAccessSession(session, userId, roleType)) {
                throw new BizException(HostingError.SESSION_NOT_FOUND);
            }
            return consolidatePairSessions(session.getParentUserId(), session.getTeacherUserId(),
                    Objects.nonNull(bo.getStudentId()) ? bo.getStudentId() : session.getStudentId(),
                    session.getId());
        }

        Long parentUserId = HostingRoleType.PARENT.getCode().equals(roleType) ? userId : bo.getParentUserId();
        Long teacherUserId = HostingRoleType.TEACHER.getCode().equals(roleType) ? userId : bo.getTeacherUserId();
        if (Objects.isNull(parentUserId) || Objects.isNull(teacherUserId)) {
            throw new BizException("会话参与方信息不完整");
        }
        return consolidatePairSessions(parentUserId, teacherUserId, bo.getStudentId(), null);
    }

    private void consolidateDuplicateSessions(Long userId, Integer roleType) {
        QueryWrapper<MessageSession> qw = new QueryWrapper<>();
        if (HostingRoleType.PARENT.getCode().equals(roleType)) {
            qw.lambda().eq(MessageSession::getParentUserId, userId);
        } else {
            qw.lambda().eq(MessageSession::getTeacherUserId, userId);
        }
        List<MessageSession> all = iMessageSessionService.list(qw);
        Map<String, List<MessageSession>> grouped = all.stream()
                .filter(s -> s.getParentUserId() != null && s.getTeacherUserId() != null)
                .collect(Collectors.groupingBy(s -> s.getParentUserId() + "_" + s.getTeacherUserId(),
                        LinkedHashMap::new, Collectors.toList()));
        for (List<MessageSession> group : grouped.values()) {
            if (group.size() > 1) {
                MessageSession head = group.stream()
                        .max(Comparator.comparing(MessageSession::getLastMessageTime,
                                Comparator.nullsFirst(Comparator.naturalOrder()))
                                .thenComparing(MessageSession::getId, Comparator.nullsFirst(Comparator.naturalOrder())))
                        .orElse(group.get(0));
                consolidatePairSessions(head.getParentUserId(), head.getTeacherUserId(), head.getStudentId(), head.getId());
            }
        }
    }

    /**
     * 将同一家长↔老师的多条会话合并为一条，并把消息迁到主会话。
     *
     * @param preferredSessionId 若指定且存在于重复集合中，优先保留该会话 ID（避免打开详情时旧 ID 失效）
     */
    @Transactional(rollbackFor = Exception.class)
    protected MessageSession consolidatePairSessions(Long parentUserId, Long teacherUserId,
                                                     Long preferredStudentId, Long preferredSessionId) {
        if (parentUserId == null || teacherUserId == null) {
            throw new BizException("会话参与方信息不完整");
        }
        List<MessageSession> list = iMessageSessionService.list(new QueryWrapper<MessageSession>().lambda()
                .eq(MessageSession::getParentUserId, parentUserId)
                .eq(MessageSession::getTeacherUserId, teacherUserId)
                .orderByDesc(MessageSession::getLastMessageTime)
                .orderByDesc(MessageSession::getId));
        if (list.isEmpty()) {
            MessageSession session = new MessageSession();
            session.setSessionType(1);
            session.setParentUserId(parentUserId);
            session.setTeacherUserId(teacherUserId);
            session.setStudentId(preferredStudentId);
            session.setParentUnread(0);
            session.setTeacherUnread(0);
            iMessageSessionService.save(session);
            return session;
        }
        if (list.size() == 1) {
            MessageSession only = list.get(0);
            if (Objects.nonNull(preferredStudentId) && !Objects.equals(only.getStudentId(), preferredStudentId)) {
                only.setStudentId(preferredStudentId);
                iMessageSessionService.updateById(only);
            }
            return only;
        }

        MessageSession primary = list.stream()
                .filter(s -> Objects.equals(s.getId(), preferredSessionId))
                .findFirst()
                .orElse(list.get(0));
        int parentUnread = 0;
        int teacherUnread = 0;
        LocalDateTime lastTime = null;
        String lastMessage = null;

        for (MessageSession item : list) {
            parentUnread += Objects.nonNull(item.getParentUnread()) ? item.getParentUnread() : 0;
            teacherUnread += Objects.nonNull(item.getTeacherUnread()) ? item.getTeacherUnread() : 0;
            if (item.getLastMessageTime() != null
                    && (lastTime == null || item.getLastMessageTime().isAfter(lastTime))) {
                lastTime = item.getLastMessageTime();
                lastMessage = item.getLastMessage();
            }
            if (!Objects.equals(item.getId(), primary.getId())) {
                UpdateWrapper<MessageRecord> moveUw = new UpdateWrapper<>();
                moveUw.eq("session_id", item.getId()).set("session_id", primary.getId());
                iMessageRecordService.update(new MessageRecord(), moveUw);
                iMessageSessionService.removeById(item.getId());
            }
        }

        primary.setParentUnread(parentUnread);
        primary.setTeacherUnread(teacherUnread);
        primary.setLastMessageTime(lastTime);
        primary.setLastMessage(lastMessage);
        if (Objects.nonNull(preferredStudentId)) {
            primary.setStudentId(preferredStudentId);
        }
        iMessageSessionService.updateById(primary);
        return primary;
    }

    private boolean canAccessSession(MessageSession session, Long userId, Integer roleType) {
        if (HostingRoleType.PARENT.getCode().equals(roleType)) {
            return Objects.equals(session.getParentUserId(), userId);
        }
        return Objects.equals(session.getTeacherUserId(), userId);
    }

    private void clearUnread(MessageSession session, Integer roleType) {
        UpdateWrapper<MessageSession> uw = new UpdateWrapper<>();
        uw.eq("id", session.getId());
        if (HostingRoleType.PARENT.getCode().equals(roleType)) {
            uw.set("parent_unread", 0);
        } else {
            uw.set("teacher_unread", 0);
        }
        iMessageSessionService.update(new MessageSession(), uw);
    }

    private ChatSessionVo toSessionVo(MessageSession session, Integer roleType) {
        ChatSessionVo vo = new ChatSessionVo();
        vo.setSessionId(session.getId());
        vo.setStudentId(session.getStudentId());
        vo.setParentUserId(session.getParentUserId());
        vo.setTeacherUserId(session.getTeacherUserId());
        vo.setLastMessage(session.getLastMessage());
        vo.setLastMessageTime(session.getLastMessageTime());

        // 仅展示「该家长 × 该老师」实际关联的学员，避免把家长名下所有孩子拼在一起
        List<StudentProfile> relatedStudents = listRelatedStudents(
                session.getParentUserId(), session.getTeacherUserId(), session.getStudentId());
        List<String> studentNames = relatedStudents.stream()
                .map(StudentProfile::getName)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toList());
        vo.setStudentNames(studentNames);
        vo.setStudentNamesText(studentNames.isEmpty() ? "" : studentNamesTextForDisplay(studentNames));
        if (Objects.nonNull(session.getStudentId())) {
            StudentProfile student = iStudentProfileService.getById(session.getStudentId());
            if (Objects.nonNull(student) && StringUtils.isNotBlank(student.getName())) {
                vo.setStudentName(student.getName());
            }
        }
        if (StringUtils.isBlank(vo.getStudentName()) && !studentNames.isEmpty()) {
            vo.setStudentName(studentNames.get(0));
        }

        if (HostingRoleType.PARENT.getCode().equals(roleType)) {
            vo.setUnreadCount(Objects.nonNull(session.getParentUnread()) ? session.getParentUnread() : 0);
            QueryWrapper<TeacherProfile> tqw = new QueryWrapper<>();
            tqw.lambda().eq(TeacherProfile::getUserId, session.getTeacherUserId()).last("limit 1");
            TeacherProfile teacher = iTeacherProfileService.getOne(tqw);
            if (Objects.nonNull(teacher)) {
                vo.setTargetName(teacher.getName());
                vo.setTargetAvatar(HostingAvatarHelper.resolve(teacher.getAvatar()));
            }
        } else {
            vo.setUnreadCount(Objects.nonNull(session.getTeacherUnread()) ? session.getTeacherUnread() : 0);
            QueryWrapper<ParentProfile> pqw = new QueryWrapper<>();
            pqw.lambda().eq(ParentProfile::getUserId, session.getParentUserId()).last("limit 1");
            ParentProfile parent = iParentProfileService.getOne(pqw);
            if (Objects.nonNull(parent)) {
                vo.setTargetName(parent.getName());
                vo.setTargetAvatar(HostingAvatarHelper.resolve(parent.getAvatar()));
            }
        }
        return vo;
    }

    private String studentNamesTextForDisplay(List<String> studentNames) {
        if (studentNames == null || studentNames.isEmpty()) {
            return "";
        }
        if (studentNames.size() <= 2) {
            return String.join("、", studentNames);
        }
        return studentNames.get(0) + "等" + studentNames.size() + "人";
    }

    /**
     * 取家长名下、且在该老师任教班级中的学员。
     */
    private List<StudentProfile> listRelatedStudents(Long parentUserId, Long teacherUserId, Long sessionStudentId) {
        if (parentUserId == null) {
            return new ArrayList<>();
        }
        List<Long> parentStudentIds = iStudentParentRelationService.list(new QueryWrapper<StudentParentRelation>().lambda()
                        .eq(StudentParentRelation::getParentUserId, parentUserId))
                .stream()
                .map(StudentParentRelation::getStudentId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (parentStudentIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<StudentProfile> students = iStudentProfileService.listByIds(parentStudentIds);
        if (students.isEmpty()) {
            return new ArrayList<>();
        }
        if (teacherUserId == null) {
            return students.stream()
                    .sorted(Comparator.comparing(StudentProfile::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                    .collect(Collectors.toList());
        }
        List<Long> teacherClassIds = iTeacherClassRelationService.list(new QueryWrapper<TeacherClassRelation>().lambda()
                        .eq(TeacherClassRelation::getTeacherUserId, teacherUserId))
                .stream()
                .map(TeacherClassRelation::getClassId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (teacherClassIds.isEmpty()) {
            // 老师暂无班级绑定时，仅回退会话上挂的学员，避免把家长所有孩子都列出来
            if (sessionStudentId != null) {
                return students.stream()
                        .filter(s -> Objects.equals(s.getId(), sessionStudentId))
                        .collect(Collectors.toList());
            }
            return new ArrayList<>();
        }
        List<StudentProfile> related = students.stream()
                .filter(s -> s.getClassId() != null && teacherClassIds.contains(s.getClassId()))
                .sorted(Comparator.comparing(StudentProfile::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());
        if (related.isEmpty() && sessionStudentId != null) {
            return students.stream()
                    .filter(s -> Objects.equals(s.getId(), sessionStudentId))
                    .collect(Collectors.toList());
        }
        return related;
    }

    private List<String> listStudentNamesByParent(Long parentUserId) {
        return listRelatedStudents(parentUserId, null, null).stream()
                .map(StudentProfile::getName)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toList());
    }

    private String resolveLastMessagePreview(Integer msgType, String content, String fileUrl) {
        if (StringUtils.isNotBlank(content) && !Objects.equals(msgType, 2) && !Objects.equals(msgType, 3) && !Objects.equals(msgType, 4)) {
            return content;
        }
        if (Objects.equals(msgType, 2)) {
            return "[图片]";
        }
        if (Objects.equals(msgType, 4)) {
            return "[语音]";
        }
        if (Objects.equals(msgType, 3)) {
            return StringUtils.defaultIfBlank(content, "[文件]");
        }
        return StringUtils.isNotBlank(fileUrl) ? "[文件消息]" : StringUtils.defaultIfBlank(content, "[消息]");
    }
}
