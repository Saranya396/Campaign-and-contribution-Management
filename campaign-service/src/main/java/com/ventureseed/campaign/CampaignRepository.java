package com.ventureseed.campaign;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {
	List<Campaign> findByStatusOrderByCreatedAtDesc(String status);

	List<Campaign> findAllByOrderByCreatedAtDesc();

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Campaign c where c.id=:id")
	Optional<Campaign> lockById(@Param("id") Long id);
}
