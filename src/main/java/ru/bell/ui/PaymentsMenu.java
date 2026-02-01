package ru.bell.ui;

import ru.bell.model.Payment;
import ru.bell.services.LeasingContractService;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.List;
import java.util.Scanner;

import static ru.bell.constant.Constants.NOT_FOUND_REPEAT;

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
    /**
     * Форматтер для отображения денежных сумм.
     */
    private final DecimalFormat df = new DecimalFormat("0.00");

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
                    System.out.println("Зарегистрировать платёж: ");

                    System.out.println("Введите номер договора: ");
                    String contractNumber = scanner.nextLine();
                    boolean check = leasingContractService.checkContractStatus(contractNumber);
                    if (check) {
                        System.out.println("Все платежи выполнены. Договор закрыт.");
                        break;
                    }
                    Payment payment = leasingContractService.payNextPayment();

                    df.setRoundingMode(RoundingMode.HALF_UP);
                    String sumAmount = df.format(payment.getAmount());

                    System.out.printf("Текущий платеж: %s ₽ (месяц %s)", sumAmount,
                            payment.getPaymentNumber());

                    System.out.println("Введите сумму: ");
                    String sumOfPay = scanner.nextLine();

                    if (sumAmount.equals(sumOfPay)) {
                        leasingContractService.save();
                        leasingContractService.setClosedContractAfterLastPayment();
                        System.out.println("Платеж зачислен!");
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
