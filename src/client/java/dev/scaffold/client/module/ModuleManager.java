package dev.scaffold.client.module;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

public final class ModuleManager {
	private final List<Module> modules = new ArrayList<>();

	public void register(Module module) {
		modules.add(module);
	}

	public List<Module> getModules() {
		return modules;
	}

	public <T extends Module> T get(Class<T> type) {
		for (Module module : modules) {
			if (type.isInstance(module)) {
				return type.cast(module);
			}
		}

		return null;
	}

	public void onTick(Minecraft mc) {
		for (Module module : modules) {
			if (module.isEnabled()) {
				module.onTick(mc);
			}
		}
	}
}
