# Bai tap 4 - He thong Quan ly "Gio hang tam" va Dong bo kho

## Phan 1 - Phan tich I/O va de xuat da giai phap

### 1) Phan tich I/O

#### Input chinh

1. `POST /api/products`
   - In: `sku`, `name`, `stockAvailable`
   - Out: thong tin san pham da tao
2. `POST /api/reservations`
   - In: `customerRef`, danh sach `{productId, quantity}`
   - Out: `reservationId`, `status=PENDING_PAYMENT`, `expiresAt`
3. `POST /api/reservations/{id}/checkout`
   - In: `reservationId`
   - Out: `status=PAID` neu thanh cong
4. `POST /api/reservations/{id}/cancel`
   - In: `reservationId`
   - Out: `status=CANCELLED` + da release kho
5. Scheduler (tu dong)
   - In: danh sach reservation `PENDING_PAYMENT` het han
   - Out: doi `EXPIRED` + release kho

#### Output mong doi nghiep vu

- Khong co mat hang trong kho: moi lan reserve se giam kho ngay lap tuc.
- Neu thanh toan trong 15 phut: giu nguyen muc kho da tru (chot don).
- Neu het 15 phut/chua thanh toan/huy: cong kho lai chinh xac.
- Khong dung long-running transaction (khong mo transaction 15 phut).

### 2) Hai giai phap de xuat

## Giai phap 1: DB transaction + trang thai Pending (khong scheduler)

- Khi reserve: transaction ngan, lock row product, tru kho, tao reservation `PENDING_PAYMENT` co `expiresAt`.
- Khi checkout: neu da het han thi release ngay trong request, neu con han thi doi `PAID`.
- Uu diem: code don gian, de debug.
- Nhuoc diem: neu user khong quay lai checkout/cancel thi reservation het han co the ton tai lau, can co trigger khac de don dep.

## Giai phap 2: DB transaction + Scheduled Task quet timeout (duoc chon)

- Reserve/checkout/cancel van la transaction ngan.
- Them scheduler chay dinh ky (60s) de quet reservation `PENDING_PAYMENT` qua han, release kho va doi `EXPIRED`.
- Uu diem: tu dong hoan kho du user mat session, dong tab, timeout.
- Nhuoc diem: phuc tap hon giai phap 1, can monitor scheduler.

### Xu ly bay du lieu

- **San pham bi xoa khi den luc release**: su dung soft-delete (`active=false`) thay vi hard-delete de FK van ton tai, release kho van an toan.
- **Session khach hang timeout**: scheduler khong phu thuoc session, chi dua tren `expiresAt` trong DB.

## Phan 2 - So sanh va lua chon

| Tieu chi | Giai phap 1 (Pending + request-time release) | Giai phap 2 (Pending + Scheduler) |
|---|---|---|
| Toc do xu ly request | Nhanh | Nhanh (them background job nhe) |
| Do an toan du lieu | Trung binh-kha (phu thuoc user quay lai) | Cao (tu dong release du user roi bo) |
| Tai nguyen bo nho/CPU | Thap | Trung binh (them scheduler loop) |
| Do phuc tap bao tri | Thap | Trung binh |
| Phu hop high traffic e-commerce | Trung binh | Cao |

**Lua chon chot:** Giai phap 2 phu hop hon cho he thong truy cap cao vi tu dong xu ly timeout, tranh "treo" ton kho ao.

## Phan 3 - Thiet ke luong va trien khai

### Flowchart (giai phap da chon)

```mermaid
flowchart TD
    A[Create reservation request] --> B[Begin short DB transaction]
    B --> C[Lock product rows]
    C --> D{Enough stock?}
    D -- No --> E[Rollback + return error]
    D -- Yes --> F[Decrease stock + save PENDING reservation + expiresAt]
    F --> G[Commit]

    H[Checkout request] --> I[Load reservation]
    I --> J{Status = PENDING and not expired?}
    J -- Yes --> K[Set PAID + commit]
    J -- No, expired --> L[Release stock + set EXPIRED]
    J -- No, other status --> M[Return business error]

    N[Scheduler every 60s] --> O[Find expired PENDING reservations]
    O --> P[Release stock]
    P --> Q[Set EXPIRED + commit]
```

### Diem ky thuat transaction

- Dung transaction ngan cho reserve/checkout/cancel/release.
- Dung pessimistic lock theo tung row product khi cap nhat ton kho.
- Trang thai don ro rang: `PENDING_PAYMENT`, `PAID`, `CANCELLED`, `EXPIRED`.
- Bat ngoai le nghiep vu: khong du kho, khong tim thay reservation/product, reservation sai trang thai.

### File code chinh da trien khai

- Entity: `Product`, `CartReservation`, `CartReservationItem`, `ReservationStatus`
- Repository: `ProductRepository` (co `findByIdForUpdate`), `CartReservationRepository`
- Service: `CartService`, `ProductService`
- API: `CartController`, `ProductController`
- Scheduler: `ReservationReleaseScheduler`
- Error handling: `GlobalExceptionHandler`

