import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;
import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import java.time.format.DateTimeParseException;

public class Task {
    public enum Priority {
        LOW, MEDIUM, HIGH
    }
    public enum Status {
        DONE, IN_PROCESS, POSTPONE
    }

    final int id;
    private String title;
    private Priority priority;
    private LocalDate deadline;
    private Status status;

    public Task(int id, String title,
                LocalDate deadline, Priority priority) {
        this.id = id;
        this.title = title;
        this.deadline = deadline;
        this.priority = priority;
        this.status = Status.IN_PROCESS;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    //Изменение файла с описанием
    public void editDescription() {
        try {
            Path currentDir = Paths.get(System.getProperty("user.dir"));
            Path taskManagerFolder = currentDir.resolve("TaskManager");
            Path pathFile = taskManagerFolder.resolve(getId() + ".txt");

            if (!Desktop.isDesktopSupported()) {
                System.err.println("Desktop не поддерживается в этой системе");
                return;
            }

            Desktop desktop = Desktop.getDesktop();

            if (!desktop.isSupported((Desktop.Action.OPEN))) {
                System.err.println("Операция открытия не поддерживается");
                return;
            }

            System.out.println("=== РЕДАКТИРОВАНИЕ ОПИСАНИЯ ===");
            System.out.println("Файл открыт в системном редакторе: " + pathFile.getFileName());
            System.out.println("Внесите изменения и закройте редактор");
            System.out.println("После закрытия редактора нажмите Enter для продолжения...");

            desktop.open(pathFile.toFile());

            Scanner scanner = new Scanner(System.in);
            scanner.nextLine();


        } catch (IOException e) {
            System.err.println("Ошибка при открытии файла: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            System.err.println("Файл не существует: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Ошибка при открытии файла задачи: " + e.getMessage());
        }
    }

    //Извлечение описания из файла
    public void viewDescription() {
        try {
            Path currentDir = Paths.get(System.getProperty("user.dir"));
            Path taskManagerFolder = currentDir.resolve("TaskManager");
            Path pathFile = taskManagerFolder.resolve(getId() + ".txt");
            
            if (!Files.exists(pathFile)) {
                System.err.println("Файл не существует: " + pathFile);
                return;
            }

            List<String> lines = Files.readAllLines(pathFile);

            System.out.println("\nОписание задачи " + getTitle() + ":");
            for(String line : lines) {
                System.out.println(line);
            }
            System.out.println();

        } catch (IOException e) {
            System.err.println("Ошибка при чтении файла: " + e.getMessage());
        }
    }

    //Изменение Названия
    public void changeTitle() {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("Введите название для заметки: ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                System.out.println("Ошибка! Ввод не может быть пустым.\n");
                continue;
            }

            setTitle(input);
            break;
        }
    }

    //Изменение Сроков
    public void changeDeadline() {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            try {
                System.out.print("Введите дедлайн в формате гггг-мм-дд: ");
                String input = scanner.nextLine().trim();

                if (input.isEmpty()) {
                    System.out.println("Ошибка! Ввод не может быть пустым.\n");
                    continue;
                }

                LocalDate newDate = LocalDate.parse(input);
                LocalDate today = LocalDate.now();

                if (newDate.isBefore(today)) {
                    System.out.println("Ошибка! Дата не может быть в прошлом.\n");
                    continue;
                }

                setDeadline(newDate);
                break;

            } catch (DateTimeParseException e) {
                System.out.println("Ошибка парсинга даты! Неверный формат.");
                System.out.println("Пожалуйста, используйте формат: гггг-мм-дд (например: 2024-12-31)\n");
            }
        }
    }

    //изменение Приоритета
    public void changePriority() {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            try {
                System.out.println("Выберите новый приоритет и введите соответствующую цифру:");
                System.out.println("1: LOW");
                System.out.println("2: MEDIUM");
                System.out.println("3: HIGH");

                System.out.print("Введите число (1, 2 или 3): ");
                String input = scanner.nextLine().trim();

                if (input.isEmpty()) {
                    System.out.println("Ошибка: Ввод не может быть пустым. Попробуйте снова.\n");
                    continue;
                }

                int choose = Integer.parseInt(input);

                if (choose >= 1 && choose <= 3) {
                    if(choose == 1) setPriority(Priority.LOW);
                    else if (choose == 2) setPriority(Priority.MEDIUM);
                    else setPriority(Priority.HIGH);
                    break;
                } else {
                    System.out.println("Ошибка: Введите число от 1 до 3. Попробуйте снова.\n");
                }

            } catch (NumberFormatException e) {
                System.out.println("Ошибка: Введите корректное число (1, 2 или 3). Попробуйте снова.\n");
            }
        }
    }

    //изменение Статуса
    public void changeStatus() {
        Scanner scanner = new Scanner(System.in);
        boolean validInput = false;

        while (!validInput) {
            try {
                System.out.println("Выберите новый статус и введите соответствующую цифру:");
                System.out.println("1: DONE");
                System.out.println("2: IN_PROCESS");
                System.out.println("3: POSTPONE");

                System.out.print("Введите число (1, 2, 3): ");
                String input = scanner.nextLine().trim();

                if (input.isEmpty()) {
                    System.out.println("Ошибка: Ввод не может быть пустым. Попробуйте снова.\n");
                    continue;
                }

                int choose = Integer.parseInt(input);

                if (choose >= 1 && choose <= 3) {
                    if(choose == 1) setStatus(Status.DONE);
                    else if (choose == 2) setStatus(Status.IN_PROCESS);
                    else setStatus(Status.POSTPONE);
                    validInput = true;
                } else {
                    System.out.println("Ошибка: Введите число от 1 до 3. Попробуйте снова.\n");
                }

            } catch (NumberFormatException e) {
                System.out.println("Ошибка: Введите корректное число (1, 2 или 3). Попробуйте снова.\n");
            }
        }
    }
}

