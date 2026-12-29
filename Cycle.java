package dev.gtech.shockindex;

class Cycle {
  static int review(long ms) {
    return ms < 180000 ? 0 : ms < 300000 ? 1 : 2;
  }

  static final long LENGTH = 120000;

  static long remaining(long ms) {
    return (LENGTH - ms % LENGTH + 999) / 1000;
  }

  static boolean crossed(long before, long now) {
    return now / LENGTH > before / LENGTH;
  }
}
