package dev.ablinger.lightcraft.radiance;

import com.mojang.serialization.Codec;
import dev.ablinger.lightcraft.LightCraft;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A transport node's block entity: the node identity, its tier and the low-level link storage
 * (design report 4.3, 4.11).
 *
 * <p>Links to other transport nodes are symmetric and stored as peer node UUIDs. Endpoints are
 * one-directional bindings from this transport node to any other network member. Both are
 * authoritative block data and live here in NBT; the derived views of the network are rebuilt
 * from them on load. Distance, line of sight and link-count validation - and the network merge
 * that follows a successful link - belong to the Crystal Staff, not to this low-level storage.
 *
 * <p>A transport node has no ticker (design report 4.5, 7.2): it reacts to placement, removal
 * and link changes only.
 */
public class TransportNodeBlockEntity extends BlockEntity implements NetworkNode {

  private static final Codec<UUID> UUID_CODEC = Codec.STRING.xmap(UUID::fromString, UUID::toString);
  private static final Codec<NetworkId> NETWORK_ID_CODEC = Codec.STRING.xmap(
      value -> new NetworkId(UUID.fromString(value)), id -> id.value().toString());

  private static final String NODE_ID_KEY = "node_id";
  private static final String NETWORK_ID_KEY = "network_id";
  private static final String TIER_KEY = "tier";
  private static final String LINKS_KEY = "links";
  private static final String ENDPOINTS_KEY = "endpoints";

  /** Stable identity of this node; generated on placement and persisted. */
  private UUID nodeId = UUID.randomUUID();

  /** The network this node belongs to; persisted and rebound to the SavedData on load. */
  private NetworkId networkId = NetworkId.random();

  /** The cached live network; never persisted, rebuilt by {@link #onLoad()}. */
  private PowerNetwork network;

  private TransportNodeTier tier = TransportNodeTier.BASIC;

  /** Peer transport-node UUIDs; always symmetric for loaded nodes. */
  private final Set<UUID> links = new LinkedHashSet<>();

  /** Member-node UUIDs bound to this transport node; one-directional. */
  private final Set<UUID> endpoints = new LinkedHashSet<>();

  public TransportNodeBlockEntity(BlockPos pos, BlockState state) {
    super(LightCraft.TRANSPORT_NODE_BLOCK_ENTITY.get(), pos, state);
  }

  @Override
  public UUID nodeId() {
    return nodeId;
  }

  @Override
  public NetworkId networkId() {
    return networkId;
  }

  /** The live network this node is bound to, or {@code null} on the client and before load. */
  public PowerNetwork network() {
    return network;
  }

  public TransportNodeTier tier() {
    return tier;
  }

  /** The peer transport nodes this node links to, as a read-only view. */
  public Set<UUID> links() {
    return Collections.unmodifiableSet(links);
  }

  /** The member nodes bound to this transport node, as a read-only view. */
  public Set<UUID> endpoints() {
    return Collections.unmodifiableSet(endpoints);
  }

  /** How many links this node holds; transport links and endpoints each count as one. */
  public int linkCount() {
    return links.size() + endpoints.size();
  }

  /** Whether this node already holds the maximum number of links its tier allows. */
  public boolean isFull() {
    return linkCount() >= tier.maxLinks();
  }

  /**
   * Links two loaded transport nodes symmetrically. This is storage only: it neither validates
   * distance or line of sight nor merges the two networks - that is the Crystal Staff's job.
   *
   * @return whether the link was stored; false for a self link, an existing link, or a node
   *         that already holds its tier's maximum number of links
   */
  public boolean link(TransportNodeBlockEntity peer) {
    Objects.requireNonNull(peer, "peer");
    if (peer == this || links.contains(peer.nodeId) || isFull() || peer.isFull()) {
      return false;
    }
    addLink(peer.nodeId);
    peer.addLink(nodeId);
    return true;
  }

  /**
   * Stores one side of a transport link. Prefer {@link #link(TransportNodeBlockEntity)} for
   * loaded peers; this single-sided form is for rebuilding persisted links.
   */
  public boolean addLink(UUID peerId) {
    Objects.requireNonNull(peerId, "peerId");
    if (peerId.equals(nodeId) || links.contains(peerId) || isFull()) {
      return false;
    }
    links.add(peerId);
    setChanged();
    return true;
  }

  /**
   * Drops the link to the given peer, on both sides when that peer's block entity is loaded.
   */
  public boolean removeLink(UUID peerId) {
    Objects.requireNonNull(peerId, "peerId");
    if (peerId.equals(nodeId) || !links.remove(peerId)) {
      return false;
    }
    if (level instanceof ServerLevel serverLevel) {
      if (PowerNetworkManager.get(serverLevel).nodeById(peerId) instanceof TransportNodeBlockEntity peer) {
        peer.dropLink(nodeId);
      }
    }
    setChanged();
    return true;
  }

  /** Drops this node's side only; used when the reverse side is dropped by the caller. */
  private boolean dropLink(UUID peerId) {
    return peerId.equals(nodeId) ? false : links.remove(peerId);
  }

  /**
   * Binds a member node to this transport node. Endpoints are one-directional and are stored
   * only here; the member itself is not asked to remember the transport node.
   */
  public boolean addEndpoint(UUID memberId) {
    Objects.requireNonNull(memberId, "memberId");
    if (memberId.equals(nodeId) || endpoints.contains(memberId) || isFull()) {
      return false;
    }
    endpoints.add(memberId);
    setChanged();
    return true;
  }

  /** Drops a member endpoint binding. */
  public boolean removeEndpoint(UUID memberId) {
    if (endpoints.remove(memberId)) {
      setChanged();
      return true;
    }
    return false;
  }

  @Override
  public void onLoad() {
    if (!(level instanceof ServerLevel serverLevel)) {
      return;
    }
    PowerNetworkManager manager = PowerNetworkManager.get(serverLevel);
    manager.registerNode(this);
    network = manager.rebind(this);
  }

  @Override
  public void onChunkUnloaded() {
    if (level instanceof ServerLevel serverLevel) {
      PowerNetworkManager.get(serverLevel).unregisterNode(this);
    }
  }

  /**
   * Unlinks this node from every loaded peer as part of its removal (design report 4.11).
   * Peers in unloaded chunks cannot be reached here; their persisted links are validated when
   * they load again. {@code setRemoved()} is deliberately not used for this, because it also
   * runs on a chunk unload, where links must survive.
   */
  @Override
  public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    super.preRemoveSideEffects(pos, state);
    if (level instanceof ServerLevel serverLevel) {
      PowerNetworkManager manager = PowerNetworkManager.get(serverLevel);
      for (UUID peerId : List.copyOf(links)) {
        if (manager.nodeById(peerId) instanceof TransportNodeBlockEntity peer) {
          peer.removeLink(nodeId);
        }
      }
      manager.unregisterNode(this);
    }
    links.clear();
    endpoints.clear();
  }

  @Override
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    Optional<UUID> savedNodeId = input.read(NODE_ID_KEY, Codec.STRING)
        .flatMap(TransportNodeBlockEntity::parseUuid);
    if (savedNodeId.isPresent()) {
      nodeId = savedNodeId.get();
    }
    Optional<NetworkId> savedNetworkId = input.read(NETWORK_ID_KEY, Codec.STRING)
        .flatMap(TransportNodeBlockEntity::parseNetworkId);
    if (savedNetworkId.isPresent()) {
      networkId = savedNetworkId.get();
    }
    tier = TransportNodeTier.byId(input.getStringOr(TIER_KEY, TransportNodeTier.BASIC.id()))
        .orElse(TransportNodeTier.BASIC);

    links.clear();
    input.listOrEmpty(LINKS_KEY, Codec.STRING).forEach(id -> parseUuid(id).ifPresent(links::add));
    endpoints.clear();
    input.listOrEmpty(ENDPOINTS_KEY, Codec.STRING).forEach(id -> parseUuid(id).ifPresent(endpoints::add));
  }

  /** Parses a persisted UUID string, returning empty on malformed input. */
  private static Optional<UUID> parseUuid(String value) {
    try {
      return Optional.of(UUID.fromString(value));
    } catch (IllegalArgumentException e) {
      return Optional.empty();
    }
  }

  /** Parses a persisted network id string, returning empty on malformed input. */
  private static Optional<NetworkId> parseNetworkId(String value) {
    try {
      return Optional.of(new NetworkId(UUID.fromString(value)));
    } catch (IllegalArgumentException e) {
      return Optional.empty();
    }
  }

  @Override
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    output.store(NODE_ID_KEY, UUID_CODEC, nodeId);
    output.store(NETWORK_ID_KEY, NETWORK_ID_CODEC, networkId);
    output.putString(TIER_KEY, tier.id());

    ValueOutput.TypedOutputList<UUID> storedLinks = output.list(LINKS_KEY, UUID_CODEC);
    links.forEach(storedLinks::add);
    ValueOutput.TypedOutputList<UUID> storedEndpoints = output.list(ENDPOINTS_KEY, UUID_CODEC);
    endpoints.forEach(storedEndpoints::add);
  }
}
