package TCPdemo;

/** Pareti della casella corrente: sinistra, destra, sopra, sotto (true = parete presente). */
public record Pareti(boolean l, boolean r, boolean t, boolean b) {

    /** Accetta "0110" (ordine LRTB, 1 = parete) oppure le lettere delle pareti presenti, es. "LT". */
    public static Pareti parse(String testo) {
        String s = testo.trim().toUpperCase();
        if (s.matches("[01]{4}")) {
            return new Pareti(s.charAt(0) == '1', s.charAt(1) == '1', s.charAt(2) == '1', s.charAt(3) == '1');
        }
        if (s.matches("[LRTB_.\\-]{0,4}")) {
            return new Pareti(s.contains("L"), s.contains("R"), s.contains("T"), s.contains("B"));
        }
        throw new IllegalArgumentException("Pareti non riconosciute: " + testo);
    }
}
