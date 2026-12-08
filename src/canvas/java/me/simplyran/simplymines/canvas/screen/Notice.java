package me.simplyran.simplymines.canvas.screen;

import net.kyori.adventure.text.Component;

record Notice(Component message, long until) {

    private static final long MILLIS = 4000;

    static final Notice NONE = new Notice(null, 0);

    static Notice of(Component message) {
        return new Notice(message, System.currentTimeMillis() + MILLIS);
    }

    Component current() {
        return System.currentTimeMillis() < until ? message : null;
    }
}
