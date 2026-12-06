package dev.ablinger.lightcraft.radiance;

import dev.ablinger.lightcraft.LightCraft;
import dev.ablinger.lightcraft.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.nbt.CompoundTag;
import java.util.UUID;

/**
 * A storage block entity that persists a node ID and network ID.
 * Capacity contribution via PowerNetwork will be wired up later.
 */
public class StorageBlockEntity extends BlockEntity {

  /** Stable node UUID, persisted in NBT. */
  private UUID nodeId;

  /** The network ID this node belongs to, persisted in NBT. */
  private String networkIdString;

  public StorageBlockEntity(BlockPos pos, BlockState state) {
    super(LightCraft.STORAGE_BLOCK_ENTITY.get(), pos, state);
    this.nodeId = UUID.randomUUID();
    this.networkIdString = null;
  }

  /** Called when the block entity's NBT is loaded. */
  @Override
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    input.getString("nodeId").ifPresent(s -> this.nodeId = UUID.fromString(s));
    input.getString("networkId").ifPresent(s -> this.networkIdString = s);
  }

  /** Called when the block entity's NBT is saved. */
  @Override
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    output.putString("nodeId", nodeId.toString());
    if (networkIdString != null) {
      output.putString("networkId", networkIdString);
    }
  }
}