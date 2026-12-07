import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.Semaphore;

public class PoolExample {

    public static void main(String[] args)
            throws InterruptedException {

        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                3, 3, 1, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(3));

        AtomicInteger count = new AtomicInteger(0);
        AtomicInteger inProgress = new AtomicInteger(0);

        // Максимум 3 выполняющихся + 3 ожидающих задач
        Semaphore semaphore = new Semaphore(6);

        for (int i = 0; i < 30; i++) {

            final int number = i;

            // Ожидаем свободное место
            semaphore.acquire();

            try {
                Thread.sleep(10);

                System.out.println("creating #" + number);

                executor.submit(() -> {

                    int working = inProgress.incrementAndGet();

                    System.out.println(
                            "start #" + number +
                            ", in progress: " + working
                    );

                    try {
                        // Полезная работа
                        Thread.sleep(
                                Math.round(1000 + Math.random() * 2000)
                        );

                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();

                    } finally {

                        working = inProgress.decrementAndGet();

                        System.out.println(
                                "end #" + number +
                                ", in progress: " + working +
                                ", done tasks: " + count.incrementAndGet()
                        );

                        // Освобождаем разрешение
                        semaphore.release();
                    }
                });

            } catch (InterruptedException | RuntimeException e) {
                semaphore.release();
                throw e;
            }
        }

        // Запрещаем отправку новых задач
        executor.shutdown();

        // Дожидаемся выполнения всех задач
        executor.awaitTermination(
                Long.MAX_VALUE,
                TimeUnit.NANOSECONDS
        );

        System.out.println("All tasks completed: " + count.get());
    }
}
