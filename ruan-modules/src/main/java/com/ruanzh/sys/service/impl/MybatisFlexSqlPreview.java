package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.dao.AccountMapper;
import com.ruanzh.sys.entity.Account;
import com.ruanzh.sys.service.AccountService;
import org.springframework.stereotype.Service;

import java.util.Optional;

import static com.ruanzh.sys.entity.table.AccountTableDef.ACCOUNT;

public class MybatisFlexSqlPreview {
    public static void main(String[] args) {
        System.out.println(QueryWrapper.create()
//                .from(ACCOUNT)
                .where(ACCOUNT.LOGIN_NAME.eq("?")).toSQL());
    }
}