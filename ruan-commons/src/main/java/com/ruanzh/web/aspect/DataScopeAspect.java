package com.ruanzh.web.aspect;

import com.ruanzh.common.LoginAccount;
import com.ruanzh.annotation.DataScope;
import com.ruanzh.enums.DataScopeEnum;
import com.ruanzh.util.SaTokenUtils;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

/**
 * 数据权限切面
 * 自动拦截带有@DataScope注解的方法，添加数据权限过滤
 *
 * @author ruanzh
 * @since 1.0
 */
@Aspect
@Component
@Slf4j
public class DataScopeAspect {

    /**
     * 数据权限处理器
     */
    private final DataScopeHandler dataScopeHandler;

    public DataScopeAspect(DataScopeHandler dataScopeHandler) {
        this.dataScopeHandler = dataScopeHandler;
    }

    /**
     * 拦截带有@DataScope注解的方法
     *
     * @param joinPoint 切入点
     */
    @Before("@annotation(com.ruanzh.annotation.DataScope)")
    public void doBefore(JoinPoint joinPoint) {
        try {
            // 获取方法签名
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            Method method = signature.getMethod();
            
            // 获取@DataScope注解
            DataScope dataScope = method.getAnnotation(DataScope.class);
            if (dataScope == null || !dataScope.enabled()) {
                return;
            }

            // 获取当前登录用户
            LoginAccount loginAccount = SaTokenUtils.getLoginAccount();
            if (loginAccount == null) {
                log.warn("数据权限过滤失败：用户未登录");
                return;
            }

            // 处理数据权限
            dataScopeHandler.handleDataScope(loginAccount, dataScope);
            
        } catch (Exception e) {
            log.error("数据权限过滤异常", e);
        }
    }
}