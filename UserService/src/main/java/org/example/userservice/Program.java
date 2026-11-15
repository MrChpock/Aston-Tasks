package org.example.userservice;

import org.example.userservice.dao.UserDaoImplement;
import org.example.userservice.entity.User;
import org.example.userservice.services.UserService;
import org.example.userservice.utils.HibernateSessionFactoryUtil;

import java.util.List;
import java.util.Scanner;

public class Program {

    private static final Scanner scanner = new Scanner(System.in);
    private static UserService userService;

    public static void main(String[] args) {
        try {
            HibernateSessionFactoryUtil.getSessionFactory();
            userService = new UserService(new UserDaoImplement());
            run();
        } catch (RuntimeException e) {
            System.out.println("Ошибка: " + e.getMessage());
        } finally {
            HibernateSessionFactoryUtil.shutdown();
        }
    }

    private static void run() {
        boolean running = true;
        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> createUser();
                    case "2" -> showAllUsers();
                    case "3" -> findUser();
                    case "4" -> updateUser();
                    case "5" -> deleteUser();
                    case "0" -> running = false;
                    default -> System.out.println("Нет такого пункта");
                }
            } catch (RuntimeException e) {
                System.out.println("Ошибка: " + e.getMessage());
            }
        }
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("1. Создать пользователя");
        System.out.println("2. Показать всех");
        System.out.println("3. Найти по id");
        System.out.println("4. Обновить");
        System.out.println("5. Удалить");
        System.out.println("0. Выход");
        System.out.print("Выбор: ");
    }

    private static void createUser() {
        String name = readString("Имя: ");
        String email = readString("Email: ");
        int age = readInt("Возраст: ");

        User user = userService.createUser(name, email, age);
        System.out.println("Пользователь создан: " + user);
    }

    private static void showAllUsers() {
        List<User> users = userService.getAllUsers();
        if (users.isEmpty()) {
            System.out.println("Пользователей нет");
            return;
        }
        for (User user : users) {
            System.out.println(user);
        }
    }

    private static void findUser() {
        Long id = readLong("Введите id: ");
        User user = userService.getUserById(id);
        if (user == null) {
            System.out.println("Пользователь с id=" + id + " не найден");
        } else {
            System.out.println(user);
        }
    }

    private static void updateUser() {
        Long id = readLong("Введите id пользователя: ");
        String name = readString("Новое имя: ");
        String email = readString("Новый email: ");
        int age = readInt("Новый возраст: ");

        if (userService.updateUser(id, name, email, age)) {
            System.out.println("Пользователь обновлён");
        } else {
            System.out.println("Пользователь с id=" + id + " не найден");
        }
    }

    private static void deleteUser() {
        Long id = readLong("Введите id пользователя: ");
        if (userService.deleteUser(id)) {
            System.out.println("Пользователь удалён");
        } else {
            System.out.println("Пользователь с id=" + id + " не найден");
        }
    }

    private static String readString(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine();
    }

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Введите целое число");
            }
        }
    }

    private static Long readLong(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                return Long.parseLong(line);
            } catch (NumberFormatException e) {
                System.out.println("Введите целое число");
            }
        }
    }
}