import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Scanner;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {
    public static void main(String[] args) {
        System.out.println("Logs from your program will appear here!");

        // Create a thread pool that can scale on demand
        ExecutorService executor = Executors.newCachedThreadPool();

        int port = 6379;
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            serverSocket.setReuseAddress(true);

            while (true) {
                Socket clientSocket = serverSocket.accept();
                // Explicitly specify the executor to avoid ForkJoinPool thread starvation
                CompletableFuture.runAsync(() -> handleClient(clientSocket), executor);
            }
        } catch (IOException e) {
            System.out.println("IOException: " + e.getMessage());
        }
    }

    private static void handleClient(Socket clientSocket) {
        try (clientSocket;
             Scanner scanner = new Scanner(clientSocket.getInputStream())) {

            while (scanner.hasNextLine()) {
                String line = scanner.nextLine();
                if (line.toUpperCase().contains("PING")) {
                    clientSocket.getOutputStream().write("+PONG\r\n".getBytes());
                    clientSocket.getOutputStream().flush();
                }
                if(line.contains("ECHO")){
                    String respHearder = scanner.nextLine();
                    String respBody = scanner.nextLine();
                    String respResponse = respHearder + "\r\n" + respBody + "\r\n";
                    clientSocket.getOutputStream().write(respResponse.getBytes());
                    clientSocket.getOutputStream().flush();
                }
            }
        } catch (IOException e) {
            System.out.println("IOException: " + e.getMessage());
        }
    }
}