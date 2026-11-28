package dev.scaffold.client.module.modules;

import dev.scaffold.client.module.Module;
import dev.scaffold.client.module.Modules;
import dev.scaffold.client.rotation.Rotations;
import dev.scaffold.client.setting.BoolSetting;
import dev.scaffold.client.setting.EnumSetting;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class ScaffoldModule extends Module {
	public enum Mode {
		CLOSET,
		BLATANT
	}

	public final EnumSetting<Mode> mode = add(new EnumSetting<>("Mode", Mode.CLOSET));
	public final BoolSetting bypass = add(new BoolSetting("Bypass", true));
	public final BoolSetting autoSwitch = add(new BoolSetting("Auto Switch", true));
	public final BoolSetting silent = add(new BoolSetting("Silent Rotation", true));

	private final Random random = new Random();
	private int placeDelay;
	private boolean forcedSneak;

	public ScaffoldModule() {
		super("Scaffold", "Auto bridging, crouches or instant");
	}

	@Override
	public void onDisable() {
		setSneak(Minecraft.getInstance(), false);
		placeDelay = 0;
		Rotations.clear();
	}

	@Override
	public void onTick(Minecraft mc) {
		LocalPlayer player = mc.player;
		ClientLevel level = mc.level;

		if (player == null || level == null || mc.gameMode == null || mc.screen != null) {
			return;
		}

		Direction moveDir = movementDirection(player);
		BlockPos target = findTarget(player, level, moveDir);

		if (mode.get() == Mode.CLOSET) {
			setSneak(mc, isAtEdge(player, level, moveDir));
		} else {
			setSneak(mc, false);
		}

		if (target == null) {
			return;
		}

		if (placeDelay > 0) {
			placeDelay--;
			return;
		}

		int base = mode.get() == Mode.CLOSET ? 2 : 0;
		placeDelay = bypass.get() ? base + 1 + random.nextInt(2) : base;

		if (!(player.getInventory().getSelectedItem().getItem() instanceof BlockItem)) {
			if (!autoSwitch.get() || !switchToBlock(player)) {
				return;
			}
		}

		place(mc, player, level, target);
	}

	private void place(Minecraft mc, LocalPlayer player, ClientLevel level, BlockPos target) {
		Vec3 eye = player.getEyePosition();

		for (Direction direction : Direction.values()) {
			BlockPos neighbour = target.relative(direction);
			BlockState state = level.getBlockState(neighbour);

			if (state.isAir() || state.canBeReplaced()) {
				continue;
			}

			Direction face = direction.getOpposite();
			Vec3 hit = Vec3.atCenterOf(target).add(
					face.getStepX() * 0.5D,
					face.getStepY() * 0.5D,
					face.getStepZ() * 0.5D
			);

			if (eye.distanceTo(hit) > 4.5D) {
				continue;
			}

			if (mode.get() == Mode.BLATANT) {
				aim(player, eye, hit);
			}

			mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, neighbour, false));
			player.swing(InteractionHand.MAIN_HAND);
			return;
		}
	}

	private void aim(LocalPlayer player, Vec3 eye, Vec3 hit) {
		double dx = hit.x - eye.x;
		double dy = hit.y - eye.y;
		double dz = hit.z - eye.z;
		double horizontal = Math.sqrt(dx * dx + dz * dz);

		float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0D);
		float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horizontal)));

		SilentRotationModule rotations = Modules.MANAGER.get(SilentRotationModule.class);

		if (!silent.get() || rotations == null || !rotations.isEnabled()) {
			player.setYRot(yaw);
			player.setXRot(pitch);
			return;
		}

		if (rotations.jitter.get()) {
			yaw += (random.nextFloat() - 0.5F) * 2.0F;
			pitch += (random.nextFloat() - 0.5F) * 1.0F;
		}

		Rotations.request(yaw, pitch, rotations.hold.get().ticks());
	}

	private BlockPos findTarget(LocalPlayer player, ClientLevel level, Direction moveDir) {
		BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.1D, player.getZ());

		if (!player.onGround()) {
			BlockPos below = feet.below();
			return replaceable(level, below) ? below : null;
		}

		BlockPos ground = feet.below();

		if (!replaceable(level, ground)) {
			BlockPos ahead = ground.relative(moveDir);
			return replaceable(level, ahead) ? ahead : null;
		}

		return ground;
	}

	private boolean isAtEdge(LocalPlayer player, ClientLevel level, Direction moveDir) {
		if (!player.onGround()) {
			return false;
		}

		BlockPos ground = BlockPos.containing(player.getX(), player.getY() - 0.2D, player.getZ());

		if (replaceable(level, ground)) {
			return false;
		}

		return replaceable(level, ground.relative(moveDir));
	}

	private boolean replaceable(ClientLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.isAir() || state.canBeReplaced();
	}

	private Direction movementDirection(LocalPlayer player) {
		double dx = player.getX() - player.xOld;
		double dz = player.getZ() - player.zOld;

		if (Math.abs(dx) < 0.01D && Math.abs(dz) < 0.01D) {
			double yaw = Math.toRadians(player.getYRot());
			dx = -Math.sin(yaw);
			dz = Math.cos(yaw);
		}

		if (Math.abs(dx) > Math.abs(dz)) {
			return dx > 0.0D ? Direction.EAST : Direction.WEST;
		}

		return dz > 0.0D ? Direction.SOUTH : Direction.NORTH;
	}

	private boolean switchToBlock(LocalPlayer player) {
		for (int slot = 0; slot < 9; slot++) {
			ItemStack stack = player.getInventory().getItem(slot);

			if (stack.getItem() instanceof BlockItem) {
				player.getInventory().setSelectedSlot(slot);

				if (player.connection != null) {
					player.connection.send(new ServerboundSetCarriedItemPacket(slot));
				}

				return true;
			}
		}

		return false;
	}

	private void setSneak(Minecraft mc, boolean sneak) {
		if (sneak) {
			mc.options.keyShift.setDown(true);
			forcedSneak = true;
		} else if (forcedSneak) {
			mc.options.keyShift.setDown(false);
			forcedSneak = false;
		}
	}
}
