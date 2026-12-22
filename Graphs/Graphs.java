package Graphs;

import java.util.HashMap;

public class Graphs {
    public static void main(String[] args) {
        IO.println("1. TEST GRAFO ORIENTATO ");

        GraphOriented<String> go = new GraphOriented<>();

        go.addNode("A");
        go.addNode("B");
        go.addNode("C");
        go.addNode("D");
        go.addNode("E");
        go.addNode("F");

        go.addEdge("A", "B", 2);
        go.addEdge("B", "C", 7);
        go.addEdge("A", "D", 9);
        go.addEdge("A", "F", 20);
        go.addEdge("B", "D", 6);
        go.addEdge("B", "C", 3); // sovrascrive il peso 7
        go.addEdge("C", "D", 1);
        go.addEdge("C", "E", 8);
        go.addEdge("D", "E", 4);
        go.addEdge("D", "F", 3);
        go.addEdge("E", "F", 2);
        go.addEdge("E", "C", 1);
        go.addEdge("F", "D", 3);

        IO.println(" Struttura del Grafo Orientato ");
        IO.print(go);

        IO.println(" Esecuzione Dijkstra (Sorgente: A) ");
        stampaRisultatiDistanze(go.dijkstra("A"));

        IO.println(" Esecuzione Bellman-Ford (Sorgente: A) ");
        stampaRisultatiDistanze(go.bellman_ford("A"));

        IO.println("2. TEST GRAFO NON ORIENTATO (Prim e Kruskal)");

        GraphNotOriented<String> gno = new GraphNotOriented<>();

        gno.addNode("A");
        gno.addNode("B");
        gno.addNode("C");
        gno.addNode("D");
        gno.addNode("E");
        gno.addNode("F");

        gno.addEdge("A", "B", 1);
        gno.addEdge("A", "C", 3);
        gno.addEdge("B", "C", 3);
        gno.addEdge("B", "D", 6);
        gno.addEdge("D", "C", 2);
        gno.addEdge("D", "E", 4);
        gno.addEdge("D", "F", 5);
        gno.addEdge("C", "E", 4);
        gno.addEdge("F", "E", 2);

        IO.println(" Struttura del Grafo Non Orientato Originale ");
        IO.print(gno);

        IO.println(" Calcolo del Minimum Spanning Tree Prim");
        GraphNotOriented<String> mstPrim = gno.prim("A");

        IO.println(" Struttura del MST");
        IO.print(mstPrim);

        IO.println(" Calcolo del Minimum Spanning Tree Kruskal");
        GraphNotOriented<String> mstKru = gno.kruskal();

        IO.println("\n Struttura del MST");
        IO.print(mstKru);
    }

    private static void stampaRisultatiDistanze(HashMap<String, Distance<String>> mappaRisultati) {
        if (mappaRisultati == null) {
            IO.println("Nessun risultato disponibile");
            return;
        }

        mappaRisultati.forEach((nodo, info) -> {
            String distStr = (info.getDistance() == Float.POSITIVE_INFINITY)
                    ? "Infinito" : String.valueOf(info.getDistance());
            String prevStr = (info.getPrev() == null) ? "Nessuno" : info.getPrev();
            IO.println("Graphs.Nodo [" + nodo + "] -> Distanza Totale: " + distStr
                    + ", Graphs.Nodo Precedente: " + prevStr);
        });
        IO.println();
    }
}