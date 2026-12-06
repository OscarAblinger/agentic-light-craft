package dev.ablinger.lightcraft.radiance;

import dev.ablinger.lightcraft.LightCraft;
import dev.ablinger.lightcraft.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * A storage block that adds capacity to the power network.
 * It does not tick and only reacts to link/unlink events.
 *
 * <p>Storage blocks contribute a fixed capacity value to the network pool.
 * The capacity value is read from the {@link Config#BASIC_STORAGE_CAPACITY} config key.
 */
public class StorageBlock extends Block {

  /** The configured capacity this block contributes to the network (from Config.BASIC_STORAGE_CAPACITY). */
  private final long capacity;

  public StorageBlock() {
    super(BlockBehaviour.Properties.of()
        .mapColor(MapColor.GOLD)
        .strength(0.4F)
        .noOcclusion());
    this.capacity = Config.BASIC_STORAGE_CAPACITY.get();
  }
}