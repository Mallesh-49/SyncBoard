package com.collabspace.canvas.model;

import com.collabspace.board.model.Board;
import com.collabspace.user.model.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "board_crdt_states")
public class BoardCrdtState {

    @Id
    @Column(name = "board_id")
    private UUID boardId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "board_id", nullable = false)
    private Board board;

    @Column(name = "yjs_state", nullable = false, columnDefinition = "bytea")
    private byte[] yjsState;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private User updatedBy;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected BoardCrdtState() {
    }

    public BoardCrdtState(Board board, byte[] yjsState, User updatedBy) {
        this.board = board;
        this.yjsState = yjsState;
        this.updatedBy = updatedBy;
    }

    @PrePersist
    @PreUpdate
    void onSave() {
        this.updatedAt = Instant.now();
    }

    public UUID getBoardId() {
        return boardId;
    }

    public byte[] getYjsState() {
        return yjsState;
    }

    public void setYjsState(byte[] yjsState) {
        this.yjsState = yjsState;
    }

    public void setUpdatedBy(User updatedBy) {
        this.updatedBy = updatedBy;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
