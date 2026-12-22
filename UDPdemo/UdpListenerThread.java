package UDPdemo;

import Graphs.NodeMap;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;

public class UdpListenerThread extends Thread {

    public static final int MIN_PORT = 6500;
    public static final int MAX_PORT = 6600;

    private final DatagramSocket socket;
    private final int porta;
    private final Object lock = new Object();

    private volatile boolean running = true;
    private volatile boolean alive = true;

    private String targetId;
    private int targetColonna = -1;
    private int targetRiga = -1;
    private long targetVersion = 0;

    private int punti = 0;
    private String stato = "";

    private volatile Runnable onDie = () -> { };

    /** Obiettivo con il suo numero progressivo, letti insieme in modo atomico. */
    public record Target(long versione, String id) { }

    public void setOnDie(Runnable azione) {
        this.onDie = azione;
    }

    public UdpListenerThread() throws SocketException {
        super("UdpListenerThread");

        DatagramSocket bound = null;
        int portaScelta = -1;

        int quante = MAX_PORT - MIN_PORT + 1;
        int inizio = new java.util.Random().nextInt(quante);
        for (int i = 0; i < quante; i++) {
            int p = MIN_PORT + (inizio + i) % quante;
            try {
                bound = new DatagramSocket(p);
                portaScelta = p;
                break;
            } catch (SocketException ignored) {
            }
        }

        if (bound == null) {
            throw new SocketException("Nessuna porta UDP disponibile tra " + MIN_PORT + " e " + MAX_PORT);
        }

        this.socket = bound;
        this.porta = portaScelta;
        this.socket.setSoTimeout(200);
        System.out.println("[UDP] In ascolto sulla porta " + this.porta);
    }

    public int getPorta() {
        return porta;
    }

    public boolean isAlivePlayer() {
        return alive;
    }

    public int getPunti() {
        synchronized (lock) {
            return punti;
        }
    }

    public String getStato() {
        synchronized (lock) {
            return stato;
        }
    }

    public long getTargetVersion() {
        synchronized (lock) {
            return targetVersion;
        }
    }

    public String getTargetId() {
        synchronized (lock) {
            return targetId;
        }
    }

    /** Attende un obiettivo più recente di quello indicato; null se la partita è finita. */
    public Target awaitNextTarget(long ultimaVersioneVista) throws InterruptedException {
        synchronized (lock) {
            while (running && alive && targetVersion <= ultimaVersioneVista) {
                lock.wait(200);
            }
            return running && alive ? new Target(targetVersion, targetId) : null;
        }
    }

    @Override
    public void run() {
        byte[] buffer = new byte[4096];

        while (running) {
            try {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);

                String msg = new String(
                        packet.getData(),
                        packet.getOffset(),
                        packet.getLength(),
                        StandardCharsets.UTF_8
                ).trim();

                if (!msg.isEmpty()) {
                    gestisciMessaggioUdp(msg);
                }
            } catch (SocketTimeoutException ignored) {
            } catch (SocketException e) {
                if (running) {
                    System.err.println("[UDP] Socket chiuso: " + e.getMessage());
                }
                break;
            } catch (IOException e) {
                if (running) {
                    System.err.println("[UDP] Errore ricezione: " + e.getMessage());
                }
            }
        }
    }

    private void gestisciMessaggioUdp(String msg) {
        String[] parti = msg.split(",", -1);
        String comando = parti[0].trim();

        switch (comando) {
            case "TARGET": {
                if (parti.length == 3) {
                    try {
                        int col = Integer.parseInt(parti[1].trim());
                        int riga = Integer.parseInt(parti[2].trim());
                        String id = new NodeMap(riga, col).getId();
                        synchronized (lock) {
                            this.targetColonna = col;
                            this.targetRiga = riga;
                            this.targetId = id;
                            this.targetVersion++;
                            lock.notifyAll();
                        }
                        System.out.println("[UDP] TARGET -> col=" + targetColonna + ", riga=" + targetRiga + " (" + targetId + ")");
                    } catch (IllegalArgumentException e) {
                        System.err.println("[UDP] Coordinate TARGET non valide: " + msg);
                    }
                } else {
                    System.err.println("[UDP] TARGET non valido: " + msg);
                }
                break;
            }

            case "FAIL":
                System.out.println("[UDP] FAIL: un altro personaggio ha raggiunto l'obiettivo");
                break;

            case "SUCCESS": {
                if (parti.length >= 2) {
                    try {
                        int nuoviPunti = Integer.parseInt(parti[1].trim());
                        String nuovoStato = unisciCampi(parti, 2);
                        synchronized (lock) {
                            this.punti = nuoviPunti;
                            this.stato = nuovoStato;
                            lock.notifyAll();
                        }
                        System.out.println("[UDP] SUCCESS -> punti=" + nuoviPunti + ", stato=" + nuovoStato);
                    } catch (NumberFormatException e) {
                        System.err.println("[UDP] Punti SUCCESS non validi: " + msg);
                    }
                } else {
                    System.err.println("[UDP] SUCCESS non valido: " + msg);
                }
                break;
            }

            case "DAMAGE": {
                if (parti.length >= 3) {
                    try {
                        int nuoviPunti = Integer.parseInt(parti[1].trim());
                        String nuovoStato = unisciCampi(parti, 2);
                        synchronized (lock) {
                            this.punti = nuoviPunti;
                            this.stato = nuovoStato;
                            lock.notifyAll();
                        }
                        System.out.println("[UDP] DAMAGE -> punti=" + nuoviPunti + ", stato=" + nuovoStato);
                    } catch (NumberFormatException e) {
                        System.err.println("[UDP] Punti DAMAGE non validi: " + msg);
                    }
                } else {
                    System.err.println("[UDP] DAMAGE non valido: " + msg);
                }
                break;
            }

            case "DIE": {
                synchronized (lock) {
                    this.alive = false;
                    this.running = false;
                    lock.notifyAll();
                }
                System.out.println("[UDP] DIE");
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
                onDie.run();
                break;
            }

            default:
                System.out.println("[UDP] Messaggio sconosciuto: " + msg);
                break;
        }
    }

    private static String unisciCampi(String[] parti, int startIndex) {
        StringBuilder sb = new StringBuilder();
        for (int i = startIndex; i < parti.length; i++) {
            if (i > startIndex) {
                sb.append(",");
            }
            sb.append(parti[i].trim());
        }
        return sb.toString();
    }

    public void arresta() {
        running = false;
        if (socket != null && !socket.isClosed()) {
            socket.close();
        }
        synchronized (lock) {
            lock.notifyAll();
        }
    }
}