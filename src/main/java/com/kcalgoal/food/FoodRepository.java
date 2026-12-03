package com.kcalgoal.food;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FoodRepository extends JpaRepository<Food, UUID> {

    /** pattern must already be lower case and wrapped in % signs. Catalogue plus this user's own foods. */
    @Query("select f from Food f where (f.ownerUserId is null or f.ownerUserId = :userId) "
            + "and (lower(f.name) like :pattern or lower(coalesce(f.brand, '')) like :pattern) order by f.name asc")
    List<Food> search(@Param("userId") UUID userId, @Param("pattern") String pattern, Pageable page);

    @Query("select f from Food f where (f.ownerUserId is null or f.ownerUserId = :userId) and f.kind = :kind "
            + "and (lower(f.name) like :pattern or lower(coalesce(f.brand, '')) like :pattern) order by f.name asc")
    List<Food> searchKind(@Param("userId") UUID userId, @Param("pattern") String pattern,
                          @Param("kind") FoodKind kind, Pageable page);

    @Query("select f from Food f where f.id = :id and (f.ownerUserId is null or f.ownerUserId = :userId)")
    Optional<Food> findVisible(@Param("id") UUID id, @Param("userId") UUID userId);

    @Query("select f from Food f where f.id in :ids and (f.ownerUserId is null or f.ownerUserId = :userId)")
    List<Food> findVisibleByIds(@Param("ids") Collection<UUID> ids, @Param("userId") UUID userId);

    @Query("select f from Food f where f.ownerUserId = :userId order by f.name asc")
    List<Food> mine(@Param("userId") UUID userId);

    long countByOwnerUserId(UUID ownerUserId);
}