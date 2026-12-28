package com.skyblockexp.ezlifesteal.model;

/**
 * A lifesteal-core.yml setting that can be changed in the setup menu.
 */
public enum SetupOption {
    DEFAULT_HEARTS("default-hearts", "Starting hearts", Kind.NUMBER, 10.0D, 1.0D),
    MIN_HEARTS("min-hearts", "Lowest hearts", Kind.NUMBER, 1.0D, 1.0D),
    MAX_HEARTS("max-hearts", "Most hearts", Kind.NUMBER, 40.0D, 1.0D),
    HEARTS_PER_KILL("hearts-per-kill", "Hearts gained per kill", Kind.NUMBER, 1.0D, 0.5D),
    HEARTS_LOST("hearts-lost-on-death", "Hearts lost per death", Kind.NUMBER, 1.0D, 0.5D),
    BAN_AT_ZERO("ban-when-zero-hearts", "Ban on the last heart", Kind.TOGGLE, true, 0.0D),
    BAN_DURATION("elimination.duration", "Elimination length", Kind.DURATION, "0", 0.0D),
    CRYSTALS("pvp-rules.crystal-damage", "End crystal damage", Kind.TOGGLE, true, 0.0D),
    ANCHORS("pvp-rules.anchor-and-bed-damage", "Anchor and bed damage", Kind.TOGGLE, true, 0.0D),
    TOTEMS("pvp-rules.totems", "Totems of undying", Kind.TOGGLE, true, 0.0D);

    /** How a value is edited. */
    public enum Kind {
        NUMBER,
        TOGGLE,
        DURATION
    }

    private final String key;

    private final String label;

    private final Kind kind;

    private final Object fallback;

    private final double step;

    SetupOption(String key, String label, Kind kind, Object fallback, double step) {
        this.key = key;
        this.label = label;
        this.kind = kind;
        this.fallback = fallback;
        this.step = step;
    }

    public String key() {
        return key;
    }

    public String label() {
        return label;
    }

    public Kind kind() {
        return kind;
    }

    public Object fallback() {
        return fallback;
    }

    public double step() {
        return step;
    }
}
