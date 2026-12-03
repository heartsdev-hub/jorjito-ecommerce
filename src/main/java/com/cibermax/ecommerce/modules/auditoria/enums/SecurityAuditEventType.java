package com.cibermax.ecommerce.modules.auditoria.enums;

public enum SecurityAuditEventType {
    LOGIN_SUCCESS,
    LOGIN_FAILED,
    LOGOUT,
    TOKEN_REFRESHED,
    TOKEN_REUSE_DETECTED,
    SESSION_REVOKED,
    ACCOUNT_LOCKED,
    ACCOUNT_DISABLED,
    PASSWORD_CHANGED,
    ROLE_CHANGED,
    ACCESS_DENIED
}
