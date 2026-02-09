package ru.bell.services;

import ru.bell.model.Customer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;

import static ru.bell.config.AsyncExecutor.submitIo;
import static ru.bell.validate.InputValidation.*;
import static ru.bell.util.JsonFileUtils.readJsonArray;
import static ru.bell.util.JsonFileUtils.writeJsonArray;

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

    private final CopyOnWriteArrayList<Customer> customers = new CopyOnWriteArrayList<>();
    private final AtomicBoolean loaded = new AtomicBoolean(false);

//    /**
//     * Внутренняя коллекция клиентов.
//     */
//    private List<Customer> customers;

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
        Thread loader = new Thread(() -> {
            List<Customer> data = readJsonArray(path_to_customer_file, Customer.class);
            customers.addAll(data);
            loaded.set(true);
        }, "customer-loader");
        loader.start();
//        customers = readJsonArray(path_to_customer_file, Customer.class);
    }

    public boolean isLoaded() {
        return loaded.get();
    }

    private boolean ensureLoadedOrMessage() {
        if (!isLoaded()) {
            System.out.println("Данные ещё загружаются, пожалуйста, подождите...");
            return false;
        }
        return true;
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
        if (!ensureLoadedOrMessage()) return null;

        if (name == null || name.isBlank()) {
            System.out.println("ФИО введено некорректно");
            return null;
        }
        if (!passportValidation(passport)) {
            System.out.println("Номер паспорта введён некорректно");
            return null;
        }
        if (!phoneValidation(phone)) {
            System.out.println("Номер телефона введён некорректно");
            return null;
        }
        if(existsPassport(passport)) {
            System.out.println("Номер паспорта не уникален");
            return null;
        }
        if (existsPhone(phone)) {
            System.out.println("Номер телефона не уникален");
            return null;
        }

        int id = generateId();

        Customer newCustomer = new Customer(id, name, passport, phone);
        customers.add(newCustomer);
        saveAsync();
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
        if (!ensureLoadedOrMessage()) return 1;
//        if (customers.isEmpty()) {
//            return 1;
//        } else {
//            return customers.getLast().getId() + 1;
//        }
        return customers.stream()
                .mapToInt(Customer::getId).max().orElse(0) + 1;
    }

    public boolean existsPassport(String passport) {
        if (!ensureLoadedOrMessage()) return false;
        return customers.stream().anyMatch(c -> c.getPassport().equals(passport));
    }

    public boolean existsPhone(String phone) {
        if (!ensureLoadedOrMessage()) return false;
        return customers.stream().anyMatch(c -> c.getPhone().equals(phone));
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
        if (!ensureLoadedOrMessage()) return List.of();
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
    public Customer searchForLeasingContract(String parameter) {
        if (!ensureLoadedOrMessage()) return null;

        if (idValidation(parameter)) {
            return findCustomer(
                    c -> c.getId() == Integer.parseInt(parameter),
                    "Клиент с таким ID не найден"
            );
        }
        if (customerValidation(parameter)) {
            return findCustomer(
                    c -> c.getName().equals(parameter),
                    "Клиент с таким ФИО не найден"
            );
        }
        if (phoneValidation(parameter)) {
            return findCustomer(
                    c -> c.getPhone().equals(parameter),
                    "Клиент с таким телефоном не найден"
            );
        }

        System.out.println("Некорректный ввод");
        return null;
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
        if (!ensureLoadedOrMessage()) return List.of();
        if (input ==null || input.isBlank()) return List.of();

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

    public void saveAsync() {
        submitIo(() -> writeJsonArray(path_to_customer_file, List.copyOf(customers)));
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
