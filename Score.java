package dev.gtech.shockindex;

class Score {
  static double ratio(int h, int s) {
    return h > 0 && s > 0 ? (double) h / s : -1;
  }

  static int band(double v) {
    return v < 0 ? -1 : v < .5 ? 0 : v < .7 ? 1 : v < .9 ? 2 : 3;
  }
}
