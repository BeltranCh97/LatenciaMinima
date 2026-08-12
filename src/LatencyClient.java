import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.util.Arrays;

public class LatencyClient {
    private static final String HOST = "127.0.0.1";
    private static final int PORT = 8080;
    private static final byte[] STIMULUS = "E".getBytes();

    public static void main(String[] args) {
        int numRequests = 1; // Valor por defecto
        if (args.length > 0) {
            try {
                numRequests = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println(
                        "Argumento inválido para el número de peticiones. Usando el valor por defecto: " + numRequests);
            }
        }

        System.out.println("Conectando al servidor " + HOST + ":" + PORT + "...");

        long[] latencies = new long[numRequests];

        try (Socket socket = new Socket(HOST, PORT)) {
            socket.setTcpNoDelay(true); // Deshabilitar Nagle's algorithm

            InputStream in = socket.getInputStream();
            OutputStream out = socket.getOutputStream();
            byte[] responseBuffer = new byte[1024];

            System.out.println("Enviando " + numRequests + " estímulos...");

            // Calentamiento (warm-up) de la JVM
            for (int i = 0; i < 100; i++) {
                out.write(STIMULUS);
                out.flush();
                in.read(responseBuffer);
            }

            // Medición real
            for (int i = 0; i < numRequests; i++) {
                long startTime = System.nanoTime();

                out.write(STIMULUS);
                out.flush();
                in.read(responseBuffer); // Esperar respuesta

                long endTime = System.nanoTime();
                latencies[i] = endTime - startTime;
            }

            // Calcular estadísticas
            long minLatency = Long.MAX_VALUE;
            long maxLatency = Long.MIN_VALUE;
            long sumLatency = 0;

            for (long latency : latencies) {
                if (latency < minLatency)
                    minLatency = latency;
                if (latency > maxLatency)
                    maxLatency = latency;
                sumLatency += latency;
            }

            double avgLatencyMs = (sumLatency / (double) numRequests) / 1_000_000.0;
            double minLatencyMs = minLatency / 1_000_000.0;
            double maxLatencyMs = maxLatency / 1_000_000.0;

            System.out.println("\n--- Resultados de Latencia ---");
            System.out.println("Peticiones enviadas: " + numRequests);
            System.out.printf("Latencia Promedio: %.4f milisegundos\n", avgLatencyMs);
            System.out.printf("Latencia Mínima:   %.4f milisegundos\n", minLatencyMs);
            System.out.printf("Latencia Máxima:   %.4f milisegundos\n", maxLatencyMs);

            if (avgLatencyMs < 1.0) {
                System.out.println("\n¡Éxito! La latencia promedio es menor a 1 milisegundo.");
            } else {
                System.out.println("\nLa latencia promedio es mayor a 1 milisegundo.");
            }

        } catch (Exception e) {
            System.err.println("Error en el cliente: " + e.getMessage());
        }
    }
}
