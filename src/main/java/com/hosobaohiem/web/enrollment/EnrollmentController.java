package com.hosobaohiem.web.enrollment;

import com.hosobaohiem.web.enrollment.EnrollmentModels.*;
import jakarta.servlet.http.HttpSession;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/enrollment")
public class EnrollmentController {
  private final InsuranceCart cart;
  private final PricingService pricing;
  private final ProductRepository products;
  private final OrderService orders;

  public EnrollmentController(
      InsuranceCart cart, PricingService pricing, ProductRepository products, OrderService orders) {
    this.cart = cart;
    this.pricing = pricing;
    this.products = products;
    this.orders = orders;
  }

  @GetMapping("/bootstrap")
  public Map<String, Object> bootstrap(HttpSession session) {
    synchronized (session) {
      if (session.getAttribute(EnrollmentAccess.CSRF) == null)
        session.setAttribute(EnrollmentAccess.CSRF, UUID.randomUUID().toString());
      return Map.of(
          "csrfToken",
          session.getAttribute(EnrollmentAccess.CSRF),
          "demoFailuresEnabled",
          orders.failuresEnabled() && EnrollmentAccess.isAdmin(),
          "disclosure",
          PricingService.DISCLOSURE,
          "scope",
          "Bên mua = người được bảo hiểm thành niên; một sản phẩm chính và bổ trợ cho cùng người."
              + " Chưa tích hợp định danh, chữ ký điện tử, thu phí hoặc phát hành hợp đồng.");
    }
  }

  @GetMapping("/products")
  public List<InsuranceProduct> products() {
    return products.findAllByActiveTrueOrderByKindAscCodeAsc();
  }

  @GetMapping("/cart")
  public List<Selection> cart() {
    return cart.items();
  }

  @PutMapping("/cart")
  public List<Selection> set(@RequestBody Selection selection, HttpSession session) {
    synchronized (session) {
      pricing.validateSelection(selection);
      pricing.validateCartUpdate(selection, cart.items());
      cart.set(selection);
      return cart.items();
    }
  }

  @DeleteMapping("/cart/{code}")
  public List<Selection> remove(@PathVariable String code, HttpSession session) {
    synchronized (session) {

      products
          .findById(code)
          .filter(p -> "MAIN".equals(p.kind))
          .ifPresent(
              p -> {
                for (Selection s : cart.items())
                  products
                      .findById(s.productCode())
                      .filter(r -> "RIDER".equals(r.kind) && code.equals(r.requiredMainCode))
                      .ifPresent(r -> cart.remove(r.code));
              });
      cart.remove(code);
      return cart.items();
    }
  }

  @GetMapping("/draft")
  public ResponseEntity<Application> draft(HttpSession session) {
    synchronized (session) {
      return cart.draft() == null
          ? ResponseEntity.noContent().build()
          : ResponseEntity.ok(cart.draft());
    }
  }

  @PutMapping("/draft")
  public ResponseEntity<Void> saveDraft(@RequestBody Application draft, HttpSession session) {
    synchronized (session) {
      pricing.validateDraftBounds(draft);
      cart.draft(draft);
      return ResponseEntity.noContent().build();
    }
  }

  @DeleteMapping("/draft")
  public ResponseEntity<Void> clearDraft(HttpSession session) {
    synchronized (session) {
      cart.clearDraft();
      return ResponseEntity.noContent().build();
    }
  }

  @PostMapping("/validate/{step}")
  public Map<String, Boolean> validateStep(
      @PathVariable String step, @RequestBody Application application, HttpSession session) {
    synchronized (session) {
      pricing.validateStep(step, application, cart.items());
      return Map.of("valid", true);
    }
  }

  @PostMapping("/quote")
  public Quote quote(@RequestBody Application application, HttpSession session) {
    synchronized (session) {
      Quote q = pricing.calculate(application, cart.items());
      cart.quote(q);
      return q;
    }
  }

  @GetMapping("/quote")
  public ResponseEntity<Quote> currentQuote(HttpSession session) {
    synchronized (session) {
      Quote q = cart.quote();
      return q == null || !q.expiresAt().isAfter(java.time.Instant.now())
          ? ResponseEntity.noContent().build()
          : ResponseEntity.ok(q);
    }
  }

  @PostMapping("/submit")
  public Receipt submit(@RequestBody Submit request, HttpSession session) {
    synchronized (session) {
      if (request == null
          || request.quoteId() == null
          || !request.quoteId().matches("[a-f0-9-]{36}"))
        throw EnrollmentException.invalid("Thiếu mã bản xác nhận phí.");
      FailurePoint failure =
          request.failurePoint() == null ? FailurePoint.NONE : request.failurePoint();
      if (failure != FailurePoint.NONE && !EnrollmentAccess.isAdmin())
        throw new EnrollmentException(
            HttpStatus.FORBIDDEN, "ADMIN_ONLY", "Chỉ quản trị viên được chạy tình huống lỗi demo.");
      var existing = orders.existing(request.quoteId(), EnrollmentAccess.actor());
      if (existing.isPresent()) {
        cart.clearAfterCommit(request.quoteId());
        return existing.get();
      }
      Quote q = cart.quote();
      if (q == null || !q.id().equals(request.quoteId()))
        throw EnrollmentException.conflict(
            "Phương án đã thay đổi hoặc phiên không chứa bản xác nhận này. Vui lòng tính lại phí.");
      Receipt result;
      try {
        result = orders.submit(q, EnrollmentAccess.actor(), failure);
      } catch (DataIntegrityViolationException ex) {

        var replay = orders.existing(q.id(), EnrollmentAccess.actor());
        if (replay.isEmpty()) throw ex;
        result = replay.get();
      }
      cart.clearAfterCommit(q.id());
      return result;
    }
  }

  @GetMapping("/orders")
  public List<Receipt> list() {
    return orders.list(EnrollmentAccess.actor());
  }

  @GetMapping("/orders/{number}")
  public Map<String, Object> detail(@PathVariable String number) {
    return orders.detail(number, EnrollmentAccess.actor());
  }

  @GetMapping("/evidence")
  public Map<String, Long> evidence() {
    if (!orders.failuresEnabled() || !EnrollmentAccess.isAdmin())
      throw new EnrollmentException(
          HttpStatus.FORBIDDEN,
          "DEMO_DISABLED",
          "Minh chứng demo chỉ dành cho quản trị viên trong profile seminar.");
    return orders.counts(EnrollmentAccess.actor());
  }
}
