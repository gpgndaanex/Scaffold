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
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ScaffoldModule extends Module {
	public enum Mode {
		CLOSET,
		BLATANT
	}

	private static final double REACH = 4.5D;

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

		// The client may have predicted a block the server refused; it is gone again by now.
		if (!replaceable(level, target)) {
			return;
		}

		if (placeDelay > 0) {
			placeDelay--;
			return;
		}

		int base = mode.get() == Mode.CLOSET ? 3 : 0;
		placeDelay = bypass.get() ? base + 1 + random.nextInt(2) : base;

		if (!(player.getInventory().getSelectedItem().getItem() instanceof BlockItem)) {
			if (!autoSwitch.get() || !switchToBlock(player)) {
				return;
			}
		}

		place(mc, player, level, target);
	}

	private void place(Minecraft mc, LocalPlayer player, ClientLevel level, BlockPos target) {
		ItemStack stack = player.getInventory().getSelectedItem();

		if (!(stack.getItem() instanceof BlockItem blockItem)) {
			return;
		}

		// Vanilla refuses to place a block that would intersect the player. The client and the
		// server disagree about the hitbox by just enough pixels that a predicted placement is
		// reverted a moment later: that is the block that "places and then disappears".
		if (intersectsPlayer(player, level, target, blockItem)) {
			return;
		}

		Vec3 eye = player.getEyePosition();
		Direction bestFace = null;
		BlockPos bestNeighbour = null;
		Vec3 bestHit = null;
		double bestDistance = Double.MAX_VALUE;

		for (Direction direction : Direction.values()) {
			BlockPos neighbour = target.relative(direction);
			BlockState neighbourState = level.getBlockState(neighbour);

			if (neighbourState.isAir() || neighbourState.canBeReplaced()) {
				continue;
			}

			Direction face = direction.getOpposite();
			Vec3 hit = faceCenter(neighbour, face);

			if (eye.distanceTo(hit) > REACH) {
				continue;
			}

			if (!canSee(level, player, eye, hit, neighbour)) {
				continue;
			}

			double distance = eye.distanceToSqr(hit);

			if (distance < bestDistance) {
				bestDistance = distance;
				bestFace = face;
				bestNeighbour = neighbour;
				bestHit = hit;
			}
		}

		if (bestFace == null) {
			return;
		}

		aim(player, bestNeighbour, bestHit);
		mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(bestHit, bestFace, bestNeighbour, false));
		player.swing(InteractionHand.MAIN_HAND);
	}

	private void aim(LocalPlayer player, BlockPos neighbour, Vec3 hit) {
		Vec3 eye = player.getEyePosition();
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
		Rotations.applyNow(player, yaw, pitch);

		// The server has to know about the angle before it processes the interaction,
		// otherwise the placement arrives from a direction it never saw us look at.
		if (player.connection != null) {
			player.connection.send(new ServerboundMovePlayerPacket.Rot(
					player.getYRot(),
					player.getXRot(),
					player.onGround(),
					player.horizontalCollision
			));
		}
	}

	private static Vec3 faceCenter(BlockPos pos, Direction face) {
		// A point that actually lies on the clicked face, nudged into the clicked block so the
		// visibility ray cannot slip past it.
		return Vec3.atCenterOf(pos).add(
				face.getStepX() * 0.5D - face.getStepX() * 1.0E-4D,
				face.getStepY() * 0.5D - face.getStepY() * 1.0E-4D,
				face.getStepZ() * 0.5D - face.getStepZ() * 1.0E-4D
		);
	}

	private static boolean canSee(ClientLevel level, LocalPlayer player, Vec3 eye, Vec3 hit, BlockPos neighbour) {
		BlockHitResult trace = level.clip(new ClipContext(
				eye,
				hit,
				ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE,
				player
		));

		return trace.getType() == HitResult.Type.BLOCK && trace.getBlockPos().equals(neighbour);
	}

	private static boolean intersectsPlayer(LocalPlayer player, ClientLevel level, BlockPos pos, BlockItem item) {
		BlockState state = item.getBlock().defaultBlockState();
		VoxelShape shape = state.getCollisionShape(level, pos);

		if (shape.isEmpty()) {
			return false;
		}

		AABB box = shape.bounds().move(pos.getX(), pos.getY(), pos.getZ());
		return player.getBoundingBox().inflate(0.01D).intersects(box);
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
