package com.ruanzh.job.util;

import com.ruanzh.job.entity.JobInfo;
import cn.hutool.extra.spring.SpringUtil;
import org.springframework.util.StringUtils;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.LinkedList;
import java.util.List;

/**
 * 任务执行工具
 *
 * @author ruanzh
 */
public class JobInvokeUtil {
    /**
     * 执行方法
     *
     * @param job 系统任务
     */
    public static void invokeMethod(JobInfo job) throws Exception {
        String invokeTarget = job.getInvokeTarget();
        String jobParams = job.getJobParams();
        String beanName = getBeanName(invokeTarget);
        String methodName = getMethodName(invokeTarget);
        List<Object[]> methodParams = getMethodParams(jobParams);

        if (!isValidClassName(beanName)) {
            Object bean = SpringUtil.getBean(beanName);
            invokeMethod(bean, methodName, methodParams);
        } else {
            Object bean = Class.forName(beanName).getDeclaredConstructor().newInstance();
            invokeMethod(bean, methodName, methodParams);
        }
    }

    /**
     * 调用任务方法
     *
     * @param bean         目标对象
     * @param methodName   方法名称
     * @param methodParams 方法参数
     */
    private static void invokeMethod(Object bean, String methodName, List<Object[]> methodParams)
            throws NoSuchMethodException, SecurityException, IllegalAccessException, IllegalArgumentException,
            InvocationTargetException {
        if (methodParams != null && methodParams.size() > 0) {
            Method method = bean.getClass().getDeclaredMethod(methodName, getMethodParamsType(methodParams));
            method.invoke(bean, getMethodParamsValue(methodParams));
        } else {
            Method method = bean.getClass().getDeclaredMethod(methodName);
            method.invoke(bean);
        }
    }

    /**
     * 校验是否为class包名
     *
     * @param invokeTarget 名称
     * @return true是 false否
     */
    public static boolean isValidClassName(String invokeTarget) {
        return StringUtils.countOccurrencesOf(invokeTarget, ".") > 1;
    }

    /**
     * 获取bean名称
     *
     * @param invokeTarget 目标字符串
     * @return bean名称
     */
    public static String getBeanName(String invokeTarget) {
        String beanName = invokeTarget;
        int lastIndex = invokeTarget.lastIndexOf(".");
        if (lastIndex > -1) {
            beanName = invokeTarget.substring(0, lastIndex);
        }
        return beanName;
    }

    /**
     * 获取方法名称
     *
     * @param invokeTarget 目标字符串
     * @return 方法名称
     */
    public static String getMethodName(String invokeTarget) {
        String methodName = invokeTarget;
        int lastIndex = invokeTarget.lastIndexOf(".");
        if (lastIndex > -1) {
            methodName = invokeTarget.substring(lastIndex + 1);
        }
        return StringUtils.replace(methodName, "()", "");
    }

    /**
     * 获取方法参数
     *
     * @param jobParams 任务参数
     * @return 参数列表
     */
    public static List<Object[]> getMethodParams(String jobParams) {
        if (!StringUtils.hasText(jobParams)) {
            return null;
        }
        List<Object[]> methodParams = new LinkedList<>();
        // 简单处理，假设参数用逗号分隔，且都是字符串。实际情况可能更复杂。
        // 这里可以根据需要扩展参数解析逻辑
        String[] params = jobParams.split(",");
        for (String param : params) {
            methodParams.add(new Object[] { param, String.class });
        }
        return methodParams;
    }

    /**
     * 获取参数类型
     *
     * @param methodParams 参数相关列表
     * @return 参数类型列表
     */
    public static Class<?>[] getMethodParamsType(List<Object[]> methodParams) {
        Class<?>[] classs = new Class<?>[methodParams.size()];
        int index = 0;
        for (Object[] os : methodParams) {
            classs[index] = (Class<?>) os[1];
            index++;
        }
        return classs;
    }

    /**
     * 获取参数值
     *
     * @param methodParams 参数相关列表
     * @return 参数值列表
     */
    public static Object[] getMethodParamsValue(List<Object[]> methodParams) {
        Object[] classs = new Object[methodParams.size()];
        int index = 0;
        for (Object[] os : methodParams) {
            classs[index] = (Object) os[0];
            index++;
        }
        return classs;
    }
}
