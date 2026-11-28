package dev.scaffold.client.module.modules;

import dev.scaffold.client.module.Module;
import dev.scaffold.client.setting.BoolSetting;
import dev.scaffold.client.setting.EnumSetting;

public class SilentRotationModule extends Module {
	public final EnumSetting<Hold> hold = add(new EnumSetting<>("Hold", Hold.NORMAL));
	public final BoolSetting jitter = add(new BoolSetting("Jitter", true));

	public enum Hold {
		SHORT(2),
		NORMAL(3),
		LONG(5);

		private final int ticks;

		Hold(int ticks) {
			this.ticks = ticks;
		}

		public int ticks() {
			return ticks;
		}
	}

	public SilentRotationModule() {
		super("SilentRotation", "Free camera, server sees your placement");
		setEnabled(true);
	}
}
