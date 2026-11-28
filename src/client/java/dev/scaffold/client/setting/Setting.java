package dev.scaffold.client.setting;

public abstract class Setting<T> {
	private final String name;
	private T value;

	protected Setting(String name, T defaultValue) {
		this.name = name;
		this.value = defaultValue;
	}

	public String getName() {
		return name;
	}

	public T get() {
		return value;
	}

	public void set(T value) {
		this.value = value;
	}

	public abstract String displayValue();

	/** Left click cycles forward, right click cycles backward. */
	public abstract void click(int button);
}
