package ru.bell;

import ru.bell.ui.GeneralMenu;

/**
 * Точка входа в консольное приложение автолизинга.
 * <p>
 * Содержит метод {@code main}, с которого начинается
 * выполнение программы.
 * <p>
 * При запуске создаётся экземпляр {@link GeneralMenu},
 * который инициализирует сервисы и запускает
 * основной пользовательский интерфейс приложения.
 */
public class AutoLeasingApp {

    /**
     * Главный метод приложения.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        new GeneralMenu();
    }
}