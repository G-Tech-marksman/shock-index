package dev.gtech.shockindex;

class Test {
  public static void main(String[] args) {
    for (int p = 0; p < 6; p++) {
      double cut = new double[] {0, 0, 1.22, 1, .9, 0}[p];
      if (Score.elevated(p, cut) || Score.elevated(p, cut + .001) != (cut > 0))
        throw new AssertionError();
    }
    int[][] cases = {
      {70, 120, 1},
      {120, 100, 3},
      {49, 100, 0},
      {50, 100, 1},
      {69, 100, 1},
      {70, 100, 2},
      {89, 100, 2},
      {90, 100, 3},
      {0, 100, -1},
      {100, 0, -1},
      {89, 99, 2}
    };
    for (int[] a : cases)
      if (Score.band(Score.ratio(a[0], a[1])) != a[2]) throw new AssertionError();
    if (Math.abs(Score.ratio(70, 120) - .583333333) > 1e-8 || Score.ratio(120, 100) != 1.2)
      throw new AssertionError();
    if (Cycle.remaining(0) != 120
        || Cycle.remaining(119999) != 1
        || Cycle.remaining(120000) != 120
        || !Cycle.crossed(119999, 120000)
        || Cycle.crossed(120000, 120100)
        || !Cycle.crossed(239999, 240002)
        || Cycle.review(179999) != 0
        || Cycle.review(180000) != 1
        || Cycle.review(300000) != 2) throw new AssertionError();
    System.out.println("Score tests passed");
  }
}
