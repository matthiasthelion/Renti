package vn.rikkeijb.renti.house_service.storage;

/** url: đường dẫn https để hiển thị; publicId: mã trên Cloudinary, cần để xóa ảnh */
public record StoredImage(String url, String publicId) {
}