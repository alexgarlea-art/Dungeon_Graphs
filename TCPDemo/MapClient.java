import TCPDemo.Client;
import TCPDemo.DungeonMap;

private static final String HOST = "localhost"; // verificare: TCPDemo.Client usa .44
private static final int PORTA = 9000;

void main(String[] args) throws IOException {

    int personaggio = args.length > 0 ? Integer.parseInt(args[0]) : 0;

    if (personaggio < 0 || personaggio > 2) {
        throw new IllegalArgumentException("Il personaggio deve essere 0, 1 o 2");
    }

    try (Client client = new Client()) {

        // Connessione e login
        client.start(HOST, PORTA);
        DungeonMap mappa = client.login(personaggio);

        IO.println("Personaggio " + personaggio + " collegato.");
        IO.println("Mappa ricevuta:");
        IO.println(mappa);

        if (mappa.getNodes().isEmpty()) {
            throw new IllegalStateException("La mappa non contiene nodi");
        }

        // Ricezione START,c,r
        String messaggio = client.readMessage();

        if (messaggio == null || !messaggio.startsWith("START,")) {
            throw new IOException("Atteso START,c,r, ricevuto: " + messaggio);
        }

        String posizione = leggiPosizione(messaggio);

        if (mappa.doesntContainNode(posizione)) {
            throw new IOException("Posizione iniziale non presente nella mappa: " + posizione);
        }

        IO.println("Posizione iniziale: " + posizione);

        // Ciclo principale: ricezione degli obiettivi
        while (true) {

            String target = client.readMessage();

            if (target == null) {
                throw new IOException("Connessione chiusa dal server");
            }

            if (!target.startsWith("TARGET,")) {
                throw new IOException("Messaggio TARGET non valido: " + target);
            }

            String destinazione = leggiPosizione(target);

            IO.println();
            IO.println("Nuovo obiettivo: " + destinazione);

            if (mappa.doesntContainNode(destinazione)) {
                IO.println("Obiettivo fuori dalla mappa: " + destinazione);
                break;
            }

            if (posizione.equals(destinazione)) {
                IO.println("L'obiettivo coincide con la posizione corrente.");
                continue;
            }

            List<String> percorso = mappa.shortestPath(posizione, destinazione);

            if (percorso.size() < 2) {
                IO.println("Nessun percorso disponibile da " + posizione + " a " + destinazione);
                break;
            }

            IO.println("Percorso: " + percorso);

            boolean nuovoTarget = false;

            // Esecuzione del percorso (il nodo 0 è la posizione attuale)
            for (int i = 1; i < percorso.size() && !nuovoTarget; i++) {

                NodeMap passo = new NodeMap(percorso.get(i));
                String comando = "move," + passo.getColonna() + "," + passo.getRiga();

                String risposta = client.sendCommand(comando);
                IO.println(comando + " -> " + risposta);

                // Va controllato prima del parsing: un ERROR può non avere coordinate.
                // La posizione resta invariata.
                if (risposta.startsWith("ERROR")) {
                    IO.println("Movimento non valido: " + risposta);
                    break;
                }

                String stato = risposta.split(",")[0];

                switch (stato) {
                    case "OK" -> {
                        posizione = leggiPosizione(risposta);
                        IO.println("Posizione aggiornata: " + posizione);
                    }
                    case "SUCCESS" -> {
                        posizione = leggiPosizione(risposta);
                        IO.println("Obiettivo raggiunto! Posizione: " + posizione);
                        nuovoTarget = true;
                    }
                    case "FAIL" -> {
                        posizione = leggiPosizione(risposta);
                        IO.println("Un altro personaggio ha raggiunto l'obiettivo. Posizione: "
                                + posizione);
                        nuovoTarget = true;
                    }
                    default -> throw new IOException("Risposta sconosciuta dal server: " + risposta);
                }

                if (!nuovoTarget) {
                    try {
                        Thread.sleep(500);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
        }

    } catch (NumberFormatException e) {
        throw new IOException("Coordinate ricevute dal server non valide", e);
    }
}

// Estrae l'id del nodo da un messaggio nel formato TIPO,colonna,riga
private static String leggiPosizione(String messaggio) throws IOException {
    String[] parti = messaggio.split(",");

    if (parti.length != 3) {
        throw new IOException("Messaggio non valido: " + messaggio);
    }

    int colonna = Integer.parseInt(parti[1].trim());
    int riga = Integer.parseInt(parti[2].trim());

    return NodeMap.buildId(riga, colonna);
}