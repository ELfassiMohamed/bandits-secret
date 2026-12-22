import java.util.concurrent.atomic.AtomicLong;

public class CpuStress {
    public static void main(String[] args) throws InterruptedException {
        int threads = Runtime.getRuntime().availableProcessors();
        AtomicLong totalIterations = new AtomicLong(0);

        System.out.println("Starting " + threads + " CPU stress threads. Press Ctrl+C to stop.");

        for (int i = 0; i < threads; i++) {
            final int id = i;
            new Thread(() -> {
                double x = 0;
                long localCount = 0;
                while (true) {
                    x += Math.sqrt(x + 1);
                    if (x > 1e9) {
                        x = 0;
                    }
                    localCount++;
                    if (localCount == 100_000) {
                        totalIterations.addAndGet(localCount);
                        localCount = 0;
                    }
                }
            }, "stress-thread-" + id).start();
        }

        long startTime = System.currentTimeMillis();
        long lastCount = 0;

        while (true) {
            Thread.sleep(1000);
            long elapsedSec = (System.currentTimeMillis() - startTime) / 1000;
            long currentCount = totalIterations.get();
            long opsPerSec = currentCount - lastCount;
            lastCount = currentCount;

            System.out.printf("[%ds] Threads: %d | Total ops: %,d | Ops/sec: %,d%n",
                    elapsedSec, threads, currentCount, opsPerSec);
        }
    }
}
