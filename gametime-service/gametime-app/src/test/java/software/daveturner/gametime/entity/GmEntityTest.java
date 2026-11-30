package software.daveturner.gametime.entity;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.*;

class GmEntityTest {

  GmEntity p1 = createGm("1");

  GmEntity p2 = createGm("1");
  GmEntity p3 = createGm("2");

  GmEntity empty_gm = new GmEntity();

  @Test
  void assertEquals() {
    assertTrue(p1.equals(p2));
    assertTrue(p2.equals(p1));
    assertFalse(p1.equals(p3));
    assertFalse(p2.equals(p3));
    assertTrue(p3.equals(p3));
  }

  @Test
  void assertToString() {
    Assertions.assertTrue(p1.toString().contains("id=1"));
  }

  private GmEntity createGm(String id) {
    GmEntity p = new GmEntity();
    p.setId(id);
    return p;
  }
}
