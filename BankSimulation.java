import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Random;
import java.util.Scanner;

class Account {
    private int id;
    private int balance;

    public Account(int id, int balance) {
        this.id = id;
        this.balance = balance;
    }

    public int getId() {
        return id;
    }

    public int getBalance() {
        return balance;
    }

    public void setBalance(int balance) {
        this.balance = balance;
    }
}

class Bank {
    private ArrayList<Account> accounts = new ArrayList<>();
    private ArrayList<String> journal = new ArrayList<>();
    private int successfulTransfers = 0;
    private int failedTransfers = 0;

    public synchronized void addAccount(int id, int balance) {
        if (findAccount(id) != null || balance < 0) {
            System.out.println("Не удалось создать счет.");
            return;
        }
        accounts.add(new Account(id, balance));
        journal.add("Создан счет " + id + " с балансом " + balance);
    }

    private Account findAccount(int id) {
        for (Account account : accounts) {
            if (account.getId() == id) {
                return account;
            }
        }
        return null;
    }

    public synchronized boolean deposit(int id, int amount) {
        Account account = findAccount(id);
        if (account == null || amount <= 0) {
            journal.add("Пополнение счета " + id + " отклонено");
            return false;
        }
        account.setBalance(account.getBalance() + amount);
        journal.add("Пополнение счета " + id + " на " + amount);
        return true;
    }

    public synchronized boolean withdraw(int id, int amount) {
        Account account = findAccount(id);
        if (account == null || amount <= 0 || account.getBalance() < amount) {
            journal.add("Снятие со счета " + id + " на сумму " + amount + " отклонено");
            return false;
        }
        account.setBalance(account.getBalance() - amount);
        journal.add("Снятие со счета " + id + " на сумму " + amount);
        return true;
    }

    public synchronized boolean transfer(int fromId, int toId, int amount) {
        Account from = findAccount(fromId);
        Account to = findAccount(toId);

        if (from == null || to == null || fromId == toId || amount <= 0 || from.getBalance() < amount) {
            failedTransfers++;
            journal.add("Перевод " + amount + " со счета " + fromId + " на счет " + toId + " отклонен");
            return false;
        }

        from.setBalance(from.getBalance() - amount);
        to.setBalance(to.getBalance() + amount);
        successfulTransfers++;
        journal.add("Перевод " + amount + " со счета " + fromId + " на счет " + toId + " выполнен");
        return true;
    }

    public synchronized long getTotalMoney() {
        long total = 0;
        for (Account account : accounts) {
            total += account.getBalance();
        }
        return total;
    }

    public synchronized int getSuccessfulTransfers() {
        return successfulTransfers;
    }

    public synchronized int getFailedTransfers() {
        return failedTransfers;
    }

    public synchronized void printAccounts() {
        System.out.println("\nСчета:");
        System.out.println("Номер счета | Баланс");
        for (Account account : accounts) {
            System.out.println(account.getId() + " | " + account.getBalance());
        }
    }

    public synchronized void saveJournal() {
        try (PrintWriter writer = new PrintWriter("transactions.txt", "UTF-8")) {
            for (String record : journal) {
                writer.println(record);
            }
            System.out.println("Журнал сохранен в файл transactions.txt");
        } catch (IOException e) {
            System.out.println("Не удалось сохранить журнал.");
        }
    }
}

public class BankSimulation {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        Bank bank = new Bank();

        System.out.print("Введите количество счетов (не менее 2): ");
        int accountCount = scanner.nextInt();
        while (accountCount < 2) {
            System.out.print("Нужно создать хотя бы 2 счета. Повторите ввод: ");
            accountCount = scanner.nextInt();
        }

        System.out.print("Введите начальный баланс каждого счета: ");
        int initialBalance = scanner.nextInt();
        while (initialBalance < 0) {
            System.out.print("Баланс не может быть отрицательным. Повторите ввод: ");
            initialBalance = scanner.nextInt();
        }

        for (int i = 1; i <= accountCount; i++) {
            bank.addAccount(i, initialBalance);
        }

        bank.printAccounts();
        long moneyBefore = bank.getTotalMoney();

        System.out.print("Введите количество потоков: ");
        int threadCount = scanner.nextInt();
        while (threadCount < 1) {
            System.out.print("Количество потоков должно быть больше нуля. Повторите ввод: ");
            threadCount = scanner.nextInt();
        }

        System.out.print("Введите количество переводов для каждого потока: ");
        int operationsPerThread = scanner.nextInt();
        while (operationsPerThread < 1) {
            System.out.print("Количество переводов должно быть больше нуля. Повторите ввод: ");
            operationsPerThread = scanner.nextInt();
        }

        final int numberOfAccounts = accountCount;
        final int transfersPerThread = operationsPerThread;
        Thread[] threads = new Thread[threadCount];

        for (int i = 0; i < threadCount; i++) {
            threads[i] = new Thread(() -> {
                Random random = new Random();
                for (int j = 0; j < transfersPerThread; j++) {
                    int fromId = random.nextInt(numberOfAccounts) + 1;
                    int toId = random.nextInt(numberOfAccounts) + 1;
                    while (toId == fromId) {
                        toId = random.nextInt(numberOfAccounts) + 1;
                    }
                    int amount = random.nextInt(100) + 1;
                    bank.transfer(fromId, toId, amount);
                }
            });
            threads[i].start();
        }

        for (int i = 0; i < threadCount; i++) {
            try {
                threads[i].join();
            } catch (InterruptedException e) {
                System.out.println("Ожидание потоков было прервано.");
                Thread.currentThread().interrupt();
                return;
            }
        }

        long moneyAfter = bank.getTotalMoney();
        System.out.println("\nРезультаты многопоточной работы:");
        System.out.println("Всего попыток переводов: " + (threadCount * operationsPerThread));
        System.out.println("Успешных переводов: " + bank.getSuccessfulTransfers());
        System.out.println("Неудачных переводов: " + bank.getFailedTransfers());
        System.out.println("Денег до переводов: " + moneyBefore);
        System.out.println("Денег после переводов: " + moneyAfter);

        if (moneyBefore == moneyAfter) {
            System.out.println("Проверка пройдена: общая сумма денег сохранилась.");
        } else {
            System.out.println("Ошибка: общая сумма денег изменилась.");
        }

        int choice = -1;
        while (choice != 0) {
            System.out.println("\nВыберите действие:");
            System.out.println("1 - Пополнить счет");
            System.out.println("2 - Снять деньги со счета");
            System.out.println("3 - Перевести деньги между счетами");
            System.out.println("4 - Показать все счета");
            System.out.println("0 - Завершить программу");
            System.out.print("Ваш выбор: ");
            choice = scanner.nextInt();

            if (choice == 1) {
                System.out.print("Номер счета: ");
                int id = scanner.nextInt();
                System.out.print("Сумма пополнения: ");
                int amount = scanner.nextInt();
                if (bank.deposit(id, amount)) {
                    System.out.println("Счет успешно пополнен.");
                } else {
                    System.out.println("Не удалось пополнить счет.");
                }
            } else if (choice == 2) {
                System.out.print("Номер счета: ");
                int id = scanner.nextInt();
                System.out.print("Сумма снятия: ");
                int amount = scanner.nextInt();
                if (bank.withdraw(id, amount)) {
                    System.out.println("Деньги успешно сняты.");
                } else {
                    System.out.println("Не удалось снять деньги.");
                }
            } else if (choice == 3) {
                System.out.print("Счет отправителя: ");
                int fromId = scanner.nextInt();
                System.out.print("Счет получателя: ");
                int toId = scanner.nextInt();
                System.out.print("Сумма перевода: ");
                int amount = scanner.nextInt();
                if (bank.transfer(fromId, toId, amount)) {
                    System.out.println("Перевод успешно выполнен.");
                } else {
                    System.out.println("Перевод не выполнен.");
                }
            } else if (choice == 4) {
                bank.printAccounts();
            } else if (choice != 0) {
                System.out.println("Такой команды нет.");
            }
        }

        bank.printAccounts();
        System.out.println("Итоговая сумма денег: " + bank.getTotalMoney());
        bank.saveJournal();
        scanner.close();
    }
}
