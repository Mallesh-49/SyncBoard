package com.collabspace.board.model;

public enum BoardRole {
    OWNER,
    EDITOR,
    COMMENTER,
    VIEWER;

    public boolean canManage() {
        return this == OWNER;
    }

    public boolean canEdit() {
        return this == OWNER || this == EDITOR;
    }

    public boolean canComment() {
        return this == OWNER || this == EDITOR || this == COMMENTER;
    }
}
