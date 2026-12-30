package vn.rikkeijb.renti.house_service.common.tx;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Chạy việc ngoài DB (gọi Cloudinary) đúng lúc: sau khi commit, hoặc chỉ khi rollback */
public final class AfterTransaction {

    private AfterTransaction() {
    }

    /** Ví dụ xóa ảnh trên Cloudinary: chỉ xóa khi DB đã chắc chắn không còn trỏ tới ảnh */
    public static void onCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }

    /** Ví dụ ảnh đã tải lên nhưng DB lỗi: xóa lại để Cloudinary không giữ ảnh mồ côi */
    public static void onRollback(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    action.run();
                }
            }
        });
    }
}