import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;


public class TaskManager {
    private final Map<Integer, Task> taskMap = new ConcurrentHashMap<>();
    private final List<Task> taskList = new CopyOnWriteArrayList<>();
    private final AtomicInteger nextId = new AtomicInteger(1);
    private final Path taskManagerFolder;

    public TaskManager() {
        this.taskManagerFolder = Paths.get(System.getProperty("user.dir")).resolve("TaskManager");
        createFolder();
        loadTasksFromJson();
    }

    private void createFolder() {
        try {
            if(!Files.exists(taskManagerFolder)) {
                Files.createDirectories(taskManagerFolder);
            }
        } catch (IOException FolderError) {
            System.err.println("Ошибка при создании папки для хранения заметок");
        }
    }

    //Загрузка задач из JSON файла с информацией о всех заметках при пераом запуске
    private void loadTasksFromJson() {
        try {
            Path jsonFile = taskManagerFolder.resolve("tasks.json");
            if (!Files.exists(jsonFile)) {
                return;
            }

            String jsonContent = Files.readString(jsonFile);
            if (jsonContent.trim().isEmpty()) {
                return;
            }

            String[] lines = jsonContent.split("\n");
            boolean inTasksArray = false;
            int maxId = 0;
            StringBuilder taskJson = new StringBuilder();

            for (String line : lines) {
                line = line.trim();

                if (line.equals("\"tasks\": [") || line.equals("\"tasks\":[")) {
                    inTasksArray = true;
                    continue;
                }

                if (inTasksArray && line.equals("]")) {
                    break;
                }

                if (inTasksArray) {
                    taskJson.append(line);
                    if (line.equals("}") || line.equals("},")) {
                        Task task = parseTaskFromJson(taskJson.toString());
                        if (task != null) {
                            taskMap.put(task.getId(), task);
                            taskList.add(task);
                            if (task.getId() > maxId) {
                                maxId = task.getId();
                            }
                        }
                        taskJson.setLength(0);
                    }
                }
            }

            if (maxId > 0) {
                nextId.set(maxId + 1);
            }

        } catch (IOException e) {
            System.err.println("Ошибка при загрузке задач из JSON: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Ошибка парсинга JSON: " + e.getMessage());
        }
    }

    //Функция обновления JSON файла с информацией о всех заметках
    public synchronized void createTasksJsonFile() {
        try {
            Path jsonFile = taskManagerFolder.resolve("tasks.json");
            StringBuilder jsonBuilder = new StringBuilder();

            jsonBuilder.append("{\n");
            jsonBuilder.append("  \"totalTasks\": ").append(taskMap.size()).append(",\n");
            jsonBuilder.append("  \"generatedAt\": \"").append(LocalDate.now()).append("\",\n");
            jsonBuilder.append("  \"tasks\": [\n");

            boolean firstTask = true;
            for (Task task : taskList) {
                if (!firstTask) {
                    jsonBuilder.append(",\n");
                }

                jsonBuilder.append("    {\n");
                jsonBuilder.append("      \"id\": ").append(task.getId()).append(",\n");
                jsonBuilder.append("      \"title\": \"").append(escapeJsonString(task.getTitle())).append("\",\n");
                jsonBuilder.append("      \"priority\": \"").append(task.getPriority()).append("\",\n");
                jsonBuilder.append("      \"deadline\": \"").append(task.getDeadline()).append("\",\n");
                jsonBuilder.append("      \"status\": \"").append(task.getStatus()).append("\"\n");
                jsonBuilder.append("    }");

                firstTask = false;
            }

            jsonBuilder.append("\n  ]\n");
            jsonBuilder.append("}");

            Files.writeString(jsonFile, jsonBuilder.toString());

        } catch (IOException e) {
            System.err.println("Ошибка при создании JSON файла: " + e.getMessage());
        }
    }

    //Парсинг задачи из JSON
    private Task parseTaskFromJson(String jsonLine) {
        try {
            int id = extractIntValue(jsonLine, "id");
            String title = extractStringValue(jsonLine, "title");
            String priorityStr = extractStringValue(jsonLine, "priority");
            String deadlineStr = extractStringValue(jsonLine, "deadline");
            String statusStr = extractStringValue(jsonLine, "status");

            priorityStr = priorityStr.toUpperCase().replace(" ", "_");
            statusStr = statusStr.toUpperCase().replace(" ", "_");

            Task.Priority priority = Task.Priority.valueOf(priorityStr);
            LocalDate deadline = LocalDate.parse(deadlineStr);
            Task.Status status = Task.Status.valueOf(statusStr);

            Task task = new Task(id, title, deadline, priority);
            task.setStatus(status);

            createTaskFile(task);

            return task;

        } catch (Exception e) {
            System.err.println("Ошибка парсинга задачи: " + e.getMessage());
            System.err.println("JSON строка: " + jsonLine);
            return null;
        }
    }

    //Вспомогатильная функция для работы с JSON
    private String escapeJsonString(String str) {
        return str.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    //Вспомогатильная функция для работы с JSON
    private int extractIntValue(String jsonLine, String fieldName) {
        String pattern = "\"" + fieldName + "\":\\s*(\\d+)";
        java.util.regex.Pattern r = java.util.regex.Pattern.compile(pattern);
        java.util.regex.Matcher m = r.matcher(jsonLine);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        return 0;
    }

    //Вспомогатильная функция для работы с JSON
    private String extractStringValue(String jsonLine, String fieldName) {
        String pattern = "\"" + fieldName + "\":\\s*\"([^\"]*)\"";
        java.util.regex.Pattern r = java.util.regex.Pattern.compile(pattern);
        java.util.regex.Matcher m = r.matcher(jsonLine);
        if (m.find()) {
            return m.group(1);
        }
        return "";
    }

    //Создание файла задачи
    private void createTaskFile(Task task) {
        try {
            String nameFile = task.getId() + ".txt";
            Path pathFile = taskManagerFolder.resolve(nameFile);

            if (!Files.exists(pathFile)) {
                Files.createFile(pathFile);
            }

        } catch (IOException FileError) {
            System.err.println("Ошибка во время создания файла задачи: " + FileError.getMessage());
        }
    }

    //Удаление файла с описанием задачи
    private void deleteTaskFile(Task task) {
        try {
            String nameFile = task.getId() + ".txt";
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(taskManagerFolder, nameFile)) {
                for (Path file : stream) {
                    Files.delete(file);
                    break;
                }
            }
        } catch (IOException deleteFileErr) {
            System.err.println("Ошибка при удалении файла задачи: " + deleteFileErr.getMessage());
        }
    }

    //Создание задачи
    public synchronized void addTask() {
        Task task = new Task(
                nextId.getAndIncrement(),
                "",
                LocalDate.now(),
                Task.Priority.HIGH
        );

        task.changeTitle();
        task.changeDeadline();
        task.changePriority();

        createTaskFile(task);

        task.editDescription();

        taskMap.put(task.getId(), task);
        taskList.add(task);

        createTasksJsonFile();

        System.out.println("Задача добавлена. Всего задач: " + taskMap.size());
    }

    //Выбор задачи из списка для работы с ней
    public Task selectTaskFromList(List<Task> tasks, String listTitle) {
        if (tasks.isEmpty()) {
            System.out.println("Список задач пуст.");
            return null;
        }

        Scanner scanner = new Scanner(System.in);

        while (true) {
            try {
                System.out.println("\n" + listTitle);
                System.out.println("\nСписок задач:");

                for (int i = 0; i < tasks.size(); i++) {
                    Task task = tasks.get(i);
                    System.out.printf("%d) %s (ID: %d, Срок: %s, Приоритет: %s, Статус: %s)%n",
                            i + 1,
                            task.getTitle(),
                            task.getId(),
                            task.getDeadline(),
                            task.getPriority(),
                            task.getStatus());
                }

                System.out.printf("%d) Вернуться в меню%n", tasks.size() + 1);
                System.out.print("Введите номер задачи для работы с ней: ");

                String input = scanner.nextLine().trim();

                if (input.isEmpty()) {
                    System.out.println("Ошибка: Ввод не может быть пустым. Попробуйте снова.\n");
                    continue;
                }

                int choice = Integer.parseInt(input);

                if (choice >= 1 && choice <= tasks.size()) {
                    return tasks.get(choice - 1);
                } else if (choice == tasks.size() + 1) {
                    return null;
                } else {
                    System.out.println("Ошибка: Введите число от 1 до " + (tasks.size() + 1) + ". Попробуйте снова.\n");
                }

            } catch (NumberFormatException e) {
                System.out.println("Ошибка: Введите корректное число. Попробуйте снова.\n");
            }
        }
    }

    //Функция для выбора изменения параметра задачи
    public synchronized void changeTask(Task task) {
        if (task == null) {
            System.out.println("Задача не выбрана.");
            return;
        }

        Scanner change_scanner = new Scanner(System.in);
        while (true) {
            try {
                System.out.println("\n=== РЕДАКТИРОВАНИЕ ЗАДАЧИ: " + task.getTitle() + " ===");
                System.out.println("Что вы хотите сделать?:");
                System.out.println("1) Изменить название");
                System.out.println("2) Изменить описание");
                System.out.println("3) Изменить сроки");
                System.out.println("4) Изменить приоритет");
                System.out.println("5) Изменить статус");
                System.out.println("6) Просмотреть описание");
                System.out.println("7) Удалить задачу");
                System.out.println("8) Вернуться в меню");

                System.out.print("Введите ваш выбор: ");
                String input = change_scanner.nextLine().trim();

                if (input.isEmpty()) {
                    System.out.println("Ошибка: Ввод не может быть пустым. Попробуйте снова.\n");
                    continue;
                }

                int choose = Integer.parseInt(input);

                if (choose >= 1 && choose <= 8) {
                    if (choose == 1) {
                        task.changeTitle();
                        createTasksJsonFile();
                    }
                    else if (choose == 2) {
                        task.editDescription();
                    }
                    else if (choose == 3) {
                        task.changeDeadline();
                        createTasksJsonFile();
                    }
                    else if (choose == 4) {
                        task.changePriority();
                        createTasksJsonFile();
                    }
                    else if (choose == 5) {
                        task.changeStatus();
                        createTasksJsonFile();
                    }
                    else if (choose == 6) {
                        task.viewDescription();
                    }
                    else if (choose == 7) {
                        deleteTask(task.getId());
                        break;
                    }
                    else break;
                } else {
                    System.out.println("Ошибка: Введите число от 1 до 8. Попробуйте снова.\n");
                }

            } catch (NumberFormatException e) {
                System.out.println("Ошибка: Введите корректное число от 1 до 8. Попробуйте снова.\n");
            }
        }
    }

    //Функция удаления задачи из списка
    public synchronized void deleteTask(int taskId) {
        Task removedTask = taskMap.remove(taskId);

        if (removedTask != null) {
            taskList.remove(removedTask);
            deleteTaskFile(removedTask);

            createTasksJsonFile();

            if (taskMap.isEmpty()) {
                nextId.set(1);
            }

            System.out.println("Задача с ID " + taskId + " удалена. Осталось задач: " + taskMap.size());
        } else {
            System.out.println("Задача с ID " + taskId + " не найдена");
        }
    }

    //Вывод всех задачей и выбор задачи для дальнейшей работы
    public void printAllTask() {
        if (taskList.isEmpty()) {
            System.out.println("Список задач пуст.");
            return;
        }

        Task selectedTask = selectTaskFromList(new ArrayList<>(taskList), "=== ВСЕ ЗАДАЧИ ===");
        if (selectedTask != null) {
            changeTask(selectedTask);
        }
    }

    //Сортировка файлов по дате и выбор задачи для дальнейшей работы
    public synchronized void sortTasksByDate() {
        if (taskList.isEmpty()) {
            System.out.println("Список задач пуст");
            return;
        }

        Scanner scanner = new Scanner(System.in);

        while (true) {
            try {
                System.out.println("Выберите порядок сортировки:");
                System.out.println("1) По возрастанию даты (от старых к новым)");
                System.out.println("2) По убыванию даты (от новых к старым)");
                System.out.println("3) Отменить сортировку");

                System.out.print("Введите ваш выбор: ");
                String input = scanner.nextLine().trim();

                if (input.isEmpty()) {
                    System.out.println("Ошибка: Ввод не может быть пустым. Попробуйте снова.\n");
                    continue;
                }

                int choose = Integer.parseInt(input);

                if (choose == 1) {
                    List<Task> sortedList = new ArrayList<>(taskList);
                    sortedList.sort(Comparator.comparing(Task::getDeadline));

                    Task selectedTask = selectTaskFromList(sortedList, "=== ЗАДАЧИ ОТСОРТИРОВАНЫ ПО ВОЗРАСТАНИЮ ДАТЫ ===");
                    if (selectedTask != null) {
                        changeTask(selectedTask);
                    }
                    break;
                } else if (choose == 2) {
                    List<Task> sortedList = new ArrayList<>(taskList);
                    sortedList.sort(Comparator.comparing(Task::getDeadline).reversed());

                    Task selectedTask = selectTaskFromList(sortedList, "=== ЗАДАЧИ ОТСОРТИРОВАНЫ ПО УБЫВАНИЮ ДАТЫ ===");
                    if (selectedTask != null) {
                        changeTask(selectedTask);
                    }
                    break;
                } else if (choose == 3) {
                    break;
                } else {
                    System.out.println("Ошибка: Введите число от 1 до 3. Попробуйте снова.\n");
                }
            } catch (NumberFormatException e) {
                System.out.println("Ошибка: Введите корректное число от 1 до 3. Попробуйте снова.\n");
            }
        }
    }

    //Поиск с выбором задачи для последующей работы
    public synchronized void findTasks() {
        if (taskList.isEmpty()) {
            System.out.println("Список задач пуст. Нечего искать.");
            return;
        }

        Scanner scanner = new Scanner(System.in);

        while (true) {
            try {
                System.out.println("\n=== ПОИСК ЗАДАЧ ПО АТРИБУТАМ ===");
                System.out.println("Выберите атрибут для поиска:");
                System.out.println("1) По статусу");
                System.out.println("2) По приоритету");
                System.out.println("3) По дате выполнения");
                System.out.println("4) Отменить поиск");

                System.out.print("Введите ваш выбор: ");
                String input = scanner.nextLine().trim();

                if (input.isEmpty()) {
                    System.out.println("Ошибка: Ввод не может быть пустым. Попробуйте снова.\n");
                    continue;
                }

                int choose = Integer.parseInt(input);

                if (choose >= 1 && choose <= 3) {
                    List<Task> foundTasks = performSearch(choose, scanner);
                    Task selectedTask = selectTaskFromList(foundTasks, "=== РЕЗУЛЬТАТЫ ПОИСКА ===");
                    if (selectedTask != null) {
                        changeTask(selectedTask);
                    }
                    break;
                } else if (choose == 4) {
                    break;
                } else {
                    System.out.println("Ошибка: Введите число от 1 до 4. Попробуйте снова.\n");
                }
            } catch (NumberFormatException e) {
                System.out.println("Ошибка: Введите корректное число от 1 до 4. Попробуйте снова.\n");
            }
        }
    }

    //Функция для вывода результатов поиска
    private List<Task> performSearch(int searchType, Scanner scanner) {
        List<Task> results = new ArrayList<>();

        switch (searchType) {
            case 1:
                Task.Status status = getStatusFromUser(scanner);
                for (Task task : taskList) {
                    if (task.getStatus() == status) {
                        results.add(task);
                    }
                }
                break;

            case 2:
                Task.Priority priority = getPriorityFromUser(scanner);
                for (Task task : taskList) {
                    if (task.getPriority() == priority) {
                        results.add(task);
                    }
                }
                break;

            case 3:
                LocalDate searchDate = getDateFromUser(scanner);
                for (Task task : taskList) {
                    if (task.getDeadline().equals(searchDate)) {
                        results.add(task);
                    }
                }
                break;
        }

        return results;
    }

    //Функция для получения Статуса во время поиска
    private Task.Status getStatusFromUser(Scanner scanner) {
        while (true) {
            try {
                System.out.println("Выберите статус для поиска:");
                System.out.println("1) DONE");
                System.out.println("2) IN_PROCESS");
                System.out.println("3) POSTPONE");

                System.out.print("Введите число (1, 2 или 3): ");
                String input = scanner.nextLine().trim();

                if (input.isEmpty()) {
                    System.out.println("Ошибка: Ввод не может быть пустым. Попробуйте снова.\n");
                    continue;
                }

                int choice = Integer.parseInt(input);

                if (choice == 1) return Task.Status.DONE;
                else if (choice == 2) return Task.Status.IN_PROCESS;
                else if (choice == 3) return Task.Status.POSTPONE;
                else System.out.println("Ошибка: Введите число от 1 до 3. Попробуйте снова.\n");

            } catch (NumberFormatException e) {
                System.out.println("Ошибка: Введите корректное число (1, 2 или 3). Попробуйте снова.\n");
            }
        }
    }

    //Функция для получения Приоритета во время поиска
    private Task.Priority getPriorityFromUser(Scanner scanner) {
        while (true) {
            try {
                System.out.println("Выберите приоритет для поиска:");
                System.out.println("1) LOW");
                System.out.println("2) MEDIUM");
                System.out.println("3) HIGH");

                System.out.print("Введите число (1, 2 или 3): ");
                String input = scanner.nextLine().trim();

                if (input.isEmpty()) {
                    System.out.println("Ошибка: Ввод не может быть пустым. Попробуйте снова.\n");
                    continue;
                }

                int choice = Integer.parseInt(input);

                if (choice == 1) return Task.Priority.LOW;
                else if (choice == 2) return Task.Priority.MEDIUM;
                else if (choice == 3) return Task.Priority.HIGH;
                else System.out.println("Ошибка: Введите число от 1 до 3. Попробуйте снова.\n");

            } catch (NumberFormatException e) {
                System.out.println("Ошибка: Введите корректное число (1, 2 или 3). Попробуйте снова.\n");
            }
        }
    }

    //Функция для получения Даты во время поиска
    private LocalDate getDateFromUser(Scanner scanner) {
        while (true) {
            try {
                System.out.print("Введите дату для поиска в формате гггг-мм-дд: ");
                String input = scanner.nextLine().trim();

                if (input.isEmpty()) {
                    System.out.println("Ошибка! Ввод не может быть пустым.\n");
                    continue;
                }

                return LocalDate.parse(input);

            } catch (java.time.format.DateTimeParseException e) {
                System.out.println("Ошибка парсинга даты! Неверный формат.");
                System.out.println("Пожалуйста, используйте формат: гггг-мм-дд (например: 2025-12-21)\n");
            }
        }
    }

}
