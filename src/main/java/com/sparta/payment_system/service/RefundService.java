package com.sparta.payment_system.service;

import com.sparta.payment_system.dto.request.RefundCreateRequest;
import com.sparta.payment_system.dto.response.RefundResponse;
import com.sparta.payment_system.entity.Payment;
import com.sparta.payment_system.entity.Refund;
import com.sparta.payment_system.exception.ErrorCode;
import com.sparta.payment_system.exception.PaymentException;
import com.sparta.payment_system.exception.ResourceNotFoundException;
import com.sparta.payment_system.repository.PaymentRepository;
import com.sparta.payment_system.repository.RefundRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RefundService {

    private final RefundRepository refundRepository;
    private final PaymentRepository paymentRepository;

    @Transactional
    public RefundResponse createRefund(RefundCreateRequest request) {
        log.info("Creating refund for payment: {}", request.getPaymentId());

        Payment payment = findPaymentByIdOrThrow(request.getPaymentId());

        validateRefundEligibility(payment);

        BigDecimal refundAmount = determineRefundAmount(request.getAmount(), payment);

        validateRefundAmount(payment, refundAmount);

        Refund refund = buildRefund(payment, request, refundAmount);
        Refund savedRefund = refundRepository.save(refund);

        updatePaymentStatus(payment, refundAmount);

        log.info("Refund created with ID: {}", savedRefund.getRefundId());

        return RefundResponse.from(savedRefund);
    }

    public RefundResponse getRefundById(Long refundId) {
        log.debug("Fetching refund with ID: {}", refundId);
        Refund refund = findRefundByIdOrThrow(refundId);
        return RefundResponse.from(refund);
    }

    public List<RefundResponse> getRefundsByPaymentId(Long paymentId) {
        log.debug("Fetching refunds for payment: {}", paymentId);
        return refundRepository.findByPaymentPaymentId(paymentId).stream()
                .map(RefundResponse::from)
                .collect(Collectors.toList());
    }

    public List<RefundResponse> getAllRefunds() {
        log.debug("Fetching all refunds");
        return refundRepository.findAll().stream()
                .map(RefundResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional
    public RefundResponse updateRefundStatus(Long refundId, Refund.RefundStatus status) {
        log.info("Updating refund {} status to: {}", refundId, status);

        Refund refund = findRefundByIdOrThrow(refundId);
        refund.setStatus(status);

        if (status == Refund.RefundStatus.COMPLETED) {
            refund.setProcessedAt(LocalDateTime.now());
        }

        Refund updatedRefund = refundRepository.save(refund);
        log.info("Refund status updated: {}", refundId);

        return RefundResponse.from(updatedRefund);
    }

    private Refund buildRefund(Payment payment, RefundCreateRequest request, BigDecimal refundAmount) {
        Refund refund = new Refund();
        refund.setPayment(payment);
        refund.setAmount(refundAmount);
        refund.setReason(request.getReason());
        refund.setStatus(Refund.RefundStatus.PENDING);
        refund.setCustomerName(request.getCustomerName());
        refund.setCustomerEmail(request.getCustomerEmail());
        refund.setCustomerPhone(request.getCustomerPhone());

        return refund;
    }

    private void validateRefundEligibility(Payment payment) {
        if (payment.getStatus() != Payment.PaymentStatus.PAID &&
                payment.getStatus() != Payment.PaymentStatus.PARTIALLY_REFUNDED) {
            throw new PaymentException(ErrorCode.REFUND_NOT_ALLOWED,
                    "결제 상태: " + payment.getStatus());
        }
    }

    private BigDecimal determineRefundAmount(BigDecimal requestedAmount, Payment payment) {
        return requestedAmount != null ? requestedAmount : payment.getAmount();
    }

    private void validateRefundAmount(Payment payment, BigDecimal refundAmount) {
        BigDecimal totalRefunded = calculateTotalRefunded(payment);
        BigDecimal availableAmount = payment.getAmount().subtract(totalRefunded);

        if (refundAmount.compareTo(availableAmount) > 0) {
            throw new PaymentException(ErrorCode.REFUND_AMOUNT_EXCEEDED,
                    String.format("사용 가능: %s, 요청: %s", availableAmount, refundAmount));
        }
    }

    private BigDecimal calculateTotalRefunded(Payment payment) {
        List<Refund> completedRefunds = refundRepository.findByPaymentPaymentId(payment.getPaymentId())
                .stream()
                .filter(r -> r.getStatus() == Refund.RefundStatus.COMPLETED)
                .collect(Collectors.toList());

        return completedRefunds.stream()
                .map(Refund::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void updatePaymentStatus(Payment payment, BigDecimal refundAmount) {
        BigDecimal totalRefunded = calculateTotalRefunded(payment).add(refundAmount);

        if (totalRefunded.compareTo(payment.getAmount()) >= 0) {
            payment.setStatus(Payment.PaymentStatus.REFUNDED);
            log.info("Payment {} fully refunded", payment.getPaymentId());
        } else {
            payment.setStatus(Payment.PaymentStatus.PARTIALLY_REFUNDED);
            log.info("Payment {} partially refunded", payment.getPaymentId());
        }

        paymentRepository.save(payment);
    }

    private Payment findPaymentByIdOrThrow(Long paymentId) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PAYMENT_NOT_FOUND, String.valueOf(paymentId)));
    }

    private Refund findRefundByIdOrThrow(Long refundId) {
        return refundRepository.findById(refundId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.REFUND_NOT_FOUND, String.valueOf(refundId)));
    }
}
