package com.collabspace.collaboration.repository;

import com.collabspace.collaboration.model.ActivityLog;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, UUID> {

    @EntityGraph(attributePaths = {"actor"})
    List<ActivityLog> findTop50ByBoardIdOrderByCreatedAtDesc(UUID boardId);
}
