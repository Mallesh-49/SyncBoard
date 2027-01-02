package com.collabspace.versioning.model;

import com.collabspace.board.model.Board;
import com.collabspace.user.model.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "board_snapshots")
public class BoardSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "board_id", nullable = false)
    private Board board;

    @Column(nullable = false)
    private long version;

    @Column(nullable = false, length = 150)
    private String label;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "elements_json", nullable = false, columnDefinition = "jsonb")
    private List<Map<String, Object>> elementsJson = new ArrayList<>();

    @Column(name = "yjs_state", columnDefinition = "bytea")
    private byte[] yjsState;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected BoardSnapshot() {
    }

    public BoardSnapshot(
            Board board,
            long version,
            String label,
            List<Map<String, Object>> elementsJson,
            byte[] yjsState,
            User createdBy
    ) {
        this.board = board;
        this.version = version;
        this.label = label;
        this.elementsJson = elementsJson != null ? elementsJson : new ArrayList<>();
        this.yjsState = yjsState;
        this.createdBy = createdBy;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Board getBoard() {
        return board;
    }

    public long getVersion() {
        return version;
    }

    public String getLabel() {
        return label;
    }

    public List<Map<String, Object>> getElementsJson() {
        return elementsJson;
    }

    public byte[] getYjsState() {
        return yjsState;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
