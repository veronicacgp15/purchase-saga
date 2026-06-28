package com.example.saga.payment.service;

import com.example.saga.common.commands.ProcessPaymentCommand;
import com.example.saga.common.commands.RefundPaymentCommand;
import com.example.saga.common.events.PaymentFailedEvent;
import com.example.saga.common.events.PaymentProcessedEvent;
import com.example.saga.common.events.PaymentRefundedEvent;
import com.example.saga.payment.domain.Payment;
import com.example.saga.payment.kafka.PaymentEventProducer;
import com.example.saga.payment.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;
    private final IdempotencyService idempotencyService;
    private final PaymentEventProducer eventProducer;
    private final String failToken;

    public PaymentService(
            PaymentRepository paymentRepository,
            IdempotencyService idempotencyService,
            PaymentEventProducer eventProducer,
            @Value("${saga.payment.fail-token:FAIL}") String failToken) {
        this.paymentRepository = paymentRepository;
        this.idempotencyService = idempotencyService;
        this.eventProducer = eventProducer;
        this.failToken = failToken;
    }

    @Transactional
    public void processPayment(ProcessPaymentCommand cmd) {
        if (skipIfDuplicate(cmd.eventId())) {
            return;
        }

        if (failToken.equalsIgnoreCase(cmd.paymentToken())) {
            idempotencyService.markProcessed(cmd.eventId(), cmd.sagaId());
            eventProducer.publish(new PaymentFailedEvent(
                    cmd.sagaId(),
                    UUID.randomUUID(),
                    cmd.orderId(),
                    "Payment declined by gateway"));
            log.warn("Payment failed for saga {}", cmd.sagaId());
            return;
        }

        Payment payment = Payment.processed(cmd.sagaId(), cmd.orderId(), cmd.customerId(), cmd.amount());
        paymentRepository.save(payment);
        idempotencyService.markProcessed(cmd.eventId(), cmd.sagaId());
        eventProducer.publish(new PaymentProcessedEvent(
                cmd.sagaId(), UUID.randomUUID(), cmd.orderId(), payment.getId()));
        log.info("Payment {} processed for saga {}", payment.getId(), cmd.sagaId());
    }

    @Transactional
    public void refundPayment(RefundPaymentCommand cmd) {
        if (skipIfDuplicate(cmd.eventId())) {
            return;
        }

        Payment payment = requirePayment(cmd.paymentId());
        payment.markRefunded();
        paymentRepository.save(payment);

        idempotencyService.markProcessed(cmd.eventId(), cmd.sagaId());
        eventProducer.publish(new PaymentRefundedEvent(
                cmd.sagaId(), UUID.randomUUID(), cmd.orderId(), cmd.paymentId()));
        log.info("Payment refunded for saga {}", cmd.sagaId());
    }

    private boolean skipIfDuplicate(UUID eventId) {
        if (idempotencyService.alreadyProcessed(eventId)) {
            log.info("Duplicate command ignored: {}", eventId);
            return true;
        }
        return false;
    }

    private Payment requirePayment(UUID paymentId) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalStateException("Payment not found: " + paymentId));
    }
}
