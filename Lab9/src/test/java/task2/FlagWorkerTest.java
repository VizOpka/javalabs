package task2;

import org.junit.jupiter.api.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class FlagWorkerTest {

    @Test @Timeout(10)
    void volatileFlagStopsWorker() throws Exception {
        FlagWorker worker = new FlagWorker();
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            pool.submit(worker);
            Thread.sleep(100); 
            worker.stop();
            pool.shutdown();
            assertTrue(pool.awaitTermination(3, TimeUnit.SECONDS),
                    "volatile-флаг должен остановить поток");
        } finally {
            pool.shutdownNow();
        }
    }
}