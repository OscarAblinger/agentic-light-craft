package dev.ablinger.lightcraft.radiance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Unit tests of the transport-node tier data (design report 4.8). */
class TransportNodeTierTest {

  @Test
  void basicTierHasTheDesignedLinkGeometry() {
    assertEquals("basic", TransportNodeTier.BASIC.id());
    assertEquals(4, TransportNodeTier.BASIC.transportLinkDistance());
    assertEquals(4, TransportNodeTier.BASIC.memberLinkDistance());
    assertEquals(6, TransportNodeTier.BASIC.maxLinks());
  }

  @Test
  void tiersAreFoundByTheirPersistedId() {
    assertSame(TransportNodeTier.BASIC, TransportNodeTier.byId("basic").orElseThrow());
    assertTrue(TransportNodeTier.byId("missing").isEmpty());
  }

  @Test
  void aTierMustAllowAtLeastOneLink() {
    assertThrows(IllegalArgumentException.class,
        () -> new TransportNodeTier("broken", 4, 4, 0));
  }
}
