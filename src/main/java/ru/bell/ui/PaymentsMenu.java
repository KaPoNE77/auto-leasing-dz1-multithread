package ru.bell.ui;

import ru.bell.model.Payment;
import ru.bell.services.LeasingContractService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

import static ru.bell.constant.Constants.NOT_FOUND_REPEAT;
import static ru.bell.validate.InputValidation.changeDotOnComma;
import static ru.bell.validate.InputValidation.normalize;
import static util.FormatUtils.formatRuble;
import static util.FormatUtils.formatRubleWithCents;

/**
 * Консольное меню для работы с платежами по лизинговым договорам.
 * <p>
 * Обеспечивает пользовательский интерфейс для:
 * <ul>
 *   <li>регистрации очередного платежа по договору;</li>
 *   <li>просмотра истории платежей по договору.</li>
 * </ul>
 * Взаимодействие с бизнес-логикой осуществляется
 * через {@link LeasingContractService}.
 */
public class PaymentsMenu {

    /**
     * Сканер для чтения пользовательского ввода из консоли.
     */
    private final Scanner scanner = new Scanner(System.in);

    DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale("ru", "RU"));
    DecimalFormat df = new DecimalFormat("0.00", symbols);



    /**
     * Форматтер для отображения денежных сумм.
     */
//    private final DecimalFormat df = new DecimalFormat("0,00");

    /**
     * Сервис для работы с лизинговыми договорами и платежами.
     */
    private final LeasingContractService leasingContractService;

    /**
     * Создаёт экземпляр меню платежей.
     *
     * @param leasingContractService сервис лизинговых договоров
     */
    public PaymentsMenu(LeasingContractService leasingContractService) {
        this.leasingContractService = leasingContractService;
    }

    /**
     * Выводит текст меню работы с платежами.
     */
    public void viewPaymentMenu() {
        System.out.println("""
                
                   === ПЛАТЕЖИ ===
                1. Зарегистрировать платеж
                2. История по договору
                0. Назад
                  Выберите действие:
                """);
    }

    /**
     * Запускает основной цикл меню платежей.
     * <p>
     * В зависимости от выбора пользователя:
     * <ul>
     *   <li>регистрируется очередной платёж по договору;</li>
     *   <li>отображается история платежей по договору.</li>
     * </ul>
     * Цикл завершается при выборе пункта «0».
     */
    public void paymentMenu() {
        boolean runner = true;

        while (runner) {
            viewPaymentMenu();

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1:
                    System.out.println("Введите номер договора: ");
                    String contractNumber = scanner.nextLine();

                    boolean closed = leasingContractService.checkContractStatus(contractNumber);
                    if (closed) {
                        System.out.println("Все платежи выполнены. Договор закрыт.");
                        break;
                    }

                    Payment payment = leasingContractService.peekNextPayment();
                    if (payment == null) {
                        System.out.println("Нет неоплаченных платежей");
                        break;
                    }

                    System.out.printf("Текущий платёж: %s (месяц %s)%n", formatRubleWithCents(payment.getAmount()),
                            payment.getPaymentNumber());

                    System.out.println("Введите сумму: ");
                    String raw = scanner.nextLine().trim().replace(",", ".");
                    BigDecimal input;
                    try {
                        input = new BigDecimal(raw);
                    } catch (NumberFormatException e) {
                        System.out.println("Некорректная сумма");
                        break;
                    }
                    if (payment.getAmount().compareTo(input) == 0) {
                        Payment paid = leasingContractService.payNextPayment();
                        leasingContractService.save();
                        leasingContractService.setClosedContractAfterLastPayment();
                        System.out.println("Платёж зачислен!");
                    } else {
                        System.out.println("Платёж НЕ зачислен");
                    }
                    break;
                case 2:
                    System.out.println("Введите номер договора: ");
                    String contractViewed = scanner.nextLine();

                    List<Payment> payments =
                            leasingContractService.getPaymentsByContractNumber(contractViewed);
                    List<String> prints = leasingContractService.getPaymentInfoLines(payments);
                    prints.forEach(System.out::println);
                    break;
                case 0:
                    runner = false;
                    break;
                default:
                    System.out.println(NOT_FOUND_REPEAT);
            }
        }
    }
}
