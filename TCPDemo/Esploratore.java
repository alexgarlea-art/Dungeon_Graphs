package TCPdemo;

import Graphs.NodeMap;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * Visita in profondità, una casella alla volta. Con un obiettivo prova prima
 * le caselle più vicine a esso; nei vicoli ciechi torna indietro.
 */
public class Esploratore {
    private final Set<String> visitate = new HashSet<>();
    private final Set<String> bloccati = new HashSet<>();
    private final Deque<String> ritorno = new ArrayDeque<>();

    /** Casella adiacente verso cui muoversi; null se non resta nulla da esplorare. */
    public String prossimo(String posizione, Pareti pareti, String obiettivo) {
        visitate.add(posizione);
        NodeMap qui = new NodeMap(posizione);
        // Si assume che la riga 0 sia in alto.
        int[][] passi = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        boolean[] muro = {pareti.l(), pareti.r(), pareti.t(), pareti.b()};

        String migliore = null;
        int distanzaMigliore = Integer.MAX_VALUE;
        for (int i = 0; i < passi.length; i++) {
            int col = qui.getColonna() + passi[i][0];
            int riga = qui.getRiga() + passi[i][1];
            if (muro[i] || col < 0 || col > 99 || riga < 0 || riga > 99) {
                continue;
            }
            String vicina = NodeMap.buildId(riga, col);
            if (visitate.contains(vicina) || bloccati.contains(posizione + ">" + vicina)) {
                continue;
            }
            int distanza = 0;
            if (obiettivo != null) {
                NodeMap meta = new NodeMap(obiettivo);
                distanza = Math.abs(col - meta.getColonna()) + Math.abs(riga - meta.getRiga());
            }
            if (distanza < distanzaMigliore) {
                migliore = vicina;
                distanzaMigliore = distanza;
            }
        }

        if (migliore != null) {
            ritorno.push(posizione);
            return migliore;
        }
        return ritorno.poll();
    }

    /** Il server ha rifiutato il passo: non va più ritentato. */
    public void fallito(String da, String a) {
        bloccati.add(da + ">" + a);
        if (da.equals(ritorno.peek())) {
            ritorno.pop();
        }
    }
}
