package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.dto.SysAccountQueryDto;
import com.ruanzh.sys.entity.vo.SysAccountVO;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.sys.service.biz.SysVoConverter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * record 查询 DTO 分页参数为 null 时，控制器分页接口不得 NPE（回归批次2 遗留）。
 */
class SysAccountControllerPageTest {

    @SuppressWarnings("unchecked")
    @Test
    void page_withNullPageNumAndPageSize_doesNotThrowNpeAndUsesDefaults() {
        SysAccountService accountService = mock(SysAccountService.class);
        SysAccountBizService accountBizService = mock(SysAccountBizService.class);
        SysVoConverter converter = mock(SysVoConverter.class);
        SysAccountController controller = new SysAccountController(accountService, accountBizService, converter);

        Page<SysAccount> emptyResult = new Page<>(1, 10);
        when(accountService.pageWithQuery(any(Page.class), any(SysAccountQueryDto.class))).thenReturn(emptyResult);
        when(converter.toAccountVOPage(emptyResult)).thenReturn(new Page<>(List.<SysAccountVO>of(), 1, 10, 0));

        // 请求未带 pageNum/pageSize（record 组件全 null）——修复前 new Page<>(null, null) 会 NPE
        SysAccountQueryDto query = new SysAccountQueryDto(
                null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null);

        Page<SysAccountVO> result = controller.page(query);

        assertNotNull(result);
        ArgumentCaptor<Page<SysAccount>> pageCaptor = ArgumentCaptor.forClass(Page.class);
        verify(accountService).pageWithQuery(pageCaptor.capture(), any(SysAccountQueryDto.class));
        assertEquals(1, pageCaptor.getValue().getPageNumber(), "null 页码应兜底为 1");
        assertEquals(10, pageCaptor.getValue().getPageSize(), "null 页大小应兜底为 10");
    }
}
