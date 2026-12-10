package UDPDemo;

public class Main {
    static void main(String[] args){
        try{
            new UDPdemo.UDPThread().start();
            UDPClient client = new UDPClient();

            client.sendData("CIAO");
            client.sendData("close");
        }catch (Exception e){
            System.out.println(e.getMessage());
        }
    }
}