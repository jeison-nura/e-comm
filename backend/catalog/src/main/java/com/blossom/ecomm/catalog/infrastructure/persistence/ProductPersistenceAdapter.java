package com.blossom.ecomm.catalog.infrastructure.persistence;

import com.blossom.ecomm.catalog.application.dto.PageResult;
import com.blossom.ecomm.catalog.application.dto.ProductSearch;
import com.blossom.ecomm.catalog.application.port.out.ProductRepositoryPort;
import com.blossom.ecomm.catalog.domain.model.Product;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

@Repository
public class ProductPersistenceAdapter implements ProductRepositoryPort {

  private final ProductJpaRepository repository;

  public ProductPersistenceAdapter(ProductJpaRepository repository) {
    this.repository = repository;
  }

  @Override
  public Product save(Product product) {
    return repository.saveAndFlush(ProductJpaEntity.from(product)).toDomain();
  }

  @Override
  public Optional<Product> findById(UUID id) {
    return repository.findById(id).map(ProductJpaEntity::toDomain);
  }

  @Override
  public List<Product> findAllByIds(List<UUID> ids) {
    return repository.findAllById(ids).stream().map(ProductJpaEntity::toDomain).toList();
  }

  @Override
  public PageResult<Product> search(ProductSearch search) {
    Sort.Direction direction = search.ascending() ? Sort.Direction.ASC : Sort.Direction.DESC;
    Sort sort = Sort.by(direction, search.sortBy()).and(Sort.by("id"));
    Page<ProductJpaEntity> page =
        repository.findAll(matching(search), PageRequest.of(search.page(), search.size(), sort));
    return new PageResult<>(
        page.getContent().stream().map(ProductJpaEntity::toDomain).toList(),
        page.getNumber(),
        page.getSize(),
        page.getTotalElements(),
        page.getTotalPages());
  }

  private static Specification<ProductJpaEntity> matching(ProductSearch search) {
    return (root, query, cb) -> {
      List<Predicate> predicates = new ArrayList<>();
      if (!search.includeInactive()) {
        predicates.add(cb.isTrue(root.get("active")));
      }
      if (hasText(search.name())) {
        String escaped =
            search
                .name()
                .strip()
                .toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        predicates.add(cb.like(cb.lower(root.get("name")), "%" + escaped + "%", '\\'));
      }
      if (hasText(search.category())) {
        predicates.add(
            cb.equal(
                cb.lower(root.get("category")),
                search.category().strip().toLowerCase(Locale.ROOT)));
      }
      if (search.minPrice() != null) {
        predicates.add(cb.greaterThanOrEqualTo(root.get("price"), search.minPrice()));
      }
      if (search.maxPrice() != null) {
        predicates.add(cb.lessThanOrEqualTo(root.get("price"), search.maxPrice()));
      }
      return cb.and(predicates.toArray(Predicate[]::new));
    };
  }

  private static boolean hasText(String value) {
    return value != null && !value.isBlank();
  }
}
