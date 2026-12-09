package dev.ablinger.lightcraft.radiance;

import dev.ablinger.lightcraft.Config;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * A storage block that adds capacity to the power network.
 * It does not tick and only reacts to link/unlink events.
 *
 * <p>Storage blocks contribute a fixed capacity value to the network pool.
 * The capacity value is read from the {@link Config#LIGHTNETWORK_STORAGE_BASIC_CAPACITY} config key.
 */
public class StorageBlock extends Block {

  /**
   * The configured capacity this block contributes to the network pool.
   * Read from the {@link Config#LIGHTNETWORK_STORAGE_BASIC_CAPACITY} config key.
   */
  public long capacity() {
    return Config.LIGHTNETWORK_STORAGE_BASIC_CAPACITY.get();
  }

  public StorageBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
}
