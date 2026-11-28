package dev.scaffold.client.setting;

public class BoolSetting extends Setting<Boolean> {
	public BoolSetting(String name, boolean defaultValue) {
		super(name, defaultValue);
	}

	@Override
	public String displayValue() {
		return get() ? "ON" : "OFF";
	}

	@Override
	public void click(int button) {
		set(!get());
	}
}
