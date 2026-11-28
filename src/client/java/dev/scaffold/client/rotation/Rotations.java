package dev.scaffold.client.rotation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * Silent rotations: the player is turned only while the client tick runs, so outgoing
 * interaction and movement packets carry the placement angle. The rotation is restored
 * before the frame is rendered, which keeps the camera where the user is actually looking.
 */
public final class Rotations {
	private static float yaw;
	private static float pitch;
	private static int ticksLeft;
	private static boolean applied;
	private static float savedYaw;
	private static float savedPitch;
	private static float savedYawO;
	private static float savedPitchO;

	private Rotations() {
	}

	public static void request(float yaw, float pitch, int ticks) {
		Rotations.yaw = yaw;
		Rotations.pitch = pitch;
		Rotations.ticksLeft = Math.max(1, Math.max(Rotations.ticksLeft, ticks));
	}

	public static boolean isActive() {
		return ticksLeft > 0;
	}

	/** Applied at the start of the tick so the whole tick runs with the placement angle. */
	public static void beginTick(Minecraft mc) {
		applied = false;
		LocalPlayer player = mc.player;

		if (player == null || ticksLeft <= 0) {
			ticksLeft = 0;
			return;
		}

		save(player);
		player.setYRot(yaw);
		player.setXRot(pitch);
		applied = true;
		ticksLeft--;
	}

	/**
	 * Turns the player immediately, in the middle of the tick. Used right before an
	 * interaction packet so the server never sees a placement that does not match the
	 * rotation it has on record (that mismatch is what gets placements cancelled).
	 */
	public static void applyNow(LocalPlayer player, float newYaw, float newPitch) {
		if (!applied) {
			save(player);
			applied = true;
		}

		yaw = newYaw;
		pitch = newPitch;
		player.setYRot(newYaw);
		player.setXRot(newPitch);

		if (ticksLeft <= 0) {
			ticksLeft = 1;
		}
	}

	public static void endTick(Minecraft mc) {
		if (!applied) {
			return;
		}

		LocalPlayer player = mc.player;

		if (player != null) {
			player.setYRot(savedYaw);
			player.setXRot(savedPitch);
			player.yRotO = savedYawO;
			player.xRotO = savedPitchO;
		}

		applied = false;
	}

	public static void clear() {
		ticksLeft = 0;
	}

	private static void save(LocalPlayer player) {
		savedYaw = player.getYRot();
		savedPitch = player.getXRot();
		savedYawO = player.yRotO;
		savedPitchO = player.xRotO;
	}
}
