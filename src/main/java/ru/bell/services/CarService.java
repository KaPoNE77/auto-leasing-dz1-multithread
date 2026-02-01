package ru.bell.services;

import ru.bell.constant.CarStatus;
import ru.bell.model.Car;

import java.math.BigDecimal;
import java.util.List;

import static ru.bell.validate.InputValidation.vinValidation;
import static util.JsonFileUtils.readJsonArray;
import static util.JsonFileUtils.writeJsonArray;

/**
 * Сервис для работы с автомобилями.
 * <p>
 * Отвечает за:
 * <ul>
 *   <li>загрузку списка автомобилей из JSON-файла;</li>
 *   <li>добавление автомобилей;</li>
 *   <li>поиск автомобилей по различным параметрам;</li>
 *   <li>проверку и изменение статуса автомобиля для лизинга;</li>
 *   <li>сохранение изменений в файл.</li>
 * </ul>
 */
public class CarService {

    /**
     * Внутренняя коллекция автомобилей.
     */
    private List<Car> cars;

    /**
     * Путь к JSON-файлу, содержащему список автомобилей.
     */
    private final String path_to_car_file = "src/main/cars.json";

    /**
     * Создаёт экземпляр сервиса автомобилей.
     * <p>
     * При инициализации загружает список автомобилей
     * из JSON-файла.
     */
    public CarService() {
        cars = readJsonArray(path_to_car_file, Car.class);
    }

    /**
     * Добавляет новый автомобиль в список и сохраняет изменения в файл.
     *
     * @param vin   VIN-номер автомобиля
     * @param brand марка автомобиля
     * @param model модель автомобиля
     * @param year  год выпуска
     * @param price цена автомобиля
     * @return добавленный объект {@link Car}
     */
    public Car addCar(String vin, String brand, String model, Integer year, BigDecimal price) {
        Car newCar = new Car(vin, brand, model, year, price);
        cars.add(newCar);
        writeJsonArray(path_to_car_file, cars);
        return newCar;
    }

    /**
     * Возвращает список всех автомобилей.
     * <p>
     * Возвращаемый список является неизменяемой копией
     * внутренней коллекции.
     *
     * @return неизменяемый список автомобилей
     */
    public List<Car> viewCars() {
        return List.copyOf(cars);
    }

    /**
     * Выполняет поиск автомобилей по строковому параметру.
     * <p>
     * Формат параметра:
     * <ul>
     *   <li>одно значение — поиск по марке, модели или году;</li>
     *   <li>три значения через пробел — поиск по марке, модели и году.</li>
     * </ul>
     *
     * @param parameter строка параметров поиска
     * @return список найденных автомобилей
     */
    public List<Car> searchCar(String parameter) {
        String[] p = parameter.split(" ");
        return cars.stream()
                .filter(car ->
                        p.length == 1 &&
                        (p[0].equals(car.getBrand())
                         || p[0].equals(car.getModel())
                         || p[0].equals(String.valueOf(car.getYear())))
                        ||
                        p.length == 3 &&
                        p[0].equals(car.getBrand())
                        && p[1].equals(car.getModel())
                        && p[2].equals(String.valueOf(car.getYear()))
                )
                .toList();
    }

    /**
     * Выполняет поиск автомобиля по VIN-номеру.
     * <p>
     * Если VIN некорректен или автомобиль не найден,
     * выводит сообщение в консоль и возвращает пустой объект {@link Car}.
     *
     * @param vin VIN-номер автомобиля
     * @return найденный автомобиль либо новый пустой объект {@link Car}
     */
    public Car searchCarFromVin (String vin) {

        if (vinValidation(vin)) {
            Car car = cars.stream ()
                    .filter(
                    c -> c.getVin().equals(vin))
                    .findFirst().orElse(null);
            if (car == null) {
                System.out.println("Автомобиль с таким VIN не найден");
                return new Car();
            }
            return car;
        }
        System.out.println("Некорректный ввод");
        return new Car();
    }

    /**
     * Возвращает внутренний список автомобилей без копирования.
     *
     * @return изменяемый список автомобилей
     */
    public List<Car> getCars() {
        return cars;
    }

    /**
     * Проверяет, доступен ли автомобиль для лизинга.
     *
     * @param vin VIN-номер автомобиля
     * @return {@code true}, если автомобиль найден и имеет статус
     * {@link CarStatus#AVAILABLE_FOR_LEASING}, иначе {@code false}
     */
    public boolean checkStatusOfCar(String vin) {
        return  cars.stream()
                .anyMatch(car -> car.getVin().equals(vin) && car.getStatusAboutLeasing() == CarStatus.AVAILABLE_FOR_LEASING);
    }

    /**
     * Устанавливает статус автомобиля как находящийся в лизинге
     * и сохраняет изменения в файл.
     *
     * @param vin VIN-номер автомобиля
     */
    public void setLeasingStatus(String vin) {
        Car car = cars.stream()
                .filter(v -> v.getVin().equals(vin))
                .findFirst()
                .get();
        car.setStatusAboutLeasing(CarStatus.IN_LEASING);
        cars.add(car);
        saveList();
    }

    /**
     * Метод удаляет автомобиль из списка всех автомобилей и
     * перезаписывает метод
     * @param vin - vin искомого автомобиля
     */
    private void removeCarFromList(String vin) {
        Car car = cars.stream()
                .filter(x -> x.getVin().equals(vin))
                .findFirst()
                .orElse(null);
        if (car == null) return;
        cars.remove(car);
        saveList();
    }

    /**
     * Сохраняет текущий список автомобилей в JSON-файл.
     */
    public void saveList() {
        writeJsonArray(path_to_car_file, cars);
    }

    /**
     * Возвращает список автомобилей, доступных для лизинга.
     *
     * @return список автомобилей со статусом
     * {@link CarStatus#AVAILABLE_FOR_LEASING}
     */
    public List<Car> getAvailableCars() {
        return cars.stream()
                .filter(car -> car.getStatusAboutLeasing() == CarStatus.AVAILABLE_FOR_LEASING)
                .toList(); // Java 16+
    }
}
