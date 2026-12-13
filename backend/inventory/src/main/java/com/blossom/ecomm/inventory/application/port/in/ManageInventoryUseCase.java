package com.blossom.ecomm.inventory.application.port.in;

import com.blossom.ecomm.inventory.application.dto.Availability;
import com.blossom.ecomm.inventory.application.dto.StockLevel;
import com.blossom.ecomm.inventory.application.dto.StockPage;
import com.blossom.ecomm.inventory.domain.model.StockMovement;
import java.util.List;
import java.util.UUID;

public interface ManageInventoryUseCase {

  StockPage<StockLevel> list(int page, int size);

  StockLevel get(UUID productId);

  StockLevel restock(UUID productId, int quantity, String note, UUID adminId);

  List<StockMovement> recentMovements(UUID productId);

  List<Availability> availability(List<UUID> productIds);
}
