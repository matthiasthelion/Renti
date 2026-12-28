package vn.rikkeijb.renti.identity_service.common.iddoc;

public class InvalidIdDocumentException extends RuntimeException {

    public InvalidIdDocumentException(String message) {
        super(message);
    }
}