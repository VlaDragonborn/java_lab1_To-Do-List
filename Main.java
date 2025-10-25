import java.util.Scanner;

public class Main {
    private static TaskManager taskManager = new TaskManager();

    public static void main(String[] args) {
        Scanner menu_scanner = new Scanner(System.in);
        System.out.println("Добро пожаловать в приложение To-Do-List\n");

        while (true) {
            try {
                System.out.println("\nЧто вы хотите сделать?:");
                System.out.println("1) Создать новую задачу");
                System.out.println("2) Посмотреть список всех существующих задач");
                System.out.println("3) Отсортировать задачи по датам");
                System.out.println("4) Найти задачи по атрибуту");
                System.out.println("5) Выйти из приложения");

                System.out.print("Введите ваш выбор: ");
                String input = menu_scanner.nextLine().trim();

                if (input.isEmpty()) {
                    System.out.println("Ошибка: Ввод не может быть пустым. Попробуйте снова.\n");
                    continue;
                }

                int choose = Integer.parseInt(input);

                if (choose >= 1 && choose <= 5) {
                    if(choose == 1) taskManager.addTask();
                    else if (choose == 2) taskManager.printAllTask();
                    else if (choose == 3) taskManager.sortTasksByDate();
                    else if (choose == 4) taskManager.findTasks();
                    else break;
                } else {
                    System.out.println("Ошибка: Введите число от 1 до 5. Попробуйте снова.\n");
                }

            } catch (NumberFormatException e) {
                System.out.println("Ошибка: Введите корректное число от 1 до 5. Попробуйте снова.\n");
            }
        }
    }
}