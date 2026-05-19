package com.lin.hstrade.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.hstrade.domain.dto.AdminOrderQueryDTO;
import com.lin.hstrade.domain.dto.AdminRefundApproveDTO;
import com.lin.hstrade.domain.dto.MerchantOrderQueryDTO;
import com.lin.hstrade.domain.dto.OrderCancelDTO;
import com.lin.hstrade.domain.dto.OrderCompleteDTO;
import com.lin.hstrade.domain.dto.OrderConfirmDTO;
import com.lin.hstrade.domain.dto.OrderCreateDTO;
import com.lin.hstrade.domain.dto.OrderPayDTO;
import com.lin.hstrade.domain.dto.OrderPreviewDTO;
import com.lin.hstrade.domain.dto.OrderQueryDTO;
import com.lin.hstrade.domain.dto.OrderRefundDTO;
import com.lin.hstrade.domain.dto.OrderServeDTO;
import com.lin.hstrade.domain.dto.PaymentCallbackDTO;
import com.lin.hstrade.domain.po.TradeOrder;
import com.lin.hstrade.domain.vo.InternalAppointmentOrderVO;
import com.lin.hstrade.domain.vo.MerchantOrderListItemVO;
import com.lin.hstrade.domain.vo.InternalTradeOrderVO;
import com.lin.hstrade.domain.vo.OrderCreateVO;
import com.lin.hstrade.domain.vo.OrderDetailVO;
import com.lin.hstrade.domain.vo.OrderListItemVO;
import com.lin.hstrade.domain.vo.OrderPreviewVO;
import com.lin.hstrade.domain.vo.PayVO;
import com.lin.hstrade.domain.vo.RefundVO;
import com.lin.hstrade.response.PageResult;

import java.util.List;
import java.util.Map;

public interface ITradeOrderService extends IService<TradeOrder> {

    OrderPreviewVO previewOrder(OrderPreviewDTO request);

    OrderCreateVO createOrder(OrderCreateDTO request);

    OrderCreateVO getCreateRequestStatus(String requestId);

    PageResult<OrderListItemVO> queryMyOrders(OrderQueryDTO request);

    OrderDetailVO getOrderDetail(Long orderId);

    PayVO payOrder(Long orderId, OrderPayDTO request);

    void cancelOrder(Long orderId, OrderCancelDTO request);

    RefundVO applyRefund(Long orderId, OrderRefundDTO request);

    PageResult<MerchantOrderListItemVO> queryMerchantOrders(MerchantOrderQueryDTO request);

    void confirmOrder(Long orderId, OrderConfirmDTO request);

    void serveOrder(Long orderId, OrderServeDTO request);

    void completeOrder(Long orderId, OrderCompleteDTO request);

    void handlePaymentCallback(String channel, PaymentCallbackDTO request);

    PageResult<OrderDetailVO> queryAdminOrders(AdminOrderQueryDTO request);

    void cancelByAdmin(Long orderId, OrderCancelDTO request);

    RefundVO approveRefund(Long orderId, AdminRefundApproveDTO request);

    InternalTradeOrderVO getInternalOrderDetail(Long orderId);

    Map<Long, InternalAppointmentOrderVO> queryInternalOrdersByAppointmentIds(List<Long> appointmentIds);
}
