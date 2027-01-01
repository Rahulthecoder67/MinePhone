package dev.minephone.calls;

import com.google.gson.JsonObject;
import dev.minephone.storage.DataStore;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-side call signaling for voice/video calls routed through an external WebRTC room. */
public final class CallManager {
    public static final String STATE_RINGING = "RINGING";
    public static final String STATE_ACTIVE = "ACTIVE";
    public static final String STATE_ENDED = "ENDED";
    public static final String STATE_REJECTED = "REJECTED";

    public static final class Call {
        public final String id;
        public final UUID caller;
        public final UUID callee;
        public final String host;
        public final String room;
        public long startedAt;
        public String state;

        Call(String id, UUID caller, UUID callee, String host, String room) {
            this.id = id;
            this.caller = caller;
            this.callee = callee;
            this.host = host;
            this.room = room;
            this.startedAt = System.currentTimeMillis();
            this.state = STATE_RINGING;
        }
    }

    private static final Map<String, Call> CALLS = new HashMap<>();

    private CallManager() {
    }

    public static synchronized Call start(UUID caller, UUID callee, String host) {
        for (Call c : CALLS.values()) {
            if (c.state.equals(STATE_RINGING) || c.state.equals(STATE_ACTIVE)) {
                if (c.callee.equals(caller) || c.caller.equals(callee)) return null;
            }
        }
        String id = UUID.randomUUID().toString().substring(0, 10);
        String room = "minephone-" + id;
        Call call = new Call(id, caller, callee, (host == null || host.isBlank()) ? "https://meet.jit.si" : host, room);
        CALLS.put(id, call);
        return call;
    }

    public static Call get(String id) {
        return CALLS.get(id);
    }

    public static synchronized Call accept(String id, UUID callee) {
        Call c = CALLS.get(id);
        if (c == null || !c.callee.equals(callee) || !c.state.equals(STATE_RINGING)) return null;
        c.state = STATE_ACTIVE;
        c.startedAt = System.currentTimeMillis();
        return c;
    }

    public static synchronized Call reject(String id, UUID callee) {
        Call c = CALLS.get(id);
        if (c == null || !c.callee.equals(callee)) return null;
        c.state = STATE_REJECTED;
        callEndedHook(c, "rejected");
        return c;
    }

    public static synchronized Call end(String id, UUID actor) {
        Call c = CALLS.get(id);
        if (c == null) return null;
        if (!c.caller.equals(actor) && !c.callee.equals(actor)) return null;
        c.state = STATE_ENDED;
        callEndedHook(c, "ended");
        return c;
    }

    private static void callEndedHook(Call c, String reason) {
        JsonObject log = DataStore.section("callLog");
        log.addProperty(c.id, reason);
        DataStore.markDirty();
        CALLS.remove(c.id);
    }

    public static Call incomingFor(UUID uuid) {
        for (Call c : CALLS.values()) {
            if (c.state.equals(STATE_RINGING) && c.callee.equals(uuid)) return c;
        }
        return null;
    }

    public static Call activeFor(UUID uuid) {
        for (Call c : CALLS.values()) {
            if (c.state.equals(STATE_ACTIVE) && (c.caller.equals(uuid) || c.callee.equals(uuid))) return c;
        }
        return null;
    }

    public static void cleanupStale() {
        long now = System.currentTimeMillis();
        CALLS.entrySet().removeIf(e -> {
            Call c = e.getValue();
            boolean ringingTooLong = c.state.equals(STATE_RINGING) && now - c.startedAt > 60_000L;
            return ringingTooLong;
        });
    }
}
