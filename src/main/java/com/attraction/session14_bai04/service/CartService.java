package com.attraction.session14_bai04.service;

import com.attraction.session14_bai04.config.CartProperties;
import com.attraction.session14_bai04.dto.CheckoutResponse;
import com.attraction.session14_bai04.dto.CreateReservationRequest;
import com.attraction.session14_bai04.dto.CreateReservationResponse;
import com.attraction.session14_bai04.dto.ReservationDetailItemResponse;
import com.attraction.session14_bai04.dto.ReservationDetailResponse;
import com.attraction.session14_bai04.dto.ReserveItemRequest;
import com.attraction.session14_bai04.entity.CartReservation;
import com.attraction.session14_bai04.entity.CartReservationItem;
import com.attraction.session14_bai04.entity.Product;
import com.attraction.session14_bai04.entity.ReservationStatus;
import com.attraction.session14_bai04.exception.BusinessException;
import com.attraction.session14_bai04.exception.InsufficientStockException;
import com.attraction.session14_bai04.exception.NotFoundException;
import com.attraction.session14_bai04.repository.CartReservationRepository;
import com.attraction.session14_bai04.repository.ProductRepository;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Phan tich nghiep vu (tom tat):
 * - Input: customerRef, danh sach productId + quantity, reservationId cho checkout/cancel.
 * - Output: reservation trang thai PENDING_PAYMENT/PAID/CANCELLED/EXPIRED, plus expiresAt va thong tin ton kho.
 * - Rui ro can xu ly: khong dung long-running transaction; san pham co the bi deactivate/xoa logic; session khach co the timeout.
 *
 * Giai phap da chon:
 * - Tru kho ngay trong transaction ngan khi reserve.
 * - Luu reservation voi expiresAt ro rang.
 * - Dung scheduler quet cac reservation qua han de release kho va chuyen sang EXPIRED.
 * - Dung pessimistic lock theo tung product row de tranh oversell khi traffic cao.
 *
 * Luong chinh:
 * 1) Reserve -> lock product -> kiem tra kho -> tru kho -> tao PENDING_PAYMENT.
 * 2) Checkout trong han -> chuyen PAID.
 * 3) Cancel/timeout -> tra kho -> chuyen CANCELLED/EXPIRED.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CartService {

    private final ProductRepository productRepository;
    private final CartReservationRepository cartReservationRepository;
    private final CartProperties cartProperties;

    @Transactional
    public CreateReservationResponse createReservation(CreateReservationRequest request) {
        LocalDateTime now = LocalDateTime.now();

        CartReservation reservation = new CartReservation();
        reservation.setCustomerRef(request.customerRef());
        reservation.setStatus(ReservationStatus.PENDING_PAYMENT);
        reservation.setCreatedAt(now);
        reservation.setExpiresAt(now.plusMinutes(cartProperties.getReservationMinutes()));

        Map<Long, Integer> aggregatedItems = aggregateItems(request.items());
        int totalReserved = 0;

        for (Map.Entry<Long, Integer> entry : aggregatedItems.entrySet()) {
            Product product = productRepository.findByIdForUpdate(entry.getKey())
                    .orElseThrow(() -> new NotFoundException("Product not found: " + entry.getKey()));

            if (!Boolean.TRUE.equals(product.getActive())) {
                throw new BusinessException("Product is not active: " + product.getId());
            }

            int requestedQty = entry.getValue();
            if (product.getStockAvailable() < requestedQty) {
                throw new InsufficientStockException("Not enough stock for product " + product.getId());
            }

            product.setStockAvailable(product.getStockAvailable() - requestedQty);

            CartReservationItem item = new CartReservationItem();
            item.setProduct(product);
            item.setQuantity(requestedQty);
            reservation.addItem(item);

            totalReserved += requestedQty;
        }

        CartReservation saved = cartReservationRepository.save(reservation);
        return new CreateReservationResponse(saved.getId(), saved.getStatus(), saved.getExpiresAt(), totalReserved);
    }

    @Transactional
    public CheckoutResponse checkout(Long reservationId) {
        CartReservation reservation = getReservationDetail(reservationId);

        if (reservation.getStatus() == ReservationStatus.PAID) {
            return new CheckoutResponse(reservation.getId(), reservation.getStatus(), reservation.getPaidAt(), "Reservation already paid");
        }

        if (reservation.getStatus() != ReservationStatus.PENDING_PAYMENT) {
            throw new BusinessException("Reservation is not pending. Current status: " + reservation.getStatus());
        }

        if (reservation.getExpiresAt().isBefore(LocalDateTime.now())) {
            expireReservation(reservation.getId(), LocalDateTime.now());
            throw new BusinessException("Reservation expired and stock has been released");
        }

        reservation.setStatus(ReservationStatus.PAID);
        reservation.setPaidAt(LocalDateTime.now());

        return new CheckoutResponse(reservation.getId(), reservation.getStatus(), reservation.getPaidAt(), "Checkout successful");
    }

    @Transactional
    public CheckoutResponse cancel(Long reservationId) {
        CartReservation reservation = getReservationDetail(reservationId);

        if (reservation.getStatus() != ReservationStatus.PENDING_PAYMENT) {
            throw new BusinessException("Only pending reservation can be cancelled");
        }

        releaseStock(reservation);
        reservation.setStatus(ReservationStatus.CANCELLED);
        return new CheckoutResponse(reservation.getId(), reservation.getStatus(), null, "Reservation cancelled and stock released");
    }

    @Transactional(readOnly = true)
    public ReservationDetailResponse getReservation(Long reservationId) {
        CartReservation reservation = getReservationDetail(reservationId);

        List<ReservationDetailItemResponse> items = reservation.getItems().stream()
                .map(item -> new ReservationDetailItemResponse(
                        item.getProduct().getId(),
                        item.getProduct().getSku(),
                        item.getProduct().getName(),
                        item.getQuantity()))
                .toList();

        return new ReservationDetailResponse(
                reservation.getId(),
                reservation.getCustomerRef(),
                reservation.getStatus(),
                reservation.getCreatedAt(),
                reservation.getExpiresAt(),
                reservation.getPaidAt(),
                items
        );
    }

    @Transactional
    public int releaseExpiredReservations() {
        List<CartReservation> expiredReservations = cartReservationRepository.findByStatusAndExpiresAtBefore(
                ReservationStatus.PENDING_PAYMENT,
                LocalDateTime.now()
        );

        int released = 0;
        for (CartReservation reservation : expiredReservations) {
            if (expireReservation(reservation.getId(), LocalDateTime.now())) {
                released++;
            }
        }
        return released;
    }

    @Transactional
    public boolean expireReservation(Long reservationId, LocalDateTime now) {
        CartReservation reservation = getReservationDetail(reservationId);

        if (reservation.getStatus() != ReservationStatus.PENDING_PAYMENT || reservation.getExpiresAt().isAfter(now)) {
            return false;
        }

        releaseStock(reservation);
        reservation.setStatus(ReservationStatus.EXPIRED);
        log.info("Released expired reservation {}", reservationId);
        return true;
    }

    private void releaseStock(CartReservation reservation) {
        for (CartReservationItem item : reservation.getItems()) {
            Long productId = item.getProduct().getId();
            Product lockedProduct = productRepository.findByIdForUpdate(productId)
                    .orElseThrow(() -> new NotFoundException("Cannot release stock because product is missing: " + productId));

            lockedProduct.setStockAvailable(lockedProduct.getStockAvailable() + item.getQuantity());
        }
    }

    private CartReservation getReservationDetail(Long reservationId) {
        return cartReservationRepository.findDetailById(reservationId)
                .orElseThrow(() -> new NotFoundException("Reservation not found: " + reservationId));
    }

    private Map<Long, Integer> aggregateItems(List<ReserveItemRequest> items) {
        Map<Long, Integer> aggregated = new LinkedHashMap<>();
        for (ReserveItemRequest item : items) {
            aggregated.merge(item.productId(), item.quantity(), Integer::sum);
        }
        return aggregated;
    }
}

