package vn.rikkeijb.renti.house_service.storage;

import org.slf4j.LoggerFactory;

/** Nơi lưu ảnh. Chạy thật dùng Cloudinary; test dùng bản giả để không cần mạng */
public interface ImageStorage {

    StoredImage upload(byte[] content, String filename, String folder);

    void delete(String publicId);

    /** Xóa nhưng không ném lỗi: dùng sau khi DB đã commit, lúc đó không còn gì để rollback */
    default void deleteQuietly(String publicId) {
        try {
            delete(publicId);
        } catch (RuntimeException ex) {
            LoggerFactory.getLogger(ImageStorage.class)
                    .warn("Không xóa được ảnh {} trên kho ảnh, cần dọn tay: {}", publicId, ex.getMessage());
        }
    }
}