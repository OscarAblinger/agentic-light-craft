package dev.ablinger.lightcraft.radiance;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The link geometry of a transport node (design report 4.8): how far it may link to another
 * transport node, how far it may link to any other node, and how many links it can hold.
 *
 * <p>Tiers carry no capacity - transport nodes only carry links. The basic tier links four
 * blocks in either direction and holds six links in total.
 */
public record TransportNodeTier(String id, int transportLinkDistance, int memberLinkDistance, int maxLinks) {

  public static final TransportNodeTier BASIC = new TransportNodeTier("basic", 4, 4, 6);

  /** Every registered tier, in the order they are offered to new nodes. */
  private static final List<TransportNodeTier> TIERS = List.of(BASIC);

  public TransportNodeTier {
    Objects.requireNonNull(id, "id");
    if (transportLinkDistance < 0 || memberLinkDistance < 0) {
      throw new IllegalArgumentException("Link distances must not be negative");
    }
    if (maxLinks < 1) {
      throw new IllegalArgumentException("A tier must allow at least one link");
    }
  }

  /** The tier with the given persisted id, or an empty optional when it no longer exists. */
  public static Optional<TransportNodeTier> byId(String id) {
    return TIERS.stream().filter(tier -> tier.id().equals(id)).findFirst();
  }
}
