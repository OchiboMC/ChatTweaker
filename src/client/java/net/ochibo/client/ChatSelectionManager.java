package net.ochibo.client;

public class ChatSelectionManager {
    public static int selectedIndex = -1;
    public static int hoveredIndex = -1;
    public static long lastClickedTick = -1;

    public static void clearSelection() {
        selectedIndex = -1;
    }
}