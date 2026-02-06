package ru.bell.services;

import ru.bell.constant.CarStatus;
import ru.bell.constant.LeasingContractStatus;
import ru.bell.constant.PaymentStatus;
import ru.bell.model.Car;
import ru.bell.model.Customer;
import ru.bell.model.LeasingContract;
import ru.bell.model.Payment;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import static java.lang.String.format;
import static java.lang.String.valueOf;
import static ru.bell.validate.InputValidation.customerValidation;
import static util.FormatUtils.formatRuble;
import static util.FormatUtils.formatRubleWithCents;
import static util.JsonFileUtils.readJsonArray;
import static util.JsonFileUtils.writeJsonArray;

/**
 * Сервис для работы с лизинговыми договорами.
 * <p>
 * Отвечает за:
 * <ul>
 *   <li>создание лизинговых договоров;</li>
 *   <li>расчёт ежемесячных платежей;</li>
 *   <li>формирование графика платежей;</li>
 *   <li>поиск и отображение информации по договорам;</li>
 *   <li>закрытие договоров после выполнения всех платежей;</li>
 *   <li>сохранение данных в JSON-файл.</li>
 * </ul>
 */
public class LeasingContractService {

    /**
     * Сервис для работы с автомобилями.
     */
    private final CarService carService;

    /**
     * Список всех лизинговых договоров.
     */
    private final List<LeasingContract> leasingContracts;

    /**
     * Список платежей текущего договора.
     */
    private List<Payment> payments;

    /**
     * Текущий активный договор.
     */
    private LeasingContract leasingContract;

    /**
     * Процентная ставка по договору (годовая).
     */
    private int rateConstatnt = 18;

    /**
     * Путь к JSON-файлу с договорами.
     */
    private final String path_to_leasing_contract_file = "src/main/leasing_contract.json";

    /**
     * Форматтер для отображения денежных значений.
     */
    private final DecimalFormat df = new DecimalFormat("0,00");

    /**
     * Создаёт экземпляр сервиса лизинговых договоров.
     * <p>
     * Загружает список договоров из JSON-файла.
     *
     * @param carService сервис автомобилей
     */
    public LeasingContractService(CarService carService) {
        this.carService = carService;
        leasingContracts = readJsonArray(path_to_leasing_contract_file, LeasingContract.class);
    }

    /**
     * Создаёт новый лизинговый договор.
     * <p>
     * В процессе:
     * <ul>
     *   <li>выполняется поиск автомобиля по VIN;</li>
     *   <li>рассчитывается ежемесячный платёж;</li>
     *   <li>формируется список платежей;</li>
     *   <li>автомобилю присваивается статус {@code IN_LEASING};</li>
     *   <li>договор сохраняется в файл.</li>
     * </ul>
     *
     * @param vin         VIN автомобиля
     * @param downPayment первоначальный взнос
     * @param duration    срок договора в месяцах
     * @param customer    клиент
     * @return созданный лизинговый договор
     */
    public LeasingContract addLeasingContract(String vin, BigDecimal downPayment, Integer duration, Customer customer) {
        int id = generateId();
        payments = new ArrayList<>();
        Car car = carService.searchCarFromVin(vin);
        BigDecimal monthPay = calculationRate(car, downPayment, duration);
        listOfPayments(monthPay, duration);
        LeasingContract newLeasingContract = new LeasingContract(id, duration, downPayment, rateConstatnt, car, customer, payments);
        car.setStatusAboutLeasing(CarStatus.IN_LEASING);
        carService.setLeasingStatus(car.getVin());
        leasingContracts.add(newLeasingContract);
        writeJsonArray(path_to_leasing_contract_file, leasingContracts);
        return newLeasingContract;
    }

    /**
     * Возвращает информацию по активному договору.
     *
     * @param number номер договора
     * @return список строк с информацией о договоре
     * либо сообщение об отсутствии договора
     */
    public List<String> getActivesContract(String number) {
        LeasingContract contract = findByNumber(number);
        if (contract != null) {

            return getContractInfoLines(contract);
        } else {
           return List.of("Договор не найден");
        }
    }

    /**
     * Возвращает историю договоров по имени клиента.
     *
     * @param name ФИО клиента
     * @return список номеров договоров либо сообщение,
     * если договоры не найдены
     */
    public List<String> getHistoryOfContractsForCustomer(String name) {
        if (!customerValidation(name)) {
            return List.of("Клиент не найден");
        }
        List<String> numberContract = leasingContracts.stream()
                .filter(c -> c.getCustomer() != null)
                .filter(c -> c.getCustomer().getName().equals(name))
                .map(LeasingContract::getNumber)// или getId()
                .map(x -> valueOf(x))
                .toList();
        return numberContract.isEmpty()? List.of("Договора не найдены"): numberContract;
    }

    /**
     * Метод считает ежемесячный платёж
     * @param car - объект автомобиль
     * @param downPayment - первоначальный взнос
     * @param duration - срок в месяцах
     * @return - возвращает расчитанный ежемесячный платёж в {@link BigDecimal}
     */

    private BigDecimal calculationRate(Car car, BigDecimal downPayment, Integer duration) {
        int months;
        try {
            months = duration;
            if (months <= 0) return null;
        } catch (NumberFormatException e) {
            return null;
        }
        BigDecimal credit = car.getPrice().subtract(downPayment);
        if (credit.signum() <= 0) return null;
        BigDecimal r = BigDecimal.valueOf(rateConstatnt)
                .divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP)
                .divide(BigDecimal.valueOf(12), 10, RoundingMode.HALF_UP);
        BigDecimal factor = BigDecimal.ONE.add(r).pow(months);
        return credit.multiply(
                        r.divide(
                                BigDecimal.ONE.subtract(BigDecimal.ONE.divide(factor, 10, RoundingMode.HALF_UP)),
                                10,
                                RoundingMode.HALF_UP
                        )
                )
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Формирует список платежей для договора.
     *
     * @param payment  размер ежемесячного платежа
     * @param duration срок договора в месяцах
     */
    public void listOfPayments (BigDecimal payment, Integer duration) {
        for (int i = 0; i < duration; i++) {
            payments.add(new Payment(i + 1, payment));
        }
    }

    /**
     * Возвращает сумму первого платежа в отформатированном виде.
     *
     * @return сумма первого платежа
     */
    public String getFirstPayment() {
        df.setRoundingMode(RoundingMode.HALF_UP);
        return df.format(payments.get(0).getAmount());
    }

    /**
     * Генерирует номер договора.
     *
     * @return новый номер договора
     */
    private Integer generateId() {
        if (leasingContracts.isEmpty()) {
            return 1;
        }
        return
                leasingContracts.getLast().getNumber() + 1;
    }

    /**
     * Метод изменяет статус договора на "Закрыт"
     */
    public void setClosedContractAfterLastPayment() {
        if (leasingContract.getPayments().stream()
                .filter(x -> x.getStatus() == PaymentStatus.UNPAID)
                .toList().isEmpty()) {
            leasingContract.setLeasingContractStatus(LeasingContractStatus.CLOSED);
            leasingContracts.add(leasingContract);
            save();
            System.out.println("Все платежи выполнены, договор закрыт.");
        }
    }

    /**
     * Возвращает список платежей по номеру договора.
     *
     * @param contractNumber номер договора
     * @return неизменяемый список платежей
     */
    public List<Payment> getPaymentsByContractNumber(String contractNumber) {
        LeasingContract contract = findByNumber(contractNumber);
        return List.copyOf(contract.getPayments());
    }

    /**
     * Возвращает список всех договоров.
     *
     * @return список договоров
     */
    public List<LeasingContract> getLeasingContracts() {
        return leasingContracts;
    }

    /**
     * Проверяет статус договора.
     *
     * @param numberContract номер договора
     * @return {@code true}, если договор закрыт
     */
    public boolean checkContractStatus(String numberContract) {
        leasingContract = findByNumber(numberContract);
        return leasingContract.getLeasingContractStatus().equals(LeasingContractStatus.CLOSED);
    }

    /**
     * Выполняет оплату следующего платежа по текущему договору.
     *
     * @return оплаченный платёж
     */
    public Payment peekNextPayment() {
        if (leasingContract == null) {
            System.out.println("Сначала выберите договор");
            return null;
        }
        return leasingContract.peekNextPayment();
    }

    public Payment payNextPayment() {
        if (leasingContract == null) {
            System.out.println("Сначала выберите договор");
            return null;
        }

        Payment paid = leasingContract.payNextPayment();
        if (paid == null) {
            System.out.println("Неоплаченных платежей нет");
            return null;
        }
        return paid;
    }

    /**
     * Ищет договор по номеру.
     *
     * @param number номер договора
     * @return найденный договор или {@code null}
     */
    private LeasingContract findByNumber(String number) {
        return leasingContracts.stream()
                .filter(c -> valueOf(c.getNumber()).equals(number))
                .findFirst()
                .orElse(null);
    }

    /**
     * Сохраняет список договоров в JSON-файл.
     */
    public void save() {
        writeJsonArray(path_to_leasing_contract_file, leasingContracts);
    }

    /**
     * Формирует текстовое представление информации о договоре.
     *
     * @param contract договор
     * @return список строк с информацией
     */
    public List<String> getContractInfoLines(LeasingContract contract) {

        List<String> lines = new ArrayList<>();
        lines.add("=== ДОГОВОР %s ===".formatted(contract.getNumber()));
        lines.add("Клиент:");
        lines.add("ФИО: " + contract.getCustomer().getName());
        lines.add("ID: " + contract.getCustomer().getId());
        lines.add("Телефон: " + contract.getCustomer().getPhone());
        lines.add("Паспорт: " + contract.getCustomer().getPassport().replaceFirst("(\\d{4})(\\d+)", "$1 $2"));
        lines.add("Автомобиль:");
        lines.add("Марка: " + contract.getCar().getBrand());
        lines.add("Модель: " + contract.getCar().getModel());
        lines.add("VIN: " + contract.getCar().getVin());
        lines.add("Стоимость: " + formatRuble(contract.getCar().getPrice()));
        lines.add("Взнос: " + formatRuble(contract.getDownPayment()));
        lines.add("Ставка: " + contract.getRate() + "% годовых");
        lines.add("Срок: " + contract.getDuration() + " мес.");
        lines.add("Платежи:");
        lines.addAll(getPaymentInfoLines(contract.getPayments()));
        return lines;
    }

    /**
     * Формирует список строк с информацией о платежах.
     *
     * @param payments список платежей
     * @return список строк
     */
    public List<String> getPaymentInfoLines(List<Payment> payments) {
        List<String> lines = new ArrayList<>();
        for (Payment p : payments) {
            lines.add(formatPayment(p));
        }
        return lines;
    }

    /**
     * Форматирует информацию о платеже.
     *
     * @param payment платёж
     * @return строковое представление платежа
     */
    private String formatPayment(Payment payment) {
        return format("%s. %s [%s]",
                payment.getPaymentNumber(),
                formatRubleWithCents(payment.getAmount()),
                payment.getStatus() == PaymentStatus.UNPAID
                        ? "не оплачен"
                        : "оплачен");
    }
}
