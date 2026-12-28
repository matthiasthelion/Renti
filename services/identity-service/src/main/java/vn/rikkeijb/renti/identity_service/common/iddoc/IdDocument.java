package vn.rikkeijb.renti.identity_service.common.iddoc;

import vn.rikkeijb.renti.identity_service.entity.IdDocumentType;

/** Giấy tờ đã chuẩn hóa: số viết hoa, bỏ khoảng trắng; country là mã ISO 3166-1 alpha-2 */
public record IdDocument(IdDocumentType type, String number, String country) {
}