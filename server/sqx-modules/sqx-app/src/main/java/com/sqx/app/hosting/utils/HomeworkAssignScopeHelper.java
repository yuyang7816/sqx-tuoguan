package com.sqx.app.hosting.utils;

import com.sqx.app.hosting.domain.entity.HomeworkAssignScope;
import org.apache.commons.collections4.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 作业下发范围解析工具。
 */
public final class HomeworkAssignScopeHelper {

    private HomeworkAssignScopeHelper() {
    }

    public static List<Long> resolveAssignedStudentIds(Long classId,
                                                       List<HomeworkAssignScope> scopes,
                                                       Function<Long, List<Long>> classStudentIdsLoader) {
        if (classStudentIdsLoader == null) {
            return new ArrayList<>();
        }
        if (CollectionUtils.isEmpty(scopes)) {
            return safeList(classStudentIdsLoader.apply(classId));
        }
        boolean hasStudentScope = scopes.stream()
                .anyMatch(scope -> Objects.equals(scope.getScopeType(), 2));
        if (!hasStudentScope) {
            return safeList(classStudentIdsLoader.apply(classId));
        }
        return scopes.stream()
                .filter(scope -> Objects.equals(scope.getScopeType(), 2))
                .map(HomeworkAssignScope::getScopeId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    public static boolean isAssignedToStudent(Long studentId,
                                                Long classId,
                                                List<HomeworkAssignScope> scopes,
                                                Function<Long, List<Long>> classStudentIdsLoader) {
        if (studentId == null) {
            return false;
        }
        return resolveAssignedStudentIds(classId, scopes, classStudentIdsLoader).stream()
                .anyMatch(id -> Objects.equals(id, studentId));
    }

    private static List<Long> safeList(List<Long> studentIds) {
        return studentIds == null ? new ArrayList<>() : studentIds;
    }
}
