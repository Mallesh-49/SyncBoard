package com.collabspace.collaboration.repository;

import com.collabspace.collaboration.model.CommentReaction;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentReactionRepository extends JpaRepository<CommentReaction, UUID> {

    List<CommentReaction> findAllByCommentIdIn(List<UUID> commentIds);

    Optional<CommentReaction> findByCommentIdAndUserIdAndEmoji(UUID commentId, UUID userId, String emoji);
}
