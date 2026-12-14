package gym.services;

import gym.models.Payment;
import gym.models.PaymentMethod;
import gym.storage.FileRepository;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class PaymentService {
    private final FileRepository<Payment> repository;
    private final List<Payment> payments;

    public PaymentService(FileRepository<Payment> repository) throws IOException {
        this.repository = repository;
        this.payments = repository.load();
    }

    public Payment recordPayment(String memberId, String subscriptionId, BigDecimal amount, PaymentMethod method)
            throws IOException {
        Payment payment = new Payment(Ids.create("PAY"), memberId, subscriptionId, amount, method, LocalDateTime.now());
        payments.add(payment);
        repository.save(payments);
        return payment;
    }

    public List<Payment> listPayments() { return List.copyOf(payments); }

    public List<Payment> paymentsBetween(LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from)) {
            throw new IllegalArgumentException("Payment date range is invalid.");
        }
        return payments.stream().filter(payment -> {
            LocalDate date = payment.getPaidAt().toLocalDate();
            return !date.isBefore(from) && !date.isAfter(to);
        }).toList();
    }
}
