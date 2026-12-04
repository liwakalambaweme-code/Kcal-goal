package com.kcalgoal.device;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DeviceRepository extends JpaRepository<Device, UUID> {

    @Query("select d from Device d where d.userId = :userId order by d.createdAt asc")
    List<Device> forUser(@Param("userId") UUID userId);

    @Query("select d from Device d where d.id = :id and d.userId = :userId")
    Optional<Device> findOwned(@Param("id") UUID id, @Param("userId") UUID userId);

    @Query("select d from Device d where d.userId = :userId and d.primaryDevice = true")
    Optional<Device> findPrimary(@Param("userId") UUID userId);

    long countByUserId(UUID userId);
}
