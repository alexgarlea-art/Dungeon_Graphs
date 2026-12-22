package Graphs;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.PriorityQueue;

public class GraphOriented<T> extends Graph<T> {

    private static class QueueEntry<T> {
        private final T node;
        private final float distance;

        private QueueEntry(T node, float distance) {
            this.node = node;
            this.distance = distance;
        }
    }

    @Override
    public void addEdge(T source, T dest, float weight) {
        addNode(source);
        addNode(dest);
        nodes.get(source).put(dest, new Adiacenza<>(dest, weight));
    }

    public HashMap<T, Distance<T>> bellman_ford(T source) {
        if (!nodes.containsKey(source)) {
            throw new IllegalArgumentException("Nodo sorgente inesistente: " + source);
        }

        ArrayList<T> keys = new ArrayList<>(nodes.keySet());

        HashMap<T, Distance<T>> dist = new HashMap<>();
        for (int i = 0; i < keys.size(); i++) {
            dist.put(keys.get(i), new Distance<>(null, Float.POSITIVE_INFINITY));
        }
        dist.get(source).setDistance(0);

        for (int i = 1; i < keys.size(); i++) {
            boolean modificato = false;
            for (int j = 0; j < keys.size(); j++) {
                T u = keys.get(j);
                if (dist.get(u).getDistance() == Float.POSITIVE_INFINITY) continue;
                ArrayList<Adiacenza<T>> adj = new ArrayList<>(nodes.get(u).values());
                for (int k = 0; k < adj.size(); k++) {
                    Adiacenza<T> a = adj.get(k);
                    float nd = dist.get(u).getDistance() + a.getPeso();
                    if (nd < dist.get(a.getNodo()).getDistance()) {
                        dist.get(a.getNodo()).setDistance(nd);
                        dist.get(a.getNodo()).setPrev(u);
                        modificato = true;
                    }
                }
            }
            if (!modificato) break;
        }

        for (int j = 0; j < keys.size(); j++) {
            T u = keys.get(j);
            if (dist.get(u).getDistance() == Float.POSITIVE_INFINITY) continue;
            ArrayList<Adiacenza<T>> adj = new ArrayList<>(nodes.get(u).values());
            for (int k = 0; k < adj.size(); k++) {
                Adiacenza<T> a = adj.get(k);
                if (dist.get(u).getDistance() + a.getPeso() < dist.get(a.getNodo()).getDistance()) {
                    throw new IllegalStateException("Il grafo contiene un ciclo negativo");
                }
            }
        }

        return dist;
    }

    public HashMap<T, Distance<T>> dijkstra(T source) {
        if (!nodes.containsKey(source)) {
            throw new IllegalArgumentException("Nodo sorgente inesistente: " + source);
        }

        ArrayList<T> keys = new ArrayList<>(nodes.keySet());

        HashMap<T, Distance<T>> dist = new HashMap<>();
        for (int i = 0; i < keys.size(); i++) {
            dist.put(keys.get(i), new Distance<>(null, Float.POSITIVE_INFINITY));
        }
        dist.get(source).setDistance(0);

        PriorityQueue<QueueEntry<T>> coda = new PriorityQueue<>(
                Comparator.comparingDouble(entry -> entry.distance));
        coda.add(new QueueEntry<>(source, 0));

        while (!coda.isEmpty()) {
            QueueEntry<T> corrente = coda.remove();
            if (corrente.distance > dist.get(corrente.node).getDistance()) {
                continue;
            }

            ArrayList<Adiacenza<T>> adj =
                    new ArrayList<>(nodes.get(corrente.node).values());
            for (int k = 0; k < adj.size(); k++) {
                Adiacenza<T> a = adj.get(k);
                if (a.getPeso() < 0) {
                    throw new IllegalStateException("Dijkstra non ammette pesi negativi");
                }
                float nd = corrente.distance + a.getPeso();
                if (nd < dist.get(a.getNodo()).getDistance()) {
                    dist.get(a.getNodo()).setDistance(nd);
                    dist.get(a.getNodo()).setPrev(corrente.node);
                    coda.add(new QueueEntry<>(a.getNodo(), nd));
                }
            }
        }

        return dist;
    }
}