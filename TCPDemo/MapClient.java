package TCPdemo;

import Graphs.DungeonMap;
import Graphs.NodeMap;
import UDPdemo.UdpListenerThread;

import java.io.IOException;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import UDPdemo.Client;

public class MapClient {

    private static final String HOST = "127.0.0.1";
    private static final int PORTA = 9000;

    /** Argomenti facoltativi: host porta personaggio target|esplora */
    public static void main(String[] args) throws IOException {
        String host = args.length > 0 ? args[0] : HOST;
        int porta = args.length > 1 ? Integer.parseInt(args[1]) : PORTA;
        int personaggio = args.length > 2 ? Integer.parseInt(args[2]) : new Random().nextInt(7);
        boolean esplora = args.length > 3 && args[3].equalsIgnoreCase("esplora");

        try (Client client = new Client()) {
            client.start(host, porta);
            DungeonMap mappa = client.login(personaggio);
            UdpListenerThread udp = client.getUdpThread();

            System.out.println("Personaggio " + personaggio + " collegato (porta UDP " + client.getPortaUdp() + ").");
            System.out.println("Mappa ricevuta:\n" + mappa);

            if (mappa.getNodes().isEmpty()) {
                throw new IllegalStateException("La mappa non contiene nodi");
            }

            try {
                leggiStato(client.readMessage());
                System.out.println("Posizione iniziale: " + posizione + " | Pareti: " + pareti);

                if (esplora) {
                    esplora(client, udp, mappa);
                } else {
                    segui(client, udp, mappa);
                }
            } catch (IOException e) {
                if (udp.isAlivePlayer()) {
                    throw e;
                }
            }

            System.out.println("Fine sessione -> punti=" + udp.getPunti() + ", stato=" + udp.getStato());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IllegalArgumentException e) {
            throw new IOException("Messaggio del server non valido: " + e.getMessage(), e);
        }
    }

    // Ultima situazione comunicata dal server
    private static String posizione;
    private static String pareti;

    /** START|OK|ERROR,colonna,riga,pareti; restituisce il primo campo. */
    private static String leggiStato(String messaggio) throws IOException {
        String[] parti = messaggio == null ? new String[0] : messaggio.split(",", -1);
        if (parti.length < 3 || !parti[0].trim().matches("START|OK|ERROR")) {
            throw new IOException("Messaggio non valido: " + messaggio);
        }
        posizione = NodeMap.buildId(
                Integer.parseInt(parti[2].trim()), Integer.parseInt(parti[1].trim()));
        pareti = parti.length > 3 ? parti[parti.length - 1].trim() : "";
        return parti[0].trim();
    }

    /** Un passo lungo il grafo: tra nodi adiacenti il corridoio è dritto e senza muri. */
    private static void muovi(Client client, DungeonMap mappa, String destinazione)
            throws IOException, InterruptedException {
        List<String> percorso = mappa.shortestPath(posizione, destinazione);
        if (percorso.size() < 2) {
            throw new IOException("Nessun percorso da " + posizione + " a " + destinazione);
        }
        NodeMap passo = new NodeMap(percorso.get(1));
        String risposta = client.move(passo.getColonna(), passo.getRiga());
        System.out.println("move," + passo.getColonna() + "," + passo.getRiga() + " -> " + risposta);
        boolean errore = leggiStato(risposta).equals("ERROR");
        if (!mappa.containsNode(posizione)) {
            throw new IOException("Posizione non presente nella mappa: " + posizione);
        }
        Thread.sleep(errore ? 1000 : 100);
    }

    /** Visita tutti i nodi raggiungibili, scegliendo ogni volta il più vicino. */
    private static void esplora(Client client, UdpListenerThread udp, DungeonMap mappa)
            throws IOException, InterruptedException {
        Set<String> daVisitare = new HashSet<>(mappa.getNodes());
        while (udp.isAlivePlayer()) {
            daVisitare.remove(posizione);
            var distanze = mappa.distancesFrom(posizione);
            daVisitare.removeIf(n -> Float.isInfinite(distanze.get(n).getDistance()));
            if (daVisitare.isEmpty()) {
                System.out.println("Esplorazione completata");
                return;
            }
            String vicino = Collections.min(daVisitare,
                    Comparator.comparingDouble((String n) -> distanze.get(n).getDistance()));
            muovi(client, mappa, vicino);
        }
    }

    private static void segui(Client client, UdpListenerThread udp, DungeonMap mappa)
            throws IOException, InterruptedException {
        long versioneGestita = 0;
        while (udp.isAlivePlayer()) {
            UdpListenerThread.Target target = udp.awaitNextTarget(versioneGestita);
            if (target == null) {
                return;
            }
            versioneGestita = target.versione();
            // Un punto fuori dal dungeon farebbe schiantare il personaggio: non va inviato.
            if (!mappa.containsNode(target.id())) {
                System.out.println("Obiettivo fuori dalla mappa: " + target.id());
                continue;
            }
            while (udp.isAlivePlayer() && udp.getTargetVersion() == versioneGestita
                    && !posizione.equals(target.id())) {
                muovi(client, mappa, target.id());
            }
        }
    }
}
