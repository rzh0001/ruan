package com.ruanzh.base;

import com.mybatisflex.core.service.IService;

public class BaseCurdController<S extends IService<M>, M> extends BaseController {
    protected final S service;

    public BaseCurdController(S service) {
        this.service = service;
    }
}
