import java.util.Scanner;
import java.util.concurrent.locks.ReentrantLock;

public class Main {

    static class WorkerTask implements Runnable {

        private ReentrantLock firstForklift;
        private ReentrantLock secondForklift;
        private int containers;
        private int moveTime;

        private int moved = 0;
        private long waitingTime = 0;

        public WorkerTask(ReentrantLock firstForklift, ReentrantLock secondForklift, int containers, int moveTime) {
            this.firstForklift = firstForklift;
            this.secondForklift = secondForklift;
            this.containers = containers;
            this.moveTime = moveTime;
        }

        @Override
        public void run() {

            try {
                for (int i = 0; i < containers; i++) {
                    long startTime = System.nanoTime();
                    firstForklift.lock();
                    try {
                        waitingTime += System.nanoTime() - startTime;

                        // Пауза после получения первого погрузчика
                        Thread.sleep(100);

                        startTime = System.nanoTime();
                        secondForklift.lock();
                        try {
                            waitingTime += System.nanoTime() - startTime;

                            // Контейнер перемещается только при наличии обоих погрузчиков
                            Thread.sleep(moveTime);
                            moved++;
                        } finally {
                            secondForklift.unlock();
                        }
                    } finally {
                        firstForklift.unlock();
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        public int getMoved() {
            return moved;
        }

        public long getWaitingTime() {
            return waitingTime;
        }
    }


    public static void main(String[] args) throws InterruptedException {

        int N = 3;
        int K1 = 5 + N;
        int K2 = 7 + N;
        int T = 50 + N * 5;

        Scanner scanner = new Scanner(System.in);
        System.out.println("Выберите режим:");
        System.out.println("1 - С взаимной блокировкой");
        System.out.println("2 - Без взаимной блокировки");

        if (!scanner.hasNextInt()) {
            System.out.println("Нужно ввести 1 или 2.");
            return;
        }

        int mode = scanner.nextInt();
        if (mode != 1 && mode != 2) {
            System.out.println("Нужно ввести 1 или 2.");
            return;
        }

        boolean deadlock = mode == 1;

        System.out.println("Вариант: " + N);
        System.out.println("Контейнеров у работника 1: " + K1);
        System.out.println("Контейнеров у работника 2: " + K2);
        System.out.println("Время перемещения контейнера: " + T + " мс");

        ReentrantLock forklift1 = new ReentrantLock();
        ReentrantLock forklift2 = new ReentrantLock();

        WorkerTask task1 = new WorkerTask(forklift1, forklift2, K1, T);
        WorkerTask task2;

        if (deadlock) {
            System.out.println("\nВзаимная блокировка:");
            System.out.println("Работник 1 занимает погрузчики в порядке 1, 2.");
            System.out.println("Работник 2 занимает погрузчики в порядке 2, 1.");
            task2 = new WorkerTask(forklift2, forklift1, K2, T);
        } else {
            System.out.println("\nБез взаимной блокировки:");
            System.out.println("Оба работника занимают погрузчики в порядке 1, 2.");
            task2 = new WorkerTask(forklift1, forklift2, K2, T);
        }

        Thread thread1 = new Thread(task1, "Работник 1");
        Thread thread2 = new Thread(task2, "Работник 2");

        // Запускаем оба потока
        thread1.start();
        thread2.start();

        // В режиме deadlock ожидание не закончится из-за взаимной блокировки
        thread1.join();
        thread2.join();

        int totalMoved = task1.getMoved() + task2.getMoved();

        System.out.println("\nРаботник 1 переместил: " + task1.getMoved() + " контейнеров");
        System.out.println("Работник 2 переместил: " + task2.getMoved() + " контейнеров");
        System.out.println("Всего перемещено: " + totalMoved + " контейнеров");

        System.out.printf("Работник 1 ожидал: %.2f мс%n", task1.getWaitingTime() / 1_000_000.0);
        System.out.printf("Работник 2 ожидал: %.2f мс%n", task2.getWaitingTime() / 1_000_000.0);
    }
}
