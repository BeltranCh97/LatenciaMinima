import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LatencyServer {
    private static final int PORT = 8080;
    private static final byte[] RESPONSE = "R".getBytes();

    public static void main(String[] args) {
        System.out.println("Iniciando servidor de latencia mínima en el puerto " + PORT + "...");
        ExecutorService executor = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Servidor listo. Esperando conexiones...");
            while (true) {
                Socket clientSocket = serverSocket.accept();
                clientSocket.setTcpNoDelay(true); // Deshabilitar Nagle's algorithm para menor latencia
                
                executor.submit(() -> handleClient(clientSocket));
            }
        } catch (Exception e) {
            System.err.println("Error en el servidor: " + e.getMessage());
        }
    }

    private static void handleClient(Socket socket) {
        try (InputStream in = socket.getInputStream();
             OutputStream out = socket.getOutputStream()) {
            
            byte[] buffer = new byte[1024];
            while (in.read(buffer) != -1) {
                // Al recibir un estímulo, escribimos la respuesta de inmediato
                out.write(RESPONSE);
                out.flush();
            }
        } catch (Exception e) {
            // Cliente desconectado u otro error de conexión
        } finally {
            try {
                socket.close();
            } catch (Exception e) {}
        }
    }
}
