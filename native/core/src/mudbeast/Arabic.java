package mudbeast;

/** Joins Arabic letters and puts mixed text in the order it is seen, for fonts drawn one letter at a time. */
public final class Arabic {
  // letter -> first of its joined forms in Unicode (alone, end, start, middle) and how many it has
  private static final String LET = "ءآأؤإئابةتثجحخدذرزسشصضطظعغفقكلمنهوىي"; private static final int[] AT = {0xFE80, 0xFE81, 0xFE83, 0xFE85, 0xFE87, 0xFE89, 0xFE8D, 0xFE8F, 0xFE93, 0xFE95, 0xFE99, 0xFE9D, 0xFEA1, 0xFEA5, 0xFEA9, 0xFEAB, 0xFEAD, 0xFEAF, 0xFEB1, 0xFEB5, 0xFEB9, 0xFEBD, 0xFEC1, 0xFEC5, 0xFEC9, 0xFECD, 0xFED1, 0xFED5, 0xFED9, 0xFEDD, 0xFEE1, 0xFEE5, 0xFEE9, 0xFEED, 0xFEEF, 0xFEF1}, N = {1, 2, 2, 2, 2, 4, 2, 4, 2, 4, 4, 4, 4, 4, 2, 2, 2, 2, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 2, 2, 4};
  static boolean mark(char c) { return c >= 0x64B && c <= 0x652; }
  static boolean rtl(char c) { return c >= 0x600 && c <= 0x6FF && c != 0x660 || c >= 0xFE70 && c <= 0xFEFF; }
  private static int forms(char c) { int k = LET.indexOf(c); return k < 0 ? 0 : N[k]; }

  /** Letters replaced by their joined forms, still in reading order. */
  static String join(String s) {
    StringBuilder o = new StringBuilder(); int n = s.length(); boolean before = false; // does the letter before reach out to this one?
    for (int i = 0; i < n; i++) { char c = s.charAt(i); if (mark(c)) { o.append(c); continue; } int f = forms(c); if (f == 0) { o.append(c); before = c == 'ـ'; continue; }
      int j = i + 1; while (j < n && mark(s.charAt(j))) j++; char next = j < n ? s.charAt(j) : ' ';
      if (c == 'ل' && "آأإا".indexOf(next) >= 0) { int k = 0xFEF5 + 2 * "آأإا".indexOf(next); o.append((char) (before ? k + 1 : k)); o.append(s, i + 1, j); i = j; before = false; continue; }
      boolean after = f == 4 && (forms(next) > 1 || next == 'ـ'); int k = AT[LET.indexOf(c)]; o.append((char) (k + (f == 1 ? 0 : before ? after ? 3 : 1 : after ? 2 : 0))); before = after; }
    return o.toString();
  }
  private static boolean num(String s, int i) { char c = s.charAt(i); if (c >= '0' && c <= '9' || c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z') return true; return ".:/,-_+~% ".indexOf(c) >= 0 && i > 0 && i + 1 < s.length() && num(s, i - 1) && strong(s.charAt(i + 1)); }
  private static boolean strong(char c) { return c >= '0' && c <= '9' || c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z'; }
  private static char mirror(char c) { switch (c) { case '(': return ')'; case ')': return '('; case '«': return '»'; case '»': return '«'; case '<': return '>'; case '>': return '<'; default: return c; } }

  /** Ready to draw from left to right. A mark (shadda and the like) comes right after the letter it sits on. */
  public static String visual(String s) {
    boolean any = false; for (int i = 0; i < s.length() && !any; i++) any = rtl(s.charAt(i)); if (!any) return s;
    s = join(s); StringBuilder o = new StringBuilder(); int i = s.length();
    while (i > 0) { int j = i - 1; char c = s.charAt(j);
      if (num(s, j)) { while (j > 0 && num(s, j - 1)) j--; if (j > 0 && s.charAt(j - 1) == '+' ) j--; o.append(s, j, i); }
      else if (mark(c)) { while (j > 0 && mark(s.charAt(j))) j--; o.append(s, j, i); }
      else o.append(mirror(c));
      i = j; }
    return o.toString();
  }
  private Arabic() {}
}
