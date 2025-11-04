package com.ruanzh.base;

import com.mybatisflex.core.service.IService;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class BaseCurdController<S extends IService<M>, M> extends BaseController {
    protected final S service;
}
