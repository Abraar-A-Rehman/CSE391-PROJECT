package com.clientapp.entity;

/**
 * ADMIN and MEMBER are staff of a firm. CLIENT is a client-portal login: it is linked to one
 * client record and can only read that client's cases (see PortalController).
 */
public enum Role {
    ADMIN,
    MEMBER,
    CLIENT;

    public boolean isStaff() {
        return this != CLIENT;
    }
}
