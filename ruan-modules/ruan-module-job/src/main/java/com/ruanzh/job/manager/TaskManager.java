package com.ruanzh.job.manager;

import cn.hutool.extra.spring.SpringUtil;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.job.factory.TaskFactory;
import com.ruanzh.job.util.AbstractQuartzJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 任务管理器
 * 提供任务的统一管理和监控功能
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TaskManager {

    private final TaskFactory taskFactory;

    /**
     * 获取所有可用的任务Bean
     *
     * @return 任务Bean映射 (beanName -> taskClass)
     */
    public Map<String, Class<?>> getAvailableTasks() {
        Map<String, AbstractQuartzJob> taskBeans = SpringUtil.getApplicationContext()
                .getBeansOfType(AbstractQuartzJob.class);
        
        return taskBeans.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> entry.getValue().getClass()
                ));
    }

    /**
     * 获取任务的详细信息
     *
     * @param beanName Bean名称
     * @return 任务信息
     */
    public TaskInfo getTaskInfo(String beanName) {
        try {
            Object bean = SpringUtil.getBean(beanName);
            if (bean instanceof AbstractQuartzJob) {
                AbstractQuartzJob task = (AbstractQuartzJob) bean;
                
                TaskInfo taskInfo = new TaskInfo();
                taskInfo.setBeanName(beanName);
                taskInfo.setClassName(task.getClass().getName());
                taskInfo.setSimpleName(task.getClass().getSimpleName());
                
                // 获取任务名称
                try {
                    java.lang.reflect.Method method = task.getClass().getDeclaredMethod("getTaskName");
                    method.setAccessible(true);
                    taskInfo.setTaskName((String) method.invoke(task));
                } catch (Exception e) {
                    taskInfo.setTaskName(task.getClass().getSimpleName());
                }
                
                // 检查并发控制注解
                taskInfo.setDisallowConcurrent(
                    task.getClass().isAnnotationPresent(org.quartz.DisallowConcurrentExecution.class)
                );
                
                return taskInfo;
            }
        } catch (Exception e) {
            log.warn("获取任务信息失败: {}", beanName, e);
        }
        return null;
    }

    /**
     * 验证任务配置列表
     *
     * @param jobs 任务列表
     * @return 验证结果
     */
    public ValidationResult validateTasks(List<JobInfo> jobs) {
        ValidationResult result = new ValidationResult();
        
        for (JobInfo job : jobs) {
            try {
                if (taskFactory.validateTask(job)) {
                    result.addValid(job);
                } else {
                    result.addInvalid(job, "任务配置验证失败");
                }
            } catch (Exception e) {
                result.addInvalid(job, e.getMessage());
            }
        }
        
        return result;
    }

    /**
     * 任务信息
     */
    public static class TaskInfo {
        private String beanName;
        private String className;
        private String simpleName;
        private String taskName;
        private boolean disallowConcurrent;

        // Getters and Setters
        public String getBeanName() { return beanName; }
        public void setBeanName(String beanName) { this.beanName = beanName; }
        
        public String getClassName() { return className; }
        public void setClassName(String className) { this.className = className; }
        
        public String getSimpleName() { return simpleName; }
        public void setSimpleName(String simpleName) { this.simpleName = simpleName; }
        
        public String getTaskName() { return taskName; }
        public void setTaskName(String taskName) { this.taskName = taskName; }
        
        public boolean isDisallowConcurrent() { return disallowConcurrent; }
        public void setDisallowConcurrent(boolean disallowConcurrent) { this.disallowConcurrent = disallowConcurrent; }
    }

    /**
     * 验证结果
     */
    public static class ValidationResult {
        private final List<JobInfo> validJobs = new java.util.ArrayList<>();
        private final List<String> invalidJobs = new java.util.ArrayList<>();

        public void addValid(JobInfo job) {
            validJobs.add(job);
        }

        public void addInvalid(JobInfo job, String reason) {
            invalidJobs.add(job.getJobName() + ": " + reason);
        }

        public List<JobInfo> getValidJobs() { return validJobs; }
        public List<String> getInvalidJobs() { return invalidJobs; }
        public boolean hasInvalid() { return !invalidJobs.isEmpty(); }
    }
}