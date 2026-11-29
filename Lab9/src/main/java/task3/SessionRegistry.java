package task3;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class SessionRegistry {
    public record Session(long id, String userId) {}

    private static final AtomicLong IDS = new AtomicLong();
    private final ConcurrentMap<String, Session> sessions = new ConcurrentHashMap<>();

    public Session getOrCreate(String userId) {
        return sessions.computeIfAbsent(userId, id -> new Session(IDS.incrementAndGet(), id));
    }

    public boolean createIfAbsent(String userId) {
        boolean[] created = {false};
        sessions.computeIfAbsent(userId, id -> { created[0] = true; return new Session(IDS.incrementAndGet(), id); });
        return created[0];
    }

    public boolean remove(Session session) {
        return sessions.remove(session.userId(), session); 
    }

    public Optional<Session> find(String userId) { return Optional.ofNullable(sessions.get(userId)); }
    public int size() { return sessions.size(); }
    public Map<String, Session> snapshot() { return Map.copyOf(sessions); }
}