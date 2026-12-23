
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

    private static class ValueEntry {
        String value;
        long expiryTime;

        ValueEntry(String value, long expiryTime) {
            this.value = value;
            this.expiryTime = expiryTime;
        }
    }

    private static Map<String, ValueEntry> database =
            new ConcurrentHashMap<>();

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

                        String key = command[1];
                        String value = command[2];

                        long expiryTime = 0;

                        if (command.length >= 5) {

                            String option = command[3].toUpperCase();
                            long time = Long.parseLong(command[4]);

                            if (option.equals("EX")) {
                                expiryTime = System.currentTimeMillis() + (time * 1000);
                            }

                            else if (option.equals("PX")) {
                                expiryTime = System.currentTimeMillis() + time;
                            }
                        }

                        database.put(key, new ValueEntry(value, expiryTime));

                        response = "+OK\r\n";
                    }

                    else if (cmd.equals("GET")) {

                        String key = command[1];

                        ValueEntry entry = database.get(key);

                        if (entry == null) {
                            response = "$-1\r\n";
                        }

                        else if (entry.expiryTime != 0 &&
                                System.currentTimeMillis() >= entry.expiryTime) {

                            database.remove(key, entry);
                            response = "$-1\r\n";
                        }

                        else {
                            response = encodingRespString(entry.value);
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
