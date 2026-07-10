package com.ruanzh.job.factory;

import cn.hutool.extra.spring.SpringUtil;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.job.util.AbstractQuartzJob;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.springframework.stereotype.Component;

/**
 * 任务工厂
 * 负责创建和管理任务实例
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
public class TaskFactory {

    /**
     * 获取任务类
     * 只支持新架构：直接使用AbstractQuartzJob子类
     *
     * @param job 任务信息
     * @return 任务类
     */
    public Class<? extends Job> getTaskClass(JobInfo job) {
        String invokeTarget = job.getInvokeTarget();
        
        if (invokeTarget == null || invokeTarget.trim().isEmpty()) {
            throw new IllegalArgumentException("任务调用目标不能为空");
        }
        
        try {
            Object bean = SpringUtil.getBean(invokeTarget);
            if (!(bean instanceof AbstractQuartzJob)) {
                throw new IllegalArgumentException("任务Bean " + invokeTarget + " 必须继承AbstractQuartzJob");
            }
            
            // getClass() 返回 Class<?> 但运行时实际是 AbstractQuartzJob 的子类，已验证 instanceof
            @SuppressWarnings("unchecked")
            Class<? extends Job> taskClass = (Class<? extends Job>) bean.getClass();
            
            // 检查并发控制配置
            validateConcurrentConfiguration(job, taskClass);
            
            return taskClass;
        } catch (Exception e) {
            throw new RuntimeException("无法获取任务Bean: " + invokeTarget, e);
        }
    }

    /**
     * 验证并发控制配置
     */
    private void validateConcurrentConfiguration(JobInfo job, Class<? extends Job> taskClass) {
        boolean hasDisallowAnnotation = taskClass.isAnnotationPresent(DisallowConcurrentExecution.class);
        boolean configDisallowConcurrent = job.getConcurrent() != null && job.getConcurrent() == 1; // 1禁止并发
        
        if (configDisallowConcurrent && !hasDisallowAnnotation) {
            log.warn("任务 {} 配置为禁止并发，但任务类 {} 没有@DisallowConcurrentExecution注解", 
                    job.getJobName(), taskClass.getSimpleName());
        } else if (!configDisallowConcurrent && hasDisallowAnnotation) {
            log.warn("任务类 {} 有@DisallowConcurrentExecution注解，但配置允许并发执行", 
                    taskClass.getSimpleName());
        }
    }

    /**
     * 验证任务配置
     *
     * @param job 任务信息
     * @return 验证结果
     */
    public boolean validateTask(JobInfo job) {
        try {
            getTaskClass(job);
            return true;
        } catch (Exception e) {
            log.error("任务配置验证失败: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 获取任务描述信息
     *
     * @param job 任务信息
     * @return 任务描述
     */
    public String getTaskDescription(JobInfo job) {
        try {
            Object bean = SpringUtil.getBean(job.getInvokeTarget());
            if (bean instanceof AbstractQuartzJob) {
                AbstractQuartzJob task = (AbstractQuartzJob) bean;
                // 通过反射调用getTaskName方法
                java.lang.reflect.Method method = task.getClass().getDeclaredMethod("getTaskName");
                method.setAccessible(true);
                return (String) method.invoke(task);
            }
        } catch (Exception e) {
            log.debug("无法获取任务描述: {}", e.getMessage());
        }
        
        return job.getJobName();
    }
}