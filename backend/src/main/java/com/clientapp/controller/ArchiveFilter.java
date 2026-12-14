package com.clientapp.controller;

/** Turns the "archived" query parameter into the repository filter (null means "all"). */
final class ArchiveFilter {

    private ArchiveFilter() {
    }

    static Boolean parse(String value) {
        return switch (value) {
            case "true" -> Boolean.TRUE;
            case "all" -> null;
            default -> Boolean.FALSE;
        };
    }
}
