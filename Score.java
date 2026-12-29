package dev.gtech.shockindex;

class Score {
  static double cutoff(int profile) {
    return new double[] {0, 0, 1.22, 1.0, .9, 0}[profile];
  }

  static boolean elevated(int profile, double x) {
    return cutoff(profile) > 0 && x > cutoff(profile);
  }

  static double ratio(int h, int s) {
    return h > 0 && s > 0 ? (double) h / s : -1;
  }

  static int band(double v) {
    return v < 0 ? -1 : v < .5 ? 0 : v < .7 ? 1 : v < .9 ? 2 : 3;
  }
}
