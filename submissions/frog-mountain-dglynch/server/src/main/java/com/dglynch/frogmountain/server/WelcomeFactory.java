package com.dglynch.frogmountain.server;

import com.dglynch.frogmountain.shared.network.Frame;

final class WelcomeFactory {
    Frame.Welcome create(int playerId, String requestedName) {
        StringBuilder sanitized = new StringBuilder();
        requestedName
                .codePoints()
                .filter(WelcomeFactory::isAllowedNameCodePoint)
                .forEach(sanitized::appendCodePoint);
        String name = sanitized.toString();
        if (name.isEmpty() || name.length() > 16) {
            name = "Player" + Integer.toUnsignedString(playerId);
        }
        return new Frame.Welcome(playerId, 0, 5_000.0f, 5_000.0f, name);
    }

    private static boolean isAllowedNameCodePoint(int codePoint) {
        return (codePoint >= 'A' && codePoint <= 'Z')
                || (codePoint >= 'a' && codePoint <= 'z')
                || (codePoint >= '0' && codePoint <= '9')
                || codePoint == ' '
                || codePoint == '_'
                || codePoint == '-'
                || codePoint == '.';
    }
}
