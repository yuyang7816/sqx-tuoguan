package com.sqx.app.hosting.common.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.app.hosting.db.service.IHomeworkTaskService;
import com.sqx.app.hosting.domain.entity.HomeworkTask;
import com.sqx.app.hosting.enums.HomeworkStatus;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 作业到期自动转入已结束。
 */
@Slf4j
@Component
public class HostingHomeworkExpireTask {

    @Resource
    private IHomeworkTaskService homeworkTaskService;

    @Scheduled(cron = "0 */5 * * * ?")
    public void expireHomework() {
        LocalDateTime now = LocalDateTime.now();
        List<HomeworkTask> overdueTasks = homeworkTaskService.list(new LambdaQueryWrapper<HomeworkTask>()
                .eq(HomeworkTask::getStatus, HomeworkStatus.IN_PROGRESS.getCode())
                .isNotNull(HomeworkTask::getDeadline)
                .lt(HomeworkTask::getDeadline, now));
        if (CollectionUtils.isEmpty(overdueTasks)) {
            return;
        }
        for (HomeworkTask task : overdueTasks) {
            task.setStatus(HomeworkStatus.ENDED.getCode());
        }
        homeworkTaskService.updateBatchById(overdueTasks);
        log.info("Homework expire task updated {} records", overdueTasks.size());
    }
}
