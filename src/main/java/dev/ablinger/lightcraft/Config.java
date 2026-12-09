package dev.ablinger.lightcraft;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The mod's common config, {@code lightcraft-common.toml}.
 *
 * <p>It holds the power system's categories: {@code [radiance]} for the power value and its FE
 * conversion, {@code [radiance.basic]} for basic FE delivery values, {@code [lightnetwork]} for
 * topology and delivery, {@code [lightnetwork.storage.basic]} for storage capacity, and
 * {@code [lightnetwork.linking.basic]} for basic tier linking values. There is no mod-name prefix
 * because the file itself is already per-mod.
 *
 * <p>Java runs the static initializers below in textual order, so the {@code push()}/{@code pop()}
 * blocks bracket each category's keys exactly as they appear in the TOML file.
 */
public class Config {

  private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

  // [radiance] - the power value and its FE conversion.
  static {
    BUILDER.push("radiance");
  }

  /** FE per intensity of white light (#FFFFFF), the upper conversion anchor. */
  public static final ModConfigSpec.DoubleValue WHITE_FE_PER_INTENSITY = BUILDER
      .comment("FE per intensity of white light (#FFFFFF), the upper conversion anchor.")
      .defineInRange("whiteFePerIntensity", 100.0, 0.0, 1_000_000.0);

  /** FE per intensity of the dim anchor (#010101), the lower conversion anchor. */
  public static final ModConfigSpec.DoubleValue DIM_FE_PER_INTENSITY = BUILDER
      .comment("FE per intensity of the dim anchor (#010101), the lower conversion anchor.")
      .defineInRange("dimFePerIntensity", 0.1, 0.0, 1_000_000.0);

  // [radiance.basic] - basic FE delivery values.
  static {
    BUILDER.push("basic");
  }

  /** Max FE delivered per FE node per tick; hub upgrades raise it within config bounds. */
  public static final ModConfigSpec.IntValue RADIANCE_BASIC_MAX_FE_PER_TICK_PER_TARGET = BUILDER
      .comment("Max FE delivered per FE node per tick; hub upgrades raise it within config bounds.")
      .defineInRange("maxFePerTickPerTarget", 1_000, 0, 1_000_000);

  static {
    BUILDER.pop();
    BUILDER.pop();
  }

  // [lightnetwork] - topology and delivery.
  static {
    BUILDER.push("lightnetwork");
  }

  /** Emitter beam range in blocks, without attenuation. */
  public static final ModConfigSpec.IntValue LIGHTNETWORK_EMITTER_RANGE = BUILDER
      .comment("Emitter beam range in blocks, without attenuation.")
      .defineInRange("emitterRange", 4, 0, 256);

  /** Networks processed per tick, smoothing allocation spikes across many active networks. */
  public static final ModConfigSpec.IntValue LIGHTNETWORK_NETWORKS_PER_TICK_BUDGET = BUILDER
      .comment("Networks processed per tick, smoothing allocation spikes across many active networks.")
      .defineInRange("networksPerTickBudget", 128, 1, 1_000_000);

  /** Whether the Crystal Staff requires line of sight for transport-to-transport links. */
  public static final ModConfigSpec.BooleanValue LIGHTNETWORK_TRANSPORT_TO_TRANSPORT_LINKS_REQUIRE_LINE_OF_SIGHT = BUILDER
      .comment("Whether the Crystal Staff requires line of sight for transport-to-transport links.")
      .define("transportToTransportLinksRequireLineOfSight", false);

  /** Whether transport-to-member links require line of sight until a hub upgrade lifts it. */
  public static final ModConfigSpec.BooleanValue LIGHTNETWORK_MACHINE_LINKS_REQUIRE_LINE_OF_SIGHT_WITHOUT_UPGRADE = BUILDER
      .comment("Whether transport-to-member links require line of sight until a hub upgrade lifts it.")
      .define("machineLinksRequireLineOfSightWithoutUpgrade", true);

  // [lightnetwork.storage.basic] - storage capacity.
  static {
    BUILDER.push("storage");
    BUILDER.push("basic");
  }

  /** Capacity this basic storage tier block contributes to the network pool. */
  public static final ModConfigSpec.IntValue LIGHTNETWORK_STORAGE_BASIC_CAPACITY = BUILDER
      .comment("Capacity this basic storage tier block contributes to the network pool.")
      .defineInRange("capacity", 1000, 0, Integer.MAX_VALUE);

  static {
    BUILDER.pop();
    BUILDER.pop();
    BUILDER.push("linking");
    BUILDER.push("basic");
  }

  /** Max link distance between transport nodes (and to hubs). */
  public static final ModConfigSpec.IntValue LIGHTNETWORK_LINKING_BASIC_TRANSPORT_LINK_DISTANCE = BUILDER
      .comment("Max link distance between transport nodes (and to hubs).")
      .defineInRange("transportLinkDistance", 4, 0, 256);

  /** Max link distance from a transport node to any other network member. */
  public static final ModConfigSpec.IntValue LIGHTNETWORK_LINKING_BASIC_MEMBER_LINK_DISTANCE = BUILDER
      .comment("Max link distance from a transport node to any other network member.")
      .defineInRange("memberLinkDistance", 4, 0, 256);

  /** Max number of links per transport node. */
  public static final ModConfigSpec.IntValue LIGHTNETWORK_LINKING_BASIC_MAX_LINKS = BUILDER
      .comment("Max number of links per transport node.")
      .defineInRange("maxLinks", 6, 0, 64);

  /** Range within which a transport node serves a linked machine endpoint. */
  public static final ModConfigSpec.IntValue LIGHTNETWORK_LINKING_BASIC_MAX_SEND_RANGE = BUILDER
      .comment("Range within which a transport node serves a linked machine endpoint.")
      .defineInRange("maxSendRange", 4, 0, 256);

  static {
    BUILDER.pop();
    BUILDER.pop();
    BUILDER.pop();
  }

  static final ModConfigSpec SPEC = BUILDER.build();
}
