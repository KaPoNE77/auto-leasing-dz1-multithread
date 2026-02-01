package ru.bell.model;

import ru.bell.constant.PaymentStatus;

import java.math.BigDecimal;

/**
 * Модель платежа по договору лизинга.
 *
 * <p>Представляет отдельный платёж, содержащий его номер, сумму и текущий статус.</p>
 */
public class Payment {

    /**
     * Порядковый номер платежа.
     */
    private int paymentNumber;

    /**
     * Сумма платежа.
     */
    private BigDecimal amount;

    /**
     * Текущий статус платежа.
     */
    private PaymentStatus status;

    /**
     * Конструктор по умолчанию.
     */
    public Payment() {

    }

    /**
     * Создаёт платёж с указанным номером и суммой.
     *
     * <p>Статус платежа по умолчанию устанавливается как
     * {@link PaymentStatus#UNPAID}.</p>
     *
     * @param paymentNumber порядковый номер платежа
     * @param amount        сумма платежа
     */
    public Payment(int paymentNumber, BigDecimal amount) {
        this.paymentNumber = paymentNumber;
        this.amount = amount;
        this.status = PaymentStatus.UNPAID;
    }

    /**
     * Возвращает номер платежа.
     *
     * @return the payment number
     */
    public int getPaymentNumber() {
        return paymentNumber;
    }

    /**
     * Устанавливает номер платежа.
     *
     * @param paymentNumber the payment number
     */
    public void setPaymentNumber(int paymentNumber) {
        this.paymentNumber = paymentNumber;
    }

    /**
     * Возвращает сумму платежа.
     *
     * @return the amount
     */
    public BigDecimal getAmount() {
        return amount;
    }

    /**
     * Устанавливает сумму платежа.
     *
     * @param amount the amount
     */
    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    /**
     * Возвращает текущий статус платежа.
     *
     * @return the status
     */
    public PaymentStatus getStatus() {
        return status;
    }

    /**
     * Устанавливает статус платежа.
     *
     * @param status the status
     */
    public void setStatus(PaymentStatus status) {
        this.status = status;
    }
}
