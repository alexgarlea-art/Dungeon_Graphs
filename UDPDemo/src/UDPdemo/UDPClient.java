package UDPdemo;

import java.net.*;

public class UDPClient {
    // il socket
    private final DatagramSocket socket;
    // l'indirizzo destinatario
    private final InetAddress address;

    public UDPClient() throws SocketException, UnknownHostException {
        socket = new DatagramSocket();
        address = InetAddress.getByName("localhost");
    }

    public void sendData(String msg){
        // il buffer per i dati
        byte[] buf = msg.getBytes();
        DatagramPacket packet = new DatagramPacket(buf, buf.length, address, 6500);

        try{
            socket.send(packet);
        }catch (Exception e){
            System.out.println("Non ho inviato nulla");
        }
    }

    public void close(){
        socket.close();
    }

}