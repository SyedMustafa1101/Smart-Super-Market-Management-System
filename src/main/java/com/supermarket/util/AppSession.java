package com.supermarket.util;

import com.supermarket.model.User;

public final class AppSession {
    private static User currentUser;

    private AppSession() {}

    public static void login(User user) { currentUser = user; }
    public static void logout() { currentUser = null; }
    public static User getCurrentUser() { return currentUser; }
    public static int getCurrentUserId() { return currentUser == null ? 1 : currentUser.getId(); }
    public static String getCurrentUserName() { return currentUser == null ? "System" : currentUser.getFullName(); }
    public static String getCurrentRole() { return currentUser == null ? "ADMIN" : currentUser.getRoleName(); }
    public static boolean isAdmin() { return "ADMIN".equalsIgnoreCase(getCurrentRole()); }
}
