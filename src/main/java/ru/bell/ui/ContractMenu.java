package ru.bell.ui;

import ru.bell.model.Car;
import ru.bell.model.Customer;
import ru.bell.model.LeasingContract;
import ru.bell.services.CarService;
import ru.bell.services.CustomerService;
import ru.bell.services.LeasingContractService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Scanner;

import static ru.bell.constant.Constants.NOT_FOUND_REPEAT;

/**
 * Консольное меню для работы с лизинговыми договорами.
 * <p>
 * Обеспечивает пользовательский интерфейс для:
 * <ul>
 *   <li>создания лизинговых договоров;</li>
 *   <li>просмотра активных договоров;</li>
 *   <li>получения истории договоров по клиенту.</li>
 * </ul>
 * Взаимодействует с сервисами автомобилей, клиентов
 * и лизинговых договоров.
 */
public class ContractMenu {

    /**
     * Сканер для чтения пользовательского ввода из консоли.
     */
    private final Scanner scanner = new Scanner(System.in);

    /**
     * Сервис для работы с автомобилями.
     */
    private final CarService carService;
    /**
     * Сервис для работы с клиентами.
     */
    private final CustomerService customerService;
    /**
     * Сервис для работы с лизинговыми договорами.
     */
    private final LeasingContractService leasingContractService;

    /**
     * Создаёт экземпляр меню договоров.
     *
     * @param carService              сервис автомобилей
     * @param customerService         сервис клиентов
     * @param leasingContractService  сервис лизинговых договоров
     */
    public ContractMenu(CarService carService,
                        CustomerService customerService,
                        LeasingContractService leasingContractService) {
        this.carService = carService;
        this.customerService = customerService;
        this.leasingContractService = leasingContractService;
    }

    /**
     * Выводит основное меню работы с договорами.
     */
    public void viewContractMenu() {
        System.out.println("""
                
                   === ДОГОВОРЫ ===
                1. Создать договор
                2. Активные договоры
                3. История по клиенту
                0. Назад
                """);
    }

    /**
     * Выводит справочное меню поиска клиента.
     * <p>
     * Метод не используется напрямую в текущей реализации,
     * служит подсказкой по допустимым форматам ввода.
     */
    public void viewSearchContractMenu() {
        System.out.println("""
                
                1. Для поиска по id -  введите номер id(111)
                2. Для поиска по ФИО - введите ФИО(Иванов Иван Иванович)
                3. Для поиска по телефону - введите номер телефона(+1234567890)
                0. Назад
                """);
    }

    /**
     * Запускает основной цикл меню договоров.
     * <p>
     * В зависимости от выбора пользователя:
     * <ul>
     *   <li>создаёт новый лизинговый договор;</li>
     *   <li>отображает информацию по активному договору;</li>
     *   <li>выводит историю договоров по клиенту.</li>
     * </ul>
     * Цикл завершается при выборе пункта «0».
     */
    public void contractMenu() {
        boolean runner = true;

        while (runner) {
            viewContractMenu();

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1:
                    System.out.println("Введите один из параметров: id, ФИО, номер телефона");
//                    viewSearchContractMenu();
                    String paramContract = scanner.nextLine();
                    List<Customer> result = customerService.searchForLeasingContract(paramContract);
                    if (result.isEmpty()) {
                        System.out.println("Клиент не найден");
                        break;
                    }
                    if (result.size() > 1) {
                        System.out.println("Найдено несколько клиентов с таким ФИО");
                        System.out.println("Введите телефон или номер паспорта для уточнения:");

                        String paramPhone = scanner.nextLine();

                        Customer exactCustomer = result.stream()
                                .filter(c ->
                                        c.getPhone().equals(paramPhone)
                                                || c.getPassport().equals(paramPhone)
                                )
                                .findFirst()
                                .orElse(null);

                        if (exactCustomer == null) {
                            System.out.println("Клиент не найден");
                        } else {
                            System.out.println("Клиент найден: " + exactCustomer);
                        }
                    }
//                    List<Customer> customer = customerService.searchForLeasingContract(paramContract);

                    System.out.println("Выберите свободный автомобиль по VIN: ");
                    carService.getAvailableCars().forEach(System.out::println);
                    String vinParam = scanner.nextLine();
                    System.out.println("Вводим срок договора, мес: ");
                    Integer duration = Integer.parseInt(scanner.nextLine());
                    System.out.println("Введите первоначальный взнос по договору в формате 0,00");
                    BigDecimal downPayment = scanner.nextBigDecimal();
                    LeasingContract newContract = leasingContractService.addLeasingContract(vinParam, downPayment, duration, result.get(0));
                    System.out.println("Договор создан");
                    System.out.println("Номер: " + newContract.getNumber());
                    leasingContractService.save();
                    System.out.println("График платежей (аннуитет): " + leasingContractService.getFirstPayment());
                    break;
                case 2:
                    System.out.println("Введите номер договора");
                    String numberContract = scanner.nextLine();
                    leasingContractService.getActivesContract(numberContract).forEach(System.out::println);
                    break;
                case 3:
                    System.out.println("Введите ФИО клиента: ");
                    String nameOfCustomer = scanner.nextLine();
                    leasingContractService.getHistoryOfContractsForCustomer(nameOfCustomer)
                            .forEach(System.out::println);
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
