package cromveil.combatnumbers.core.animation;

import com.mojang.serialization.Codec;

import java.util.Locale;

public enum Channel {
	SCALE(1f),
	X(0f),
	Y(0f),
	OPACITY(1f),
	ROTATION(0f);

	private static final Channel[] ALL = values();
	public static final int COUNT = ALL.length;
	public static final float[] DEFAULTS;

	static {
		DEFAULTS = new float[ALL.length];
		for (int i = 0; i < ALL.length; i++) {
			DEFAULTS[i] = ALL[i].defaultValue;
		}
	}

	private final float defaultValue;

	Channel(float defaultValue) {
		this.defaultValue = defaultValue;
	}

	/** Avoids {@code values()} array clones in hot sampling loops. */
	public static Channel byIndex(int index) {
		return ALL[index];
	}

	public float defaultValue() {
		return defaultValue;
	}

	public int index() {
		return ordinal();
	}

	public static Channel byName(String name) {
		try {
			return valueOf(name.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	public static final Codec<Channel> CODEC = Codec.STRING.xmap(
			name -> {
				Channel ch = byName(name);
				if (ch == null)
					throw new IllegalArgumentException("Unknown channel: " + name);
				return ch;
			},
			ch -> ch.name().toLowerCase(Locale.ROOT));
}
