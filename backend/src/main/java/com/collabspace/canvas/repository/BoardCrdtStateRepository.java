package com.collabspace.canvas.repository;

import com.collabspace.canvas.model.BoardCrdtState;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BoardCrdtStateRepository extends JpaRepository<BoardCrdtState, UUID> {
}
