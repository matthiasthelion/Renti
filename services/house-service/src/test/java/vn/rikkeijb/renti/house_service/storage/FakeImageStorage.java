package vn.rikkeijb.renti.house_service.storage;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

public class FakeImageStorage implements ImageStorage {

    public final List<String> uploadedFolders = new CopyOnWriteArrayList<>();
    public final List<String> deleted = new CopyOnWriteArrayList<>();
    private final AtomicInteger seq = new AtomicInteger();

    @Override
    public StoredImage upload(byte[] content, String filename, String folder) {
        uploadedFolders.add(folder);
        String publicId = folder + "/img-" + seq.incrementAndGet();
        return new StoredImage("https://res.cloudinary.com/test/image/upload/" + publicId + ".png", publicId);
    }

    @Override
    public void delete(String publicId) {
        deleted.add(publicId);
    }

    public void reset() {
        uploadedFolders.clear();
        deleted.clear();
    }
}