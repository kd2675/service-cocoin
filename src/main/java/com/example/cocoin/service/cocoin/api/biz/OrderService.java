package com.example.cocoin.service.cocoin.api.biz;

import com.example.cocoin.database.pub.dto.OrderDTO;
import com.example.cocoin.service.cocoin.api.dto.DelOrderDTO;
import com.example.cocoin.service.cocoin.api.dto.InsOrderDTO;
import org.example.database.database.auth.context.UserContext;
import org.example.database.database.auth.entity.UserEntity;

public interface OrderService {
    OrderDTO order(InsOrderDTO insOrderDTO, UserContext userContext);
    void cancel(DelOrderDTO delOrderDTO, UserContext userContext);
}
