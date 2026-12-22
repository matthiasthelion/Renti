package vn.rikkeijb.renti.identity_service.common.id;

import java.time.Instant;

/**
 * Sinh Snowflake ID 64 bit, tăng dần theo thời gian, không cần hỏi database.
 *
 * <pre>
 *  1 bit  | 41 bit                          | 10 bit    | 12 bit
 *  0      | mili giây tính từ EPOCH         | worker id | số thứ tự trong cùng 1 ms
 * </pre>
 *
 * 41 bit thời gian dùng được khoảng 69 năm kể từ EPOCH. Mỗi worker sinh tối đa 4.096 ID mỗi mili giây.
 * Mỗi tiến trình (mỗi bản chạy của mỗi service) phải có worker id khác nhau, đặt qua biến môi trường
 * SNOWFLAKE_WORKER_ID (0–1023).
 */
public final class Snowflake {

    /** 01 giờ 42 phút 54.657 giây ngày 04/11/2010. Không được đổi sau khi đã có dữ liệu. */
    public static final long EPOCH = Instant.parse("2010-11-04T01:42:54.657Z").toEpochMilli();

    private static final int WORKER_BITS = 10;
    private static final int SEQUENCE_BITS = 12;
    public static final long MAX_WORKER_ID = (1L << WORKER_BITS) - 1; // 1023
    private static final long SEQUENCE_MASK = (1L << SEQUENCE_BITS) - 1; // 4095
    private static final int WORKER_SHIFT = SEQUENCE_BITS;
    private static final int TIMESTAMP_SHIFT = SEQUENCE_BITS + WORKER_BITS;
    /** Đồng hồ lùi tối đa chừng này mili giây thì chờ cho kịp, lùi nhiều hơn thì báo lỗi */
    private static final long MAX_BACKWARD_MS = 5;

    private final long workerId;
    private long lastTimestamp = -1L;
    private long sequence = 0L;

    public Snowflake(long workerId) {
        if (workerId < 0 || workerId > MAX_WORKER_ID) {
            throw new IllegalArgumentException("Snowflake worker id phải trong khoảng 0 ~ " + MAX_WORKER_ID + ", nhận được " + workerId);
        }
        this.workerId = workerId;
    }

    public synchronized long nextId() {
        long now = currentTimeMillis();

        if (now < lastTimestamp) {
            long backward = lastTimestamp - now;
            if (backward > MAX_BACKWARD_MS) {
                throw new IllegalStateException("Đồng hồ hệ thống bị lùi " + backward + " ms, từ chối sinh ID để tránh trùng");
            }
            now = waitUntil(lastTimestamp);
        }

        if (now == lastTimestamp) {
            sequence = (sequence + 1) & SEQUENCE_MASK;
            if (sequence == 0) {
                // Đã dùng hết 4096 số trong timestamp này: chờ 1ms để sang timestamp tiếp theo
                now = waitUntil(lastTimestamp + 1);
            }
        } else {
            sequence = 0L;
        }

        lastTimestamp = now;
        return ((now - EPOCH) << TIMESTAMP_SHIFT) | (workerId << WORKER_SHIFT) | sequence;
    }

    /** Thời điểm sinh của một ID (tiện khi gỡ lỗi) */
    public static Instant timestampOf(long id) {
        return Instant.ofEpochMilli((id >>> TIMESTAMP_SHIFT) + EPOCH);
    }

    public static long workerIdOf(long id) {
        return (id >>> WORKER_SHIFT) & MAX_WORKER_ID;
    }

    private long waitUntil(long target) {
        long now = currentTimeMillis();
        while (now < target) {
            Thread.onSpinWait();
            now = currentTimeMillis();
        }
        return now;
    }

    long currentTimeMillis() {
        return System.currentTimeMillis();
    }
}
