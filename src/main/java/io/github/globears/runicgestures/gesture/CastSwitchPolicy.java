package io.github.globears.runicgestures.gesture;

/**
 * Decides how a finished gesture stroke should interact with a cast that is already running.
 *
 * <p>This mirrors Iron's quick-cast semantics ({@code Utils#serverSideInitiateQuickCast}):
 * drawing the glyph of the spell that is currently being cast interrupts it and never re-casts it,
 * while drawing the glyph of another spell cancels the ongoing cast and starts the new one.
 *
 * <p>Pure logic, evaluated on the server against the authoritative casting state at the moment the
 * packet arrives (the client only sends the matched slot plus its final view direction).
 */
public final class CastSwitchPolicy {

    public enum Action {
        /** Nothing is being cast: start the spell normally. */
        CAST,
        /** The matched spell is the one being cast: interrupt it and never re-cast it. */
        INTERRUPT,
        /** A different spell is being cast: cancel it, then cast the matched spell. */
        SWITCH
    }

    /**
     * @param casting          whether a cast is in progress right now
     * @param castingSpellId   id of the spell being cast (ignored when {@code casting} is false)
     * @param targetSpellId    id of the spell the finished stroke matched
     */
    public static Action decide(boolean casting, String castingSpellId, String targetSpellId) {
        if (!casting) {
            return Action.CAST;
        }
        return castingSpellId != null && castingSpellId.equals(targetSpellId)
                ? Action.INTERRUPT
                : Action.SWITCH;
    }

    private CastSwitchPolicy() {
    }
}