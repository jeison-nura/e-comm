package com.blossom.ecomm.inventory.presentation.rest;

import com.blossom.ecomm.inventory.application.dto.Availability;
import com.blossom.ecomm.inventory.application.dto.StockLevel;
import com.blossom.ecomm.inventory.application.dto.StockPage;
import com.blossom.ecomm.inventory.application.port.in.ManageInventoryUseCase;
import com.blossom.ecomm.inventory.domain.model.StockMovement;
import com.blossom.ecomm.inventory.presentation.request.RestockRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class InventoryController {

  private final ManageInventoryUseCase inventory;

  public InventoryController(ManageInventoryUseCase inventory) {
    this.inventory = inventory;
  }

  @GetMapping("/api/inventory/availability")
  public List<Availability> availability(@RequestParam List<UUID> productIds) {
    return inventory.availability(productIds);
  }

  @GetMapping("/api/admin/inventory")
  @PreAuthorize("hasRole('ADMIN')")
  public StockPage<StockLevel> list(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
    return inventory.list(page, size);
  }

  @GetMapping("/api/admin/inventory/{productId}")
  @PreAuthorize("hasRole('ADMIN')")
  public StockLevel get(@PathVariable UUID productId) {
    return inventory.get(productId);
  }

  @GetMapping("/api/admin/inventory/{productId}/movements")
  @PreAuthorize("hasRole('ADMIN')")
  public List<StockMovement> movements(@PathVariable UUID productId) {
    return inventory.recentMovements(productId);
  }

  @PostMapping("/api/admin/inventory/{productId}/restock")
  @PreAuthorize("hasRole('ADMIN')")
  public StockLevel restock(
      @PathVariable UUID productId,
      @Valid @RequestBody RestockRequest request,
      @AuthenticationPrincipal Jwt jwt) {
    return inventory.restock(
        productId, request.quantity(), request.note(), UUID.fromString(jwt.getSubject()));
  }
}
