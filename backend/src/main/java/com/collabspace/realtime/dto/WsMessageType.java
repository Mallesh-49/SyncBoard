package com.collabspace.realtime.dto;

public enum WsMessageType {
    PRESENCE_STATE,
    USER_JOINED,
    USER_LEFT,
    CURSOR_MOVE,
    ELEMENT_CREATE,
    ELEMENT_UPDATE,
    ELEMENT_DELETE,
    ERROR
}
