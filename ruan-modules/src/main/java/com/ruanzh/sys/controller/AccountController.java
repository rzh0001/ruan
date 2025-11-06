package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.Account;
import com.ruanzh.sys.service.AccountService;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

import com.ruanzh.sys.entity.dto.AccountCR;
import com.ruanzh.sys.entity.dto.AccountCRToAccountMapper;
import com.ruanzh.sys.entity.dto.AccountUR;
import com.ruanzh.sys.entity.dto.AccountURToAccountMapper;


/**
 * 用户表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@RequestMapping("/account")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    private final AccountCRToAccountMapper crMapper;
    private final AccountURToAccountMapper urMapper;

    /**
     * 保存用户表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    public boolean add(@RequestBody  AccountCR cr ) {
        return accountService.save(crMapper.convert(cr));
    }

    /**
     * 根据主键删除用户表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    public boolean remove(@PathVariable Long id) {
        return accountService.removeById(id);
    }

    /**
     * 根据主键更新用户表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    public boolean update(@RequestBody  AccountUR ur ) {

        return accountService.updateById(urMapper.convert(ur));
    }

    /**
     * 查询所有用户表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    public List<Account> list() {
        return accountService.list();
    }

    /**
     * 根据主键获取用户表。
     *
     * @param id 用户表主键
     * @return 用户表详情
     */
    @GetMapping("getInfo/{id}")
    public Account getInfo(@PathVariable Long id) {
        return accountService.getById(id);
    }

    /**
     * 分页查询用户表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    public Page<Account> page(Page<Account> page) {
        return accountService.page(page);
    }

}
