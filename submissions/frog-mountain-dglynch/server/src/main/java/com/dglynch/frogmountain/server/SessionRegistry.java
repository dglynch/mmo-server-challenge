package com.dglynch.frogmountain.server;

import com.dglynch.frogmountain.shared.network.Datagram;
import com.dglynch.frogmountain.shared.network.Frame;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.jspecify.annotations.Nullable;

final class SessionRegistry {
    private final CookieService cookies;
    private final WelcomeFactory welcomeFactory;
    private final AtomicInteger nextSessionId = new AtomicInteger(1);
    private final ConcurrentHashMap<Integer, Session> sessions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<HandshakeKey, Session> handshakes = new ConcurrentHashMap<>();

    SessionRegistry(CookieService cookies, WelcomeFactory welcomeFactory) {
        this.cookies = cookies;
        this.welcomeFactory = welcomeFactory;
    }

    Datagram.@Nullable Accept connect(InetSocketAddress remote, long nonce, long cookie, long nowMillis) {
        HandshakeKey key = new HandshakeKey(remote, nonce);
        Session existing = handshakes.get(key);
        if (existing != null && existing.cookie == cookie) {
            return new Datagram.Accept(nonce, existing.id);
        }
        if (!cookies.isValid(remote, nonce, cookie, nowMillis)) {
            return null;
        }

        Session session = handshakes.computeIfAbsent(key, ignored -> createSession(key, cookie));
        return new Datagram.Accept(nonce, session.id);
    }

    Datagram.@Nullable Data receive(Datagram.Data data, InetSocketAddress remote) {
        Session session = sessions.get(data.session());
        if (session == null || !session.remote.equals(remote)) {
            return null;
        }
        return session.receive(data);
    }

    void disconnect(int sessionId, InetSocketAddress remote) {
        Session session = sessions.get(sessionId);
        if (session != null && session.remote.equals(remote) && sessions.remove(sessionId, session)) {
            handshakes.remove(session.key, session);
        }
    }

    int size() {
        return sessions.size();
    }

    private Session createSession(HandshakeKey key, long cookie) {
        while (true) {
            int id = nextSessionId.getAndIncrement();
            if (id == 0) {
                continue;
            }
            Session session = new Session(id, key, cookie, welcomeFactory);
            if (sessions.putIfAbsent(id, session) == null) {
                return session;
            }
        }
    }

    private record HandshakeKey(InetSocketAddress remote, long nonce) {}

    private static final class Session {
        private final int id;
        private final HandshakeKey key;
        private final InetSocketAddress remote;
        private final long cookie;
        private final WelcomeFactory welcomeFactory;
        private int receiveNext = 1;
        private int sendNext = 1;
        private int pendingWelcomeSequence;
        private Frame.@Nullable Welcome welcome;

        Session(int id, HandshakeKey key, long cookie, WelcomeFactory welcomeFactory) {
            this.id = id;
            this.key = key;
            this.remote = key.remote();
            this.cookie = cookie;
            this.welcomeFactory = welcomeFactory;
        }

        synchronized Datagram.@Nullable Data receive(Datagram.Data data) {
            if (data.ack() < 1 || Integer.compareUnsigned(data.ack(), sendNext) > 0) {
                return null;
            }
            if (pendingWelcomeSequence != 0 && Integer.compareUnsigned(data.ack(), pendingWelcomeSequence + 1) >= 0) {
                pendingWelcomeSequence = 0;
                welcome = null;
            }

            for (Datagram.Data.ReliableMessage message : data.reliableMessages()) {
                if (Integer.compareUnsigned(message.sequence(), receiveNext) < 0) {
                    continue;
                }
                if (message.sequence() != receiveNext) {
                    continue;
                }
                if (welcome == null
                        && receiveNext == 1
                        && !message.frames().isEmpty()
                        && message.frames().getFirst() instanceof Frame.Hello hello) {
                    welcome = welcomeFactory.create(id, hello.name());
                    pendingWelcomeSequence = sendNext++;
                }
                receiveNext++;
            }

            if (pendingWelcomeSequence == 0 || welcome == null) {
                return null;
            }
            return new Datagram.Data(
                    id,
                    receiveNext,
                    0,
                    sendNext,
                    (byte) 0,
                    (byte) 1,
                    List.of(new Datagram.Data.ReliableMessage(pendingWelcomeSequence, List.of(welcome))),
                    List.of());
        }
    }
}
