package dev.ablinger.lightcraft.gametest;

import dev.ablinger.lightcraft.LightCraft;
import dev.ablinger.lightcraft.radiance.PowerNetworkManager;
import dev.ablinger.lightcraft.radiance.TransportNodeBlockEntity;
import dev.ablinger.lightcraft.radiance.TransportNodeTier;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * Game tests of the transport node conduit: placement and removal, NBT persistence across the
 * chunk load path, automatic unlinking on removal, and the absence of a ticker.
 */
public final class TransportNodeGameTests {

  private static final BlockPos NODE = new BlockPos(0, 1, 0);
  private static final BlockPos PEER = new BlockPos(3, 1, 0);

  private TransportNodeGameTests() {
  }

  /**
   * Places a transport node, checks its identities and tier, links it to a second node, and
   * saves/loads its NBT exactly as a chunk reload would. Unloading the chunk must forget the
   * node without losing its links; reloading restores them and rebinds the network. Breaking
   * the node then clears it from the loaded registry.
   */
  public static void transportNodePlaceBreakAndPersist(GameTestHelper helper) {
    helper.setBlock(NODE, LightCraft.TRANSPORT_NODE.get());
    helper.setBlock(PEER, LightCraft.TRANSPORT_NODE.get());

    // Placement schedules the block entity; its onLoad - and therefore its network rebind -
    // runs on the level's next block-entity tick.
    helper.runAfterDelay(1, () -> {
      ServerLevel level = helper.getLevel();
      PowerNetworkManager manager = PowerNetworkManager.get(level);
      TransportNodeBlockEntity node = helper.getBlockEntity(NODE, TransportNodeBlockEntity.class);
      TransportNodeBlockEntity peer = helper.getBlockEntity(PEER, TransportNodeBlockEntity.class);

      helper.assertValueEqual(node.tier(), TransportNodeTier.BASIC, "tier of a fresh node");
      helper.assertTrue(node.nodeId() != null, "a fresh node has a stable UUID");
      helper.assertTrue(node.networkId() != null, "a fresh node has a network id");
      helper.assertTrue(manager.nodeById(node.nodeId()) == node, "a loaded node is registered");

      helper.assertTrue(node.link(peer), "the two loaded nodes link symmetrically");
      helper.assertTrue(peer.links().contains(node.nodeId()), "the peer stores its side of the link");
      UUID endpoint = UUID.randomUUID();
      helper.assertTrue(node.addEndpoint(endpoint), "a member endpoint is stored");

      // Save and reload through the same NBT path a chunk unload and load uses.
      CompoundTag saved = node.saveWithoutMetadata(level.registryAccess());
      TransportNodeBlockEntity reloaded = new TransportNodeBlockEntity(NODE, node.getBlockState());
      reloaded.setLevel(level);
      reloaded.loadWithComponents(
          TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));

      helper.assertValueEqual(reloaded.nodeId(), node.nodeId(), "node UUID after reload");
      helper.assertValueEqual(reloaded.networkId(), node.networkId(), "network id after reload");
      helper.assertValueEqual(reloaded.tier(), node.tier(), "tier after reload");
      helper.assertValueEqual(reloaded.links(), node.links(), "transport links after reload");
      helper.assertValueEqual(reloaded.endpoints(), node.endpoints(), "endpoints after reload");

      // A chunk unload unregisters the node but keeps its persisted links; loading again
      // registers it and rebinds the same network.
      node.onChunkUnloaded();
      helper.assertTrue(manager.nodeById(node.nodeId()) == null, "an unloaded node is not registered");
      helper.assertTrue(node.links().contains(peer.nodeId()), "an unloaded node keeps its links");
      node.onLoad();
      helper.assertTrue(manager.nodeById(node.nodeId()) == node, "a reloaded node registers again");
      helper.assertValueEqual(node.network(), manager.network(node.networkId()), "reloaded network");

      helper.destroyBlock(NODE);
      helper.runAfterDelay(1, () -> {
        helper.assertBlockPresent(Blocks.AIR, NODE);
        helper.assertTrue(manager.nodeById(node.nodeId()) == null, "a broken node is unregistered");
        helper.assertTrue(peer.links().isEmpty(), "breaking a node unlinks its loaded peer");
        helper.assertTrue(node.links().isEmpty(), "the broken node's links are cleared");
        helper.assertTrue(node.endpoints().isEmpty(), "the broken node's endpoints are cleared");
        helper.succeed();
      });
    });
  }

  /** Removal is part of the block's own lifecycle: the surviving peer must forget the link. */
  public static void transportNodeRemovalAutoUnlinks(GameTestHelper helper) {
    helper.setBlock(NODE, LightCraft.TRANSPORT_NODE.get());
    helper.setBlock(PEER, LightCraft.TRANSPORT_NODE.get());

    helper.runAfterDelay(1, () -> {
      PowerNetworkManager manager = PowerNetworkManager.get(helper.getLevel());
      TransportNodeBlockEntity node = helper.getBlockEntity(NODE, TransportNodeBlockEntity.class);
      TransportNodeBlockEntity peer = helper.getBlockEntity(PEER, TransportNodeBlockEntity.class);
      helper.assertTrue(node.link(peer), "the nodes link");
      helper.assertTrue(peer.link(node) == false, "an existing link is not duplicated");

      helper.destroyBlock(NODE);
      helper.runAfterDelay(1, () -> {
        helper.assertBlockPresent(Blocks.AIR, NODE);
        helper.assertTrue(manager.nodeById(node.nodeId()) == null, "the removed node is unregistered");
        helper.assertTrue(peer.links().isEmpty(), "the peer's link was cleared");
        helper.succeed();
      });
    });
  }

  /** Transport nodes must not register a block entity ticker (design report 4.5, 7.2). */
  public static void transportNodeHasNoTicker(GameTestHelper helper) {
    BlockState state = LightCraft.TRANSPORT_NODE.get().defaultBlockState();
    helper.assertTrue(
        LightCraft.TRANSPORT_NODE.get()
            .getTicker(helper.getLevel(), state, LightCraft.TRANSPORT_NODE_BLOCK_ENTITY.get()) == null,
        "a transport node registers no block entity ticker");
    helper.succeed();
  }
}
