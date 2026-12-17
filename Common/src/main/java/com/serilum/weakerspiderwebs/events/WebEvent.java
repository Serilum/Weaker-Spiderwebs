package com.serilum.weakerspiderwebs.events;

import com.natamus.collective.functions.TaskFunctions;
import com.serilum.weakerspiderwebs.config.ConfigHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.phys.AABB;

import java.util.*;

public class WebEvent {
	private static final Map<String, List<BlockPos>> toDestroy = new HashMap<>();

	public static void onPlayerTick(ServerLevel serverLevel, ServerPlayer player) {
		if (player.isSpectator()) {
			return;
		}

		String playerName = player.getName().getString();

		if (toDestroy.get(playerName) == null) {
			toDestroy.put(playerName, new ArrayList<>());
		}
		else if (toDestroy.get(playerName).size() > 0) {
			List<BlockPos> toDestroyCopy = Collections.unmodifiableList(toDestroy.get(playerName));
			toDestroy.put(playerName, new ArrayList<>());
			for (BlockPos webPos : toDestroyCopy) {
				if (!(serverLevel.getBlockState(webPos).getBlock() instanceof WebBlock)) {
					continue;
				}

				try {
					serverLevel.destroyBlock(webPos, true);
				}
				catch (NullPointerException ignored) { }
			}
		}

		if (player.tickCount % 5 != 0) {
			return;
		}

		AABB playerBox = player.getBoundingBox();
		BlockPos minPos = BlockPos.containing(playerBox.minX, playerBox.minY, playerBox.minZ);
		BlockPos maxPos = BlockPos.containing(playerBox.maxX, playerBox.maxY, playerBox.maxZ);
		List<BlockPos> webPositions = new ArrayList<>();

		for (BlockPos pos : BlockPos.betweenClosed(minPos, maxPos)) {
			if (serverLevel.getBlockState(pos).getBlock() instanceof WebBlock) {
				webPositions.add(pos.immutable());
			}
		}

		if (webPositions.isEmpty()) {
			return;
		}

		TaskFunctions.enqueueCollectiveServerTask(serverLevel.getServer(), () -> {
			for (BlockPos webPos : webPositions) {
				if (!(serverLevel.getBlockState(webPos).getBlock() instanceof WebBlock)) {
					continue;
				}

				if (player.getBoundingBox().intersects(new AABB(webPos))) {
					toDestroy.get(playerName).add(webPos);
				}
			}
		}, (ConfigHandler.breakSpiderwebDelay*20)/1000);
	}
}
