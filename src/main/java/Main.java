
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Scanner;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ConcurrentHashMap;

public class Main {

    private static Map<String, String> database = new ConcurrentHashMap<>();

    public static void main(String[] args) {

        System.out.println("Logs from your program will appear here!");

        ExecutorService executor = Executors.newCachedThreadPool();

        int port = 6379;

        try (ServerSocket serverSocket = new ServerSocket(port)) {

            serverSocket.setReuseAddress(true);

            while (true) {
                Socket clientSocket = serverSocket.accept();

                CompletableFuture.runAsync(
                        () -> handleClient(clientSocket), executor
                );
            }

        } catch (IOException e) {
            System.out.println("IOException: " + e.getMessage());
        }
    }

    public static String encodingRespString(String s) {
        String resp = "$";
        resp += s.length();
        resp += "\r\n";
        resp += s;
        resp += "\r\n";
        return resp;
    }

    private static void handleClient(Socket clientSocket) {

        try (clientSocket;
             Scanner scanner = new Scanner(clientSocket.getInputStream())) {

            while (scanner.hasNextLine()) {

                String line = scanner.nextLine();

                if (line.startsWith("*")) {

                    int count = Integer.parseInt(line.substring(1));

                    String[] command = new String[count];

                    for (int i = 0; i < count; i++) {
                        scanner.nextLine();
                        command[i] = scanner.nextLine();
                    }

                    String response = "";
                    String cmd = command[0].toUpperCase();

                    if (cmd.equals("PING")) {
                        response = "+PONG\r\n";
                    }

                    else if (cmd.equals("ECHO")) {
                        response = encodingRespString(command[1]);
                    }

                    else if (cmd.equals("SET")) {

                        database.put(command[1], command[2]);

                        response = "+OK\r\n";
                    }

                    else if (cmd.equals("GET")) {

                        String value = database.get(command[1]);

                        if (value == null) {
                            response = "$-1\r\n";
                        } else {
                            response = encodingRespString(value);
                        }
                    }

                    else {
                        response = "-ERR unknown command\r\n";
                    }

                    clientSocket.getOutputStream().write(response.getBytes());
                    clientSocket.getOutputStream().flush();
                }
            }

        } catch (IOException e) {
            System.out.println("IOException: " + e.getMessage());
        }
    }
}
