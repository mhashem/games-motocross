package mudbeast;

/** How long the drawing thread may go on making pictures before it has to let the phone have its say: a set time, or less if the phone asks. */
final class Slice {
  /** Seconds. By default everything is made at once. */ double most = 1e6; /** The phone waits for the drawing thread. Set from another thread. */ volatile boolean asked; private long end;
  void begin() { end = System.nanoTime() + (long) (most * 1e9); }
  boolean over() { return asked || System.nanoTime() - end >= 0; }
}
