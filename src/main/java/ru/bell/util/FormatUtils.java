package ru.bell.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Утилитный класс для форматирования денежных сумм.
 * <p>
 * Предоставляет статические методы для преобразования
 * значений {@link BigDecimal} в строковое представление
 * в валюте российского рубля.
 * <p>
 * Класс не хранит состояние и не предназначен
 * для создания экземпляров.
 */
public final class FormatUtils {

    /**
     * Закрытый конструктор.
     * <p>
     * Предотвращает создание экземпляров утилитного класса.
     */
    private FormatUtils() {
    }

    /**
     * Форматирует денежную сумму в рублях без копеек.
     * <p>
     * Использует локаль {@code ru_RU} и валютный формат.
     * Дробная часть отбрасывается.
     *
     * @param amount денежная сумма
     * @return строковое представление суммы в рублях
     * без дробной части
     */
    public static String formatRuble(BigDecimal amount) {
        if (amount == null) return "0 ₽";
        NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("ru", "RU"));
        format.setMaximumFractionDigits(0);
        format.setMinimumFractionDigits(0);
        return format.format(amount);
    }

    /**
     * Форматирует денежную сумму в рублях с копейками.
     * <p>
     * Использует локаль {@code ru_RU} и валютный формат.
     * Дробная часть всегда содержит две цифры.
     *
     * @param amount денежная сумма
     * @return строковое представление суммы в рублях
     * с двумя знаками после запятой
     */
    public static String formatRubleWithCents(BigDecimal amount) {
        if (amount == null) return "0,00 ₽";
        NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("ru", "RU"));
        format.setMaximumFractionDigits(2);
        format.setMinimumFractionDigits(2);
        return format.format(amount);
    }
}
