package ru.bell.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class JsonFileUtils {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonFileUtils() {
    }

    /**
     * Читает JSON-файл и возвращает список объектов.
     * <p>
     * Если файл не существует или пуст, возвращает пустой список.
     *
     * @param path путь к JSON-файлу
     * @param <T> тип элементов массива
     * @return список элементов из файла
     * @throws IllegalStateException если произошла ошибка чтения файла
     */
    public static <T> List<T> readJsonArray(String path) {
        Path pathToArray = Path.of(path);
        try {
            if (!Files.exists(pathToArray) || Files.size(pathToArray) == 0) {
                return new ArrayList<>();
            }
            return MAPPER.readValue(pathToArray.toFile(), new TypeReference<List<T>>() {});
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to read JSON file: " + pathToArray.toAbsolutePath(), e);
        }
    }

    public static <T> List<T> readJsonArray(String path, Class<T> clazz) {
        Path pathToArray = Path.of(path);
        try {
            if (!Files.exists(pathToArray) || Files.size(pathToArray) == 0) {
                return new ArrayList<>();
            }
            JavaType type = MAPPER.getTypeFactory()
                    .constructCollectionType(List.class, clazz);
            return MAPPER.readValue(pathToArray.toFile(), type);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to read JSON file: " + pathToArray.toAbsolutePath(), e);
        }
    }

    /**
     * Записывает список объектов в JSON-файл.
     * <p>
     * Файл будет создан или полностью перезаписан.
     *
     * @param path путь к JSON-файлу
     * @param data данные для записи
     * @param <T> тип элементов массива
     * @throws IllegalStateException если произошла ошибка записи файла
     */
    public static synchronized <T> void writeJsonArray(String path, List<T> data) {
        Path pathWrite = Path.of(path);
        try {
            // Создадим дирректории при необходимости
            if (pathWrite.getParent() != null) {
                Files.createDirectories(pathWrite.getParent());
            }
            MAPPER.writerWithDefaultPrettyPrinter()
                    .writeValue(pathWrite.toFile(), data);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to write JSON file: " + pathWrite.toAbsolutePath(), e);
        }
    }
    /**
     * Удобный метод для добавления элемента в JSON-файл.
     * <p>
     * Считывает файл, добавляет элемент и сохраняет обратно.
     *
     * @param path путь к JSON-файлу
     * @param element элемент для добавления
     * @param <T> тип элементов массива
     */
    public static <T> void appendToJsonArray(String path, T element) {
        List<T> data = readJsonArray(path);
        data.add(element);
        writeJsonArray(path, data);
    }
}
