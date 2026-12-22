package cromveil.combatnumbers.core.animation;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public record Step(String at, int startMs, int durationMs, int plays, String label,
		Stagger stagger, Playback playback, Map<Channel, Interpolator> channels) {

	public Step {
		EnumMap<Channel, Interpolator> ordered = new EnumMap<>(Channel.class);
		ordered.putAll(channels);
		channels = Collections.unmodifiableMap(ordered);
		if (playback == null)
			playback = Playback.FORWARD;
	}

	public boolean hasStagger() {
		return stagger != null;
	}

	public Interpolator channel(Channel ch) {
		return channels.get(ch);
	}

	public boolean hasChannel(Channel ch) {
		return channel(ch) != null;
	}
}
