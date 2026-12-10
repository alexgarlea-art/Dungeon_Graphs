import TCPDemo.Client;
import TCPDemo.DungeonMap;

void main(String[] args) throws Exception {
    int personaggio = args.length > 0 ? Integer.parseInt(args[0]) : 0;

    try (Client client = new Client()) {
        client.start();

        DungeonMap mappa = client.login(personaggio);
        IO.println("Mappa ricevuta:");
        IO.println(mappa);

        // Il nodo di partenza va fornito in base alle informazioni del server.
        List<String> percorso = mappa.shortestPath("0000", "0602");
        IO.println("Percorso: " + percorso);
    }
}