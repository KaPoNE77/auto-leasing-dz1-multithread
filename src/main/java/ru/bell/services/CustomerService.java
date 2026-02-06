package ru.bell.services;

import ru.bell.model.Customer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import static ru.bell.validate.InputValidation.*;
import static util.JsonFileUtils.readJsonArray;
import static util.JsonFileUtils.writeJsonArray;

/**
 * Сервис для работы с клиентами.
 * <p>
 * Отвечает за:
 * <ul>
 *   <li>загрузку списка клиентов из JSON-файла;</li>
 *   <li>добавление новых клиентов;</li>
 *   <li>поиск клиентов по различным параметрам;</li>
 *   <li>предоставление доступа к списку клиентов.</li>
 * </ul>
 */
public class CustomerService {

    /**
     * Внутренняя коллекция клиентов.
     */
    private List<Customer> customers;

    /**
     * Путь к JSON-файлу, содержащему список клиентов.
     */
    private final String path_to_customer_file = "src/main/customer.json";

    /**
     * Создаёт экземпляр сервиса клиентов.
     * <p>
     * При инициализации загружает список клиентов
     * из JSON-файла.
     */
    public CustomerService() {
        customers = readJsonArray(path_to_customer_file, Customer.class);
    }

    /**
     * Добавляет нового клиента и сохраняет изменения в файл.
     *
     * @param name     ФИО клиента
     * @param passport номер паспорта
     * @param phone    номер телефона
     * @return добавленный объект {@link Customer}
     */
    public Customer addCustomer(String name, String passport, String phone) {
        int id = generateId();

        Customer newCustomer = new Customer(id, name, passport, phone);
        customers.add(newCustomer);
        writeJsonArray(path_to_customer_file, customers);
        return newCustomer;
    }

    /**
     * Генерирует идентификатор клиента.
     * <p>
     * Если список клиентов пуст, возвращает {@code 1}.
     * В противном случае увеличивает на единицу идентификатор
     * последнего клиента в списке.
     *
     * @return новый идентификатор клиента
     */
    private int generateId() {
        if (customers.isEmpty()) {
            return 1;
        } else {
            return customers.getLast().getId() + 1;
        }
    }

    /**
     * Возвращает список всех клиентов.
     * <p>
     * Возвращаемый список является неизменяемой копией
     * внутренней коллекции.
     *
     * @return неизменяемый список клиентов
     */
    public List<Customer> viewCustomers() {
        return List.copyOf(customers);
    }

    /**
     * Выполняет поиск клиента для оформления лизингового договора.
     * <p>
     * Поиск выполняется в следующем порядке:
     * <ol>
     *   <li>по идентификатору клиента;</li>
     *   <li>по ФИО клиента;</li>
     *   <li>по номеру телефона.</li>
     * </ol>
     * Тип поиска определяется результатами валидации входной строки.
     *
     * @param parameter строковый параметр поиска
     * @return найденный клиент либо {@code null}, если клиент не найден
     * или ввод некорректен
     */
//    public Customer searchForLeasingContract(String parameter) {
//
//        if (idValidation(parameter)) {
//            return findCustomer(
//                    c -> c.getId() == Integer.parseInt(parameter),
//                    "Клиент с таким ID не найден"
//            );
//        }
//        if (customerValidation(parameter)) {
//            return findCustomer(
//                    c -> c.getName().equals(parameter),
//                    "Клиент с таким ФИО не найден"
//            );
//        }
//        if (phoneValidation(parameter)) {
//            return findCustomer(
//                    c -> c.getPhone().equals(parameter),
//                    "Клиент с таким телефоном не найден"
//            );
//        }
//
//        System.out.println("Некорректный ввод");
//        return null;
//    }

    public List<Customer> searchForLeasingContract(String parameter) {

        if (idValidation(parameter)) {
            return customers.stream()
                    .filter(c -> c.getId() == Integer.parseInt(parameter))
                    .toList();
        }

        if (phoneValidation(parameter)) {
            return customers.stream()
                    .filter(c -> c.getPhone().equals(parameter))
                    .toList();
        }

        if (customerValidation(parameter)) {
            return customers.stream()
                    .filter(c -> c.getName().equalsIgnoreCase(parameter))
                    .toList();
        }

        return List.of(); // пусто — некорректный ввод или не найдено
    }

    /**
     * Выполняет поиск клиента по заданному предикату.
     *
     * @param predicate        условие поиска
     * @param notFoundMessage  сообщение, выводимое в консоль,
     *                         если клиент не найден
     * @return найденный клиент либо {@code null}
     */
    private Customer findCustomer(Predicate<Customer> predicate, String notFoundMessage) {
        Customer customer = customers.stream()
                .filter(predicate)
                .findFirst()
                .orElse(null);

        if (customer == null) {
            System.out.println(notFoundMessage);
        }

        return customer;
    }

    /**
     * Выполняет расширенный поиск клиентов по имени и/или паспорту.
     * <p>
     * Входная строка может содержать:
     * <ul>
     *   <li>части имени клиента (в произвольном порядке);</li>
     *   <li>номер паспорта, состоящий только из цифр.</li>
     * </ul>
     * Поиск по имени выполняется без учёта регистра.
     *
     * @param input строка параметров поиска
     * @return список клиентов, удовлетворяющих условиям поиска
     */
    public List<Customer> searchCustomer(String input) {
        String[] parts = input.trim().split("\\s+");

        String passport = null;
        List<String> nameParts = new ArrayList<>();

        for (String part : parts) {
            if (part.matches("\\d+")) {
                passport = part;
            } else {
                nameParts.add(part.toLowerCase());
            }
        }

        final String finalPassport = passport;
        final List<String> finalNameParts = List.copyOf(nameParts);

        return customers.stream()
                .filter(c -> {
                    boolean passportMatch = finalPassport == null || finalPassport.equals(c.getPassport());

                    String customerName = c.getName().toLowerCase();

                    boolean nameMatch = finalNameParts.isEmpty() || finalNameParts.stream()
                            .allMatch(customerName::contains);

                    return passportMatch && nameMatch;
                })
                .toList();
    }

    /**
     * Возвращает внутренний список клиентов без копирования.
     *
     * @return изменяемый список клиентов
     */
    public List<Customer> getCustomers() {
        return customers;
    }
}
