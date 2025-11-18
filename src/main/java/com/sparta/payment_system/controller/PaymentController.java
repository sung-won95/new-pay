package com.sparta.payment_system.controller;

import com.sparta.payment_system.dto.response.PaymentResponse;
import com.sparta.payment_system.entity.Payment;
import com.sparta.payment_system.service.OrderService;
import com.sparta.payment_system.service.PaymentService;
import com.sparta.payment_system.dto.PaymentRequestDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/payments")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final OrderService orderService;

    // 결제 완료 검증 API
    @PostMapping("/complete")
    public Mono<ResponseEntity<String>> completePayment(@RequestBody Map<String, String> request) {
        String paymentId = request.get("paymentId");
        System.out.println("결제 완료 검증 요청 받음 - Payment ID: " + paymentId);

        return paymentService.verifyPayment(paymentId)
                .map(isSuccess -> {
                    if (isSuccess) {
                        return ResponseEntity.ok("Payment verification successful.");
                    } else {
                        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Payment verification failed.");
                    }
                });
    }

    // 결제 취소 API
    @PostMapping("/cancel")
    public Mono<ResponseEntity<String>> cancelPaymentByPaymentId(@RequestBody Map<String, String> request) {
        String paymentId = request.get("paymentId");
        String reason = request.getOrDefault("reason", "사용자 요청에 의한 취소");

        return paymentService.cancelPayment(paymentId, reason)
                .map(isSuccess -> {
                    if (isSuccess) {
                        return ResponseEntity.ok("Payment cancellation successful.");
                    } else {
                        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Payment cancellation failed.");
                    }
                });
    }

    // PAID 상태의 결제 목록 조회 (환불 가능한 결제들)
    @GetMapping("/paid")
    public ResponseEntity<List<PaymentResponse>> getPaidPayments() {
        try {
            List<PaymentResponse> paidPayments = paymentService.getPaymentsByStatus(Payment.PaymentStatus.PAID);
            return ResponseEntity.ok(paidPayments);
        } catch (Exception e) {
            System.err.println("PAID 결제 목록 조회 오류: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // 특정 사용자의 PAID 결제 목록 조회
    @GetMapping("/paid/user/{userId}")
    public ResponseEntity<List<PaymentResponse>> getPaidPaymentsByUser(@PathVariable Long userId) {
        try {
            // 주문을 통해 사용자별 결제 조회
            List<String> orderIds = orderService.getOrdersByUserId(userId).stream()
                    .map(order -> order.getOrderId())
                    .collect(Collectors.toList());

            List<PaymentResponse> paidPayments = paymentService.getPaidPaymentsByUserOrders(orderIds);
            return ResponseEntity.ok(paidPayments);
        } catch (Exception e) {
            System.err.println("사용자별 PAID 결제 목록 조회 오류: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // 통합 결제 요청 API (주문 + 결제 정보를 함께 처리)
    @PostMapping("/request")
    public ResponseEntity<String> requestPayment(@RequestBody PaymentRequestDto paymentRequest) {
        try {
            // 이 엔드포인트는 레거시 API로, 새로운 API 사용을 권장합니다.
            // TODO: OrderService의 createOrder 메서드를 사용하도록 리팩토링 필요
            System.err.println("경고: 레거시 결제 요청 API입니다. 새로운 API 사용을 권장합니다.");
            return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED)
                    .body("This endpoint is deprecated. Please use the new payment flow.");

        } catch (Exception e) {
            System.err.println("결제 요청 처리 중 오류 발생: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Payment request processing failed: " + e.getMessage());
        }
    }
}
