package vn.rikkeijb.renti.identity_service.common.id;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class SnowflakeTest {

    @Test
    void idsAreStrictlyIncreasingAndCarryWorkerId() {
        Snowflake snowflake = new Snowflake(7);
        long previous = -1;
        for (int i = 0; i < 100_000; i++) {
            long id = snowflake.nextId();
            assertThat(id).isGreaterThan(previous);
            previous = id;
        }
        assertThat(Snowflake.workerIdOf(previous)).isEqualTo(7);
    }

    @Test
    void idsAreUniqueAcrossThreads() throws Exception {
        Snowflake snowflake = new Snowflake(1);
        Set<Long> ids = ConcurrentHashMap.newKeySet();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Future<?>> jobs = new ArrayList<>();
        for (int t = 0; t < 8; t++) {
            jobs.add(pool.submit(() -> {
                for (int i = 0; i < 50_000; i++) {
                    ids.add(snowflake.nextId());
                }
            }));
        }
        for (Future<?> job : jobs) {
            job.get();
        }
        pool.shutdown();
        assertThat(ids).hasSize(8 * 50_000);
    }

    @Test
    void rejectsWorkerIdOutOfRange() {
        assertThatThrownBy(() -> new Snowflake(1024)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Snowflake(-1)).isInstanceOf(IllegalArgumentException.class);
    }
}
