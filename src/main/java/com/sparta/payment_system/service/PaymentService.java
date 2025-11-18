package com.sparta.payment_system.service;

import com.sparta.payment_system.client.PortOneClient;
import com.sparta.payment_system.dto.request.PaymentVerifyRequest;
import com.sparta.payment_system.dto.response.PaymentResponse;
import com.sparta.payment_system.entity.Order;
import com.sparta.payment_system.entity.Payment;
import com.sparta.payment_system.exception.ErrorCode;
import com.sparta.payment_system.exception.PaymentException;
import com.sparta.payment_system.exception.ResourceNotFoundException;
import com.sparta.payment_system.repository.OrderRepository;
import com.sparta.payment_system.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentService {

    private final PortOneClient portOneClient;
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;

    @Transactional
    public Mono<PaymentResponse> verifyAndSavePayment(PaymentVerifyRequest request) {
        log.info("Verifying payment - impUid: {}, orderId: {}", request.getImpUid(), request.getOrderId());

        return portOneClient.getAccessToken()
                .flatMap(accessToken -> verifyPaymentWithPortOne(request, accessToken))
                .map(paymentDetails -> savePaymentFromDetails(request, paymentDetails))
                .doOnSuccess(payment -> log.info("Payment verified and saved: {}", payment.getPaymentId()))
                .doOnError(error -> log.error("Payment verification failed for impUid: {}", request.getImpUid(), error));
    }

    public PaymentResponse getPaymentById(Long paymentId) {
        log.debug("Fetching payment with ID: {}", paymentId);
        Payment payment = findPaymentByIdOrThrow(paymentId);
        return PaymentResponse.from(payment);
    }

    public PaymentResponse getPaymentByImpUid(String impUid) {
        log.debug("Fetching payment with impUid: {}", impUid);
        Payment payment = paymentRepository.findByImpUid(impUid)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PAYMENT_NOT_FOUND, impUid));
        return PaymentResponse.from(payment);
    }

    public List<PaymentResponse> getPaymentsByOrderId(String orderId) {
        log.debug("Fetching payments for order: {}", orderId);
        return paymentRepository.findByOrderOrderId(orderId).stream()
                .map(PaymentResponse::from)
                .collect(Collectors.toList());
    }

    public List<PaymentResponse> getPaymentsByStatus(Payment.PaymentStatus status) {
        log.debug("Fetching payments by status: {}", status);
        return paymentRepository.findByStatus(status).stream()
                .map(PaymentResponse::from)
                .collect(Collectors.toList());
    }

    public List<PaymentResponse> getAllPayments() {
        log.debug("Fetching all payments");
        return paymentRepository.findAll().stream()
                .map(PaymentResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional
    public Mono<Boolean> verifyPayment(String paymentId) {
        log.info("Verifying payment with ID: {}", paymentId);

        return portOneClient.getAccessToken()
                .flatMap(accessToken -> portOneClient.getPaymentDetails(paymentId, accessToken))
                .map(paymentDetails -> {
                    try {
                        validatePaymentStatus(paymentDetails);

                        // Payment 엔티티 업데이트
                        Payment payment = paymentRepository.findByImpUid(paymentId)
                                .orElseGet(() -> {
                                    Payment newPayment = new Payment();
                                    newPayment.setImpUid(paymentId);
                                    return newPayment;
                                });

                        payment.setStatus(Payment.PaymentStatus.PAID);
                        payment.setPaidAt(LocalDateTime.now());
                        payment.setAmount(extractAmount(paymentDetails));
                        payment.setPaymentMethod(extractPaymentMethod(paymentDetails));

                        paymentRepository.save(payment);

                        log.info("Payment verified successfully: {}", paymentId);
                        return true;
                    } catch (Exception e) {
                        log.error("Payment verification failed: {}", e.getMessage());
                        return false;
                    }
                })
                .onErrorReturn(false);
    }

    @Transactional
    public Mono<Boolean> cancelPayment(String impUid, String reason) {
        log.info("Cancelling payment: {} with reason: {}", impUid, reason);

        return portOneClient.getAccessToken()
                .flatMap(accessToken -> portOneClient.cancelPayment(impUid, accessToken))
                .map(cancelResult -> {
                    try {
                        Payment payment = paymentRepository.findByImpUid(impUid)
                                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PAYMENT_NOT_FOUND, impUid));

                        payment.setStatus(Payment.PaymentStatus.FAILED);
                        paymentRepository.save(payment);

                        log.info("Payment cancelled successfully: {}", impUid);
                        return true;
                    } catch (Exception e) {
                        log.error("Payment cancellation failed: {}", e.getMessage());
                        return false;
                    }
                })
                .onErrorReturn(false);
    }

    public List<PaymentResponse> getPaidPaymentsByUserOrders(List<String> orderIds) {
        log.debug("Fetching PAID payments for orders: {}", orderIds);
        return paymentRepository.findByOrderIdInAndStatus(orderIds, Payment.PaymentStatus.PAID).stream()
                .map(PaymentResponse::from)
                .collect(Collectors.toList());
    }

    private Mono<Map<String, Object>> verifyPaymentWithPortOne(PaymentVerifyRequest request, String accessToken) {
        return portOneClient.getPaymentDetails(request.getImpUid(), accessToken)
                .map(paymentDetails -> {
                    validatePaymentStatus(paymentDetails);
                    validatePaymentAmount(paymentDetails, request.getAmount());
                    return paymentDetails;
                });
    }

    private PaymentResponse savePaymentFromDetails(PaymentVerifyRequest request, Map<String, Object> paymentDetails) {
        Order order = findOrderByIdOrThrow(request.getOrderId());

        Payment payment = paymentRepository.findByImpUid(request.getImpUid())
                .orElseGet(Payment::new);

        updatePaymentFromDetails(payment, order, request, paymentDetails);

        Payment savedPayment = paymentRepository.save(payment);
        updateOrderStatus(order);

        return PaymentResponse.from(savedPayment);
    }

    private void updatePaymentFromDetails(Payment payment, Order order, PaymentVerifyRequest request, Map<String, Object> paymentDetails) {
        payment.setOrder(order);
        payment.setImpUid(request.getImpUid());
        payment.setAmount(request.getAmount());
        payment.setStatus(Payment.PaymentStatus.PAID);
        payment.setPaidAt(LocalDateTime.now());
        payment.setPaymentMethod(extractPaymentMethod(paymentDetails));
    }

    private void validatePaymentStatus(Map<String, Object> paymentDetails) {
        String status = (String) paymentDetails.get("status");

        if (status == null || !isPaidStatus(status)) {
            throw new PaymentException(ErrorCode.PAYMENT_NOT_COMPLETED, "status: " + status);
        }
    }

    private boolean isPaidStatus(String status) {
        return "PAID".equalsIgnoreCase(status) || "paid".equalsIgnoreCase(status);
    }

    private void validatePaymentAmount(Map<String, Object> paymentDetails, BigDecimal expectedAmount) {
        BigDecimal actualAmount = extractAmount(paymentDetails);

        if (actualAmount.compareTo(expectedAmount) != 0) {
            throw new PaymentException(ErrorCode.PAYMENT_AMOUNT_MISMATCH,
                    String.format("Expected: %s, Actual: %s", expectedAmount, actualAmount));
        }
    }

    private BigDecimal extractAmount(Map<String, Object> paymentDetails) {
        Map<String, Object> amountInfo = (Map<String, Object>) paymentDetails.get("amount");

        if (amountInfo == null) {
            throw new PaymentException(ErrorCode.INVALID_PAYMENT_DATA, "Amount information is missing");
        }

        Object totalObj = amountInfo.get("total");

        if (totalObj instanceof Number) {
            return BigDecimal.valueOf(((Number) totalObj).doubleValue());
        }

        if (totalObj instanceof String) {
            try {
                return new BigDecimal((String) totalObj);
            } catch (NumberFormatException e) {
                throw new PaymentException(ErrorCode.INVALID_PAYMENT_DATA, "Invalid amount format");
            }
        }

        throw new PaymentException(ErrorCode.INVALID_PAYMENT_DATA, "Invalid amount type");
    }

    private String extractPaymentMethod(Map<String, Object> paymentDetails) {
        Object method = paymentDetails.get("payMethod");

        if (method == null) {
            method = paymentDetails.get("method");
        }

        return method instanceof String ? (String) method : "UNKNOWN";
    }

    private void validatePaymentCancellable(Payment payment) {
        if (payment.getStatus() != Payment.PaymentStatus.PAID) {
            throw new PaymentException(ErrorCode.PAYMENT_NOT_COMPLETED,
                    "Cannot cancel payment with status: " + payment.getStatus());
        }
    }

    private void updatePaymentStatusToFailed(Payment payment) {
        payment.setStatus(Payment.PaymentStatus.FAILED);
        paymentRepository.save(payment);
    }

    private void updateOrderStatus(Order order) {
        order.setStatus(Order.OrderStatus.COMPLETED);
        orderRepository.save(order);
    }

    private Payment findPaymentByIdOrThrow(Long paymentId) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PAYMENT_NOT_FOUND, String.valueOf(paymentId)));
    }

    private Order findOrderByIdOrThrow(String orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.ORDER_NOT_FOUND, orderId));
    }
}
