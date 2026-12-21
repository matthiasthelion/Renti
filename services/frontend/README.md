# Frontend – Nhà trọ thông minh

Giao diện web cho 3 vai trò Người thuê, Chủ trọ và Admin. Mọi request đều gọi qua API Gateway với tiền tố `/api/v1`.

**Công nghệ:** React 19 · TypeScript · Vite 8 · Ant Design 6 · React Router 8 · TanStack Query 5 · Axios · Leaflet / react-leaflet 5 · Day.js

## Chạy ở máy cá nhân

Yêu cầu Node.js 22 trở lên.

```bash
cp .env.example .env
npm install
npm run dev          # http://localhost:5173
```

## Dữ liệu giả lập (mặc định bật)

Backend chưa sẵn sàng nên `VITE_USE_MOCK=true`: mọi hàm trong `src/api/` trả về dữ liệu mẫu trong `src/mocks/`, **không gửi request nào tới backend**. Thanh trên cùng có nhãn "Dữ liệu giả lập" để nhận biết.

- Đăng nhập bằng nút nhanh trên trang đăng nhập, hoặc gõ tay (mật khẩu chung `12345678`):

  | Vai trò | Email |
  | --- | --- |
  | Người thuê | `nguoithue@demo.vn` |
  | Chủ trọ | `chutro@demo.vn` |
  | Admin | `admin@demo.vn` |

- Tìm phòng theo bán kính dùng công thức Haversine ngay trên trình duyệt với 12 phòng mẫu ở TP.HCM.
- Thao tác ghi (đặt lịch hẹn, báo đã chuyển khoản, đánh dấu đã đọc) chỉ lưu trong bộ nhớ: tải lại trang (F5) là dữ liệu về như ban đầu.
- Muốn thêm dữ liệu mẫu: sửa `src/mocks/db.ts`.

**Khi backend chạy được:** đặt `VITE_USE_MOCK=false` trong `.env` rồi chạy lại `npm run dev`. Lúc đó Vite chuyển mọi request `/api` sang `http://localhost:8080` (API Gateway), nên không cần cấu hình CORS.

Mỗi file `src/api/*Api.ts` có hai bản cùng kiểu dữ liệu: `real` (gọi API) và `mock` (dữ liệu mẫu). TypeScript bắt buộc hai bản giống nhau về hàm và kiểu, nên khi đổi API thật thì phải đổi cả bản mock, tránh lệch nhau.

| Lệnh | Tác dụng |
| --- | --- |
| `npm run dev` | Chạy server phát triển, tự tải lại khi sửa code |
| `npm run build` | Kiểm tra kiểu (TypeScript) rồi build ra `dist/` |
| `npm run preview` | Chạy thử bản build |
| `npm run lint` | Kiểm tra code bằng oxlint |

## Cấu trúc thư mục

```text
src
├── app/            # App gốc: providers, router, theme, QueryClient
├── api/            # Axios + hàm gọi API, mỗi file ứng với một service backend
│   ├── http.ts     # Gắn JWT, tự refresh token khi gặp 401, chuẩn hóa lỗi
│   ├── authApi.ts          → identity-service
│   ├── roomApi.ts          → house-service
│   ├── appointmentApi.ts   → house-service
│   ├── contractApi.ts      → contract-service
│   ├── invoiceApi.ts       → payment-service
│   └── notificationApi.ts  → notification-service
├── mocks/          # Dữ liệu giả lập (db.ts) và tiện ích (Haversine, độ trễ giả)
├── auth/           # AuthContext (đăng nhập/đăng xuất), RequireRole (chặn route theo vai trò)
├── components/     # Component dùng chung: RoomMap (Leaflet), PagePlaceholder, PageLoading
├── layouts/        # PublicLayout (khách), DashboardLayout (menu trái theo vai trò)
├── pages/
│   ├── public/     # Trang chủ tìm phòng, chi tiết phòng, đăng nhập, đăng ký…
│   ├── tenant/     # Lịch hẹn, hợp đồng, hóa đơn + VietQR
│   ├── landlord/   # Khu trọ, phòng, hợp đồng, chốt điện nước, hóa đơn, thống kê
│   ├── admin/      # Kiểm duyệt tin, tài khoản, tiện ích, thống kê
│   └── shared/     # Thông báo, hồ sơ (dùng cho mọi vai trò)
├── types/          # Kiểu dữ liệu: ApiResponse, Page, Room, Contract, Invoice…
└── utils/          # Định dạng tiền VNĐ, ngày dd/MM/yyyy, nhãn trạng thái
```

## Tình trạng các trang

| Trang | Mã chức năng | Trạng thái |
| --- | --- | --- |
| Tìm phòng theo bán kính trên bản đồ | FT-01 → FT-03 | Chạy được với dữ liệu giả lập, đã viết sẵn lời gọi `GET /rooms/nearby` |
| Chi tiết phòng + đặt lịch hẹn | FT-04, FT-06 | Chạy được với dữ liệu giả lập |
| Đăng nhập, đăng ký, quên mật khẩu | FC-01 → FC-03 | Chạy được với dữ liệu giả lập |
| Người thuê: lịch hẹn, hợp đồng (xem trước dạng văn bản), hóa đơn (thông tin chuyển khoản, báo đã chuyển khoản) | FT-06 → FT-09 | Chạy được với dữ liệu giả lập; ảnh QR và PDF thật cần backend |
| Thông báo | FC-05 | Chạy được với dữ liệu giả lập |
| Hồ sơ cá nhân, toàn bộ trang Chủ trọ và Admin | FL-xx, FA-xx | Khung trang (`PagePlaceholder`), cần làm tiếp |

Các trang trên đang dùng kiểu dữ liệu tạm trong `src/types/domain.ts`. Khi chốt DTO ở backend, sửa lại file này cho khớp.

## Quy ước

- **Thêm trang mới:** tạo component trong `pages/<vai-trò>/`, khai báo route trong `app/router.tsx`, thêm một dòng menu trong `layouts/menus.tsx`.
- **Gọi API:** viết hàm trong `api/*Api.ts`, dùng trong trang qua `useQuery` (đọc) hoặc `useMutation` (ghi). Không gọi `axios` trực tiếp trong trang.
- **Import:** dùng alias `@/` thay cho đường dẫn tương đối dài (`@/api/http`).
- **Hiển thị tiền và ngày:** dùng `formatVnd`, `formatDate` trong `utils/format.ts`.

## Docker

`Dockerfile` build ra image Nginx chứa file tĩnh. Cấu hình Nginx nằm ở `deploy/nginx/nginx.conf` của repo và được gắn vào khi chạy bằng Compose:

```yaml
  frontend:
    build:
      context: ./services/frontend
      args:
        VITE_USE_MOCK: "false"
    ports: ["80:80"]
    volumes:
      - ./deploy/nginx/nginx.conf:/etc/nginx/conf.d/default.conf:ro
    depends_on: [gateway]
```
