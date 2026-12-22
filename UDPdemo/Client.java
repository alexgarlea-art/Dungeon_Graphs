package UDPdemo;

import Graphs.DungeonMap;
import UDPdemo.UdpListenerThread;
import java.io.*;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;

public class Client implements AutoCloseable {

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private UdpListenerThread udpThread;
    private boolean loggedIn;
    private final StringBuilder ricevuto = new StringBuilder();

    public void start() throws IOException {
        start("localhost", 9000);
    }

    public void start(String host, int port) throws IOException {
        if (socket != null && !socket.isClosed()) {
            throw new IOException("Il client è già avviato");
        }
        if (udpThread != null) {
            udpThread.arresta();
        }

        udpThread = new UdpListenerThread();
        udpThread.setDaemon(true);
        udpThread.start();

        try {
            socket = new Socket(host, port);
            
            // DIE arriva via UDP: chiudendo il TCP si sblocca un'eventuale lettura in attesa.
            Socket connessione = socket;
            udpThread.setOnDie(() -> {
                try {
                    connessione.close();
                } catch (IOException e) {
                    System.err.println("[TCP] Errore in chiusura: " + e.getMessage());
                }
            });

            out = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8),
                    true);
            in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            udpThread.arresta();
            if (socket != null) {
                try {
                    socket.close();
                } catch (IOException closeError) {
                    e.addSuppressed(closeError);
                }
            }
            socket = null;
            out = null;
            in = null;
            throw e;
        }
    }

    public int getPortaUdp() {
        if (udpThread == null) {
            throw new IllegalStateException("Thread UDP non avviato");
        }
        return udpThread.getPorta();
    }

    public UdpListenerThread getUdpThread() {
        return udpThread;
    }

    public DungeonMap login(int personaggio) throws IOException {
        if (socket == null || socket.isClosed() || udpThread == null) {
            throw new IllegalStateException("Connessione non avviata");
        }
        if (loggedIn) {
            throw new IllegalStateException("Login già effettuato");
        }

        // Il server riconosce i comandi solo in minuscolo.
        send("login," + personaggio + "," + udpThread.getPorta());
        String risposta = readMessage();
        if (risposta == null) {
            throw new IOException("Connessione chiusa dal server durante il login");
        }

        if (risposta.startsWith("ERROR")) {
            throw new IOException("Errore del server al login: " + risposta);
        }

        String datiMappa;
        if (risposta.equals("MAP")) {
            datiMappa = readMessage();
            System.out.println("[TCP] Dati mappa: " + datiMappa);
            if (datiMappa == null) {
                throw new IOException("Mappa non ricevuta dopo MAP");
            }
        } else if (risposta.startsWith("MAP")) {
            datiMappa = risposta.substring(3).trim();
            if (datiMappa.startsWith(",") || datiMappa.startsWith(":") || datiMappa.startsWith(" ")) {
                datiMappa = datiMappa.substring(1).trim();
            }
        } else {
            throw new IOException("Risposta di login inattesa: " + risposta);
        }

        if (datiMappa.isEmpty()) {
            throw new IOException("Il server ha inviato una mappa vuota");
        }

        DungeonMap mappa = DungeonMap.parse(datiMappa);
        loggedIn = true;
        return mappa;
    }

    public String move(int colonna, int riga) throws IOException {
        if (colonna < 0 || colonna > 99 || riga < 0 || riga > 99) {
            throw new IllegalArgumentException("Colonna e riga devono essere tra 0 e 99");
        }
        return sendCommand("move," + colonna + "," + riga);
    }

    public String sendCommand(String comando) throws IOException {
        if (!loggedIn) {
            throw new IllegalStateException("Effettuare il login prima di inviare comandi");
        }

        send(comando);

        String risposta = readMessage();
        if (risposta == null) {
            throw new IOException("Connessione chiusa dal server");
        }

        return risposta;
    }

    /**
     * Legge un messaggio. Termina all'a capo oppure, se il server non lo invia,
     * dopo mezzo secondo di silenzio.
     */
    // Il server interpreta i byte che legge: nessun "a capo" (con esso "logout" non verrebbe riconosciuto).
    private void send(String messaggio) throws IOException {
        System.out.println("[TCP] Invio: " + messaggio);
        out.print(messaggio);
        if (out.checkError()) {
            throw new IOException("Errore durante l'invio di " + messaggio);
        }
    }

    public String readMessage() throws IOException {
        if (in == null) {
            throw new IllegalStateException("Connessione non avviata");
        }
        char[] blocco = new char[4096];
        while (true) {
            int fine = ricevuto.indexOf("\n");
            // Mappa e START attaccati senza a capo
            int start = ricevuto.indexOf("]START,");
            if (start >= 0 && (fine < 0 || start < fine)) {
                return estrai(start + 1);
            }
            if (fine >= 0) {
                String riga = estrai(fine + 1);
                if (riga.isEmpty()) {
                    continue;
                }
                return riga;
            }

            socket.setSoTimeout(ricevuto.length() == 0 ? 60000 : 500);
            try {
                int letti = in.read(blocco);
                if (letti < 0) {
                    return ricevuto.length() == 0 ? null : estrai(ricevuto.length());
                }
                String testo = new String(blocco, 0, letti);
                System.out.println("[TCP] Ricevuto: " + testo.replace("\r", "\\r").replace("\n", "\\n"));
                ricevuto.append(testo);
            } catch (SocketTimeoutException e) {
                if (ricevuto.length() == 0) {
                    throw new IOException("Il server TCP non ha risposto entro 60 secondi", e);
                }
                return estrai(ricevuto.length());
            }
        }
    }

    private String estrai(int lunghezza) {
        String messaggio = ricevuto.substring(0, lunghezza).trim();
        ricevuto.delete(0, lunghezza);
        return messaggio;
    }

    @Override
    public void close() throws IOException {
        IOException erroreChiusura = null;

        if (udpThread != null) {
            udpThread.arresta();
        }

        if (loggedIn && out != null && !socket.isClosed()) {
            out.print("logout");
            out.flush();
            try {
                Thread.sleep(200); // il server deve leggerlo prima di vedere la chiusura
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        loggedIn = false;

        try {
            if (in != null) {
                in.close();
            }
        } catch (IOException e) {
            erroreChiusura = e;
        }

        if (out != null) {
            out.close();
        }

        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            if (erroreChiusura == null) {
                erroreChiusura = e;
            }
        }

        if (erroreChiusura != null) {
            throw erroreChiusura;
        }
    }
}