package dev.scaffold.client.setting;

import java.util.Locale;

public class EnumSetting<E extends Enum<E>> extends Setting<E> {
	private final E[] values;

	public EnumSetting(String name, E defaultValue) {
		super(name, defaultValue);
		this.values = defaultValue.getDeclaringClass().getEnumConstants();
	}

	@Override
	public String displayValue() {
		String raw = get().name().toLowerCase(Locale.ROOT);
		return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
	}

	@Override
	public void click(int button) {
		int size = values.length;
		int index = get().ordinal() + (button == 1 ? -1 : 1);
		set(values[((index % size) + size) % size]);
	}
}
